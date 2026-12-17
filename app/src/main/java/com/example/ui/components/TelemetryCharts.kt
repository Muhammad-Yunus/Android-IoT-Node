package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SendMetric
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.InkBlack
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MutedGray
import com.example.ui.theme.SoftOrangeLine
import com.example.ui.theme.SubtleTrackGray
import com.example.ui.theme.VividOrange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class AppDestination {
  OVERVIEW,
  STREAM,
  CONFIG,
  STATS,
}

@Composable
fun FloatingPillNavBar(
  currentDestination: AppDestination,
  onNavigate: (AppDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(bottom = 16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(32.dp),
      color = CardWhite,
      shadowElevation = 10.dp,
      tonalElevation = 0.dp,
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        NavPillItem(
          selected = currentDestination == AppDestination.OVERVIEW,
          activeIcon = Icons.Rounded.Home,
          inactiveIcon = Icons.Outlined.Home,
          contentDescription = "Overview",
          testTag = "nav_overview",
          onClick = { onNavigate(AppDestination.OVERVIEW) },
        )
        NavPillItem(
          selected = currentDestination == AppDestination.STREAM,
          activeIcon = Icons.Rounded.Sensors,
          inactiveIcon = Icons.Outlined.Sensors,
          contentDescription = "Live Telemetry",
          testTag = "nav_stream",
          onClick = { onNavigate(AppDestination.STREAM) },
        )
        NavPillItem(
          selected = currentDestination == AppDestination.CONFIG,
          activeIcon = Icons.Rounded.Settings,
          inactiveIcon = Icons.Outlined.Settings,
          contentDescription = "Configuration",
          testTag = "nav_config",
          onClick = { onNavigate(AppDestination.CONFIG) },
        )
        NavPillItem(
          selected = currentDestination == AppDestination.STATS,
          activeIcon = Icons.Rounded.BarChart,
          inactiveIcon = Icons.Outlined.BarChart,
          contentDescription = "Gateway Stats",
          testTag = "nav_stats",
          onClick = { onNavigate(AppDestination.STATS) },
        )
      }
    }
  }
}

@Composable
private fun NavPillItem(
  selected: Boolean,
  activeIcon: ImageVector,
  inactiveIcon: ImageVector,
  contentDescription: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier
        .testTag(testTag)
        .minimumInteractiveComponentSize()
        .size(48.dp)
        .clip(CircleShape)
        .background(if (selected) InkBlack else Color.Transparent)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = if (selected) activeIcon else inactiveIcon,
      contentDescription = contentDescription,
      tint = if (selected) CardWhite else MutedGray,
      modifier = Modifier.size(22.dp),
    )
  }
}

