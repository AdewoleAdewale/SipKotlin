package com.sipcore.mobile.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.sipcore.mobile.SIPCoreColors

/*
 * Material color roles built from the SIPCore brand tokens in SIPCoreDesign.kt.
 * Change a brand color there and it flows through here to every Material
 * component in the app.
 */
val SIPCoreLightColorScheme = lightColorScheme(
    primary = SIPCoreColors.Primary,
    onPrimary = Color.White,
    primaryContainer = SIPCoreColors.PrimarySoft,
    onPrimaryContainer = SIPCoreColors.DarkBlue,

    secondary = SIPCoreColors.DarkBlue,
    onSecondary = Color.White,
    secondaryContainer = SIPCoreColors.PrimarySoft,
    onSecondaryContainer = SIPCoreColors.DarkBlue,

    tertiary = SIPCoreColors.Success,
    onTertiary = Color.White,
    tertiaryContainer = SIPCoreColors.SuccessSoft,
    onTertiaryContainer = SIPCoreColors.SuccessDark,

    background = SIPCoreColors.Background,
    onBackground = SIPCoreColors.TextPrimary,

    surface = SIPCoreColors.Card,
    onSurface = SIPCoreColors.TextPrimary,
    surfaceVariant = SIPCoreColors.SurfaceMuted,
    onSurfaceVariant = SIPCoreColors.TextSecondary,

    // Keeps white cards pure white instead of tinting them when elevated.
    surfaceTint = Color.Transparent,

    outline = SIPCoreColors.Border,
    outlineVariant = SIPCoreColors.Border,

    error = SIPCoreColors.Danger,
    onError = Color.White,
    errorContainer = SIPCoreColors.DangerSoft,
    onErrorContainer = SIPCoreColors.DangerDark,

    surfaceContainerLowest = SIPCoreColors.Card,
    surfaceContainerLow = SIPCoreColors.Card,
    surfaceContainer = SIPCoreColors.Card,
    surfaceContainerHigh = SIPCoreColors.Card,
    surfaceContainerHighest = SIPCoreColors.SurfaceMuted
)
