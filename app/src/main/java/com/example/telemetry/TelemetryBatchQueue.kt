package com.example.telemetry

import com.example.model.TelemetryPayload
import java.util.ArrayDeque

/**
 * Thread-safe in-memory queue for telemetry batching and realtime delivery.
 * No Room database is used, keeping runtime memory bounded and overhead minimal.
 */
class TelemetryBatchQueue(private val maxCapacity: Int = 5000) {
  private val lock = Any()
  private val queue = ArrayDeque<TelemetryPayload>()

  fun enqueue(payload: TelemetryPayload): Int =
    synchronized(lock) {
      while (queue.size >= maxCapacity) {
        queue.pollFirst()
      }
      queue.addLast(payload)
      queue.size
    }

  fun size(): Int = synchronized(lock) { queue.size }

  /**
   * Collects exactly [batchSize] payloads if available; otherwise returns null.
   */
  fun drainExactBatch(batchSize: Int): List<TelemetryPayload>? =
    synchronized(lock) {
      val safeSize = batchSize.coerceAtLeast(1)
      if (queue.size < safeSize) return null
      val batch = ArrayList<TelemetryPayload>(safeSize)
      repeat(safeSize) {
        queue.pollFirst()?.let { batch.add(it) }
      }
      batch
    }

  /**
   * Drains all currently queued payloads (used for Realtime flush or manual flush).
   */
  fun drainAll(): List<TelemetryPayload> =
    synchronized(lock) {
      if (queue.isEmpty()) return emptyList()
      val items = ArrayList<TelemetryPayload>(queue.size)
      while (queue.isNotEmpty()) {
        queue.pollFirst()?.let { items.add(it) }
      }
      items
    }

  /**
   * Re-prepends payloads at the head of the queue if transmission fails so data is not lost.
   */
  fun requeueFront(items: List<TelemetryPayload>): Int =
    synchronized(lock) {
      for (item in items.asReversed()) {
        if (queue.size < maxCapacity) {
          queue.addFirst(item)
        }
      }
      queue.size
    }

  fun clear(): Int =
    synchronized(lock) {
      queue.clear()
      0
    }
}
