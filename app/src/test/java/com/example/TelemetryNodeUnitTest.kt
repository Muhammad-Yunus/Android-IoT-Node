package com.example

import com.example.model.DeliveryMode
import com.example.model.GpsReading
import com.example.model.HttpAuthType
import com.example.model.NodeConfig
import com.example.model.TelemetryPayload
import com.example.model.TransportProtocol
import com.example.model.Vec3
import com.example.model.finiteOrZero
import com.example.telemetry.TelemetryBatchQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryNodeUnitTest {

  private fun samplePayload(ts: Long = 1000L) =
    TelemetryPayload(
      deviceId = "node-test",
      timestampMs = ts,
      gps = GpsReading(latitude = -6.158, longitude = 106.905, accuracy = 3.2f, hasFix = true),
      accel = Vec3(0.1f, 0.2f, 9.81f),
      gyro = Vec3(0.01f, 0.02f, 0.03f),
      mag = Vec3(24f, -12f, 40f),
      azimuthDeg = 42.5f,
    )

  @Test
  fun batchQueueCollectsExactNPayloadsBeforeDraining() {
    val queue = TelemetryBatchQueue()
    repeat(4) { idx -> queue.enqueue(samplePayload(idx.toLong())) }
    assertNull(queue.drainExactBatch(5))
    assertEquals(4, queue.size())

    queue.enqueue(samplePayload(5L))
    val batch = queue.drainExactBatch(5)
    assertNotNull(batch)
    assertEquals(5, batch!!.size)
    assertEquals(0, queue.size())
  }

  @Test
  fun batchQueueRequeuesFrontOnFailureWithoutLosingOrder() {
    val queue = TelemetryBatchQueue()
    queue.enqueue(samplePayload(1L))
    queue.enqueue(samplePayload(2L))
    queue.enqueue(samplePayload(3L))

    val drained = queue.drainExactBatch(2)!!
    assertEquals(1, queue.size())
    queue.requeueFront(drained)
    assertEquals(3, queue.size())

    val full = queue.drainAll()
    assertEquals(listOf(1L, 2L, 3L), full.map { it.timestampMs })
  }

  @Test
  fun batchQueueRespectsMaxCapacity() {
    val queue = TelemetryBatchQueue(maxCapacity = 3)
    repeat(5) { idx -> queue.enqueue(samplePayload(idx.toLong())) }
    assertEquals(3, queue.size())
    val remaining = queue.drainAll().map { it.timestampMs }
    assertEquals(listOf(2L, 3L, 4L), remaining)
  }

  @Test
  fun configResolvesTlsAndNonTlsUrlsAndBlankEdges() {
    val httpsCfg = NodeConfig(httpUrl = "http://api.example.com/ingest", httpUseTls = true)
    assertEquals("https://api.example.com/ingest", httpsCfg.resolvedHttpUrl())

    val httpCfg = NodeConfig(httpUrl = "https://api.example.com/ingest", httpUseTls = false)
    assertEquals("http://api.example.com/ingest", httpCfg.resolvedHttpUrl())

    assertEquals("", NodeConfig(httpUrl = "   ").resolvedHttpUrl())
    assertEquals("", NodeConfig(mqttHost = "  ").resolvedMqttBrokerUri())

    val mqttsCfg = NodeConfig(mqttHost = "broker.hivemq.com", mqttPort = 8883, mqttUseTls = true)
    assertEquals("ssl://broker.hivemq.com:8883", mqttsCfg.resolvedMqttBrokerUri())
    assertEquals("MQTTS", mqttsCfg.protocolBadgeLabel())

    val mqttCfg = NodeConfig(mqttHost = "192.168.1.10", mqttPort = 1883, mqttUseTls = false)
    assertEquals("tcp://192.168.1.10:1883", mqttCfg.resolvedMqttBrokerUri())
    assertEquals("MQTT", mqttCfg.protocolBadgeLabel())
  }

  @Test
  fun payloadSanitizesNonFiniteFloatsAndSensorFlags() {
    assertEquals(0.0, Double.NaN.finiteOrZero(), 0.001)
    assertEquals(0.0, Double.POSITIVE_INFINITY.finiteOrZero(), 0.001)
    assertEquals(0.0, Float.NaN.finiteOrZero(), 0.001)
    assertEquals(1.5, 1.5f.finiteOrZero(), 0.001)

    val initialImu = com.example.model.ImuReading()
    assertFalse(initialImu.hasAccelSample)
    assertFalse(initialImu.hasGyroSample)
    assertFalse(initialImu.hasMagSample)
    assertEquals(0f, initialImu.accelMagnitude)

    assertFalse(NodeConfig(gpsEnabled = false, accelEnabled = false, gyroEnabled = false, magEnabled = false).hasAnySensorEnabled())
    assertTrue(NodeConfig(gpsEnabled = false, accelEnabled = true, gyroEnabled = false, magEnabled = false).hasAnySensorEnabled())
  }

  @Test
  fun configLabelsReflectDeliveryAndAuthModes() {
    val cfg =
      NodeConfig(
        activeProtocol = TransportProtocol.HTTP,
        httpUseTls = true,
        httpAuthType = HttpAuthType.BEARER,
        deliveryMode = DeliveryMode.BATCH,
        batchSize = 50,
      )
    assertEquals("HTTPS", cfg.protocolBadgeLabel())
    assertTrue(cfg.authStatusLabel().contains("Bearer Token"))
    assertTrue(cfg.authStatusLabel().contains("TLS"))
  }
}
