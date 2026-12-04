package com.sipcore.mobile

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class AuroraChartSlice(
    val label: String,
    val value: Float,
    val color: Color
)

@Composable
fun AuroraDonutChart(
    slices: List<AuroraChartSlice>,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 124.dp,
    strokeWidth: Dp = 12.dp,
    darkSurface: Boolean = true
) {
    var played by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { played = true }

    val sweepFactor by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )

    val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Base track
            drawArc(
                color = if (darkSurface) Color.White.copy(alpha = 0.10f) else Color(0xFFE6EEF8),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (total > 0f) {
                var currentStart = -90f
                val gapDegrees = if (slices.count { it.value > 0f } > 1) 6f else 0f
                slices.forEach { slice ->
                    if (slice.value > 0f) {
                        val rawSweep = (slice.value / total) * 360f * sweepFactor
                        val drawSweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                        drawArc(
                            color = slice.color,
                            startAngle = currentStart,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        currentStart += rawSweep
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                color = if (darkSurface) Color.White else AuroraColors.Navy,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = centerLabel,
                color = if (darkSurface) Color.White.copy(alpha = 0.62f) else SIPCoreColors.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AuroraActivityBarChart(
    bars: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    barHeight: Dp = 84.dp,
    darkSurface: Boolean = true
) {
    var played by remember { mutableStateOf(false) }
    LaunchedEffect(bars) { played = true }

    val animProgress by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "barGrow"
    )

    val maxVal = bars.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { index, (label, value) ->
            val ratio = ((value / maxVal) * animProgress).coerceIn(0.08f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = value.toInt().toString(),
                    color = if (darkSurface) Color.White.copy(alpha = 0.78f) else AuroraColors.Navy,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(barHeight)
                    ) {
                        // Track
                        drawRoundRect(
                            color = if (darkSurface) Color.White.copy(alpha = 0.08f) else Color(0xFFEAF0F8),
                            cornerRadius = CornerRadius(20f, 20f)
                        )
                        val fillH = size.height * ratio
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                if (index % 2 == 0) listOf(AuroraColors.Cyan, AuroraColors.ElectricBlue)
                                else listOf(AuroraColors.Violet, AuroraColors.ElectricBlue)
                            ),
                            topLeft = Offset(0f, size.height - fillH),
                            size = Size(size.width, fillH),
                            cornerRadius = CornerRadius(20f, 20f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = label,
                    color = if (darkSurface) Color.White.copy(alpha = 0.58f) else SIPCoreColors.TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}