package com.sipcore.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import com.sipcore.mobile.SIPCoreDimens

private val SIPCoreShapes = Shapes(
    small = RoundedCornerShape(SIPCoreDimens.SmallRadius),
    medium = RoundedCornerShape(SIPCoreDimens.CardRadius),
    large = RoundedCornerShape(SIPCoreDimens.SheetRadius)
)

/*
 * SIPCore is a light-only design: its screens use fixed light surfaces and
 * brand blues, so the theme always uses the brand scheme. System dark mode and
 * Android 12+ wallpaper colors are ignored on purpose, otherwise Material
 * components would pick colors that clash with the SIPCore screens.
 *
 * The parameters are kept so existing calls such as
 * SIPCoreTheme(darkTheme = ...) still compile.
 */
@Composable
fun SIPCoreTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SIPCoreLightColorScheme,
        typography = Typography,
        shapes = SIPCoreShapes,
        content = content
    )
}
