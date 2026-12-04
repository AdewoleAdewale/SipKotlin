package com.sipcore.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// =============================================================
// COLOR TOKENS
// =============================================================

object SIPCoreColors {
    // Brand
    val Primary = Color(0xFF0057B8)
    val DarkBlue = Color(0xFF002E6D)
    val Background = Color(0xFFF4FDFF)
    val Card = Color.White

    // Text and lines
    val TextPrimary = Color(0xFF111827)
    val TextSecondary = Color(0xFF6B7280)
    val Border = Color(0xFFD1D5DB)

    // Status
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFDC2626)

    // Soft fills and strong text variants (taken from the priority chips)
    val PrimarySoft = Color(0xFFEAF2FF)
    val SuccessSoft = Color(0xFFE8F8F0)
    val SuccessDark = Color(0xFF138A4B)
    val WarningSoft = Color(0xFFFFF3E0)
    val WarningDark = Color(0xFFE67700)
    val DangerSoft = Color(0xFFFFEAEA)
    val DangerDark = Color(0xFFD32F2F)
    val SurfaceMuted = Color(0xFFF0F4FA)

    // Presence / disabled
    val Offline = Color(0xFF9CA3AF)
}

object SIPCoreDimens {
    val PagePadding = 20.dp
    val CardRadius = 18.dp
    val ButtonRadius = 16.dp
    val SmallRadius = 12.dp
    val SheetRadius = 24.dp
    val CardElevation = 3.dp
    val ButtonHeight = 52.dp
}

// =============================================================
// PRIORITY CHIP
// =============================================================

data class PriorityChipStyle(
    val backgroundColor: Color,
    val textColor: Color
)

fun priorityChipStyle(priority: String): PriorityChipStyle {
    return when (priority.trim().lowercase()) {
        "low" -> PriorityChipStyle(
            backgroundColor = SIPCoreColors.SuccessSoft,
            textColor = SIPCoreColors.SuccessDark
        )

        "normal" -> PriorityChipStyle(
            backgroundColor = SIPCoreColors.PrimarySoft,
            textColor = SIPCoreColors.Primary
        )

        "high" -> PriorityChipStyle(
            backgroundColor = SIPCoreColors.WarningSoft,
            textColor = SIPCoreColors.WarningDark
        )

        "critical",
        "urgent" -> PriorityChipStyle(
            backgroundColor = SIPCoreColors.DangerSoft,
            textColor = SIPCoreColors.DangerDark
        )

        else -> PriorityChipStyle(
            backgroundColor = SIPCoreColors.SurfaceMuted,
            textColor = SIPCoreColors.DarkBlue
        )
    }
}

// =============================================================
// SHARED COMPONENTS
// Use these in WorkDesk, Email, Meetings and any new screen so
// they match the rest of the app.
// =============================================================

@Composable
fun SIPCoreTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SIPCoreColors.Card,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 8.dp,
                    vertical = 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = SIPCoreColors.DarkBlue
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = SIPCoreColors.DarkBlue,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = SIPCoreColors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            actions()
        }
    }
}

@Composable
fun SIPCoreCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = SIPCoreColors.Card,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(SIPCoreDimens.CardRadius)

    Card(
        modifier =
            if (onClick != null) {
                modifier
                    .clip(shape)
                    .clickable(onClick = onClick)
            } else {
                modifier
            },
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = SIPCoreDimens.CardElevation
        ),
        content = content
    )
}

@Composable
fun SIPCoreChip(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = SIPCoreColors.PrimarySoft,
    textColor: Color = SIPCoreColors.Primary
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(
                horizontal = 10.dp,
                vertical = 5.dp
            )
        )
    }
}

@Composable
fun SIPCorePriorityChip(
    priority: String,
    modifier: Modifier = Modifier
) {
    val style = priorityChipStyle(priority)

    SIPCoreChip(
        text = priority.trim().ifBlank { "Normal" },
        modifier = modifier,
        backgroundColor = style.backgroundColor,
        textColor = style.textColor
    )
}

@Composable
fun SIPCorePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(SIPCoreDimens.ButtonHeight),
        shape = RoundedCornerShape(SIPCoreDimens.ButtonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = SIPCoreColors.Primary,
            contentColor = Color.White,
            disabledContainerColor = SIPCoreColors.Border,
            disabledContentColor = SIPCoreColors.TextSecondary
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )

            Spacer(Modifier.width(8.dp))
        }

        Text(
            text = text,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SIPCoreSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    icon: ImageVector? = null
) {
    val accent =
        if (danger) SIPCoreColors.Danger else SIPCoreColors.Primary

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(SIPCoreDimens.ButtonHeight),
        shape = RoundedCornerShape(SIPCoreDimens.ButtonRadius),
        border = BorderStroke(1.dp, accent),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = accent,
            disabledContentColor = SIPCoreColors.TextSecondary
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )

            Spacer(Modifier.width(8.dp))
        }

        Text(
            text = text,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SIPCoreEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    SIPCoreCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SIPCoreColors.PrimarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SIPCoreColors.Primary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = title,
                color = SIPCoreColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = message,
                color = SIPCoreColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
