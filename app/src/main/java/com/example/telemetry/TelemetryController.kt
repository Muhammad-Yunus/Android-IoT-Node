package com.example.telemetry

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.ConfigRepository
import com.example.model.ConnectionStatus
import com.example.model.DeliveryMode
import com.example.model.NodeConfig
import com.example.model.SendMetric
import com.example.model.TelemetryPayload
import com.example.model.TelemetryRuntimeState
import com.example.model.TransportProtocol
import com.example.network.HttpTelemetryClient
import com.example.network.MqttTelemetryClient
import com.example.sensors.SensorEngine
import com.example.service.TelemetryForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray

class TelemetryController private constructor(context: Context) {
  private val appContext = context.applicationContext
  val configRepository = ConfigRepository(appContext)
  val sensorEngine = SensorEngine(appContext)

  private val queue = TelemetryBatchQueue()
  private val httpClient = HttpTelemetryClient()
  private val mqttClient = MqttTelemetryClient()

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _runtimeState = MutableStateFlow(TelemetryRuntimeState())
  val runtimeState: StateFlow<TelemetryRuntimeState> = _runtimeState.asStateFlow()

  private var samplingJob: Job? = null
  private var dispatchJob: Job? = null
  private var timerJob: Job? = null

  @Volatile private var isDispatchedInFlight = false
  private var batchSequence = 0
  private var previousObservedConfig: NodeConfig = configRepository.currentConfig()

  init {
    NodeLogger.i(TAG, "TelemetryController initialized")
    sensorEngine.start(previousObservedConfig)

    scope.launch {
      sensorEngine.gps.collect { gps ->
        _runtimeState.update { it.copy(gps = gps) }
      }
    }
    scope.launch {
      sensorEngine.imu.collect { imu ->
        _runtimeState.update { it.copy(imu = imu) }
      }
    }
    scope.launch {
      sensorEngine.magnitudeHistory.collect { hist ->
        _runtimeState.update { it.copy(imuMagnitudeHistory = hist) }
      }
    }
    scope.launch {
      configRepository.config.collect { cfg ->
        val prev = previousObservedConfig
        previousObservedConfig = cfg
        sensorEngine.applyConfig(cfg)

        if (prev.activeProtocol == TransportProtocol.MQTT && cfg.activeProtocol != TransportProtocol.MQTT) {
          mqttClient.disconnect()
        }

        if (_runtimeState.value.isStreaming) {
          if (!cfg.hasAnySensorEnabled()) {
            NodeLogger.w(TAG, "All sensors disabled while streaming; pausing stream")
            pauseStreaming(reason = "Paused • Enable at least one sensor")
          } else {
            val timingOrModeChanged =
              prev.samplingIntervalMs != cfg.samplingIntervalMs ||
                prev.sendIntervalMs != cfg.sendIntervalMs ||
                prev.deliveryMode != cfg.deliveryMode ||
                prev.batchSize != cfg.batchSize ||
                prev.activeProtocol != cfg.activeProtocol
            if (timingOrModeChanged) {
              NodeLogger.i(
                TAG,
                "Runtime config updated mid-stream (mode=${cfg.deliveryMode}, sample=${cfg.samplingIntervalMs}ms, send=${cfg.sendIntervalMs}ms, N=${cfg.batchSize}, proto=${cfg.protocolBadgeLabel()})",
              )
              restartSamplingAndDispatchLoops()
            }
          }
        }
      }
    }
  }

  fun updateConfig(transform: (NodeConfig) -> NodeConfig) {
    configRepository.updateConfig(transform)
  }

  fun startStreaming() {
    if (_runtimeState.value.isStreaming) return

    val cfg = configRepository.currentConfig()
    if (!cfg.hasAnySensorEnabled()) {
      NodeLogger.w(TAG, "Cannot start stream: all sensors are disabled")
      _runtimeState.update {
        it.copy(
          connectionStatus = ConnectionStatus.ERROR,
          statusBannerText = "Enable at least one sensor in Config",
          lastError = "No sensors enabled",
        )
      }
      return
    }

    if (cfg.gpsEnabled && !sensorEngine.hasLocationPermission()) {
      NodeLogger.w(TAG, "GPS enabled without location permission; IMU streaming continues")
    }

    NodeLogger.i(
      TAG,
      "Starting telemetry stream via ${cfg.protocolBadgeLabel()} (mode=${cfg.deliveryMode}, sample=${cfg.samplingIntervalMs}ms)",
    )
    sensorEngine.start(cfg)

    _runtimeState.update {
      it.copy(
        isStreaming = true,
        elapsedSeconds = 0L,
        connectionStatus = ConnectionStatus.CONNECTING,
        statusBannerText = "Connecting via ${cfg.protocolBadgeLabel()}...",
        lastError = null,
      )
    }

    startForegroundServiceCompat()
    startLoops()
  }

