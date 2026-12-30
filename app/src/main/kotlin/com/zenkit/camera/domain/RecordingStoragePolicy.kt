package com.zenkit.camera.domain

/**
 * 录像前存储空间检查：按录像画质要求最低可用空间，不足时在开录前拦截并提示清理，
 * 避免录到一半因空间耗尽中断而丢失素材。
 */
object RecordingStoragePolicy {

    private const val MB = 1024L * 1024L

    /** 剩余可录时长展示上限（99:59:59），避免可用空间极大时显示过长数字。 */
    private const val MAX_REMAINING_SECONDS = 99L * 3600L + 59L * 60L + 59L

    /** 各分辨率开录前要求的最小可用空间（约 1–2 分钟录制量并留出保存余量）；高码率按 1.25 倍估算。 */
    fun minFreeBytes(quality: VideoQuality, bitrate: VideoBitrate = VideoBitrate.AUTO): Long {
        val base = when (quality) {
            VideoQuality.HD_720P -> 100L * MB
            VideoQuality.FHD_1080P -> 200L * MB
            VideoQuality.UHD_4K -> 400L * MB
        }
        return scaleForBitrate(base, quality, bitrate)
    }

    /** 可用空间不足以开始指定分辨率与码率录像时返回 false。 */
    fun canStartRecording(
        freeBytes: Long,
        quality: VideoQuality,
        bitrate: VideoBitrate = VideoBitrate.AUTO,
    ): Boolean = freeBytes >= minFreeBytes(quality, bitrate)

    /** 空间不足时展示给用户的提示文案，包含分辨率、码率档位与所需最小空间。 */
    fun shortageMessage(quality: VideoQuality, bitrate: VideoBitrate = VideoBitrate.AUTO): String {
        val bitrateLabel = if (bitrate == VideoBitrate.AUTO) "" else " ${bitrate.label}码率"
        return "存储空间不足，${quality.label}$bitrateLabel 录像至少需要 " +
            "${minFreeBytes(quality, bitrate) / MB} MB 可用空间，请清理后再试"
    }

    /** 各分辨率估算录制占用速率（字节/秒）：720P≈1 MB/s、1080P≈2 MB/s、4K≈6 MB/s；高码率按 1.25 倍估算。 */
    fun estimatedBytesPerSecond(quality: VideoQuality, bitrate: VideoBitrate = VideoBitrate.AUTO): Long {
        val base = when (quality) {
            VideoQuality.HD_720P -> 1L * MB
            VideoQuality.FHD_1080P -> 2L * MB
            VideoQuality.UHD_4K -> 6L * MB
        }
        return scaleForBitrate(base, quality, bitrate)
    }

    /** 按当前可用空间、分辨率与码率估算剩余可录时长（毫秒）；空间不足则为 0，上限 99:59:59。 */
    fun remainingRecordableMs(
        freeBytes: Long,
        quality: VideoQuality,
        bitrate: VideoBitrate = VideoBitrate.AUTO,
    ): Long {
        if (freeBytes <= 0L) return 0L
        val seconds = (freeBytes / estimatedBytesPerSecond(quality, bitrate)).coerceAtMost(MAX_REMAINING_SECONDS)
        return seconds * 1000L
    }

    private fun scaleForBitrate(base: Long, quality: VideoQuality, bitrate: VideoBitrate): Long =
        if (bitrate == VideoBitrate.HIGH) {
            base * quality.highBitrateMbps / quality.standardBitrateMbps
        } else {
            base
        }
}
