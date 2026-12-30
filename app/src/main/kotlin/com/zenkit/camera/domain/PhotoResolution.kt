package com.zenkit.camera.domain

import kotlin.math.roundToInt

/** 照片分辨率档位：标准 / 高清在保存前按长边降采样，原图保留相机输出。 */
enum class PhotoResolution(val label: String, val maxLongEdge: Int?) {
    STANDARD("标准", 1920),
    HIGH("高清", 4096),
    ORIGINAL("原图", null),
    ;

    val detail: String
        get() = maxLongEdge?.let { "长边 ≤ ${it}px" } ?: "保留相机原始分辨率"

    /** 按长边上限等比缩小，不放大；宽高非法时原样返回。 */
    fun targetSize(width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return width to height
        val cap = maxLongEdge ?: return width to height
        val longEdge = maxOf(width, height)
        if (longEdge <= cap) return width to height
        val scale = cap.toDouble() / longEdge
        val targetWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * scale).roundToInt().coerceAtLeast(1)
        return targetWidth to targetHeight
    }
}
