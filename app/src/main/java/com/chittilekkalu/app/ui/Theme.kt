package com.chittilekkalu.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PrimaryGreen = Color(0xFF0D5C46)
val PrimaryGreenLight = Color(0xFF158063)
val SurfaceBg = Color(0xFFF4F7F6)
val CardWhite = Color(0xFFFFFFFF)
val SoftGreenBg = Color(0xFFEDF9F3)
val SoftAmberBg = Color(0xFFFFF8EB)
val SoftRedBg = Color(0xFFFFF3F3)
val SoftBlueBg = Color(0xFFF0F7FF)

private val AppColorScheme = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.White,
    secondary = PrimaryGreenLight,
    onSecondary = Color.White,
    background = SurfaceBg,
    onBackground = Color(0xFF14211D),
    surface = CardWhite,
    onSurface = Color(0xFF14211D),
    surfaceVariant = Color(0xFFE7F0EC),
    onSurfaceVariant = Color(0xFF475E56)
)

@Composable
fun ChittiLekkaluTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}
