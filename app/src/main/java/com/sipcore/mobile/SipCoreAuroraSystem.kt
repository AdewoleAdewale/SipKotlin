package com.sipcore.mobile

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

internal object AuroraPalette {
    val Ink = Color(0xFF050B1A)
    val Navy = Color(0xFF0A1530)
    val DeepBlue = Color(0xFF0B2A6B)
    val Cyan = Color(0xFF22D3EE)
    val Blue = Color(0xFF3B82F6)
    val Indigo = Color(0xFF3B5BFF)
    val Violet = Color(0xFF7C5CFF)
    val Mint = Color(0xFF34D399)
    val Amber = Color(0xFFFBBF24)
    val Coral = Color(0xFFEF4444)
    val CardBorderLight = Color(0xFFE6ECF5)

    val BrandGradient = Brush.horizontalGradient(listOf(Cyan, Blue, Violet))
    val PrimaryCardGradient = Brush.linearGradient(listOf(SIPCoreColors.Primary, Indigo, Violet))
    val HeroGradient = Brush.linearGradient(listOf(Ink, Navy, DeepBlue))
    val VerticalDeepGradient = Brush.verticalGradient(listOf(Ink, Navy, Color(0xFF0A1F4D)))
    val GlassBorder = Brush.linearGradient(
        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.05f))
    )
}

internal fun Modifier.auroraBackdrop(
    cyanAlpha: Float = 0.16f,
    violetAlpha: Float = 0.14f,
    vertical: Boolean = false
): Modifier {
    val baseGradient = if (vertical) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF070D1B),
                Color(0xFF0F172A),
                Color(0xFF091226)
            )
        )
    } else {
        AuroraPalette.HeroGradient
    }
    return this
        .background(baseGradient)
        .drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AuroraPalette.Cyan.copy(alpha = cyanAlpha), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.88f, size.height * 0.08f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AuroraPalette.Violet.copy(alpha = violetAlpha), Color.Transparent),
                    center = Offset(size.width * 0.12f, size.height * 0.90f),
                    radius = size.width * 0.60f
                ),
                radius = size.width * 0.60f,
                center = Offset(size.width * 0.12f, size.height * 0.90f)
            )
        }
}

internal fun Modifier.auroraGlassCard(
    cornerRadius: Dp = 20.dp,
    fillAlpha: Float = 0.08f
): Modifier {
    return this
        .clip(RoundedCornerShape(cornerRadius))
        .background(Color.White.copy(alpha = fillAlpha))
        .border(BorderStroke(1.dp, AuroraPalette.GlassBorder), RoundedCornerShape(cornerRadius))
}

@Composable
internal fun Modifier.auroraStaggerIn(index: Int): Modifier {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * 55).toLong())
        visible = true
    }
    val alphaAnim by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "auroraStagger"
    )
    return this.graphicsLayer {
        alpha = alphaAnim
    }
}

@Composable
internal fun Modifier.auroraBounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleAnim by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
        label = "auroraBounce"
    )
    return this
        .graphicsLayer {
            scaleX = scaleAnim
            scaleY = scaleAnim
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
internal fun AuroraPulseDot(
    color: Color = AuroraPalette.Mint,
    size: Int = 8
) {
    val t = rememberInfiniteTransition(label = "auroraPulseDot")
    val alphaAnim by t.animateFloat(
        initialValue = 0.40f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "alpha"
    )
    Box(
        modifier = Modifier
            .size(size.dp)
            .graphicsLayer { alpha = alphaAnim }
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
internal fun AuroraSectionTitle(
    title: String,
    darkTheme: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(AuroraPalette.BrandGradient)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = if (darkTheme) Color.White else SIPCoreColors.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun AuroraTopIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .auroraBounceClick(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.45f),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
internal fun AuroraGlassChip(
    text: String,
    accent: Color = AuroraPalette.Cyan,
    showDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.11f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDot) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun AuroraGradientButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    gradient: Brush = AuroraPalette.BrandGradient,
    height: Dp = 50.dp,
    cornerRadius: Dp = 16.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer { alpha = if (enabled || loading) 1f else 0.42f }
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = AuroraPalette.Cyan,
                spotColor = AuroraPalette.Violet
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(gradient)
            .auroraBounceClick(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

object AuroraColors {
    val Ink = AuroraPalette.Ink
    val Navy = AuroraPalette.Navy
    val DeepBlue = AuroraPalette.DeepBlue
    val Cyan = AuroraPalette.Cyan
    val Blue = AuroraPalette.Blue
    val ElectricBlue = Color(0xFF2563EB)
    val Indigo = AuroraPalette.Indigo
    val Violet = AuroraPalette.Violet
    val Mint = AuroraPalette.Mint
    val Amber = AuroraPalette.Amber
    val Coral = AuroraPalette.Coral
    val Rose = Color(0xFFF43F5E)
    val DangerBright = Color(0xFFEF4444)
    val CardBorderLight = AuroraPalette.CardBorderLight
    val SurfaceDark = Color(0xFF0B132B)
    val SoftSurface = Color(0xFFF1F5F9)
}

object AuroraGradients {
    val Brand = AuroraPalette.BrandGradient
    val PrimaryCard = AuroraPalette.PrimaryCardGradient
    val Hero = AuroraPalette.HeroGradient
    val WorkDesk = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
    val VerticalDeep = AuroraPalette.VerticalDeepGradient
    val GlassBorder = AuroraPalette.GlassBorder
    val ChatOutgoing = Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF3B82F6)))
}

fun Modifier.auroraFullCanvas(): Modifier =
    this.auroraBackdrop(cyanAlpha = 0.16f, violetAlpha = 0.14f, vertical = true)

fun Modifier.auroraGlass(cornerRadius: Dp = 16.dp, fillAlpha: Float = 0.08f): Modifier =
    this.auroraGlassCard(cornerRadius = cornerRadius, fillAlpha = fillAlpha)

fun Modifier.auroraGlass(shape: RoundedCornerShape, fillAlpha: Float = 0.08f): Modifier =
    this
        .clip(shape)
        .background(Color.White.copy(alpha = fillAlpha))
        .border(BorderStroke(1.dp, AuroraPalette.GlassBorder), shape)

fun Modifier.auroraHeroSurface(bottomCorner: Dp = 28.dp): Modifier =
    this.background(
        AuroraPalette.HeroGradient,
        shape = RoundedCornerShape(bottomStart = bottomCorner, bottomEnd = bottomCorner)
    )

@Composable
fun AuroraSectionHeader(
    title: String,
    subtitle: String? = null,
    darkSurface: Boolean = true,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(AuroraPalette.BrandGradient)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                color = if (darkSurface) Color.White else AuroraColors.Navy,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = actionLabel,
                    color = AuroraColors.Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onActionClick() }
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = if (darkSurface) Color.White.copy(alpha = 0.65f) else SIPCoreColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 14.dp)
            )
        }
    }
}

@Composable
fun AuroraSegmentedBar(
    segments: List<Pair<Float, Color>>,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        segments.forEach { (value, color) ->
            if (value > 0f) {
                Box(
                    modifier = Modifier
                        .weight(value / total)
                        .fillMaxHeight()
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun AuroraDarkSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "Search...",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 14.sp
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}