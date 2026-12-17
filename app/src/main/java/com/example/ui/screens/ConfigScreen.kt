package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.DeliveryMode
import com.example.model.HttpAuthType
import com.example.model.NodeConfig
import com.example.model.TelemetryRuntimeState
import com.example.model.TransportProtocol
import com.example.ui.components.CircularIconAction
import com.example.ui.theme.BackgroundOffWhite
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SoftChipBg
import com.example.ui.theme.SoftOrangeBg
import com.example.ui.theme.SubtleBorderGray
import com.example.ui.theme.VividOrange
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConfigScreen(
  config: NodeConfig,
  runtimeState: TelemetryRuntimeState,
  onBack: () -> Unit,
  onUpdateConfig: ((NodeConfig) -> NodeConfig) -> Unit,
  onTestConnection: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(BackgroundOffWhite)
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp)
        .padding(top = 12.dp, bottom = 108.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
        CircularIconAction(
          icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = "Back to Overview",
          onClick = onBack,
          modifier = Modifier.align(Alignment.CenterStart).testTag("config_back_button"),
        )
        Text(
          text = "Node Configuration",
          style = MaterialTheme.typography.titleLarge,
          color = InkBlack,
          modifier = Modifier.align(Alignment.Center),
        )
      }

      // Section 1: Sensors & Sampling Rate
      ConfigCard(title = "Sensors & Sampling") {
        ConfigTextField(
          label = "Device / Node ID",
          value = config.deviceId,
          onValueChange = { value -> onUpdateConfig { it.copy(deviceId = value) } },
          errorText = if (config.deviceId.isBlank()) "Device ID required" else null,
          testTag = "config_device_id",
        )

        Spacer(modifier = Modifier.height(8.dp))

        SensorToggleRow(
          label = "GPS Location",
          subtitle = "Lat, Lon, Alt, Speed, Accuracy",
          checked = config.gpsEnabled,
          onCheckedChange = { on -> onUpdateConfig { it.copy(gpsEnabled = on) } },
          testTag = "toggle_gps",
        )
        SensorToggleRow(
          label = "Accelerometer",
          subtitle =
            if (runtimeState.imu.accelSensorAvailable) "3-axis linear acceleration (m/s²)"
            else "Sensor not detected on hardware",
          checked = config.accelEnabled,
          onCheckedChange = { on -> onUpdateConfig { it.copy(accelEnabled = on) } },
          testTag = "toggle_accel",
        )
        SensorToggleRow(
          label = "Gyroscope",
          subtitle =
            if (runtimeState.imu.gyroSensorAvailable) "3-axis angular velocity (rad/s)"
            else "Sensor not detected on hardware",
          checked = config.gyroEnabled,
          onCheckedChange = { on -> onUpdateConfig { it.copy(gyroEnabled = on) } },
          testTag = "toggle_gyro",
        )
        SensorToggleRow(
          label = "Magnetometer / Compass",
          subtitle =
            if (runtimeState.imu.magSensorAvailable) "3-axis magnetic field (µT) + Azimuth"
            else "Sensor not detected on hardware",
          checked = config.magEnabled,
          onCheckedChange = { on -> onUpdateConfig { it.copy(magEnabled = on) } },
          testTag = "toggle_mag",
        )

        Spacer(modifier = Modifier.height(8.dp))

        NumericConfigInput(
          label = "Sampling Interval (ms)",
          value = config.samplingIntervalMs,
          minValue = 50L,
          maxValue = 60000L,
          onValueCommitted = { ms ->
            onUpdateConfig { it.copy(samplingIntervalMs = ms) }
          },
          testTag = "input_sampling_interval",
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.padding(top = 6.dp),
        ) {
          listOf(100L, 200L, 500L, 1000L).forEach { preset ->
            PresetChip(
              label = "${preset}ms",
              selected = config.samplingIntervalMs == preset,
              onClick = { onUpdateConfig { it.copy(samplingIntervalMs = preset) } },
            )
          }
        }
      }

      // Section 2: Delivery & Batching Logic
      ConfigCard(title = "Delivery & Batching") {
        SegmentedPillSelector(
          options = listOf("Realtime", "Batch"),
          selectedIndex = if (config.deliveryMode == DeliveryMode.REALTIME) 0 else 1,
          onSelect = { idx ->
            val mode = if (idx == 0) DeliveryMode.REALTIME else DeliveryMode.BATCH
            onUpdateConfig { it.copy(deliveryMode = mode) }
          },
          testTag = "delivery_mode_toggle",
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (config.deliveryMode == DeliveryMode.REALTIME) {
          NumericConfigInput(
            label = "Realtime Send Interval (ms)",
            value = config.sendIntervalMs,
            minValue = 100L,
            maxValue = 60000L,
            onValueCommitted = { ms ->
              onUpdateConfig { it.copy(sendIntervalMs = ms) }
            },
            testTag = "input_send_interval",
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 6.dp),
          ) {
            listOf(500L, 1000L, 2000L, 5000L).forEach { preset ->
              PresetChip(
                label = "${preset}ms",
                selected = config.sendIntervalMs == preset,
                onClick = { onUpdateConfig { it.copy(sendIntervalMs = preset) } },
              )
            }
          }
        } else {
          NumericConfigInput(
            label = "Batch Size N (payloads per JSON array)",
            value = config.batchSize.toLong(),
            minValue = 1L,
            maxValue = 5000L,
            onValueCommitted = { n ->
              onUpdateConfig { it.copy(batchSize = n.toInt()) }
            },
            testTag = "input_batch_size",
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 6.dp),
          ) {
            listOf(10, 25, 50, 100).forEach { preset ->
              PresetChip(
                label = "N=$preset",
                selected = config.batchSize == preset,
                onClick = { onUpdateConfig { it.copy(batchSize = preset) } },
              )
            }
          }
        }
      }

      // Section 3: Networking & Credentials
      ConfigCard(title = "Protocol & Credentials") {
        SegmentedPillSelector(
          options = listOf("MQTT / MQTTS", "HTTP / HTTPS"),
          selectedIndex = if (config.activeProtocol == TransportProtocol.MQTT) 0 else 1,
          onSelect = { idx ->
            val protocol = if (idx == 0) TransportProtocol.MQTT else TransportProtocol.HTTP
            onUpdateConfig { it.copy(activeProtocol = protocol) }
          },
          testTag = "protocol_toggle",
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (config.activeProtocol == TransportProtocol.MQTT) {
          val hostError = if (config.mqttHost.isBlank()) "Broker host is required" else null
          ConfigTextField(
            label = "Broker Host",
            value = config.mqttHost,
            onValueChange = { host -> onUpdateConfig { it.copy(mqttHost = host) } },
            errorText = hostError,
            testTag = "input_mqtt_host",
          )

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NumericConfigInput(
              label = "Port",
              value = config.mqttPort.toLong(),
              minValue = 1L,
              maxValue = 65535L,
              onValueCommitted = { port ->
                onUpdateConfig { it.copy(mqttPort = port.toInt()) }
              },
              modifier = Modifier.weight(1f),
              testTag = "input_mqtt_port",
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = if (config.mqttUseTls) "MQTTS (ssl://)" else "MQTT (tcp://)",
                style = MaterialTheme.typography.labelLarge,
                color = InkBlack,
              )
              Switch(
                checked = config.mqttUseTls,
                onCheckedChange = { tls ->
                  onUpdateConfig {
                    val nextPort =
                      if (tls && it.mqttPort == 1883) 8883
                      else if (!tls && it.mqttPort == 8883) 1883
                      else it.mqttPort
                    it.copy(mqttUseTls = tls, mqttPort = nextPort)
                  }
                },
                colors = orangeSwitchColors(),
                modifier = Modifier.testTag("toggle_mqtt_tls"),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          val topicError =
            when {
              config.mqttTopic.isBlank() -> "Topic is required"
              config.mqttTopic.contains('#') || config.mqttTopic.contains('+') ->
                "Publish topic cannot contain # or + wildcards"
              else -> null
            }
          ConfigTextField(
            label = "Topic",
            value = config.mqttTopic,
            onValueChange = { topic -> onUpdateConfig { it.copy(mqttTopic = topic) } },
            errorText = topicError,
            testTag = "input_mqtt_topic",
          )

          Spacer(modifier = Modifier.height(10.dp))

          ConfigTextField(
            label = "Client ID",
            value = config.mqttClientId,
            onValueChange = { cid -> onUpdateConfig { it.copy(mqttClientId = cid) } },
            testTag = "input_mqtt_client_id",
          )

          Spacer(modifier = Modifier.height(10.dp))

          ConfigTextField(
            label = "Username (Optional)",
            value = config.mqttUsername,
            onValueChange = { u -> onUpdateConfig { it.copy(mqttUsername = u) } },
            testTag = "input_mqtt_username",
          )

          Spacer(modifier = Modifier.height(10.dp))

          PasswordConfigField(
            label = "Password (Optional)",
            value = config.mqttPassword,
            onValueChange = { p -> onUpdateConfig { it.copy(mqttPassword = p) } },
            testTag = "input_mqtt_password",
          )
        } else {
          val resolvedUrl = config.resolvedHttpUrl()
          val urlError =
            if (resolvedUrl.isEmpty() || resolvedUrl.toHttpUrlOrNull() == null) {
              "Enter a valid HTTP/HTTPS endpoint URL"
            } else {
              null
            }
          ConfigTextField(
            label = "Endpoint URL",
            value = config.httpUrl,
            onValueChange = { url -> onUpdateConfig { it.copy(httpUrl = url) } },
            errorText = urlError,
            testTag = "input_http_url",
          )

          Spacer(modifier = Modifier.height(10.dp))

          SensorToggleRow(
            label = "Use TLS / HTTPS",
            subtitle = resolvedUrl.ifEmpty { "https://..." },
            checked = config.httpUseTls,
            onCheckedChange = { tls -> onUpdateConfig { it.copy(httpUseTls = tls) } },
            testTag = "toggle_http_tls",
          )

          Spacer(modifier = Modifier.height(10.dp))

          var authMenuExpanded by remember { mutableStateOf(false) }
          ExposedDropdownMenuBox(
            expanded = authMenuExpanded,
            onExpandedChange = { authMenuExpanded = !authMenuExpanded },
          ) {
            OutlinedTextField(
              value = config.httpAuthType.displayName,
              onValueChange = {},
              readOnly = true,
              label = { Text("Authentication") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = authMenuExpanded) },
              colors = configFieldColors(),
              shape = RoundedCornerShape(16.dp),
              modifier =
                Modifier
                  .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                  .fillMaxWidth()
                  .testTag("http_auth_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = authMenuExpanded,
              onDismissRequest = { authMenuExpanded = false },
              containerColor = CardWhite,
            ) {
              HttpAuthType.entries.forEach { auth ->
                DropdownMenuItem(
                  text = { Text(auth.displayName, color = InkBlack) },
                  onClick = {
                    onUpdateConfig { it.copy(httpAuthType = auth) }
                    authMenuExpanded = false
                  },
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          when (config.httpAuthType) {
            HttpAuthType.NONE -> Unit
            HttpAuthType.API_KEY -> {
              ConfigTextField(
                label = "Custom Header Name",
                value = config.httpApiKeyHeader,
                onValueChange = { h -> onUpdateConfig { it.copy(httpApiKeyHeader = h) } },
                testTag = "input_http_api_header",
              )
              Spacer(modifier = Modifier.height(10.dp))
              PasswordConfigField(
                label = "API Key Value",
                value = config.httpApiKeyValue,
                onValueChange = { v -> onUpdateConfig { it.copy(httpApiKeyValue = v) } },
                testTag = "input_http_api_value",
              )
            }
            HttpAuthType.BEARER -> {
              PasswordConfigField(
                label = "Bearer Token",
                value = config.httpBearerToken,
                onValueChange = { t -> onUpdateConfig { it.copy(httpBearerToken = t) } },
                testTag = "input_http_bearer_token",
              )
            }
            HttpAuthType.BASIC -> {
              ConfigTextField(
                label = "Basic Auth Username",
                value = config.httpBasicUsername,
                onValueChange = { u -> onUpdateConfig { it.copy(httpBasicUsername = u) } },
                testTag = "input_http_basic_user",
              )
              Spacer(modifier = Modifier.height(10.dp))
              PasswordConfigField(
                label = "Basic Auth Password",
                value = config.httpBasicPassword,
                onValueChange = { p -> onUpdateConfig { it.copy(httpBasicPassword = p) } },
                testTag = "input_http_basic_pass",
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
          onClick = onTestConnection,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("config_test_endpoint_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = VividOrange, contentColor = CardWhite),
        ) {
          Text(
            text = "Test ${config.protocolBadgeLabel()} Endpoint",
            fontWeight = FontWeight.SemiBold,
          )
        }

        if (runtimeState.statusBannerText.isNotBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = runtimeState.statusBannerText,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedGray,
          )
        }
      }
    }
  }
}

@Composable
private fun ConfigCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier =
      Modifier
        .fillMaxWidth()
        .shadow(
          elevation = 6.dp,
          shape = RoundedCornerShape(24.dp),
          ambientColor = Color.Black.copy(alpha = 0.05f),
          spotColor = Color.Black.copy(alpha = 0.07f),
        ),
    shape = RoundedCornerShape(24.dp),
    color = CardWhite,
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = InkBlack,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(14.dp))
      content()
    }
  }
}

@Composable
private fun SensorToggleRow(
  label: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = InkBlack,
        fontWeight = FontWeight.Medium,
      )
      Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedGray)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = orangeSwitchColors(),
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun SegmentedPillSelector(
  options: List<String>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = SoftChipBg,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(modifier = Modifier.padding(4.dp)) {
      options.forEachIndexed { idx, label ->
        val selected = idx == selectedIndex
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (selected) InkBlack else Color.Transparent)
              .clickable { onSelect(idx) },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) CardWhite else MutedGray,
          )
        }
      }
    }
  }
}

