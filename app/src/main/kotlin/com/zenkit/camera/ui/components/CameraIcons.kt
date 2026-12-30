package com.zenkit.camera.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 手写矢量图标（24dp 视口，1.9 描边 / 纯填充两种风格）。
 * 不依赖 material-icons 扩展包，保持依赖精简；着色统一走 Icon(tint = ...)。
 */
object CameraIcons {

    private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    private fun fillIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathBuilder = block,
            )
        }.build()

    val Back: ImageVector by lazy {
        strokeIcon("Back") {
            moveTo(15f, 5f)
            lineTo(8f, 12f)
            lineTo(15f, 19f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            moveTo(5f, 12.5f)
            lineTo(10f, 17.5f)
            lineTo(19f, 7f)
        }
    }

    val ChevronLeft: ImageVector by lazy {
        strokeIcon("ChevronLeft") {
            moveTo(15f, 5f)
            lineTo(8f, 12f)
            lineTo(15f, 19f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            moveTo(9f, 5f)
            lineTo(16f, 12f)
            lineTo(9f, 19f)
        }
    }

    /** 闪光灯开启：实心闪电。 */
    val FlashOn: ImageVector by lazy {
        fillIcon("FlashOn") {
            moveTo(13f, 2f)
            lineTo(5f, 13.5f)
            lineTo(11f, 13.5f)
            lineTo(10f, 22f)
            lineTo(19f, 10.5f)
            lineTo(13f, 10.5f)
            close()
        }
    }

    /** 闪光灯关闭：空心闪电 + 斜杠。 */
    val FlashOff: ImageVector by lazy {
        strokeIcon("FlashOff") {
            moveTo(13f, 3f)
            lineTo(6.5f, 13f)
            lineTo(11.5f, 13f)
            lineTo(10.5f, 21f)
            lineTo(17.5f, 11f)
            lineTo(12.5f, 11f)
            close()
            moveTo(4f, 4f)
            lineTo(20f, 20f)
        }
    }

    /** 自动闪光：空心闪电 + 字母 A。 */
    val FlashAuto: ImageVector by lazy {
        strokeIcon("FlashAuto") {
            moveTo(12f, 3f)
            lineTo(5.5f, 13f)
            lineTo(10.5f, 13f)
            lineTo(9.5f, 21f)
            lineTo(16f, 11.5f)
            lineTo(11.5f, 11.5f)
            close()
            moveTo(16.5f, 21f)
            lineTo(19.2f, 13.5f)
            lineTo(22f, 21f)
            moveTo(17.3f, 18.6f)
            lineTo(21.1f, 18.6f)
        }
    }

    /** 设置：两行滑杆。 */
    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            moveTo(3.5f, 7f)
            lineTo(5.5f, 7f)
            moveTo(10.5f, 7f)
            lineTo(20.5f, 7f)
            moveTo(8f, 4.5f)
            curveTo(9.4f, 4.5f, 10.5f, 5.6f, 10.5f, 7f)
            curveTo(10.5f, 8.4f, 9.4f, 9.5f, 8f, 9.5f)
            curveTo(6.6f, 9.5f, 5.5f, 8.4f, 5.5f, 7f)
            curveTo(5.5f, 5.6f, 6.6f, 4.5f, 8f, 4.5f)
            close()
            moveTo(3.5f, 17f)
            lineTo(13.5f, 17f)
            moveTo(18.5f, 17f)
            lineTo(20.5f, 17f)
            moveTo(16f, 14.5f)
            curveTo(17.4f, 14.5f, 18.5f, 15.6f, 18.5f, 17f)
            curveTo(18.5f, 18.4f, 17.4f, 19.5f, 16f, 19.5f)
            curveTo(14.6f, 19.5f, 13.5f, 18.4f, 13.5f, 17f)
            curveTo(13.5f, 15.6f, 14.6f, 14.5f, 16f, 14.5f)
            close()
        }
    }

    /** 切换前后摄：上下两道环形箭头。 */
    val SwitchCamera: ImageVector by lazy {
        strokeIcon("SwitchCamera") {
            moveTo(4.5f, 9.5f)
            curveTo(5.2f, 6.2f, 8.2f, 4f, 12f, 4f)
            curveTo(15.5f, 4f, 18.5f, 5.8f, 20f, 8.8f)
            moveTo(20.2f, 4.2f)
            lineTo(20.2f, 8.8f)
            lineTo(15.6f, 8.8f)
            moveTo(19.5f, 14.5f)
            curveTo(18.8f, 17.8f, 15.8f, 20f, 12f, 20f)
            curveTo(8.5f, 20f, 5.5f, 18.2f, 4f, 15.2f)
            moveTo(3.8f, 19.8f)
            lineTo(3.8f, 15.2f)
            lineTo(8.4f, 15.2f)
        }
    }

    val Grid: ImageVector by lazy {
        strokeIcon("Grid") {
            moveTo(4f, 4f)
            lineTo(20f, 4f)
            lineTo(20f, 20f)
            lineTo(4f, 20f)
            close()
            moveTo(9.33f, 4f)
            lineTo(9.33f, 20f)
            moveTo(14.67f, 4f)
            lineTo(14.67f, 20f)
            moveTo(4f, 9.33f)
            lineTo(20f, 9.33f)
            moveTo(4f, 14.67f)
            lineTo(20f, 14.67f)
        }
    }

    /** 照片画幅比例：四角取景框 + 中心画幅框。 */
    val AspectRatio: ImageVector by lazy {
        strokeIcon("AspectRatio") {
            moveTo(4f, 8f)
            lineTo(4f, 4f)
            lineTo(8f, 4f)
            moveTo(16f, 4f)
            lineTo(20f, 4f)
            lineTo(20f, 8f)
            moveTo(20f, 16f)
            lineTo(20f, 20f)
            lineTo(16f, 20f)
            moveTo(8f, 20f)
            lineTo(4f, 20f)
            lineTo(4f, 16f)
            moveTo(8f, 9f)
            lineTo(16f, 9f)
            lineTo(16f, 15f)
            lineTo(8f, 15f)
            close()
        }
    }

    val Pause: ImageVector by lazy {
        fillIcon("Pause") {
            moveTo(6.5f, 5f)
            lineTo(10f, 5f)
            lineTo(10f, 19f)
            lineTo(6.5f, 19f)
            close()
            moveTo(14f, 5f)
            lineTo(17.5f, 5f)
            lineTo(17.5f, 19f)
            lineTo(14f, 19f)
            close()
        }
    }

    val Play: ImageVector by lazy {
        fillIcon("Play") {
            moveTo(8f, 5.2f)
            lineTo(19f, 12f)
            lineTo(8f, 18.8f)
            close()
        }
    }

    /** 音量开启：喇叭 + 两道声波。 */
    val VolumeOn: ImageVector by lazy {
        strokeIcon("VolumeOn") {
            moveTo(4f, 9.5f)
            lineTo(7.5f, 9.5f)
            lineTo(12f, 5.5f)
            lineTo(12f, 18.5f)
            lineTo(7.5f, 14.5f)
            lineTo(4f, 14.5f)
            close()
            moveTo(15.2f, 9.2f)
            curveTo(16.6f, 10.4f, 16.6f, 13.6f, 15.2f, 14.8f)
            moveTo(17.6f, 7f)
            curveTo(20.2f, 9.6f, 20.2f, 14.4f, 17.6f, 17f)
        }
    }

    /** 静音：喇叭 + 叉号。 */
    val VolumeOff: ImageVector by lazy {
        strokeIcon("VolumeOff") {
            moveTo(4f, 9.5f)
            lineTo(7.5f, 9.5f)
            lineTo(12f, 5.5f)
            lineTo(12f, 18.5f)
            lineTo(7.5f, 14.5f)
            lineTo(4f, 14.5f)
            close()
            moveTo(15.5f, 9.5f)
            lineTo(20.5f, 14.5f)
            moveTo(20.5f, 9.5f)
            lineTo(15.5f, 14.5f)
        }
    }

    /** 分享：从托盘向上箭头。 */
    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            moveTo(12f, 15f)
            lineTo(12f, 4f)
            moveTo(8f, 8f)
            lineTo(12f, 4f)
            lineTo(16f, 8f)
            moveTo(6f, 12f)
            lineTo(6f, 19f)
            lineTo(18f, 19f)
            lineTo(18f, 12f)
        }
    }

    /** 旋转：顺时针弧形箭头。 */
    val Rotate: ImageVector by lazy {
        strokeIcon("Rotate") {
            moveTo(19.5f, 12f)
            curveTo(19.5f, 7.9f, 16.1f, 4.5f, 12f, 4.5f)
            curveTo(8.8f, 4.5f, 6f, 6.5f, 4.8f, 9.4f)
            moveTo(16.5f, 4.8f)
            lineTo(19.5f, 5f)
            lineTo(19.3f, 8f)
        }
    }

    /** 删除：垃圾桶。 */
    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            moveTo(4f, 7f)
            lineTo(20f, 7f)
            moveTo(9f, 7f)
            lineTo(9f, 4.5f)
            lineTo(15f, 4.5f)
            lineTo(15f, 7f)
            moveTo(6.5f, 7f)
            lineTo(7.4f, 19.5f)
            lineTo(16.6f, 19.5f)
            lineTo(17.5f, 7f)
            moveTo(10f, 10.5f)
            lineTo(10f, 16.5f)
            moveTo(14f, 10.5f)
            lineTo(14f, 16.5f)
        }
    }

    val Camera: ImageVector by lazy {
        strokeIcon("Camera") {
            moveTo(3.5f, 8.5f)
            lineTo(3.5f, 18f)
            curveTo(3.5f, 19.4f, 4.6f, 20.5f, 6f, 20.5f)
            lineTo(18f, 20.5f)
            curveTo(19.4f, 20.5f, 20.5f, 19.4f, 20.5f, 18f)
            lineTo(20.5f, 8.5f)
            curveTo(20.5f, 7.1f, 19.4f, 6f, 18f, 6f)
            lineTo(16.5f, 6f)
            lineTo(15.2f, 4f)
            lineTo(8.8f, 4f)
            lineTo(7.5f, 6f)
            lineTo(6f, 6f)
            curveTo(4.6f, 6f, 3.5f, 7.1f, 3.5f, 8.5f)
            close()
            moveTo(12f, 9.6f)
            curveTo(13.9f, 9.6f, 15.4f, 11.1f, 15.4f, 13f)
            curveTo(15.4f, 14.9f, 13.9f, 16.4f, 12f, 16.4f)
            curveTo(10.1f, 16.4f, 8.6f, 14.9f, 8.6f, 13f)
            curveTo(8.6f, 11.1f, 10.1f, 9.6f, 12f, 9.6f)
            close()
        }
    }
}
