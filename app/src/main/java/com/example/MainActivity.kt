package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.DeliveryMode
import com.example.ui.TelemetryViewModel
import com.example.ui.components.AppDestination
import com.example.ui.components.FloatingPillNavBar
import com.example.ui.screens.ConfigScreen
import com.example.ui.screens.GatewayStatsScreen
import com.example.ui.screens.LiveStreamScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.theme.SensorNodeTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SensorNodeTheme {
        SensorNodeApp()
      }
    }
  }
}

@Composable
fun SensorNodeApp(
  viewModel: TelemetryViewModel = viewModel(),
) {
  val context = LocalContext.current
  val config by viewModel.config.collectAsStateWithLifecycle()
  val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
  val logs by viewModel.logs.collectAsStateWithLifecycle()

  var currentDestination by rememberSaveable { mutableStateOf(AppDestination.OVERVIEW) }

  var hasLocationPermission by remember {
    mutableStateOf(checkLocationPermission(context))
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
      val granted =
        results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
          checkLocationPermission(context)
      hasLocationPermission = granted
      if (granted) {
        viewModel.onLocationPermissionGranted()
      }
    }

  LaunchedEffect(Unit) {
    val permissionsToRequest = buildList {
      if (!checkLocationPermission(context)) {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val notifGranted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!notifGranted) {
          add(Manifest.permission.POST_NOTIFICATIONS)
        }
      }
    }
    if (permissionsToRequest.isNotEmpty()) {
      permissionLauncher.launch(permissionsToRequest.toTypedArray())
    }
  }

  if (currentDestination != AppDestination.OVERVIEW) {
    BackHandler { currentDestination = AppDestination.OVERVIEW }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Crossfade(
      targetState = currentDestination,
      label = "screenTransition",
    ) { dest ->
      when (dest) {
        AppDestination.OVERVIEW ->
          OverviewScreen(
            config = config,
            runtimeState = runtimeState,
            hasLocationPermission = hasLocationPermission,
            onRequestLocationPermission = {
              permissionLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_FINE_LOCATION,
                  Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
              )
            },
            onOpenConfig = { currentDestination = AppDestination.CONFIG },
            onOpenStream = { currentDestination = AppDestination.STREAM },
          )

        AppDestination.STREAM ->
          LiveStreamScreen(
            config = config,
            runtimeState = runtimeState,
            onBack = { currentDestination = AppDestination.OVERVIEW },
            onToggleStreaming = { viewModel.toggleStreaming() },
            onToggleDeliveryMode = {
              viewModel.updateConfig {
                val next =
                  if (it.deliveryMode == DeliveryMode.BATCH) DeliveryMode.REALTIME
                  else DeliveryMode.BATCH
                it.copy(deliveryMode = next)
              }
            },
          )

        AppDestination.STATS ->
          GatewayStatsScreen(
            config = config,
            runtimeState = runtimeState,
            logs = logs,
            onBack = { currentDestination = AppDestination.OVERVIEW },
            onTestConnection = { viewModel.testConnectionOnce() },
            onClearBuffer = { viewModel.clearQueue() },
            onClearLogs = { viewModel.clearLogs() },
          )

        AppDestination.CONFIG ->
          ConfigScreen(
            config = config,
            runtimeState = runtimeState,
            onBack = { currentDestination = AppDestination.OVERVIEW },
            onUpdateConfig = { viewModel.updateConfig(it) },
            onTestConnection = { viewModel.testConnectionOnce() },
          )
      }
    }

    if (currentDestination == AppDestination.OVERVIEW || currentDestination == AppDestination.CONFIG) {
      FloatingPillNavBar(
        currentDestination = currentDestination,
        onNavigate = { currentDestination = it },
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }
  }
}

private fun checkLocationPermission(context: android.content.Context): Boolean {
  val fine =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
  val coarse =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
  return fine || coarse
}
