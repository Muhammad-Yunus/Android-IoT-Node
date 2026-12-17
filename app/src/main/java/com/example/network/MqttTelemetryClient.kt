package com.example.network

import com.example.model.NodeConfig
import com.example.telemetry.NodeLogger
import javax.net.ssl.SSLSocketFactory
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

class MqttTelemetryClient {
  private val lock = Any()
  private var client: MqttClient? = null
  private var activeSignature: String? = null

  fun publish(config: NodeConfig, jsonBody: String): Result<Long> {
    val startNs = System.nanoTime()
    return synchronized(lock) {
      try {
        val brokerUri = config.resolvedMqttBrokerUri()
        if (brokerUri.isBlank()) {
          throw IllegalArgumentException("MQTT broker host is required")
        }
        if (config.mqttPort !in 1..65535) {
          throw IllegalArgumentException("MQTT port must be between 1 and 65535")
        }
        val topic = config.mqttTopic.trim()
        if (topic.isEmpty()) {
          throw IllegalArgumentException("MQTT topic cannot be empty")
        }
        if (topic.contains('#') || topic.contains('+')) {
          throw IllegalArgumentException("MQTT publish topic cannot contain wildcards (# or +)")
        }

        val clientId =
          config.mqttClientId.trim().ifEmpty { "android-node-${System.currentTimeMillis() % 10000}" }

        val signature =
          listOf(
              brokerUri,
              clientId,
              config.mqttUseTls.toString(),
              config.mqttUsername,
              config.mqttPassword,
            )
            .joinToString("|")

        if (client == null || activeSignature != signature || client?.isConnected != true) {
          disconnectInternal()
          NodeLogger.i(TAG, "Connecting to $brokerUri as clientId=$clientId")
          val newClient = MqttClient(brokerUri, clientId, MemoryPersistence())
          newClient.setCallback(
            object : MqttCallback {
              override fun connectionLost(cause: Throwable?) {
                NodeLogger.w(TAG, "MQTT connection lost", cause)
              }

              override fun messageArrived(topic: String?, message: MqttMessage?) = Unit

              override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
            },
          )
          val options =
            MqttConnectOptions().apply {
              isCleanSession = true
              isAutomaticReconnect = false
              connectionTimeout = 10
              keepAliveInterval = 30
              if (config.mqttUsername.isNotBlank()) {
                userName = config.mqttUsername.trim()
                password = config.mqttPassword.toCharArray()
              }
              if (config.mqttUseTls) {
                socketFactory = SSLSocketFactory.getDefault()
              }
            }
          newClient.connect(options)
          client = newClient
          activeSignature = signature
          NodeLogger.i(TAG, "Connected to MQTT broker $brokerUri")
        }

        val bytes = jsonBody.toByteArray(Charsets.UTF_8)
        val message =
          MqttMessage(bytes).apply {
            qos = 1
            isRetained = false
          }
        client?.publish(topic, message)
        val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        NodeLogger.i(TAG, "Published ${bytes.size} B to '$topic' in ${latencyMs}ms (QoS 1)")
        Result.success(latencyMs)
      } catch (e: MqttException) {
        NodeLogger.e(TAG, "MQTT error (code=${e.reasonCode})", e)
        disconnectInternal()
        Result.failure(e)
      } catch (e: Exception) {
        NodeLogger.e(TAG, "MQTT publish exception", e)
        disconnectInternal()
        Result.failure(e)
      }
    }
  }

  fun disconnect() {
    synchronized(lock) {
      if (client != null) {
        NodeLogger.i(TAG, "Disconnecting MQTT client")
      }
      disconnectInternal()
    }
  }

  private fun disconnectInternal() {
    runCatching {
      client?.let {
        if (it.isConnected) {
          it.disconnectForcibly(500L, 500L)
        }
        it.close()
      }
    }
    client = null
    activeSignature = null
  }

  companion object {
    private const val TAG = "MqttClient"
  }
}
