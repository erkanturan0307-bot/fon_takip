package com.erkan.fongetiri.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EmeraldPrimary = Color(0xFF0F766E)
val EmeraldSoft = Color(0xFFECFDF5)
val NavyDark = Color(0xFF0F172A)
val BlueAccent = Color(0xFF2563EB)
val BlueSoft = Color(0xFFEFF6FF)
val SlateBg = Color(0xFFF3F6FB)
val SlateBorder = Color(0xFFE2E8F0)
val SlateMuted = Color(0xFF64748B)
val TefasGreenBg = Color(0xFFDCFCE7)
val TefasGreenText = Color(0xFF166534)
val TefasAmberBg = Color(0xFFFEF3C7)
val TefasAmberText = Color(0xFF92400E)

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = BlueAccent,
    onSecondary = Color.White,
    secondaryContainer = BlueSoft,
    onSecondaryContainer = Color(0xFF1E3A8A),
    background = SlateBg,
    onBackground = NavyDark,
    surface = Color.White,
    onSurface = NavyDark,
    surfaceVariant = Color(0xFFF8FAFC),
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder
)

@Composable
fun FonGetiriTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
