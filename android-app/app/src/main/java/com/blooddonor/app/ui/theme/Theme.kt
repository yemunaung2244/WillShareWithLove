package com.blooddonor.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CrimsonPrimary = Color(0xFFC81E3A)
val CrimsonDark = Color(0xFF9B122B)
val CrimsonSoft = Color(0xFFFFE4E9)
val SurfaceCanvas = Color(0xFFF7F8FA)
val CardWhite = Color(0xFFFFFFFF)
val BorderSubtle = Color(0xFFE8ECF2)
val TextPrimary = Color(0xFF111827)
val TextSecondary = Color(0xFF6B7280)

val BrandAccentOptions = listOf(
    "ကြက်သွေးရောင် (မူလ)" to 0xFFC81E3A,
    "ဆေးရုံအပြာရောင်" to 0xFF1D4ED8,
    "မြစိမ်းရောင်" to 0xFF047857,
    "ခရမ်းရင့်ရောင်" to 0xFF6D28D9
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = TextPrimary
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextSecondary
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun BloodDonorTheme(
    accentColorHex: Long = 0xFFC81E3A,
    content: @Composable () -> Unit
) {
    val primary = Color(accentColorHex)
    val colorScheme = lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primary.copy(alpha = 0.12f),
        onPrimaryContainer = primary,
        secondary = Color(0xFF1E293B),
        onSecondary = Color.White,
        background = SurfaceCanvas,
        onBackground = TextPrimary,
        surface = CardWhite,
        onSurface = TextPrimary,
        surfaceVariant = Color(0xFFF1F5F9),
        onSurfaceVariant = TextSecondary,
        outline = BorderSubtle,
        error = Color(0xFFDC2626)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
