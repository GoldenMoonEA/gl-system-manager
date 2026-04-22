package com.globelink.sysmanager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.globelink.sysmanager.R

val MontserratFamily = FontFamily(
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold)
)

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal)
)

val LocalAccentColor = compositionLocalOf { GlBlue }

private val GlColorScheme = darkColorScheme(
    primary = GlBlue,
    onPrimary = Color.White,
    secondary = GlBlueLight,
    onSecondary = Color.White,
    background = GlBackground,
    onBackground = GlTextPrimary,
    surface = GlSurface,
    onSurface = GlTextPrimary,
    surfaceVariant = GlSurfaceVariant,
    onSurfaceVariant = GlTextSecondary,
    error = GlDanger,
    onError = Color.White
)

@Composable
fun GlTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GlColorScheme,
        content = content
    )
}
