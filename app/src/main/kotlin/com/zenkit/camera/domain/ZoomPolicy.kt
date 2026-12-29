package com.zenkit.camera.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/** 变焦换算与显示：CameraX 的 zoomRatio 与 linearZoom 按视野线性映射。 */
object ZoomPolicy {

    fun clamp(ratio: Float, minRatio: Float, maxRatio: Float): Float {
        val lo = sanitize(minRatio)
        val hi = maxOf(lo, sanitize(maxRatio))
        val value = if (ratio.isFinite()) ratio else lo
        return value.coerceIn(lo, hi)
    }

    fun applyPinch(baseRatio: Float, scaleFactor: Float, minRatio: Float, maxRatio: Float): Float {
        if (!scaleFactor.isFinite() || scaleFactor <= 0f) return clamp(baseRatio, minRatio, maxRatio)
        return clamp(baseRatio * scaleFactor, minRatio, maxRatio)
    }

    /** linearZoom 0..1 按视野线性映射到 zoomRatio：ratio = min * (max / min) ^ linear。 */
    fun ratioForLinear(linear: Float, minRatio: Float, maxRatio: Float): Float {
        val lo = sanitize(minRatio)
        val hi = maxOf(lo, sanitize(maxRatio))
        if (hi <= lo) return lo
        // NaN 无法被 coerceIn 夹取，直接按最小 linear 处理，避免返回 NaN 倍率
        val l = if (linear.isNaN()) 0f else linear.coerceIn(0f, 1f)
        return (lo * (hi / lo).pow(l)).coerceIn(lo, hi)
    }

    fun linearForRatio(ratio: Float, minRatio: Float, maxRatio: Float): Float {
        val lo = sanitize(minRatio)
        val hi = maxOf(lo, sanitize(maxRatio))
        if (hi <= lo) return 0f
        val r = clamp(ratio, lo, hi)
        return (ln(r / lo) / ln(hi / lo)).coerceIn(0f, 1f)
    }

    /** 缩放倍率标签：1 位小数，≥10 倍取整，如 "1.0x" / "12x"。 */
    fun formatLabel(ratio: Float): String {
        val r = sanitize(ratio)
        val rounded = r.roundToInt()
        return if (rounded >= 10) {
            "${rounded}x"
        } else {
            String.format(Locale.US, "%.1fx", r)
        }
    }

    /** 变焦快捷档位标签：整倍显示 "1x" / "2x"，非整倍（如超广角 0.6x）保留 1 位小数。 */
    fun formatChip(ratio: Float): String {
        val r = sanitize(ratio)
        val rounded = r.roundToInt()
        return if (abs(r - rounded) < 0.05f) "${rounded}x" else String.format(Locale.US, "%.1fx", r)
    }

    /** 快捷变焦档位：超广角（若可用）+ 1x + 2x + 5x（按设备最大变焦能力逐级加入）。 */
    fun presets(minRatio: Float, maxRatio: Float): List<Float> {
        val lo = sanitize(minRatio)
        val hi = maxOf(lo, sanitize(maxRatio))
        val result = mutableListOf<Float>()
        if (lo < 0.95f) result += lo
        result += 1f
        if (hi >= 2f) result += 2f
        if (hi >= 5f) result += 5f
        return result.map { clamp(it, lo, hi) }.distinct()
    }

    /** 当前倍率最接近的档位；偏差过大（> 0.15）时返回 null。 */
    fun selectedPreset(ratio: Float, presets: List<Float>): Float? =
        presets.minByOrNull { abs(it - ratio) }?.takeIf { abs(it - ratio) <= 0.15f }

    private fun sanitize(value: Float): Float = if (value.isFinite() && value > 0f) value else 1f
}
