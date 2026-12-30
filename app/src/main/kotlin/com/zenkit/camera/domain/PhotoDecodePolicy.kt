package com.zenkit.camera.domain

/**
 * 拍照解码采样规则：按分辨率档位在解码阶段用 2 的幂次 inSampleSize 降采样，
 * 降低高像素照片（如 50MP / 108MP）先整张解码再缩放带来的内存峰值。
 * 采样后的长边仍不低于目标长边的 90%，最终尺寸由 [PhotoResolution.targetSize] 精确收敛。
 */
object PhotoDecodePolicy {

    /** 采样后长边允许略低于目标长边的下限比例（如 8160px 采样 2 倍后 4080px 仍属高清档）。 */
    private const val MIN_SAMPLED_RATIO_PERCENT = 90

    /** 采样倍率上限，避免异常输入导致无限放大采样倍率。 */
    private const val MAX_SAMPLE_SIZE = 1024

    /**
     * 返回 BitmapFactory.Options.inSampleSize（1、2、4、8…）。
     * 原图档、尺寸非法或无需降采样时返回 1；采样后的长边不低于目标长边的 90%。
     */
    fun sampleSize(sourceWidth: Int, sourceHeight: Int, maxLongEdge: Int?): Int {
        if (sourceWidth <= 0 || sourceHeight <= 0 || maxLongEdge == null || maxLongEdge <= 0) return 1
        val longEdge = maxOf(sourceWidth, sourceHeight).toLong()
        if (longEdge <= maxLongEdge) return 1
        val minSampledEdge = (maxLongEdge.toLong() * MIN_SAMPLED_RATIO_PERCENT + 99) / 100
        var sample = 1
        while (sample < MAX_SAMPLE_SIZE) {
            val next = sample * 2
            if (next > longEdge) break
            val sampledLongEdge = (longEdge + next - 1) / next
            if (sampledLongEdge < minSampledEdge) break
            sample = next
        }
        return sample
    }
}
