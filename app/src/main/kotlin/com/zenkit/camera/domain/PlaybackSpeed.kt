package com.zenkit.camera.domain

import kotlin.math.abs

/** 视频预览播放倍速：1x / 1.5x / 2x，按固定顺序循环切换。 */
object PlaybackSpeed {

    val OPTIONS: List<Float> = listOf(1f, 1.5f, 2f)

    const val DEFAULT: Float = 1f

    /** 返回下一个倍速档位；未知倍速从默认档的下一个开始。 */
    fun next(current: Float): Float {
        val index = OPTIONS.indexOfFirst { abs(it - current) < 0.01f }
        return if (index < 0) OPTIONS.first() else OPTIONS[(index + 1) % OPTIONS.size]
    }

    /** 倍速标签：1x / 1.5x / 2x，非法值按默认 1x 显示。 */
    fun label(speed: Float): String = when {
        !speed.isFinite() -> "1x"
        speed >= 1.95f -> "2x"
        speed >= 1.25f -> "1.5x"
        else -> "1x"
    }

    /** 把任意倍速归一到最近的合法档位，避免界面出现不支持的倍速。 */
    fun normalize(speed: Float): Float =
        OPTIONS.minByOrNull { abs(it - speed) } ?: DEFAULT
}
