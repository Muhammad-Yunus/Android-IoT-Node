package com.example.model

import org.json.JSONObject

enum class DeliveryMode {
  REALTIME,
  BATCH,
}

enum class TransportProtocol {
  MQTT,
  HTTP,
}

enum class HttpAuthType(val displayName: String) {
  NONE("None"),
  API_KEY("API Key"),
  BEARER("Bearer Token"),
  BASIC("Basic Auth"),
}

enum class ConnectionStatus {
  IDLE,
  CONNECTING,
  CONNECTED,
  ERROR,
}

data class NodeConfig(
  val deviceId: String = "android-node-01",
  // Sensors
  val gpsEnabled: Boolean = true,
  val accelEnabled: Boolean = true,
  val gyroEnabled: Boolean = true,
  val magEnabled: Boolean = true,
  val samplingIntervalMs: Long = 200L,
  // Delivery & Batching
  val deliveryMode: DeliveryMode = DeliveryMode.BATCH,
  val sendIntervalMs: Long = 1000L,
  val batchSize: Int = 50,
  // Protocol selection
  val activeProtocol: TransportProtocol = TransportProtocol.MQTT,
  // HTTP/HTTPS
  val httpUrl: String = "https://httpbin.org/post",
  val httpUseTls: Boolean = true,
  val httpAuthType: HttpAuthType = HttpAuthType.NONE,
  val httpApiKeyHeader: String = "X-API-Key",
  val httpApiKeyValue: String = "",
  val httpBearerToken: String = "",
  val httpBasicUsername: String = "",
  val httpBasicPassword: String = "",
  // MQTT/MQTTS
  val mqttHost: String = "broker.hivemq.com",
  val mqttPort: Int = 8883,
  val mqttUseTls: Boolean = true,
  val mqttTopic: String = "iot/sensor-node/telemetry",
  val mqttClientId: String = "android-node-01",
  val mqttUsername: String = "",
  val mqttPassword: String = "",
) {
  fun hasAnySensorEnabled(): Boolean =
    gpsEnabled || accelEnabled || gyroEnabled || magEnabled

  fun resolvedHttpUrl(): String {
    val trimmed = httpUrl.trim()
    if (trimmed.isEmpty()) return ""
    val stripped =
      trimmed.removePrefix("https://").removePrefix("http://")
    return if (httpUseTls) "https://$stripped" else "http://$stripped"
  }

  fun resolvedMqttBrokerUri(): String {
    val cleanHost =
      mqttHost.trim()
        .removePrefix("ssl://")
        .removePrefix("tcp://")
    if (cleanHost.isEmpty()) return ""
    val scheme = if (mqttUseTls) "ssl" else "tcp"
    val validPort = if (mqttPort in 1..65535) mqttPort else if (mqttUseTls) 8883 else 1883
    return "$scheme://$cleanHost:$validPort"
  }

  fun protocolBadgeLabel(): String =
    when (activeProtocol) {
      TransportProtocol.MQTT -> if (mqttUseTls) "MQTTS" else "MQTT"
      TransportProtocol.HTTP -> if (httpUseTls) "HTTPS" else "HTTP"
    }

  fun authStatusLabel(): String =
    when (activeProtocol) {
      TransportProtocol.MQTT -> {
        val tls = if (mqttUseTls) "TLS" else "Plain"
        val creds = if (mqttUsername.isNotBlank()) " + Auth" else ""
        "$tls$creds"
      }
      TransportProtocol.HTTP -> {
        val tls = if (httpUseTls) "TLS" else "HTTP"
        if (httpAuthType == HttpAuthType.NONE) tls else "${httpAuthType.displayName} • $tls"
      }
    }
}

internal fun Float.finiteOrZero(): Double = if (this.isFinite()) this.toDouble() else 0.0

internal fun Double.finiteOrZero(): Double = if (this.isFinite()) this else 0.0

data class Vec3(
  val x: Float = 0f,
  val y: Float = 0f,
  val z: Float = 0f,
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("x", x.finiteOrZero())
      put("y", y.finiteOrZero())
      put("z", z.finiteOrZero())
    }
}

data class GpsReading(
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val altitude: Double = 0.0,
  val speed: Float = 0f,
  val accuracy: Float = 0f,
  val hasFix: Boolean = false,
  val provider: String = "initializing",
  val timestampMs: Long = 0L,
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("lat", latitude.finiteOrZero())
      put("lon", longitude.finiteOrZero())
      put("alt", altitude.finiteOrZero())
      put("speed", speed.finiteOrZero())
      put("accuracy", accuracy.finiteOrZero())
      put("has_fix", hasFix)
      put("provider", provider)
    }
}

data class ImuReading(
  val accel: Vec3 = Vec3(),
  val gyro: Vec3 = Vec3(),
  val mag: Vec3 = Vec3(),
  val azimuthDeg: Float = 0f,
  val pitchDeg: Float = 0f,
  val rollDeg: Float = 0f,
  val accelMagnitude: Float = 0f,
  val hasAccelSample: Boolean = false,
  val hasGyroSample: Boolean = false,
  val hasMagSample: Boolean = false,
  val hasOrientation: Boolean = false,
  val accelSensorAvailable: Boolean = true,
  val gyroSensorAvailable: Boolean = true,
  val magSensorAvailable: Boolean = true,
  val timestampMs: Long = 0L,
)

data class TelemetryPayload(
  val deviceId: String,
  val timestampMs: Long,
  val gps: GpsReading?,
  val accel: Vec3?,
  val gyro: Vec3?,
  val mag: Vec3?,
  val azimuthDeg: Float?,
) {
  fun toJson(): JSONObject =
    JSONObject().apply {
      put("device_id", deviceId)
      put("timestamp_ms", timestampMs)
      if (gps != null) put("gps", gps.toJson())
      if (accel != null) put("accelerometer", accel.toJson())
      if (gyro != null) put("gyroscope", gyro.toJson())
      if (mag != null) {
        put(
          "magnetometer",
          mag.toJson().apply {
            if (azimuthDeg != null && azimuthDeg.isFinite()) {
              put("azimuth_deg", azimuthDeg.toDouble())
            }
          },
        )
      }
    }
}

data class SendMetric(
  val timestampMs: Long,
  val sequenceIndex: Int,
  val payloadCount: Int,
  val latencyMs: Long,
  val success: Boolean,
  val protocolLabel: String,
  val errorMessage: String? = null,
)

data class TelemetryRuntimeState(
  val isStreaming: Boolean = false,
  val elapsedSeconds: Long = 0L,
  val currentBufferCount: Int = 0,
  val totalPayloadsSent: Long = 0L,
  val totalBatchesSent: Long = 0L,
  val connectionStatus: ConnectionStatus = ConnectionStatus.IDLE,
  val statusBannerText: String = "Standby • Ready to stream",
  val lastError: String? = null,
  val gps: GpsReading = GpsReading(),
  val imu: ImuReading = ImuReading(),
  val imuMagnitudeHistory: List<Float> = emptyList(),
  val recentSendMetrics: List<SendMetric> = emptyList(),
  val lastJsonPreview: String = "",
)
