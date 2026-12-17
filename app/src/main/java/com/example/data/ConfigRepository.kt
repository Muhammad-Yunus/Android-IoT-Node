package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.DeliveryMode
import com.example.model.HttpAuthType
import com.example.model.NodeConfig
import com.example.model.TransportProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ConfigRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _config = MutableStateFlow(loadFromPrefs())
  val config: StateFlow<NodeConfig> = _config.asStateFlow()

  fun currentConfig(): NodeConfig = _config.value

  fun updateConfig(transform: (NodeConfig) -> NodeConfig) {
    val updated = transform(_config.value)
    _config.value = updated
    saveToPrefs(updated)
  }

  fun saveConfig(newConfig: NodeConfig) {
    _config.value = newConfig
    saveToPrefs(newConfig)
  }

  private fun loadFromPrefs(): NodeConfig {
    val deliveryMode =
      runCatching {
          DeliveryMode.valueOf(
            prefs.getString(KEY_DELIVERY_MODE, DeliveryMode.BATCH.name) ?: DeliveryMode.BATCH.name
          )
        }
        .getOrDefault(DeliveryMode.BATCH)

    val protocol =
      runCatching {
          TransportProtocol.valueOf(
            prefs.getString(KEY_PROTOCOL, TransportProtocol.MQTT.name)
              ?: TransportProtocol.MQTT.name
          )
        }
        .getOrDefault(TransportProtocol.MQTT)

    val authType =
      runCatching {
          HttpAuthType.valueOf(
            prefs.getString(KEY_HTTP_AUTH_TYPE, HttpAuthType.NONE.name) ?: HttpAuthType.NONE.name
          )
        }
        .getOrDefault(HttpAuthType.NONE)

    return NodeConfig(
      deviceId = prefs.getString(KEY_DEVICE_ID, "android-node-01") ?: "android-node-01",
      gpsEnabled = prefs.getBoolean(KEY_GPS_ENABLED, true),
      accelEnabled = prefs.getBoolean(KEY_ACCEL_ENABLED, true),
      gyroEnabled = prefs.getBoolean(KEY_GYRO_ENABLED, true),
      magEnabled = prefs.getBoolean(KEY_MAG_ENABLED, true),
      samplingIntervalMs = prefs.getLong(KEY_SAMPLING_INTERVAL_MS, 200L).coerceIn(50L, 60000L),
      deliveryMode = deliveryMode,
      sendIntervalMs = prefs.getLong(KEY_SEND_INTERVAL_MS, 1000L).coerceIn(100L, 60000L),
      batchSize = prefs.getInt(KEY_BATCH_SIZE, 50).coerceIn(1, 5000),
      activeProtocol = protocol,
      httpUrl = prefs.getString(KEY_HTTP_URL, "https://httpbin.org/post") ?: "https://httpbin.org/post",
      httpUseTls = prefs.getBoolean(KEY_HTTP_TLS, true),
      httpAuthType = authType,
      httpApiKeyHeader = prefs.getString(KEY_HTTP_API_HEADER, "X-API-Key") ?: "X-API-Key",
      httpApiKeyValue = prefs.getString(KEY_HTTP_API_VALUE, "") ?: "",
      httpBearerToken = prefs.getString(KEY_HTTP_BEARER, "") ?: "",
      httpBasicUsername = prefs.getString(KEY_HTTP_BASIC_USER, "") ?: "",
      httpBasicPassword = prefs.getString(KEY_HTTP_BASIC_PASS, "") ?: "",
      mqttHost = prefs.getString(KEY_MQTT_HOST, "broker.hivemq.com") ?: "broker.hivemq.com",
      mqttPort = prefs.getInt(KEY_MQTT_PORT, 8883).coerceIn(1, 65535),
      mqttUseTls = prefs.getBoolean(KEY_MQTT_TLS, true),
      mqttTopic =
        prefs.getString(KEY_MQTT_TOPIC, "iot/sensor-node/telemetry")
          ?: "iot/sensor-node/telemetry",
      mqttClientId = prefs.getString(KEY_MQTT_CLIENT_ID, "android-node-01") ?: "android-node-01",
      mqttUsername = prefs.getString(KEY_MQTT_USERNAME, "") ?: "",
      mqttPassword = prefs.getString(KEY_MQTT_PASSWORD, "") ?: "",
    )
  }

  private fun saveToPrefs(cfg: NodeConfig) {
    prefs
      .edit()
      .putString(KEY_DEVICE_ID, cfg.deviceId)
      .putBoolean(KEY_GPS_ENABLED, cfg.gpsEnabled)
      .putBoolean(KEY_ACCEL_ENABLED, cfg.accelEnabled)
      .putBoolean(KEY_GYRO_ENABLED, cfg.gyroEnabled)
      .putBoolean(KEY_MAG_ENABLED, cfg.magEnabled)
      .putLong(KEY_SAMPLING_INTERVAL_MS, cfg.samplingIntervalMs)
      .putString(KEY_DELIVERY_MODE, cfg.deliveryMode.name)
      .putLong(KEY_SEND_INTERVAL_MS, cfg.sendIntervalMs)
      .putInt(KEY_BATCH_SIZE, cfg.batchSize)
      .putString(KEY_PROTOCOL, cfg.activeProtocol.name)
      .putString(KEY_HTTP_URL, cfg.httpUrl)
      .putBoolean(KEY_HTTP_TLS, cfg.httpUseTls)
      .putString(KEY_HTTP_AUTH_TYPE, cfg.httpAuthType.name)
      .putString(KEY_HTTP_API_HEADER, cfg.httpApiKeyHeader)
      .putString(KEY_HTTP_API_VALUE, cfg.httpApiKeyValue)
      .putString(KEY_HTTP_BEARER, cfg.httpBearerToken)
      .putString(KEY_HTTP_BASIC_USER, cfg.httpBasicUsername)
      .putString(KEY_HTTP_BASIC_PASS, cfg.httpBasicPassword)
      .putString(KEY_MQTT_HOST, cfg.mqttHost)
      .putInt(KEY_MQTT_PORT, cfg.mqttPort)
      .putBoolean(KEY_MQTT_TLS, cfg.mqttUseTls)
      .putString(KEY_MQTT_TOPIC, cfg.mqttTopic)
      .putString(KEY_MQTT_CLIENT_ID, cfg.mqttClientId)
      .putString(KEY_MQTT_USERNAME, cfg.mqttUsername)
      .putString(KEY_MQTT_PASSWORD, cfg.mqttPassword)
      .apply()
  }

  companion object {
    private const val PREFS_NAME = "iot_sensor_node_prefs"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_GPS_ENABLED = "gps_enabled"
    private const val KEY_ACCEL_ENABLED = "accel_enabled"
    private const val KEY_GYRO_ENABLED = "gyro_enabled"
    private const val KEY_MAG_ENABLED = "mag_enabled"
    private const val KEY_SAMPLING_INTERVAL_MS = "sampling_interval_ms"
    private const val KEY_DELIVERY_MODE = "delivery_mode"
    private const val KEY_SEND_INTERVAL_MS = "send_interval_ms"
    private const val KEY_BATCH_SIZE = "batch_size"
    private const val KEY_PROTOCOL = "active_protocol"
    private const val KEY_HTTP_URL = "http_url"
    private const val KEY_HTTP_TLS = "http_tls"
    private const val KEY_HTTP_AUTH_TYPE = "http_auth_type"
    private const val KEY_HTTP_API_HEADER = "http_api_header"
    private const val KEY_HTTP_API_VALUE = "http_api_value"
    private const val KEY_HTTP_BEARER = "http_bearer"
    private const val KEY_HTTP_BASIC_USER = "http_basic_user"
    private const val KEY_HTTP_BASIC_PASS = "http_basic_pass"
    private const val KEY_MQTT_HOST = "mqtt_host"
    private const val KEY_MQTT_PORT = "mqtt_port"
    private const val KEY_MQTT_TLS = "mqtt_tls"
    private const val KEY_MQTT_TOPIC = "mqtt_topic"
    private const val KEY_MQTT_CLIENT_ID = "mqtt_client_id"
    private const val KEY_MQTT_USERNAME = "mqtt_username"
    private const val KEY_MQTT_PASSWORD = "mqtt_password"
  }
}
