package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeliveryMode
import com.example.model.NodeConfig
import com.example.model.TelemetryRuntimeState
import com.example.ui.components.CircularIconAction
import com.example.ui.components.LiveWaveformChart
import com.example.ui.theme.BackgroundOffWhite
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedBg
import com.example.ui.theme.InkBlack
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SoftChipBg
import com.example.ui.theme.SoftOrangeBg
import com.example.ui.theme.SubtleTrackGray
import com.example.ui.theme.VividOrange
import java.util.Locale

@Composable
fun LiveStreamScreen(
  config: NodeConfig,
  runtimeState: TelemetryRuntimeState,
  onBack: () -> Unit,
  onToggleStreaming: () -> Unit,
  onToggleDeliveryMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(BackgroundOffWhite)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 22.dp)
        .padding(top = 12.dp, bottom = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
        CircularIconAction(
          icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = "Back to Overview",
          onClick = onBack,
          modifier = Modifier.align(Alignment.CenterStart).testTag("stream_back_button"),
        )
        Text(
          text = "Live Telemetry",
          style = MaterialTheme.typography.titleLarge,
          color = InkBlack,
          modifier = Modifier.align(Alignment.Center),
        )
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SoftChipBg,
          modifier = Modifier.align(Alignment.CenterEnd),
        ) {
          Text(
            text = config.protocolBadgeLabel(),
            style = MaterialTheme.typography.labelMedium,
            color = InkBlack,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 8.dp),
      ) {
        val primaryNumber =
          if (config.deliveryMode == DeliveryMode.BATCH) {
            runtimeState.currentBufferCount.toString()
          } else {
            runtimeState.totalPayloadsSent.toString()
          }
        val subtitle =
          if (config.deliveryMode == DeliveryMode.BATCH) {
            "/ ${config.batchSize} payloads"
          } else {
            "packets sent • ${config.sendIntervalMs}ms"
          }

        Text(
          text = primaryNumber,
          style = MaterialTheme.typography.displayLarge,
          fontSize = 58.sp,
          color = InkBlack,
          modifier = Modifier.testTag("stream_counter_text"),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyLarge,
          color = MutedGray,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = if (config.deliveryMode == DeliveryMode.BATCH) SoftOrangeBg else SoftChipBg,
          modifier =
            Modifier
              .clip(RoundedCornerShape(16.dp))
              .clickable(onClick = onToggleDeliveryMode)
              .testTag("stream_mode_pill"),
        ) {
          Text(
            text =
              if (config.deliveryMode == DeliveryMode.BATCH) {
                "BATCH MODE • N=${config.batchSize} (Tap to switch)"
              } else {
                "REALTIME MODE • ${config.sendIntervalMs}ms (Tap to switch)"
              },
            style = MaterialTheme.typography.labelMedium,
            color = if (config.deliveryMode == DeliveryMode.BATCH) VividOrange else InkBlack,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }

        if (!config.hasAnySensorEnabled()) {
          Spacer(modifier = Modifier.height(8.dp))
          Surface(shape = RoundedCornerShape(12.dp), color = ErrorRedBg) {
            Text(
              text = "All sensors disabled. Enable at least 1 in Config.",
              style = MaterialTheme.typography.labelMedium,
              color = ErrorRed,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        LiveWaveformChart(
          samples = runtimeState.imuMagnitudeHistory,
          isAccelEnabled = config.accelEnabled,
          isAccelAvailable = runtimeState.imu.accelSensorAvailable,
          isStreaming = runtimeState.isStreaming,
          modifier = Modifier.fillMaxWidth().height(205.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = CardWhite,
          shadowElevation = 2.dp,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            AxisMiniStat(
              label = "ACC (m/s²)",
              value =
                when {
                  !config.accelEnabled -> "OFF"
                  !runtimeState.imu.accelSensorAvailable -> "N/A"
                  !runtimeState.imu.hasAccelSample -> "Waiting..."
                  else ->
                    String.format(
                      Locale.US,
                      "%.1f, %.1f, %.1f",
                      runtimeState.imu.accel.x,
                      runtimeState.imu.accel.y,
                      runtimeState.imu.accel.z,
                    )
                },
              modifier = Modifier.weight(1f),
            )
            AxisMiniStat(
              label = "GYRO (rad/s)",
              value =
                when {
                  !config.gyroEnabled -> "OFF"
                  !runtimeState.imu.gyroSensorAvailable -> "N/A"
                  !runtimeState.imu.hasGyroSample -> "Waiting..."
                  else ->
                    String.format(
                      Locale.US,
                      "%.2f, %.2f, %.2f",
                      runtimeState.imu.gyro.x,
                      runtimeState.imu.gyro.y,
                      runtimeState.imu.gyro.z,
                    )
                },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      StreamControlRingButton(
        isStreaming = runtimeState.isStreaming,
        progress =
          if (config.deliveryMode == DeliveryMode.BATCH) {
            (runtimeState.currentBufferCount.toFloat() / config.batchSize.coerceAtLeast(1))
              .coerceIn(0f, 1f)
          } else {
            if (runtimeState.isStreaming) 1f else 0f
          },
        isRealtime = config.deliveryMode == DeliveryMode.REALTIME,
        elapsedSeconds = runtimeState.elapsedSeconds,
        onClick = onToggleStreaming,
      )
    }
  }
}

@Composable
private fun AxisMiniStat(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MutedGray,
    )
    Text(
      text = value,
      fontFamily = JetBrainsMono,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      color = InkBlack,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun StreamControlRingButton(
  isStreaming: Boolean,
  progress: Float,
  isRealtime: Boolean,
  elapsedSeconds: Long,
  onClick: () -> Unit,
) {
  val animatedProgress by
    animateFloatAsState(
      targetValue = progress,
      animationSpec = tween(durationMillis = 220),
      label = "batchProgress",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "realtimeSweep")
  val sweepStart by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1600, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "sweep",
    )

  val minutes = elapsedSeconds / 60L
  val seconds = elapsedSeconds % 60L
  val timerFormatted = String.format(Locale.US, "%02d:%02d", minutes, seconds)

  Box(
    modifier = Modifier.size(122.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stroke = 5.dp.toPx()
      drawArc(
        color = SubtleTrackGray,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )

      if (isRealtime && isStreaming) {
        drawArc(
          color = VividOrange,
          startAngle = sweepStart - 90f,
          sweepAngle = 120f,
          useCenter = false,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      } else {
        drawArc(
          color = VividOrange,
          startAngle = -90f,
          sweepAngle = 360f * animatedProgress,
          useCenter = false,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }
    }

    Box(
      modifier =
        Modifier
          .testTag("stream_toggle_button")
          .size(86.dp)
          .shadow(
            elevation = 8.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.08f),
            spotColor = Color.Black.copy(alpha = 0.12f),
          )
          .clip(CircleShape)
          .background(CardWhite)
          .clickable(onClick = onClick),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
          imageVector = if (isStreaming) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = if (isStreaming) "Pause telemetry stream" else "Start telemetry stream",
          tint = InkBlack,
          modifier = Modifier.size(28.dp),
        )
        Text(
          text = timerFormatted,
          fontFamily = JetBrainsMono,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium,
          color = MutedGray,
        )
      }
    }
  }
}