  fun pauseStreaming(reason: String? = null) {
    if (!_runtimeState.value.isStreaming) return
    stopLoops()
    mqttClient.disconnect()

    NodeLogger.i(TAG, "Streaming paused${reason?.let { ": $it" } ?: ""}")
    _runtimeState.update {
      it.copy(
        isStreaming = false,
        connectionStatus = ConnectionStatus.IDLE,
        statusBannerText = reason ?: "Paused • ${it.totalBatchesSent} batches sent",
      )
    }

    stopForegroundServiceCompat()
  }

  fun toggleStreaming() {
    if (_runtimeState.value.isStreaming) {
      pauseStreaming()
    } else {
      startStreaming()
    }
  }

  fun clearQueue() {
    val dropped = queue.size()
    val newSize = queue.clear()
    _runtimeState.update { it.copy(currentBufferCount = newSize) }
    NodeLogger.i(TAG, "Cleared in-memory queue ($dropped payloads removed)")
  }

  fun testConnectionOnce() {
    scope.launch {
      val cfg = configRepository.currentConfig()
      NodeLogger.i(TAG, "Running manual connection test via ${cfg.protocolBadgeLabel()}")
      _runtimeState.update {
        it.copy(
          connectionStatus = ConnectionStatus.CONNECTING,
          statusBannerText = "Testing ${cfg.protocolBadgeLabel()} connection...",
          lastError = null,
        )
      }
      val sample = captureCurrentPayload(cfg)
      val json = sample.toJson().toString()
      val result = transmitJson(cfg, json)
      result.fold(
        onSuccess = { latency ->
          recordSuccess(cfg, payloadCount = 1, latencyMs = latency, jsonPreview = json)
        },
        onFailure = { error ->
          recordFailure(cfg, error)
        },
      )
    }
  }

  private fun startLoops() {
    stopLoops()

    timerJob =
      scope.launch {
        while (isActive) {
          delay(1000L)
          _runtimeState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
        }
      }

    restartSamplingAndDispatchLoops()
  }

  private fun restartSamplingAndDispatchLoops() {
    samplingJob?.cancel()
    dispatchJob?.cancel()

    samplingJob =
      scope.launch {
        while (isActive) {
          val cfg = configRepository.currentConfig()
          if (cfg.hasAnySensorEnabled()) {
            val payload = captureCurrentPayload(cfg)
            val count = queue.enqueue(payload)
            _runtimeState.update { it.copy(currentBufferCount = count) }

            if (cfg.deliveryMode == DeliveryMode.BATCH && count >= cfg.batchSize && !isDispatchedInFlight) {
              flushBatchIfReady(cfg)
            }
          }
          delay(cfg.samplingIntervalMs.coerceIn(50L, 60000L))
        }
      }

    dispatchJob =
      scope.launch {
        while (isActive) {
          val cfg = configRepository.currentConfig()
          if (cfg.deliveryMode == DeliveryMode.REALTIME) {
            flushRealtimeIfReady(cfg)
            delay(cfg.sendIntervalMs.coerceIn(100L, 60000L))
          } else {
            if (queue.size() >= cfg.batchSize && !isDispatchedInFlight) {
              flushBatchIfReady(cfg)
            }
            delay(200L)
          }
        }
      }
  }

  private fun stopLoops() {
    samplingJob?.cancel()
    dispatchJob?.cancel()
    timerJob?.cancel()
    samplingJob = null
    dispatchJob = null
    timerJob = null
  }

  private fun captureCurrentPayload(cfg: NodeConfig): TelemetryPayload {
    val gpsSnapshot = if (cfg.gpsEnabled) sensorEngine.gps.value else null
    val imuSnapshot = sensorEngine.imu.value
    return TelemetryPayload(
      deviceId = cfg.deviceId.trim().ifEmpty { "android-node-01" },
      timestampMs = System.currentTimeMillis(),
      gps = gpsSnapshot,
      accel = if (cfg.accelEnabled && imuSnapshot.hasAccelSample) imuSnapshot.accel else null,
      gyro = if (cfg.gyroEnabled && imuSnapshot.hasGyroSample) imuSnapshot.gyro else null,
      mag = if (cfg.magEnabled && imuSnapshot.hasMagSample) imuSnapshot.mag else null,
      azimuthDeg =
        if (cfg.magEnabled && imuSnapshot.hasOrientation) imuSnapshot.azimuthDeg else null,
    )
  }

  private fun flushRealtimeIfReady(cfg: NodeConfig) {
    if (isDispatchedInFlight) return
    val drained = queue.drainAll()
    if (drained.isEmpty()) return

    isDispatchedInFlight = true
    try {
      val jsonString =
        if (drained.size == 1) {
          drained.first().toJson().toString()
        } else {
          JSONArray().apply { drained.forEach { put(it.toJson()) } }.toString()
        }
      _runtimeState.update { it.copy(currentBufferCount = queue.size()) }

      val result = transmitJson(cfg, jsonString)
      result.fold(
        onSuccess = { latency ->
          recordSuccess(cfg, payloadCount = drained.size, latencyMs = latency, jsonPreview = jsonString)
        },
        onFailure = { error ->
          val restoredSize = queue.requeueFront(drained)
          _runtimeState.update { it.copy(currentBufferCount = restoredSize) }
          recordFailure(cfg, error)
        },
      )
    } finally {
      isDispatchedInFlight = false
    }
  }

