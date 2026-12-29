package com.zenkit.camera.domain

import kotlin.math.max

/** 照片全屏预览的缩放与平移状态：scale 为倍率，offset 为相对中心的像素偏移。 */
data class PhotoZoom(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    val isZoomed: Boolean get() = scale > 1.001f
}

/** 照片预览缩放规则：倍率夹取 1x–4x、平移限制在放大后的可视范围内、双击切换 2.5x。 */
object PhotoZoomPolicy {

    const val MIN_SCALE = 1f
    const val MAX_SCALE = 4f
    const val DOUBLE_TAP_SCALE = 2.5f

    fun clampScale(scale: Float): Float =
        if (!scale.isFinite()) MIN_SCALE else scale.coerceIn(MIN_SCALE, MAX_SCALE)

    /** 应用一次双指缩放与拖动：非法增量按 0 / 1 处理，平移超出边界时夹取到边缘。 */
    fun transform(
        current: PhotoZoom,
        zoomDelta: Float,
        panX: Float,
        panY: Float,
        viewWidth: Float,
        viewHeight: Float,
    ): PhotoZoom {
        val safeZoom = if (zoomDelta.isFinite()) zoomDelta else 1f
        val nextScale = clampScale(current.scale * safeZoom)
        // 视图尺寸非法（0 / 负数 / 非有限值）时按 0 处理，避免平移边界变成 NaN
        val width = if (viewWidth.isFinite() && viewWidth > 0f) viewWidth else 0f
        val height = if (viewHeight.isFinite() && viewHeight > 0f) viewHeight else 0f
        val maxX = max(0f, width * (nextScale - 1f) / 2f)
        val maxY = max(0f, height * (nextScale - 1f) / 2f)
        // 当前状态里的非有限偏移同样按 0 处理，防止一次异常值让后续手势一直失效
        val baseX = if (current.offsetX.isFinite()) current.offsetX else 0f
        val baseY = if (current.offsetY.isFinite()) current.offsetY else 0f
        val rawX = baseX + (if (panX.isFinite()) panX else 0f)
        val rawY = baseY + (if (panY.isFinite()) panY else 0f)
        // 归一化 -0.0f，避免倍率回到 1x 时偏移保留负零
        val clampedX = rawX.coerceIn(-maxX, maxX).let { if (it == 0f) 0f else it }
        val clampedY = rawY.coerceIn(-maxY, maxY).let { if (it == 0f) 0f else it }
        return PhotoZoom(
            scale = nextScale,
            offsetX = clampedX,
            offsetY = clampedY,
        )
    }

    /**
     * 双击切换：未放大时放大到 [DOUBLE_TAP_SCALE]；给出有效的点击坐标与视图尺寸时以点击点为中心放大，
     * 点击点保持在原屏幕位置，平移夹取在放大后的可视范围内；已放大时恢复 1x。
     */
    fun toggle(
        current: PhotoZoom,
        tapX: Float = Float.NaN,
        tapY: Float = Float.NaN,
        viewWidth: Float = 0f,
        viewHeight: Float = 0f,
    ): PhotoZoom {
        if (current.isZoomed) return PhotoZoom()
        val scale = DOUBLE_TAP_SCALE
        val hasPoint = tapX.isFinite() && tapY.isFinite() &&
            viewWidth.isFinite() && viewHeight.isFinite() &&
            viewWidth > 0f && viewHeight > 0f
        if (!hasPoint) return PhotoZoom(scale = scale)
        val maxX = viewWidth * (scale - 1f) / 2f
        val maxY = viewHeight * (scale - 1f) / 2f
        val offsetX = (-(scale - 1f) * (tapX - viewWidth / 2f))
            .coerceIn(-maxX, maxX)
            .let { if (it == 0f) 0f else it }
        val offsetY = (-(scale - 1f) * (tapY - viewHeight / 2f))
            .coerceIn(-maxY, maxY)
            .let { if (it == 0f) 0f else it }
        return PhotoZoom(scale = scale, offsetX = offsetX, offsetY = offsetY)
    }
}
