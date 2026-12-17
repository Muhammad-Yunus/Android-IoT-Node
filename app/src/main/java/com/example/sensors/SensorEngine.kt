package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.GpsReading
import com.example.model.ImuReading
import com.example.model.NodeConfig
import com.example.model.Vec3
import com.example.telemetry.NodeLogger
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.math.sqrt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SensorEngine(context: Context) {
  private val appContext = context.applicationContext
  private val sensorManager =
    appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
  private val locationManager =
    appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
  private val fusedClient: FusedLocationProviderClient by lazy {
    LocationServices.getFusedLocationProviderClient(appContext)
  }

  private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
  private val magSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

  private val _gps = MutableStateFlow(GpsReading())
  val gps: StateFlow<GpsReading> = _gps.asStateFlow()

  private val _imu =
    MutableStateFlow(
      ImuReading(
        accelSensorAvailable = accelSensor != null,
        gyroSensorAvailable = gyroSensor != null,
        magSensorAvailable = magSensor != null,
      ),
    )
  val imu: StateFlow<ImuReading> = _imu.asStateFlow()

  private val _magnitudeHistory = MutableStateFlow<List<Float>>(emptyList())
  val magnitudeHistory: StateFlow<List<Float>> = _magnitudeHistory.asStateFlow()

  private var isRunning = false
  private var lastConfig: NodeConfig? = null

  private var usingFusedLocation = false
  private var usingLocationManager = false

  // Raw + filtered vectors for orientation calculation
  private val accelValues = FloatArray(3)
  private val magValues = FloatArray(3)
  private val rotationMatrix = FloatArray(9)
  private val orientationAngles = FloatArray(3)

  private var hasAccelSample = false
  private var hasGyroSample = false
  private var hasMagSample = false
  private var hasOrientation = false

  private var latestAccel = Vec3()
  private var latestGyro = Vec3()
  private var latestMag = Vec3()
  private var lastHistoryEmitMs = 0L

  private val sensorListener =
    object : SensorEventListener {
      override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        when (event.sensor.type) {
          Sensor.TYPE_ACCELEROMETER -> {
            latestAccel = Vec3(event.values[0], event.values[1], event.values[2])
            if (!hasAccelSample) {
              event.values.copyInto(accelValues)
              NodeLogger.d(TAG, "First accelerometer sample received")
            } else {
              lowPass(event.values, accelValues, 0.2f)
            }
            hasAccelSample = true
          }
          Sensor.TYPE_GYROSCOPE -> {
            latestGyro = Vec3(event.values[0], event.values[1], event.values[2])
            if (!hasGyroSample) {
              NodeLogger.d(TAG, "First gyroscope sample received")
            }
            hasGyroSample = true
          }
          Sensor.TYPE_MAGNETIC_FIELD -> {
            latestMag = Vec3(event.values[0], event.values[1], event.values[2])
            if (!hasMagSample) {
              event.values.copyInto(magValues)
              NodeLogger.d(TAG, "First magnetometer sample received")
            } else {
              lowPass(event.values, magValues, 0.2f)
            }
            hasMagSample = true
          }
        }

        var azimuthDeg = _imu.value.azimuthDeg
        var pitchDeg = _imu.value.pitchDeg
        var rollDeg = _imu.value.rollDeg

        if (hasAccelSample && hasMagSample) {
          if (SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val rawAzimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            azimuthDeg = (rawAzimuth + 360f) % 360f
            pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
            rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
            hasOrientation = true
          }
        }

        val mag =
          if (hasAccelSample) {
            sqrt(
              latestAccel.x * latestAccel.x +
                latestAccel.y * latestAccel.y +
                latestAccel.z * latestAccel.z
            )
          } else {
            0f
          }

        _imu.value =
          ImuReading(
            accel = latestAccel,
            gyro = latestGyro,
            mag = latestMag,
            azimuthDeg = azimuthDeg,
            pitchDeg = pitchDeg,
            rollDeg = rollDeg,
            accelMagnitude = mag,
            hasAccelSample = hasAccelSample,
            hasGyroSample = hasGyroSample,
            hasMagSample = hasMagSample,
            hasOrientation = hasOrientation,
            accelSensorAvailable = accelSensor != null,
            gyroSensorAvailable = gyroSensor != null,
            magSensorAvailable = magSensor != null,
            timestampMs = now,
          )

        if (hasAccelSample) {
          val interval = (lastConfig?.samplingIntervalMs ?: 200L).coerceAtLeast(50L)
          if (now - lastHistoryEmitMs >= interval) {
            lastHistoryEmitMs = now
            _magnitudeHistory.value = (_magnitudeHistory.value + mag).takeLast(60)
          }
        }
      }

      override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor != null) {
          NodeLogger.d(TAG, "Sensor ${sensor.name} accuracy changed to $accuracy")
        }
      }
    }

  private val fusedCallback =
    object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        result.lastLocation?.let { publishLocation(it, "fused") }
      }
    }

  private val fallbackLocationListener =
    object : LocationListener {
      override fun onLocationChanged(location: Location) {
        publishLocation(location, location.provider ?: "gps")
      }

      @Deprecated("Deprecated in Java")
      override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

      override fun onProviderEnabled(provider: String) {
        NodeLogger.i(TAG, "Location provider enabled: $provider")
      }

      override fun onProviderDisabled(provider: String) {
        NodeLogger.w(TAG, "Location provider disabled: $provider")
      }
    }

  fun start(config: NodeConfig) {
    if (isRunning) {
      applyConfig(config)
      return
    }
    isRunning = true
    NodeLogger.i(
      TAG,
      "SensorEngine started (GPS=${config.gpsEnabled}, ACC=${config.accelEnabled}, GYRO=${config.gyroEnabled}, MAG=${config.magEnabled}, interval=${config.samplingIntervalMs}ms)",
    )
    applyConfig(config)
  }

  fun applyConfig(config: NodeConfig) {
    val previous = lastConfig
    lastConfig = config
    if (!isRunning) return

    val imuChanged =
      previous == null ||
        previous.accelEnabled != config.accelEnabled ||
        previous.gyroEnabled != config.gyroEnabled ||
        previous.magEnabled != config.magEnabled ||
        previous.samplingIntervalMs != config.samplingIntervalMs

    if (imuChanged) {
      registerImuSensors(config)
    }

    val gpsChanged =
      previous == null ||
        previous.gpsEnabled != config.gpsEnabled ||
        previous.samplingIntervalMs != config.samplingIntervalMs

    if (gpsChanged) {
      stopLocationUpdates()
      if (config.gpsEnabled) {
        startLocationUpdates(config.samplingIntervalMs)
      } else {
        NodeLogger.i(TAG, "GPS sensor disabled by runtime config")
        _gps.value = GpsReading(hasFix = false, provider = "disabled")
      }
    }
  }

  fun refreshLocationPermissionsIfNeeded() {
    val cfg = lastConfig ?: return
    if (isRunning && cfg.gpsEnabled && hasLocationPermission() && !usingFusedLocation && !usingLocationManager) {
      NodeLogger.i(TAG, "Location permission granted; starting GPS updates")
      startLocationUpdates(cfg.samplingIntervalMs)
    }
  }

  fun stop() {
    if (!isRunning) return
    isRunning = false
    sensorManager.unregisterListener(sensorListener)
    stopLocationUpdates()
    NodeLogger.i(TAG, "SensorEngine stopped")
  }

  private fun registerImuSensors(config: NodeConfig) {
    sensorManager.unregisterListener(sensorListener)
    val periodUs = (config.samplingIntervalMs * 1000L).coerceIn(10_000L, 1_000_000L).toInt()

    if (config.accelEnabled) {
      if (accelSensor != null) {
        val ok = sensorManager.registerListener(sensorListener, accelSensor, periodUs)
        NodeLogger.d(TAG, "Accelerometer registered (ok=$ok, periodUs=$periodUs)")
      } else {
        NodeLogger.w(TAG, "Hardware Accelerometer sensor not present on device")
      }
    } else {
      latestAccel = Vec3()
      hasAccelSample = false
      hasOrientation = false
      _magnitudeHistory.value = emptyList()
      NodeLogger.d(TAG, "Accelerometer disabled")
    }

    if (config.gyroEnabled) {
      if (gyroSensor != null) {
        val ok = sensorManager.registerListener(sensorListener, gyroSensor, periodUs)
        NodeLogger.d(TAG, "Gyroscope registered (ok=$ok, periodUs=$periodUs)")
      } else {
        NodeLogger.w(TAG, "Hardware Gyroscope sensor not present on device")
      }
    } else {
      latestGyro = Vec3()
      hasGyroSample = false
      NodeLogger.d(TAG, "Gyroscope disabled")
    }

    if (config.magEnabled) {
      if (magSensor != null) {
        val ok = sensorManager.registerListener(sensorListener, magSensor, periodUs)
        NodeLogger.d(TAG, "Magnetometer registered (ok=$ok, periodUs=$periodUs)")
      } else {
        NodeLogger.w(TAG, "Hardware Magnetometer sensor not present on device")
      }
    } else {
      latestMag = Vec3()
      hasMagSample = false
      hasOrientation = false
      NodeLogger.d(TAG, "Magnetometer disabled")
    }

    _imu.value =
      _imu.value.copy(
        accel = latestAccel,
        gyro = latestGyro,
        mag = latestMag,
        accelMagnitude = if (hasAccelSample) _imu.value.accelMagnitude else 0f,
        hasAccelSample = hasAccelSample,
        hasGyroSample = hasGyroSample,
        hasMagSample = hasMagSample,
        hasOrientation = hasOrientation,
        accelSensorAvailable = accelSensor != null,
        gyroSensorAvailable = gyroSensor != null,
        magSensorAvailable = magSensor != null,
      )
  }

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  private fun startLocationUpdates(intervalMs: Long) {
    if (!hasLocationPermission()) {
      NodeLogger.w(TAG, "Cannot start GPS: location permission not granted")
      _gps.value = _gps.value.copy(hasFix = false, provider = "permission_required")
      return
    }

    val safeInterval = intervalMs.coerceAtLeast(500L)
    val playServicesAvailable =
      runCatching {
          GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext) ==
            ConnectionResult.SUCCESS
        }
        .getOrDefault(false)

    if (playServicesAvailable) {
      try {
        val request =
          LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, safeInterval)
            .setMinUpdateIntervalMillis((safeInterval / 2).coerceAtLeast(250L))
            .build()
        fusedClient.lastLocation
          .addOnSuccessListener { loc ->
            if (loc != null) publishLocation(loc, "fused")
          }
          .addOnFailureListener { err ->
            NodeLogger.w(TAG, "Fused lastLocation failed", err)
          }
        fusedClient
          .requestLocationUpdates(request, fusedCallback, Looper.getMainLooper())
          .addOnSuccessListener {
            NodeLogger.i(TAG, "FusedLocationProviderClient active (interval=${safeInterval}ms)")
          }
          .addOnFailureListener { err ->
            NodeLogger.w(TAG, "FusedLocation request failed, switching to LocationManager", err)
            usingFusedLocation = false
            startLocationManagerFallback(safeInterval)
          }
        usingFusedLocation = true
        return
      } catch (e: Exception) {
        NodeLogger.w(TAG, "FusedLocation unavailable, falling back to LocationManager", e)
      }
    } else {
      NodeLogger.i(TAG, "Play Services unavailable; using LocationManager fallback")
    }

    startLocationManagerFallback(safeInterval)
  }

  @SuppressLint("MissingPermission")
  private fun startLocationManagerFallback(intervalMs: Long) {
    try {
      val candidates = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
      val enabledProviders =
        candidates.filter {
          runCatching { locationManager.isProviderEnabled(it) }.getOrDefault(false)
        }

      if (enabledProviders.isEmpty()) {
        NodeLogger.w(TAG, "No enabled GPS/Network location providers detected")
        _gps.value = _gps.value.copy(hasFix = false, provider = "providers_disabled")
      }

      val targetProviders = enabledProviders.ifEmpty { listOf(LocationManager.GPS_PROVIDER) }
      for (provider in targetProviders) {
        runCatching {
          locationManager.getLastKnownLocation(provider)?.let { publishLocation(it, provider) }
          locationManager.requestLocationUpdates(
            provider,
            intervalMs,
            0f,
            fallbackLocationListener,
            Looper.getMainLooper(),
          )
          usingLocationManager = true
          NodeLogger.i(TAG, "LocationManager registered on provider=$provider (${intervalMs}ms)")
        }.onFailure { err ->
          NodeLogger.w(TAG, "Failed to register LocationManager provider=$provider", err)
        }
      }
    } catch (e: Exception) {
      NodeLogger.e(TAG, "LocationManager fallback failed", e)
    }
  }

  private fun stopLocationUpdates() {
    if (usingFusedLocation) {
      runCatching { fusedClient.removeLocationUpdates(fusedCallback) }
      usingFusedLocation = false
    }
    if (usingLocationManager) {
      runCatching { locationManager.removeUpdates(fallbackLocationListener) }
      usingLocationManager = false
    }
  }

  private fun publishLocation(location: Location, provider: String) {
    val firstFix = !_gps.value.hasFix
    _gps.value =
      GpsReading(
        latitude = location.latitude,
        longitude = location.longitude,
        altitude = location.altitude,
        speed = location.speed,
        accuracy = location.accuracy,
        hasFix = true,
        provider = provider,
        timestampMs = location.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
      )
    if (firstFix) {
      NodeLogger.i(
        TAG,
        "GPS fix acquired via $provider (acc=${location.accuracy}m)",
      )
    }
  }

  private fun lowPass(input: FloatArray, output: FloatArray, alpha: Float) {
    for (i in input.indices) {
      output[i] = output[i] + alpha * (input[i] - output[i])
    }
  }

  companion object {
    private const val TAG = "SensorEngine"
  }
}
