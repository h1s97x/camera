package com.zenkit.camera.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 曝光补偿（EV）换算：CameraX 用整数索引表示补偿档位，设备步长通常为 1/3 EV。
 * 界面把索引换算成 EV 文案与拖动档位，引擎只接收夹取后的整数索引。
 */
object ExposurePolicy {

    /** 设备无法读取补偿步长时的兜底值（常见 1/3 EV）。 */
    const val DEFAULT_STEP_EV = 1f / 3f

    /** 手指在屏幕上垂直滑动多少 dp 约等于 1 EV，用于拖动调曝光的手感换算。 */
    const val DRAG_DP_PER_EV = 200f

    fun clampIndex(index: Int, minIndex: Int, maxIndex: Int): Int {
        val lo = minOf(minIndex, maxIndex)
        val hi = maxOf(minIndex, maxIndex)
        return index.coerceIn(lo, hi)
    }

    /** 设备支持曝光补偿时索引范围至少跨 1 档（最小值与最大值不同）。 */
    fun isSupported(minIndex: Int, maxIndex: Int): Boolean = maxIndex > minIndex

    fun stepEv(rawStepEv: Float): Float = if (rawStepEv.isFinite() && rawStepEv > 0f) rawStepEv else DEFAULT_STEP_EV

    fun evForIndex(index: Int, stepEv: Float): Float = index * stepEv(stepEv)

    fun indexForEv(ev: Float, stepEv: Float, minIndex: Int, maxIndex: Int): Int {
        val step = stepEv(stepEv)
        val safeEv = if (ev.isFinite()) ev else 0f
        return clampIndex((safeEv / step).roundToInt(), minIndex, maxIndex)
    }

    /**
     * 垂直拖动换算：手指向上拖（[totalDragPx] 为负）增加曝光，向下拖降低曝光；
     * 以按下时的 [startIndex] 为基准，按整档取整并夹取到设备范围。
     */
    fun indexForDrag(
        startIndex: Int,
        totalDragPx: Float,
        dragPixelsPerEv: Float,
        stepEv: Float,
        minIndex: Int,
        maxIndex: Int,
    ): Int {
        val pxPerEv = if (dragPixelsPerEv.isFinite() && dragPixelsPerEv > 0f) {
            dragPixelsPerEv
        } else {
            DRAG_DP_PER_EV
        }
        val dragPx = if (totalDragPx.isFinite()) totalDragPx else 0f
        val startEv = evForIndex(clampIndex(startIndex, minIndex, maxIndex), stepEv)
        return indexForEv(startEv - dragPx / pxPerEv, stepEv, minIndex, maxIndex)
    }

    /** EV 标签：带正负号保留 1 位小数，如 "EV +0.7" / "EV 0.0" / "EV -1.0"。 */
    fun label(index: Int, stepEv: Float): String {
        val ev = evForIndex(index, stepEv)
        if (abs(ev) < 0.0005f) return "EV 0.0"
        val sign = if (ev > 0f) "+" else "-"
        return String.format(Locale.US, "EV %s%.1f", sign, abs(ev))
    }

    /** 当前档位在 slider 上的 0..1 位置（min 在底部 0，max 在顶部 1）；不支持时居中。 */
    fun fraction(index: Int, minIndex: Int, maxIndex: Int): Float {
        if (!isSupported(minIndex, maxIndex)) return 0.5f
        val clamped = clampIndex(index, minIndex, maxIndex)
        return (clamped - minIndex).toFloat() / (maxIndex - minIndex).toFloat()
    }
}
