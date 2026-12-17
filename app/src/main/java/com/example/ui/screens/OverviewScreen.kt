package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NodeConfig
import com.example.model.TelemetryRuntimeState
import com.example.ui.components.CircularIconAction
import com.example.ui.components.CompassRingGraphic
import com.example.ui.components.OrangeSparkline
import com.example.ui.theme.BackgroundOffWhite
import com.example.ui.theme.CardWhite
import com.example.ui.theme.InkBlack
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MutedGray
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftChipBg
import com.example.ui.theme.SoftOrangeBg
import com.example.ui.theme.VividOrange
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun OverviewScreen(
  config: NodeConfig,
  runtimeState: TelemetryRuntimeState,
  hasLocationPermission: Boolean,
  onRequestLocationPermission: () -> Unit,
  onOpenConfig: () -> Unit,
  onOpenStream: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val compassActive =
    config.magEnabled &&
      config.accelEnabled &&
      runtimeState.imu.magSensorAvailable &&
      runtimeState.imu.accelSensorAvailable

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(BackgroundOffWhite)
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp)
        .padding(top = 14.dp, bottom = 104.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "IoT Node",
            style = MaterialTheme.typography.headlineLarge,
            color = InkBlack,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (runtimeState.isStreaming) SoftOrangeBg else SoftChipBg,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (runtimeState.isStreaming) VividOrange else OnlineGreen),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (runtimeState.isStreaming) "Active Node" else "Standby Node",
                style = MaterialTheme.typography.labelMedium,
                color = if (runtimeState.isStreaming) VividOrange else InkBlack,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularIconAction(
            icon = Icons.Outlined.Person,
            contentDescription = "Node Identity & Credentials",
            onClick = onOpenConfig,
            modifier = Modifier.testTag("header_profile_button"),
          )
          CircularIconAction(
            icon = Icons.Outlined.Settings,
            contentDescription = "Open Configuration",
            onClick = onOpenConfig,
            modifier = Modifier.testTag("header_settings_button"),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Box(
        modifier = Modifier.fillMaxWidth().height(290.dp),
        contentAlignment = Alignment.Center,
      ) {
        CompassRingGraphic(
          azimuthDeg = runtimeState.imu.azimuthDeg,
          pitchDeg = runtimeState.imu.pitchDeg,
          hasOrientation = runtimeState.imu.hasOrientation,
          isEnabled = compassActive,
          modifier = Modifier.size(280.dp),
        )
      }

      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = CardWhite,
          shadowElevation = 2.dp,
        ) {
          val headingText =
            when {
              !config.magEnabled || !config.accelEnabled ->
                "Compass Off • ${config.protocolBadgeLabel()}"
              !runtimeState.imu.magSensorAvailable || !runtimeState.imu.accelSensorAvailable ->
                "Compass Sensor N/A • ${config.protocolBadgeLabel()}"
              !runtimeState.imu.hasOrientation ->
                "Calibrating Compass... • ${config.protocolBadgeLabel()}"
              else -> {
                val deg = runtimeState.imu.azimuthDeg.toInt()
                val cardinal = azimuthToCardinal(runtimeState.imu.azimuthDeg)
                String.format(Locale.US, "%03d° %s • %s", deg, cardinal, config.protocolBadgeLabel())
              }
            }
          Text(
            text = headingText,
            fontFamily = JetBrainsMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MutedGray,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Card 1: Real GPS Fix
        Surface(
          modifier =
            Modifier
              .weight(1f)
              .height(152.dp)
              .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.08f),
              )
              .clip(RoundedCornerShape(24.dp))
              .clickable {
                if (!hasLocationPermission && config.gpsEnabled) {
                  onRequestLocationPermission()
                } else {
                  onOpenConfig()
                }
              }
              .testTag("overview_gps_card"),
          shape = RoundedCornerShape(24.dp),
          color = CardWhite,
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "GPS Fix",
                style = MaterialTheme.typography.labelLarge,
                color = MutedGray,
              )
              val dotColor =
                when {
                  !config.gpsEnabled -> MutedGray
                  !hasLocationPermission || runtimeState.gps.provider == "providers_disabled" ->
                    WarningAmber
                  runtimeState.gps.hasFix -> OnlineGreen
                  else -> VividOrange
                }
              Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            }

            when {
              !config.gpsEnabled -> {
                Text(
                  text = "Sensor Off",
                  style = MaterialTheme.typography.titleMedium,
                  color = MutedGray,
                )
                Text(
                  text = "Tap to enable",
                  style = MaterialTheme.typography.labelMedium,
                  color = VividOrange,
                )
              }
              !hasLocationPermission -> {
                Text(
                  text = "Permission Needed",
                  style = MaterialTheme.typography.titleMedium,
                  color = InkBlack,
                )
                Text(
                  text = "Tap to grant GPS",
                  style = MaterialTheme.typography.labelMedium,
                  color = VividOrange,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              runtimeState.gps.provider == "providers_disabled" -> {
                Text(
                  text = "GPS Disabled",
                  style = MaterialTheme.typography.titleMedium,
                  color = InkBlack,
                )
                Text(
                  text = "Turn on device location",
                  style = MaterialTheme.typography.labelMedium,
                  color = WarningAmber,
                )
              }
              runtimeState.gps.hasFix -> {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = String.format(Locale.US, "Lat: %.4f,", runtimeState.gps.latitude),
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = String.format(Locale.US, "Lon: %.4f", runtimeState.gps.longitude),
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text =
                    String.format(
                      Locale.US,
                      "Acc: %.1fm • %.1fm/s",
                      runtimeState.gps.accuracy,
                      runtimeState.gps.speed,
                    ),
                  style = MaterialTheme.typography.labelMedium,
                  color = MutedGray,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              else -> {
                Text(
                  text = "Acquiring...",
                  style = MaterialTheme.typography.titleMedium,
                  color = InkBlack,
                )
                Text(
                  text = "Waiting for satellite fix",
                  style = MaterialTheme.typography.labelMedium,
                  color = MutedGray,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Card 2: Real IMU Magnitude + Orange Sparkline
        Surface(
          modifier =
            Modifier
              .weight(1f)
              .height(152.dp)
              .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.08f),
              )
              .clip(RoundedCornerShape(24.dp))
              .clickable(onClick = onOpenStream)
              .testTag("overview_imu_card"),
          shape = RoundedCornerShape(24.dp),
          color = CardWhite,
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "IMU Mag",
              style = MaterialTheme.typography.labelLarge,
              color = MutedGray,
            )

            when {
              !config.accelEnabled -> {
                Text(
                  text = "Sensor Off",
                  style = MaterialTheme.typography.titleMedium,
                  color = MutedGray,
                )
              }
              !runtimeState.imu.accelSensorAvailable -> {
                Text(
                  text = "Unavailable",
                  style = MaterialTheme.typography.titleMedium,
                  color = MutedGray,
                )
              }
              !runtimeState.imu.hasAccelSample -> {
                Text(
                  text = "Waiting...",
                  style = MaterialTheme.typography.titleMedium,
                  color = InkBlack,
                )
              }
              else -> {
                Text(
                  text =
                    buildAnnotatedString {
                      withStyle(
                        SpanStyle(
                          fontSize = 24.sp,
                          fontWeight = FontWeight.Bold,
                          color = InkBlack,
                        ),
                      ) {
                        append(String.format(Locale.US, "%.2f", runtimeState.imu.accelMagnitude))
                      }
                      withStyle(
                        SpanStyle(
                          fontSize = 13.sp,
                          fontWeight = FontWeight.Medium,
                          color = MutedGray,
                        ),
                      ) {
                        append(" m/s²")
                      }
                    },
                  maxLines = 1,
                )
              }
            }

            OrangeSparkline(
              samples = runtimeState.imuMagnitudeHistory,
              isEnabled = config.accelEnabled && runtimeState.imu.accelSensorAvailable,
              modifier = Modifier.fillMaxWidth().height(40.dp),
            )
          }
        }
      }
    }
  }
}

private fun azimuthToCardinal(deg: Float): String {
  val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
  val index = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
  return dirs[index]
}
