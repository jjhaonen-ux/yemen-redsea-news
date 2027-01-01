package com.jjhaonen.yemennews.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.jjhaonen.yemennews.R

private val Arabic = FontFamily(
    Font(R.font.plex_arabic_regular, FontWeight.Normal),
    Font(R.font.plex_arabic_bold, FontWeight.Bold),
)

private fun typography(): Typography = Typography().run {
    copy(
        titleLarge = titleLarge.copy(fontFamily = Arabic, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = Arabic, fontWeight = FontWeight.Bold),
        titleSmall = titleSmall.copy(fontFamily = Arabic),
        bodyLarge = bodyLarge.copy(fontFamily = Arabic),
        bodyMedium = bodyMedium.copy(fontFamily = Arabic),
        bodySmall = bodySmall.copy(fontFamily = Arabic),
        labelLarge = labelLarge.copy(fontFamily = Arabic),
        labelMedium = labelMedium.copy(fontFamily = Arabic),
        labelSmall = labelSmall.copy(fontFamily = Arabic),
    )
}

private val Light = lightColorScheme(
    primary = Color(0xFF0E4D64), secondaryContainer = Color(0xFFCDE7F0), error = Color(0xFFB3261E),
    background = Color(0xFFF6F8F9), surface = Color(0xFFF6F8F9), surfaceContainerHighest = Color.White,
)
private val Dark = darkColorScheme(
    primary = Color(0xFF8FD0E8), secondaryContainer = Color(0xFF17475A),
    background = Color(0xFF101416), surface = Color(0xFF101416), surfaceContainerHighest = Color(0xFF1B2225),
)

@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // The app is Arabic only, so lay out right to left whatever the phone language is.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = typography(), content = content)
    }
}