  private fun flushBatchIfReady(cfg: NodeConfig) {
    if (isDispatchedInFlight) return
    val batch = queue.drainExactBatch(cfg.batchSize) ?: return

    isDispatchedInFlight = true
    try {
      val jsonArray = JSONArray()
      batch.forEach { jsonArray.put(it.toJson()) }
      val jsonString = jsonArray.toString()
      _runtimeState.update { it.copy(currentBufferCount = queue.size()) }
      NodeLogger.d(TAG, "Dispatching batch of ${batch.size} payloads via ${cfg.protocolBadgeLabel()}")

      val result = transmitJson(cfg, jsonString)
      result.fold(
        onSuccess = { latency ->
          recordSuccess(cfg, payloadCount = batch.size, latencyMs = latency, jsonPreview = jsonString)
        },
        onFailure = { error ->
          val restoredSize = queue.requeueFront(batch)
          _runtimeState.update { it.copy(currentBufferCount = restoredSize) }
          recordFailure(cfg, error)
        },
      )
    } finally {
      isDispatchedInFlight = false
    }
  }

  private fun transmitJson(cfg: NodeConfig, jsonBody: String): Result<Long> =
    when (cfg.activeProtocol) {
      TransportProtocol.HTTP -> httpClient.send(cfg, jsonBody)
      TransportProtocol.MQTT -> mqttClient.publish(cfg, jsonBody)
    }

  private fun recordSuccess(
    cfg: NodeConfig,
    payloadCount: Int,
    latencyMs: Long,
    jsonPreview: String,
  ) {
    batchSequence += 1
    val metric =
      SendMetric(
        timestampMs = System.currentTimeMillis(),
        sequenceIndex = batchSequence,
        payloadCount = payloadCount,
        latencyMs = latencyMs,
        success = true,
        protocolLabel = cfg.protocolBadgeLabel(),
      )
    _runtimeState.update { prev ->
      val newBatches = prev.totalBatchesSent + 1
      val newPayloads = prev.totalPayloadsSent + payloadCount
      val unitWord = if (cfg.deliveryMode == DeliveryMode.BATCH) "batches" else "packets"
      prev.copy(
        totalBatchesSent = newBatches,
        totalPayloadsSent = newPayloads,
        connectionStatus = ConnectionStatus.CONNECTED,
        statusBannerText = "Connected via ${cfg.protocolBadgeLabel()} • $newBatches $unitWord sent",
        lastError = null,
        recentSendMetrics = (prev.recentSendMetrics + metric).takeLast(8),
        lastJsonPreview = jsonPreview.take(400),
      )
    }
  }

  private fun recordFailure(cfg: NodeConfig, error: Throwable) {
    val message = error.localizedMessage?.take(90) ?: error.javaClass.simpleName
    batchSequence += 1
    val metric =
      SendMetric(
        timestampMs = System.currentTimeMillis(),
        sequenceIndex = batchSequence,
        payloadCount = 0,
        latencyMs = 0L,
        success = false,
        protocolLabel = cfg.protocolBadgeLabel(),
        errorMessage = message,
      )
    _runtimeState.update { prev ->
      prev.copy(
        connectionStatus = ConnectionStatus.ERROR,
        statusBannerText = "${cfg.protocolBadgeLabel()} Error • $message",
        lastError = message,
        recentSendMetrics = (prev.recentSendMetrics + metric).takeLast(8),
      )
    }
  }

  private fun startForegroundServiceCompat() {
    runCatching {
      val intent =
        Intent(appContext, TelemetryForegroundService::class.java).apply {
          action = TelemetryForegroundService.ACTION_START
        }
      ContextCompat.startForegroundService(appContext, intent)
    }.onFailure { err ->
      NodeLogger.w(TAG, "Unable to start foreground service; continuing in-process", err)
    }
  }

  private fun stopForegroundServiceCompat() {
    runCatching {
      val intent =
        Intent(appContext, TelemetryForegroundService::class.java).apply {
          action = TelemetryForegroundService.ACTION_STOP
        }
      appContext.startService(intent)
    }.onFailure { err ->
      NodeLogger.w(TAG, "Unable to stop foreground service", err)
    }
  }

  companion object {
    private const val TAG = "TelemetryCtrl"

    @Volatile private var instance: TelemetryController? = null

    fun getInstance(context: Context): TelemetryController =
      instance
        ?: synchronized(this) {
          instance ?: TelemetryController(context).also { instance = it }
        }
  }
}