@Composable
fun CompassRingGraphic(
  azimuthDeg: Float,
  pitchDeg: Float,
  hasOrientation: Boolean,
  isEnabled: Boolean,
  modifier: Modifier = Modifier,
) {
  val animatedAzimuth by
    animateFloatAsState(
      targetValue = if (isEnabled && hasOrientation) azimuthDeg else 0f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
      label = "azimuth",
    )

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val minDim = minOf(size.width, size.height)
      val outerRadius = minDim * 0.37f
      val labelRadius = minDim * 0.445f

      val tickCount = 72
      for (i in 0 until tickCount) {
        val angleDeg = i * (360f / tickCount)
        val angleRad = (angleDeg - 90f) * (PI / 180.0)
        val isCardinal = i % 18 == 0
        val isInterCardinal = i % 9 == 0 && !isCardinal
        val tickLen =
          when {
            isCardinal -> minDim * 0.042f
            isInterCardinal -> minDim * 0.028f
            else -> minDim * 0.018f
          }
        val innerR = outerRadius - tickLen
        val start =
          Offset(
            center.x + (innerR * cos(angleRad)).toFloat(),
            center.y + (innerR * sin(angleRad)).toFloat(),
          )
        val end =
          Offset(
            center.x + (outerRadius * cos(angleRad)).toFloat(),
            center.y + (outerRadius * sin(angleRad)).toFloat(),
          )
        val color =
          when {
            isCardinal && isEnabled -> VividOrange
            isInterCardinal && isEnabled -> SoftOrangeLine
            else -> Color(0xFFD0D4DC)
          }
        drawLine(
          color = color,
          start = start,
          end = end,
          strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      drawCircle(
        color = Color(0xFFE4E6EC),
        radius = outerRadius * 0.85f,
        center = center,
        style = Stroke(width = 1.dp.toPx()),
      )

      val cardinals = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
      val textPaint =
        Paint().apply {
          isAntiAlias = true
          textAlign = Paint.Align.CENTER
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
      cardinals.forEachIndexed { idx, label ->
        val deg = idx * 45f
        val rad = (deg - 90f) * (PI / 180.0)
        val x = center.x + (labelRadius * cos(rad)).toFloat()
        val y = center.y + (labelRadius * sin(rad)).toFloat()
        val isMajor = idx % 2 == 0
        textPaint.color = if (label == "N") InkBlack.toArgb() else MutedGray.toArgb()
        textPaint.textSize = if (isMajor) 14.sp.toPx() else 11.sp.toPx()
        textPaint.isFakeBoldText = label == "N"
        drawContext.canvas.nativeCanvas.drawText(
          label,
          x,
          y + (textPaint.textSize / 3f),
          textPaint,
        )
      }

      val ringRx = outerRadius * 0.62f
      val tiltFactor =
        if (hasOrientation) (1f - (kotlin.math.abs(pitchDeg) / 140f)).coerceIn(0.60f, 0.82f)
        else 0.76f
      val ringRy = ringRx * tiltFactor

      drawOval(
        color = Color(0x18000000),
        topLeft = Offset(center.x - ringRx, center.y - ringRy + 6.dp.toPx()),
        size = Size(ringRx * 2f, ringRy * 2f),
        style = Stroke(width = 10.dp.toPx()),
      )

      drawOval(
        color = Color(0xCCFFFFFF),
        topLeft = Offset(center.x - ringRx, center.y - ringRy),
        size = Size(ringRx * 2f, ringRy * 2f),
      )

      drawLine(
        color = Color(0xFFD9DCE3),
        start = Offset(center.x - ringRx * 0.82f, center.y),
        end = Offset(center.x + ringRx * 0.82f, center.y),
        strokeWidth = 1.5.dp.toPx(),
      )
      drawLine(
        color = Color(0xFFD9DCE3),
        start = Offset(center.x, center.y - ringRy * 0.82f),
        end = Offset(center.x, center.y + ringRy * 0.82f),
        strokeWidth = 1.5.dp.toPx(),
      )

      val ringBrush =
        if (isEnabled && hasOrientation) {
          Brush.linearGradient(
            colors = listOf(Color(0xFFFF8647), VividOrange, Color(0xFFD44A06)),
            start = Offset(center.x - ringRx, center.y - ringRy),
            end = Offset(center.x + ringRx, center.y + ringRy),
          )
        } else {
          Brush.linearGradient(colors = listOf(Color(0xFFCBCFD8), Color(0xFFB5BAC4)))
        }
      drawOval(
        brush = ringBrush,
        topLeft = Offset(center.x - ringRx, center.y - ringRy),
        size = Size(ringRx * 2f, ringRy * 2f),
        style = Stroke(width = 8.dp.toPx()),
      )

      if (isEnabled && hasOrientation) {
        rotate(degrees = animatedAzimuth, pivot = center) {
          val needleTip = Offset(center.x, center.y - outerRadius * 0.84f)
          val needleTail = Offset(center.x, center.y + outerRadius * 0.30f)

          drawLine(
            color = VividOrange,
            start = needleTail,
            end = Offset(center.x, needleTip.y + 10.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
          )

          val arrowHead =
            Path().apply {
              moveTo(needleTip.x, needleTip.y)
              lineTo(needleTip.x - 7.dp.toPx(), needleTip.y + 14.dp.toPx())
              lineTo(needleTip.x + 7.dp.toPx(), needleTip.y + 14.dp.toPx())
              close()
            }
          drawPath(path = arrowHead, color = VividOrange)
        }
      }

      drawCircle(color = Color(0xFFD8DCE3), radius = 10.dp.toPx(), center = center)
      drawCircle(color = CardWhite, radius = 5.5.dp.toPx(), center = center)
    }
  }
}

@Composable
fun OrangeSparkline(
  samples: List<Float>,
  isEnabled: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
    if (!isEnabled || samples.size < 2) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val y = size.height * 0.55f
        drawLine(
          color = SubtleTrackGray,
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 2.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
          cap = StrokeCap.Round,
        )
      }
    } else {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val points = samples.takeLast(28)
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val span = max(maxVal - minVal, 0.5f)
        val padY = size.height * 0.14f
        val usableHeight = (size.height - padY * 2f).coerceAtLeast(1f)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, v ->
          val x = idx * stepX
          val norm = ((v - minVal) / span).coerceIn(0f, 1f)
          val y = size.height - padY - (norm * usableHeight)
          if (idx == 0) {
            linePath.moveTo(x, y)
            fillPath.moveTo(x, size.height)
            fillPath.lineTo(x, y)
          } else {
            linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
          }
          if (idx == points.lastIndex) {
            fillPath.lineTo(x, size.height)
            fillPath.close()
          }
        }

        drawPath(
          path = fillPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(VividOrange.copy(alpha = 0.18f), Color.Transparent),
            ),
        )

        drawPath(
          path = linePath,
          color = VividOrange,
          style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
    }
  }
}

