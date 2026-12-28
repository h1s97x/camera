package com.zenkit.camera.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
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

/** 相机自己的深色调色板：取景界面固定深色，基于 ZenKit 共享暗色再补充录制红、遮罩等。 */
data class CameraPalette(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val onAccentSoft: Color,
    val danger: Color,
    val scrim: Color,
    val hairline: Color,
)

fun darkCameraPalette(): CameraPalette = CameraPalette(
    background = Color(0xFF0B0B0C),
    surface = ZenKitColors.DarkSurface,
    surfaceAlt = Color(0xFF343438),
    text = ZenKitColors.DarkText,
    muted = ZenKitColors.DarkMuted,
    accent = ZenKitColors.DarkAccent,
    onAccent = ZenKitColors.OnAccent,
    accentSoft = Color(0xFF3D2A1B),
    onAccentSoft = Color(0xFFFFB26B),
    danger = Color(0xFFFF4D4F),
    scrim = Color(0x99000000),
    hairline = Color(0x1AFFFFFF),
)

val LocalCameraPalette = staticCompositionLocalOf { darkCameraPalette() }

object CameraShapes {
    val Pill = RoundedCornerShape(50)
    val Card = RoundedCornerShape(18.dp)
    val Segment = RoundedCornerShape(12.dp)
    val Sheet = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val Circle = CircleShape
}

private val CameraTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
)

/** 相机主题：取景界面固定深色，内部仍包一层共享的 ZenKitTheme 以复用色板。 */
@Composable
fun CameraTheme(content: @Composable () -> Unit) {
    ZenKitTheme(darkTheme = true) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = CameraTypography,
        ) {
            CompositionLocalProvider(
                LocalCameraPalette provides darkCameraPalette(),
                content = content,
            )
        }
    }
}
