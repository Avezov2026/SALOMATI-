package com.sakhovat.pharmacy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ─── Цвета SALOMATI ───────────────────────────────────────────
val SalomatiGreen       = Color(0xFF2DBE6C)
val SalomatiGreenDark   = Color(0xFF1A7A42)
val SalomatiGreenLight  = Color(0xFF4DD68C)
val SalomatiBg          = Color(0xFF0D0D0D)
val SalomatiSurface     = Color(0xFF1A1A1A)
val SalomatiCard        = Color(0xFF242424)
val SalomatiCardAlt     = Color(0xFF1E2922)
val SalomatiTextPrimary = Color(0xFFFFFFFF)
val SalomatiTextSecond  = Color(0xFF9E9E9E)
val SalomatiError       = Color(0xFFCF6679)
val SalomatiDivider     = Color(0xFF2A2A2A)

private val DarkColorScheme = darkColorScheme(
    primary          = SalomatiGreen,
    onPrimary        = Color.Black,
    primaryContainer = SalomatiGreenDark,
    onPrimaryContainer = Color.White,
    secondary        = SalomatiGreenLight,
    onSecondary      = Color.Black,
    background       = SalomatiBg,
    onBackground     = SalomatiTextPrimary,
    surface          = SalomatiSurface,
    onSurface        = SalomatiTextPrimary,
    surfaceVariant   = SalomatiCard,
    onSurfaceVariant = SalomatiTextSecond,
    error            = SalomatiError,
    onError          = Color.White,
    outline          = SalomatiDivider
)

@Composable
fun SalomatiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}

// Оставляем старую тему для совместимости
@Composable
fun SakhovatTheme(content: @Composable () -> Unit) {
    SalomatiTheme(content = content)
}