@Composable
fun LiveWaveformChart(
  samples: List<Float>,
  isAccelEnabled: Boolean,
  isAccelAvailable: Boolean,
  isStreaming: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val gridColor = Color(0xFFE7E9EE)
      val rows = 4
      val cols = 5
      for (r in 1..rows) {
        val y = size.height * (r.toFloat() / (rows + 1))
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
      }
      for (c in 1..cols) {
        val x = size.width * (c.toFloat() / (cols + 1))
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
      }

      if (isAccelEnabled && isAccelAvailable && samples.size >= 2) {
        val activePoints = samples.takeLast(50)
        val meanVal = activePoints.average().toFloat()
        val maxDev =
          activePoints.maxOfOrNull { kotlin.math.abs(it - meanVal) }?.coerceAtLeast(1.0f) ?: 1.0f

        val mainPath = Path()
        val stepX = size.width / (activePoints.size - 1).coerceAtLeast(1)
        var lastPt = Offset(0f, size.height * 0.5f)

        activePoints.forEachIndexed { idx, v ->
          val x = idx * stepX
          val delta = ((v - meanVal) / maxDev).coerceIn(-1f, 1f)
          val y = (size.height * 0.5f) - delta * (size.height * 0.38f)
          if (idx == 0) {
            mainPath.moveTo(x, y)
          } else {
            val prevX = (idx - 1) * stepX
            val midX = (prevX + x) / 2f
            mainPath.quadraticTo(prevX, lastPt.y, midX, (lastPt.y + y) / 2f)
            if (idx == activePoints.lastIndex) {
              mainPath.lineTo(x, y)
            }
          }
          lastPt = Offset(x, y)
        }

        drawPath(
          path = mainPath,
          brush =
            Brush.horizontalGradient(
              colors = listOf(VividOrange.copy(alpha = 0.25f), VividOrange),
            ),
          style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        if (isStreaming) {
          drawCircle(
            color = VividOrange.copy(alpha = 0.22f),
            radius = 11.dp.toPx(),
            center = lastPt,
          )
        }
        drawCircle(
          color = VividOrange,
          radius = 4.5.dp.toPx(),
          center = lastPt,
        )
      }
    }

    if (!isAccelEnabled) {
      Text(
        text = "Accelerometer disabled in Config",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedGray,
      )
    } else if (!isAccelAvailable) {
      Text(
        text = "No hardware Accelerometer detected",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedGray,
      )
    } else if (samples.size < 2) {
      Text(
        text = "Waiting for live IMU samples...",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedGray,
      )
    }
  }
}

@Composable
fun LatencyBarChart(
  metrics: List<SendMetric>,
  modifier: Modifier = Modifier,
) {
  val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
  val displayMetrics = metrics.takeLast(6)

  Column(modifier = modifier) {
    if (displayMetrics.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxWidth().height(210.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 16.dp)) {
          val baselineY = size.height - 8.dp.toPx()
          drawLine(
            color = SubtleTrackGray,
            start = Offset(0f, baselineY),
            end = Offset(size.width, baselineY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
        Text(
          text = "No packets transmitted yet.\nStart streaming or tap Test Connection.",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedGray,
          textAlign = TextAlign.Center,
        )
      }
    } else {
      val maxLatency =
        displayMetrics.maxOfOrNull { if (it.success) it.latencyMs else 50L }?.coerceAtLeast(50L)
          ?: 200L

      Canvas(
        modifier = Modifier.fillMaxWidth().height(190.dp).padding(horizontal = 6.dp),
      ) {
        val count = displayMetrics.size
        val slotWidth = size.width / count.coerceAtLeast(1)
        val barWidth = (slotWidth * 0.46f).coerceIn(14.dp.toPx(), 28.dp.toPx())
        val minBarHeight = 28.dp.toPx()

        displayMetrics.forEachIndexed { idx, metric ->
          val frac =
            if (metric.success) (metric.latencyMs.toFloat() / maxLatency.toFloat()).coerceIn(0.2f, 1f)
            else 0.25f
          val barH = (size.height * frac).coerceAtLeast(minBarHeight)
          val left = idx * slotWidth + (slotWidth - barWidth) / 2f
          val top = size.height - barH
          drawRoundRect(
            color = if (metric.success) VividOrange else ErrorRed.copy(alpha = 0.72f),
            topLeft = Offset(left, top),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, start = 6.dp, end = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        displayMetrics.forEach { metric ->
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = if (metric.success) "${metric.latencyMs}ms" else "ERR",
              fontFamily = JetBrainsMono,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium,
              color = if (metric.success) InkBlack else ErrorRed,
              maxLines = 1,
              overflow = TextOverflow.Clip,
            )
            Text(
              text = timeFormat.format(Date(metric.timestampMs)),
              fontSize = 10.sp,
              color = MutedGray,
              maxLines = 1,
            )
            Text(
              text = "B${metric.sequenceIndex}",
              fontSize = 10.sp,
              color = MutedGray,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CircularIconAction(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .size(48.dp)
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .size(42.dp)
          .shadow(
            elevation = 4.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = 0.08f),
            spotColor = Color.Black.copy(alpha = 0.10f),
          )
          .clip(CircleShape)
          .background(CardWhite),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = InkBlack,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
