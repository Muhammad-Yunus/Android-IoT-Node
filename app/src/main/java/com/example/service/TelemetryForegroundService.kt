package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.DeliveryMode
import com.example.telemetry.NodeLogger
import com.example.telemetry.TelemetryController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class TelemetryForegroundService : Service() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var observerJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    NodeLogger.d(TAG, "ForegroundService created")
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        NodeLogger.i(TAG, "ForegroundService stopping")
        observerJob?.cancel()
        observerJob = null
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_PAUSE -> {
        NodeLogger.i(TAG, "Pause requested from notification action")
        TelemetryController.getInstance(this).pauseStreaming()
        return START_NOT_STICKY
      }
      else -> {
        acquireWakeLock()
        val started = startForegroundWithAppropriateType(buildNotification("Telemetry stream active"))
        if (started) {
          observeTelemetryStatus()
        } else {
          releaseWakeLock()
          stopSelf()
          return START_NOT_STICKY
        }
        return START_STICKY
      }
    }
  }

  private fun observeTelemetryStatus() {
    if (observerJob != null) return
    val controller = TelemetryController.getInstance(this)
    val notificationManager =
      getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    observerJob =
      serviceScope.launch {
        combine(controller.runtimeState, controller.configRepository.config) { state, cfg ->
            val modeText =
              if (cfg.deliveryMode == DeliveryMode.BATCH) {
                "${state.currentBufferCount}/${cfg.batchSize} buffered"
              } else {
                "Realtime ${cfg.sendIntervalMs}ms"
              }
            "${cfg.protocolBadgeLabel()} • $modeText • ${state.totalBatchesSent} sent"
          }
          .collect { summary ->
            if (controller.runtimeState.value.isStreaming) {
              runCatching {
                notificationManager.notify(NOTIFICATION_ID, buildNotification(summary))
              }.onFailure { err ->
                NodeLogger.w(TAG, "Notification update failed", err)
              }
            }
          }
      }
  }

  private fun startForegroundWithAppropriateType(notification: Notification): Boolean {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val hasLocation =
          ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !hasLocation) {
          NodeLogger.w(
            TAG,
            "Android 14+ requires location permission for foregroundServiceType=location; skipping FGS",
          )
          return false
        }

        if (hasLocation) {
          startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
          )
        } else {
          startForeground(NOTIFICATION_ID, notification)
        }
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
      NodeLogger.i(TAG, "ForegroundService promoted to foreground")
      true
    } catch (e: SecurityException) {
      NodeLogger.e(TAG, "SecurityException starting location ForegroundService", e)
      false
    } catch (e: Exception) {
      NodeLogger.e(TAG, "Failed to start ForegroundService", e)
      false
    }
  }

  private fun buildNotification(contentText: String): Notification {
    val openAppIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingOpen =
      PendingIntent.getActivity(
        this,
        0,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val pauseIntent =
      Intent(this, TelemetryForegroundService::class.java).apply { action = ACTION_PAUSE }
    val pendingPause =
      PendingIntent.getService(
        this,
        1,
        pauseIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(contentText)
      .setSmallIcon(android.R.drawable.ic_menu_compass)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setContentIntent(pendingOpen)
      .addAction(android.R.drawable.ic_media_pause, "Pause", pendingPause)
      .build()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "IoT Sensor Telemetry",
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = "Keeps GPS and IMU sensor streaming active in the background."
          }
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.createNotificationChannel(channel)
    }
  }

  private fun acquireWakeLock() {
    if (wakeLock?.isHeld == true) return
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    wakeLock =
      pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SensorNode::TelemetryWakeLock").apply {
        setReferenceCounted(false)
        acquire(12 * 60 * 60 * 1000L)
      }
    NodeLogger.d(TAG, "Partial WakeLock acquired")
  }

  private fun releaseWakeLock() {
    runCatching {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
        NodeLogger.d(TAG, "Partial WakeLock released")
      }
    }
    wakeLock = null
  }

  override fun onDestroy() {
    observerJob?.cancel()
    serviceScope.cancel()
    releaseWakeLock()
    NodeLogger.d(TAG, "ForegroundService destroyed")
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    private const val TAG = "ForegroundSvc"
    const val ACTION_START = "com.example.service.ACTION_START"
    const val ACTION_STOP = "com.example.service.ACTION_STOP"
    const val ACTION_PAUSE = "com.example.service.ACTION_PAUSE"
    private const val CHANNEL_ID = "sensor_node_telemetry"
    private const val NOTIFICATION_ID = 1001
  }
}
