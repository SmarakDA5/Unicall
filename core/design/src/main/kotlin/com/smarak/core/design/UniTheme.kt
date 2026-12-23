package com.smarak.core.design

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarak.core.common.EcoAccentColor

@Immutable
data class UniColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val LocalUniColors = staticCompositionLocalOf {
    UniColors(
        isDark = true,
        background = Color(0xFF050507),
        card = Color(0xFF111318),
        cardElevated = Color(0xFF181C24),
        border = Color(0xFF262B36),
        accent = Color(0xFF3B82F6),
        accentSoft = Color(0x283B82F6),
        textPrimary = Color(0xFFF5F7FA),
        textSecondary = Color(0xFF98A2B3),
        success = Color(0xFF10B981),
        warning = Color(0xFFF59E0B),
        danger = Color(0xFFEF4444),
    )
}

object UniMotion {
    fun <T> bouncySpring(speedMultiplier: Float = 1f) = spring<T>(
        dampingRatio = 0.72f,
        stiffness = (360f * speedMultiplier.coerceIn(0.5f, 1.8f)),
    )

    fun <T> crispSpring(speedMultiplier: Float = 1f) = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = (460f * speedMultiplier.coerceIn(0.5f, 1.8f)),
    )

    fun <T> smoothTween(baseMs: Int = 260, speedMultiplier: Float = 1f) = tween<T>(
        durationMillis = (baseMs / speedMultiplier.coerceIn(0.5f, 1.8f)).toInt().coerceAtLeast(100),
    )
}

private val UniTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

private val UniShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun UniTheme(
    darkTheme: Boolean = true,
    followSystem: Boolean = false,
    accentId: String = EcoAccentColor.ORIGIN_BLUE.id,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = if (followSystem) systemDark else darkTheme
    val context = LocalContext.current

    val accentColor = Color(
        (EcoAccentColor.entries.firstOrNull { it.id == accentId } ?: EcoAccentColor.ORIGIN_BLUE).hex,
    )

    val uniColors = if (effectiveDark) {
        UniColors(
            isDark = true,
            background = Color(0xFF050507),
            card = Color(0xFF111318),
            cardElevated = Color(0xFF181C24),
            border = Color(0xFF252A36),
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = 0.16f),
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFF98A2B3),
            success = Color(0xFF10B981),
            warning = Color(0xFFF59E0B),
            danger = Color(0xFFEF4444),
        )
    } else {
        UniColors(
            isDark = false,
            background = Color(0xFFF3F5F9),
            card = Color(0xFFFFFFFF),
            cardElevated = Color(0xFFEAEEF5),
            border = Color(0xFFDFE5F0),
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = 0.13f),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF5B6475),
            success = Color(0xFF059669),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
        )
    }

    val colorScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (effectiveDark) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            background = uniColors.background,
            onBackground = uniColors.textPrimary,
            surface = uniColors.card,
            onSurface = uniColors.textPrimary,
            surfaceVariant = uniColors.cardElevated,
            onSurfaceVariant = uniColors.textSecondary,
            outline = uniColors.border,
            error = uniColors.danger,
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            background = uniColors.background,
            onBackground = uniColors.textPrimary,
            surface = uniColors.card,
            onSurface = uniColors.textPrimary,
            surfaceVariant = uniColors.cardElevated,
            onSurfaceVariant = uniColors.textSecondary,
            outline = uniColors.border,
            error = uniColors.danger,
        )
    }

    CompositionLocalProvider(LocalUniColors provides uniColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UniTypography,
            shapes = UniShapes,
            content = content,
        )
    }
}

object UniDesign {
    val colors: UniColors
        @Composable get() = LocalUniColors.current
}