@Composable
private fun PresetChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label) },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = SoftOrangeBg,
        selectedLabelColor = VividOrange,
        containerColor = SoftChipBg,
        labelColor = InkBlack,
      ),
    border = null,
    shape = RoundedCornerShape(12.dp),
  )
}

@Composable
private fun ConfigTextField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
  errorText: String? = null,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    isError = errorText != null,
    supportingText = errorText?.let { msg -> { Text(msg, color = ErrorRed) } },
    shape = RoundedCornerShape(16.dp),
    colors = configFieldColors(),
    modifier = modifier.fillMaxWidth().testTag(testTag),
  )
}

@Composable
private fun NumericConfigInput(
  label: String,
  value: Long,
  minValue: Long,
  maxValue: Long,
  onValueCommitted: (Long) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  var text by remember(value) { mutableStateOf(value.toString()) }
  val parsed = text.toLongOrNull()
  val isInvalid = parsed == null || parsed !in minValue..maxValue

  OutlinedTextField(
    value = text,
    onValueChange = { raw ->
      val digitsOnly = raw.filter { it.isDigit() }
      text = digitsOnly
      val num = digitsOnly.toLongOrNull()
      if (num != null && num in minValue..maxValue) {
        onValueCommitted(num)
      }
    },
    label = { Text(label) },
    singleLine = true,
    isError = isInvalid,
    supportingText =
      if (isInvalid) {
        { Text("Range: $minValue–$maxValue", color = ErrorRed) }
      } else null,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    shape = RoundedCornerShape(16.dp),
    colors = configFieldColors(),
    modifier =
      modifier
        .fillMaxWidth()
        .onFocusChanged { state ->
          if (!state.isFocused) {
            val clamped = (text.toLongOrNull() ?: value).coerceIn(minValue, maxValue)
            text = clamped.toString()
            onValueCommitted(clamped)
          }
        }
        .testTag(testTag),
  )
}

@Composable
private fun PasswordConfigField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  testTag: String,
) {
  var visible by remember { mutableStateOf(false) }
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
    trailingIcon = {
      IconButton(onClick = { visible = !visible }) {
        Icon(
          imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
          contentDescription = if (visible) "Hide secret" else "Show secret",
          modifier = Modifier.size(20.dp),
        )
      }
    },
    shape = RoundedCornerShape(16.dp),
    colors = configFieldColors(),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  )
}

@Composable
private fun orangeSwitchColors() =
  SwitchDefaults.colors(
    checkedThumbColor = CardWhite,
    checkedTrackColor = VividOrange,
    uncheckedThumbColor = CardWhite,
    uncheckedTrackColor = SubtleBorderGray,
    uncheckedBorderColor = Color.Transparent,
  )

@Composable
private fun configFieldColors() =
  OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VividOrange,
    unfocusedBorderColor = SubtleBorderGray,
    focusedLabelColor = VividOrange,
    unfocusedLabelColor = MutedGray,
    cursorColor = VividOrange,
    focusedTextColor = InkBlack,
    unfocusedTextColor = InkBlack,
  )
