package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionStatus
import com.example.model.DeliveryMode
import com.example.model.NodeConfig
import com.example.model.TelemetryRuntimeState
import com.example.telemetry.LogLevel
import com.example.telemetry.NodeLogEntry
import com.example.ui.components.CircularIconAction
import com.example.ui.components.LatencyBarChart
import com.example.ui.theme.BackgroundOffWhite
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MutedGray
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.theme.SubtleTrackGray
import com.example.ui.theme.VividOrange
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatewayStatsScreen(
  config: NodeConfig,
  runtimeState: TelemetryRuntimeState,
  logs: List<NodeLogEntry>,
  onBack: () -> Unit,
  onTestConnection: () -> Unit,
  onClearBuffer: () -> Unit,
  onClearLogs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showLogsSheet by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(BackgroundOffWhite)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 22.dp)
        .padding(top = 12.dp, bottom = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          CircularIconAction(
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "Back to Overview",
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart).testTag("stats_back_button"),
          )
          Text(
            text = "Gateway & Stats",
            style = MaterialTheme.typography.titleLarge,
            color = InkBlack,
            modifier = Modifier.align(Alignment.Center),
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            val activeLabel =
              if (runtimeState.isStreaming || runtimeState.connectionStatus == ConnectionStatus.CONNECTED) {
                "${config.protocolBadgeLabel()} Active"
              } else {
                "${config.protocolBadgeLabel()} Standby"
              }
            Text(
              text = activeLabel,
              style = MaterialTheme.typography.headlineLarge,
              fontSize = 26.sp,
              color = InkBlack,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Gateway Telemetry",
              style = MaterialTheme.typography.bodyMedium,
              color = MutedGray,
            )
          }

          val (statusDotColor, statusWord) =
            when (runtimeState.connectionStatus) {
              ConnectionStatus.CONNECTED -> OnlineGreen to "Online"
              ConnectionStatus.CONNECTING -> WarningAmber to "Connecting"
              ConnectionStatus.ERROR -> ErrorRed to "Error"
              ConnectionStatus.IDLE -> MutedGray to "Idle"
            }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp),
          ) {
            Box(
              modifier = Modifier.size(8.dp).clip(CircleShape).background(statusDotColor),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = statusWord,
              style = MaterialTheme.typography.labelLarge,
              color = InkBlack,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        LatencyBarChart(
          metrics = runtimeState.recentSendMetrics,
          modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            modifier =
              Modifier
                .weight(1f)
                .shadow(
                  elevation = 6.dp,
                  shape = RoundedCornerShape(24.dp),
                  ambientColor = Color.Black.copy(alpha = 0.05f),
                  spotColor = Color.Black.copy(alpha = 0.07f),
                ),
            shape = RoundedCornerShape(24.dp),
            color = CardWhite,
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "Delivery Mode",
                style = MaterialTheme.typography.labelMedium,
                color = MutedGray,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  if (config.deliveryMode == DeliveryMode.BATCH) {
                    "Batch N=${config.batchSize}"
                  } else {
                    "Realtime ${config.sendIntervalMs}ms"
                  },
                style = MaterialTheme.typography.titleMedium,
                color = InkBlack,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Surface(
            modifier =
              Modifier
                .weight(1f)
                .shadow(
                  elevation = 6.dp,
                  shape = RoundedCornerShape(24.dp),
                  ambientColor = Color.Black.copy(alpha = 0.05f),
                  spotColor = Color.Black.copy(alpha = 0.07f),
                ),
            shape = RoundedCornerShape(24.dp),
            color = CardWhite,
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "Auth Status",
                style = MaterialTheme.typography.labelMedium,
                color = MutedGray,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = config.authStatusLabel(),
                  style = MaterialTheme.typography.titleMedium,
                  color = InkBlack,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Configured",
                  tint = InkBlack,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onTestConnection,
            modifier = Modifier.weight(1f).height(48.dp).testTag("stats_test_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SubtleBorderGray),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkBlack),
            contentPadding = PaddingValues(horizontal = 8.dp),
          ) {
            Text("Test Link", fontWeight = FontWeight.SemiBold, maxLines = 1)
          }
          OutlinedButton(
            onClick = onClearBuffer,
            modifier = Modifier.weight(1f).height(48.dp).testTag("stats_clear_buffer_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SubtleBorderGray),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedGray),
            contentPadding = PaddingValues(horizontal = 8.dp),
          ) {
            Text("Clear (${runtimeState.currentBufferCount})", maxLines = 1)
          }
          OutlinedButton(
            onClick = { showLogsSheet = true },
            modifier = Modifier.weight(1f).height(48.dp).testTag("stats_logs_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SubtleBorderGray),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkBlack),
            contentPadding = PaddingValues(horizontal = 8.dp),
          ) {
            Text("Logs (${logs.size})", fontWeight = FontWeight.Medium, maxLines = 1)
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Surface(
        modifier = Modifier.fillMaxWidth().testTag("stats_status_banner"),
        shape = RoundedCornerShape(20.dp),
        color =
          if (runtimeState.connectionStatus == ConnectionStatus.ERROR) ErrorRed
          else VividOrange,
      ) {
        Text(
          text = runtimeState.statusBannerText,
          style = MaterialTheme.typography.labelLarge,
          color = CardWhite,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
        )
      }
    }
  }

  if (showLogsSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showLogsSheet = false },
      sheetState = sheetState,
      containerColor = CardWhite,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Diagnostic Logs (${logs.size})",
            style = MaterialTheme.typography.titleMedium,
            color = InkBlack,
            fontWeight = FontWeight.Bold,
          )
          TextButton(onClick = onClearLogs) {
            Text("Clear", color = VividOrange)
          }
        }
        HorizontalDivider(color = SubtleTrackGray)
        Spacer(modifier = Modifier.height(8.dp))

        if (logs.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxWidth().height(160.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text("No diagnostic logs recorded yet.", color = MutedGray)
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().height(340.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(logs.asReversed()) { entry ->
              val levelColor =
                when (entry.level) {
                  LogLevel.ERROR -> ErrorRed
                  LogLevel.WARN -> WarningAmber
                  LogLevel.INFO -> OnlineGreen
                  LogLevel.DEBUG -> MutedGray
                }
              Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                  text = "${entry.formattedTime()}  [${entry.level.name}/${entry.tag}]",
                  fontFamily = JetBrainsMono,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = levelColor,
                )
                Text(
                  text = entry.message,
                  fontFamily = JetBrainsMono,
                  fontSize = 11.sp,
                  color = InkBlack,
                )
              }
            }
          }
        }
      }
    }
  }
}
