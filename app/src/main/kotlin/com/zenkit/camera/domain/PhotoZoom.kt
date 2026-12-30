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

/** 照片预览缩放规则：倍率夹取 1x–4x、平移限制在放大后的可视范围内、双击切换 2.5x、支持 90° 旋转。 */
object PhotoZoomPolicy {

    const val MIN_SCALE = 1f
    const val MAX_SCALE = 4f
    const val DOUBLE_TAP_SCALE = 2.5f
    const val ROTATION_STEP_DEGREES = 90
    const val QUARTER_TURNS = 4

    fun clampScale(scale: Float): Float =
        if (!scale.isFinite()) MIN_SCALE else scale.coerceIn(MIN_SCALE, MAX_SCALE)

    /** 预览旋转档位（0–3，每档 90°），对负数或超过一圈的值取模归一。 */
    fun nextRotation(turns: Int): Int = ((turns % QUARTER_TURNS) + QUARTER_TURNS) % QUARTER_TURNS

    /** 预览旋转角度（0 / 90 / 180 / 270）。 */
    fun rotationDegrees(turns: Int): Int = nextRotation(turns) * ROTATION_STEP_DEGREES

    /** 是否旋转了奇数个 90°（宽高互换，需要补偿 Fit 缩放以完整显示）。 */
    fun isQuarterTurn(turns: Int): Boolean = nextRotation(turns) % 2 == 1

    /**
     * 以给定偏移替换当前平移量，并按倍率与视图尺寸夹取到放大后的可视范围；
     * 用于惯性滑动逐帧更新，非有限的偏移 / 尺寸按 0 处理。
     */
    fun clampOffset(
        current: PhotoZoom,
        offsetX: Float,
        offsetY: Float,
        viewWidth: Float,
        viewHeight: Float,
    ): PhotoZoom {
        val scale = clampScale(current.scale)
        val (clampedX, clampedY) = clampOffsets(offsetX, offsetY, scale, viewWidth, viewHeight)
        return PhotoZoom(scale = scale, offsetX = clampedX, offsetY = clampedY)
    }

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
        // 当前状态里的非有限偏移同样按 0 处理，防止一次异常值让后续手势一直失效
        val baseX = if (current.offsetX.isFinite()) current.offsetX else 0f
        val baseY = if (current.offsetY.isFinite()) current.offsetY else 0f
        val rawX = baseX + (if (panX.isFinite()) panX else 0f)
        val rawY = baseY + (if (panY.isFinite()) panY else 0f)
        val (clampedX, clampedY) = clampOffsets(rawX, rawY, nextScale, viewWidth, viewHeight)
        return PhotoZoom(
            scale = nextScale,
            offsetX = clampedX,
            offsetY = clampedY,
        )
    }

    /** 平移量夹取：视图尺寸非法（0 / 负数 / 非有限值）时按 0 处理，避免边界变成 NaN。 */
    private fun clampOffsets(
        offsetX: Float,
        offsetY: Float,
        scale: Float,
        viewWidth: Float,
        viewHeight: Float,
    ): Pair<Float, Float> {
        val width = if (viewWidth.isFinite() && viewWidth > 0f) viewWidth else 0f
        val height = if (viewHeight.isFinite() && viewHeight > 0f) viewHeight else 0f
        val maxX = max(0f, width * (scale - 1f) / 2f)
        val maxY = max(0f, height * (scale - 1f) / 2f)
        val rawX = if (offsetX.isFinite()) offsetX else 0f
        val rawY = if (offsetY.isFinite()) offsetY else 0f
        // 归一化 -0.0f，避免倍率回到 1x 时偏移保留负零
        val clampedX = rawX.coerceIn(-maxX, maxX).let { if (it == 0f) 0f else it }
        val clampedY = rawY.coerceIn(-maxY, maxY).let { if (it == 0f) 0f else it }
        return clampedX to clampedY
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
