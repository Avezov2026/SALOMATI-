package com.sakhovat.pharmacy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ─── Палитра SALOMATI ───────────────────────────────────────────
 * Светлая тема — «медицинская»: воздушный фон, белые карточки,
 * глубокий изумрудный акцент (хороший контраст на белом).
 * Тёмная тема — премиальная: графитово-зелёный фон, яркий акцент.
 */
@Immutable
data class SalomatiPalette(
    val brand: Color,
    val brandDark: Color,
    val brandLight: Color,
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardAlt: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val error: Color,
    val divider: Color,
    val onBrand: Color,
    val isDark: Boolean
)

val LightSalomatiPalette = SalomatiPalette(
    brand        = Color(0xFF0C8F5F),
    brandDark    = Color(0xFF076B46),
    brandLight   = Color(0xFF34C98A),
    background   = Color(0xFFF5F8F6),
    surface      = Color(0xFFFFFFFF),
    card         = Color(0xFFFFFFFF),
    cardAlt      = Color(0xFFE7F4EC),
    textPrimary  = Color(0xFF0B1B14),
    textSecondary= Color(0xFF66756E),
    error        = Color(0xFFD64545),
    divider      = Color(0xFFE3EBE6),
    onBrand      = Color(0xFFFFFFFF),
    isDark       = false
)

val DarkSalomatiPalette = SalomatiPalette(
    brand        = Color(0xFF2DBE6C),
    brandDark    = Color(0xFF167A45),
    brandLight   = Color(0xFF4DD68C),
    background   = Color(0xFF0A0F0C),
    surface      = Color(0xFF121915),
    card         = Color(0xFF17201B),
    cardAlt      = Color(0xFF1E2C24),
    textPrimary  = Color(0xFFF1F6F3),
    textSecondary= Color(0xFF98A6A0),
    error        = Color(0xFFFF6B6B),
    divider      = Color(0xFF25302A),
    onBrand      = Color(0xFFFFFFFF),
    isDark       = true
)

val LocalSalomatiPalette = staticCompositionLocalOf { LightSalomatiPalette }

// ─── Цветовые токены (совместимы со старым кодом) ────────────────

val SalomatiGreen: Color
    @Composable get() = LocalSalomatiPalette.current.brand

val SalomatiGreenDark: Color
    @Composable get() = LocalSalomatiPalette.current.brandDark

val SalomatiGreenLight: Color
    @Composable get() = LocalSalomatiPalette.current.brandLight

val SalomatiBg: Color
    @Composable get() = LocalSalomatiPalette.current.background

val SalomatiSurface: Color
    @Composable get() = LocalSalomatiPalette.current.surface

val SalomatiCard: Color
    @Composable get() = LocalSalomatiPalette.current.card

val SalomatiCardAlt: Color
    @Composable get() = LocalSalomatiPalette.current.cardAlt

val SalomatiTextPrimary: Color
    @Composable get() = LocalSalomatiPalette.current.textPrimary

val SalomatiTextSecond: Color
    @Composable get() = LocalSalomatiPalette.current.textSecondary

val SalomatiDivider: Color
    @Composable get() = LocalSalomatiPalette.current.divider

val SalomatiError: Color
    @Composable get() = LocalSalomatiPalette.current.error

val SalomatiOnBrand: Color
    @Composable get() = LocalSalomatiPalette.current.onBrand

// ─── Типографика ─────────────────────────────────────────────────

private val SalomatiTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 54.sp, letterSpacing = (-1).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp)
)

// ─── Скругления ──────────────────────────────────────────────────

private val SalomatiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// ─── Схема Material3 из палитры ──────────────────────────────────

private fun SalomatiPalette.toColorScheme() = if (isDark) {
    darkColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = cardAlt,
        onPrimaryContainer = brandLight,
        secondary = brandLight,
        onSecondary = Color(0xFF06281A),
        secondaryContainer = cardAlt,
        onSecondaryContainer = textPrimary,
        tertiary = brandLight,
        onTertiary = Color(0xFF06281A),
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = card,
        onSurfaceVariant = textSecondary,
        error = error,
        onError = Color.White,
        outline = divider,
        outlineVariant = divider,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = brandDark
    )
} else {
    lightColorScheme(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = cardAlt,
        onPrimaryContainer = brandDark,
        secondary = brandDark,
        onSecondary = onBrand,
        secondaryContainer = cardAlt,
        onSecondaryContainer = brandDark,
        tertiary = brandLight,
        onTertiary = Color(0xFF042617),
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = card,
        onSurfaceVariant = textSecondary,
        error = error,
        onError = Color.White,
        outline = divider,
        outlineVariant = divider,
        inverseSurface = textPrimary,
        inverseOnSurface = surface,
        inversePrimary = brandLight
    )
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun SalomatiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = if (darkTheme) DarkSalomatiPalette else LightSalomatiPalette

    CompositionLocalProvider(LocalSalomatiPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = SalomatiTypography,
            shapes = SalomatiShapes,
            content = content
        )
    }
}

// Оставляем старую тему для совместимости
@Composable
fun SakhovatTheme(content: @Composable () -> Unit) {
    SalomatiTheme(content = content)
}
