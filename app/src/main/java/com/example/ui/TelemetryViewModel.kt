package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.model.NodeConfig
import com.example.model.TelemetryRuntimeState
import com.example.telemetry.NodeLogEntry
import com.example.telemetry.NodeLogger
import com.example.telemetry.TelemetryController
import kotlinx.coroutines.flow.StateFlow

class TelemetryViewModel(application: Application) : AndroidViewModel(application) {
  private val controller = TelemetryController.getInstance(application)

  val config: StateFlow<NodeConfig> = controller.configRepository.config
  val runtimeState: StateFlow<TelemetryRuntimeState> = controller.runtimeState
  val logs: StateFlow<List<NodeLogEntry>> = NodeLogger.logs

  fun toggleStreaming() = controller.toggleStreaming()

  fun clearQueue() = controller.clearQueue()

  fun clearLogs() = NodeLogger.clear()

  fun testConnectionOnce() = controller.testConnectionOnce()

  fun updateConfig(transform: (NodeConfig) -> NodeConfig) = controller.updateConfig(transform)

  fun onLocationPermissionGranted() = controller.sensorEngine.refreshLocationPermissionsIfNeeded()
}
