package com.zenkit.camera.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.common.designsystem.ZenKitColors
import com.zenkit.common.designsystem.ZenKitTheme

/**
 * 相机调色板：以 ZenKit 共享色为基底，补充 tonal 层次（surfaceAlt / surfaceHigh）、
 * 柔和强调底色、危险色底、遮罩、缩略图占位与高光、发丝线等。
 * 取景界面与全屏预览固定使用 [darkCameraPalette]（相机黑场），
 * 权限引导页、设置面板与 Snackbar 跟随系统深浅色（[lightCameraPalette] / [darkCameraPalette]）。
 */
data class CameraPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceHigh: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val scrim: Color,
    val thumbPlaceholder: Color,
    val thumbHighlight: Color,
    val hairline: Color,
)

fun lightCameraPalette(): CameraPalette = CameraPalette(
    isDark = false,
    background = ZenKitColors.LightBackground,
    surface = ZenKitColors.LightSurface,
    surfaceAlt = Color(0xFFF0F1F3),
    surfaceHigh = Color(0xFFFFFFFF),
    text = ZenKitColors.LightText,
    muted = Color(0xFF8B8C90),
    accent = ZenKitColors.Accent,
    onAccent = ZenKitColors.OnAccent,
    accentSoft = Color(0xFFFFF0E1),
    onAccentSoft = Color(0xFFA44E00),
    danger = Color(0xFFD9483F),
    dangerSoft = Color(0xFFFFECEA),
    scrim = Color(0x66000000),
    thumbPlaceholder = Color(0xFFD9DADD),
    thumbHighlight = Color(0xFFECEDEF),
    hairline = Color(0x12000000),
)

fun darkCameraPalette(): CameraPalette = CameraPalette(
    isDark = true,
    // 取景黑场比 ZenKit 暗色背景更深，避免取景框边缘发灰
    background = Color(0xFF0B0B0C),
    surface = ZenKitColors.DarkSurface,
    surfaceAlt = Color(0xFF343438),
    surfaceHigh = Color(0xFF313135),
    text = ZenKitColors.DarkText,
    muted = ZenKitColors.DarkMuted,
    accent = ZenKitColors.DarkAccent,
    onAccent = ZenKitColors.OnAccent,
    accentSoft = Color(0xFF3D2A1B),
    onAccentSoft = Color(0xFFFFB26B),
    danger = Color(0xFFFF5A52),
    dangerSoft = Color(0xFF3D2523),
    scrim = Color(0x99000000),
    thumbPlaceholder = Color(0xFF2C2C30),
    thumbHighlight = Color(0xFF3B3B40),
    hairline = Color(0x1AFFFFFF),
)

/** 默认值保持深色：取景页是最常见入口，未显式提供时按相机黑场渲染。 */
val LocalCameraPalette = staticCompositionLocalOf { darkCameraPalette() }

private fun CameraPalette.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoft,
        onPrimaryContainer = onAccentSoft,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = accentSoft,
        onSecondaryContainer = onAccentSoft,
        background = background,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = surfaceAlt,
        onSurfaceVariant = muted,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHigh,
        outline = muted.copy(alpha = 0.6f),
        outlineVariant = hairline,
        error = danger,
        onError = Color.White,
        errorContainer = dangerSoft,
        onErrorContainer = danger,
    )
}

object CameraShapes {
    val Pill = RoundedCornerShape(50)
    val Tile = RoundedCornerShape(12.dp)
    val Card = RoundedCornerShape(22.dp)
    val InnerCard = RoundedCornerShape(18.dp)
    val Segment = RoundedCornerShape(14.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Circle = CircleShape
}

private val CameraTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
)

/**
 * 相机主题：默认跟随系统深浅色（权限引导页、设置面板、Snackbar 自适应），
 * 取景页与全屏预览在各自页面内固定注入深色 [darkCameraPalette]；内部仍包一层共享的 ZenKitTheme。
 */
@Composable
fun CameraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    ZenKitTheme(darkTheme = darkTheme) {
        val palette = if (darkTheme) darkCameraPalette() else lightCameraPalette()
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = CameraTypography,
        ) {
            CompositionLocalProvider(
                LocalCameraPalette provides palette,
                content = content,
            )
        }
    }
}
