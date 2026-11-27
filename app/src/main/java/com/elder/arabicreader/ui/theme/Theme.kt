package com.elder.arabicreader.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// 适老配色：高对比度
object AppColors {
    val Primary = Color(0xFF1565C0)
    val Background = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFF212121)
    val TextSecondary = Color(0xFF616161)
    val CardBackground = Color(0xFFF5F7FA)
    val Surface = Color(0xFFE3F2FD)
    val Border = Color(0xFF90A4AE)
    val Success = Color(0xFF2E7D32)
    val Warning = Color(0xFFE65100)
}

val ColorScheme = lightColorScheme(
    primary = AppColors.Primary,
    background = AppColors.Background,
    surface = AppColors.Surface,
    onPrimary = Color.White,
    onBackground = AppColors.TextPrimary,
    onSurface = AppColors.TextPrimary,
)

// 大字体排版 —— 老人专用
val AppTypography = Typography(
    displayLarge = TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary),
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary),
    bodyLarge = TextStyle(fontSize = 20.sp, color = AppColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 18.sp, color = AppColors.TextPrimary),
    labelLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
)
