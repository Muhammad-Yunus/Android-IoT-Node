package com.example.telemetry

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LogLevel {
  DEBUG,
  INFO,
  WARN,
  ERROR,
}

data class NodeLogEntry(
  val timestampMs: Long,
  val level: LogLevel,
  val tag: String,
  val message: String,
) {
  fun formattedTime(): String =
    SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timestampMs))
}

object NodeLogger {
  private const val MAX_ENTRIES = 150
  private val lock = Any()
  private val buffer = ArrayDeque<NodeLogEntry>(MAX_ENTRIES)

  private val _logs = MutableStateFlow<List<NodeLogEntry>>(emptyList())
  val logs: StateFlow<List<NodeLogEntry>> = _logs.asStateFlow()

  fun d(tag: String, message: String) {
    Log.d(tag, message)
    append(LogLevel.DEBUG, tag, message)
  }

  fun i(tag: String, message: String) {
    Log.i(tag, message)
    append(LogLevel.INFO, tag, message)
  }

  fun w(tag: String, message: String, throwable: Throwable? = null) {
    if (throwable != null) {
      Log.w(tag, message, throwable)
    } else {
      Log.w(tag, message)
    }
    val detail = throwable?.localizedMessage?.let { " ($it)" } ?: ""
    append(LogLevel.WARN, tag, "$message$detail")
  }

  fun e(tag: String, message: String, throwable: Throwable? = null) {
    if (throwable != null) {
      Log.e(tag, message, throwable)
    } else {
      Log.e(tag, message)
    }
    val detail = throwable?.localizedMessage?.let { " ($it)" } ?: ""
    append(LogLevel.ERROR, tag, "$message$detail")
  }

  fun clear() {
    synchronized(lock) {
      buffer.clear()
      _logs.value = emptyList()
    }
  }

  private fun append(level: LogLevel, tag: String, message: String) {
    val entry =
      NodeLogEntry(
        timestampMs = System.currentTimeMillis(),
        level = level,
        tag = tag,
        message = message,
      )
    synchronized(lock) {
      if (buffer.size >= MAX_ENTRIES) {
        buffer.removeFirst()
      }
      buffer.addLast(entry)
      _logs.value = buffer.toList()
    }
  }
}
