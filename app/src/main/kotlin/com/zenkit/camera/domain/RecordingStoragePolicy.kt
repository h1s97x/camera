package com.zenkit.camera.domain

/**
 * 录像前存储空间检查：按录像画质要求最低可用空间，不足时在开录前拦截并提示清理，
 * 避免录到一半因空间耗尽中断而丢失素材。
 */
object RecordingStoragePolicy {

    private const val MB = 1024L * 1024L

    /** 各画质开录前要求的最小可用空间（约 1–2 分钟录制量并留出保存余量）。 */
    fun minFreeBytes(quality: VideoQuality): Long = when (quality) {
        VideoQuality.HD_720P -> 100L * MB
        VideoQuality.FHD_1080P -> 200L * MB
        VideoQuality.UHD_4K -> 400L * MB
    }

    /** 可用空间不足以开始指定画质录像时返回 false。 */
    fun canStartRecording(freeBytes: Long, quality: VideoQuality): Boolean =
        freeBytes >= minFreeBytes(quality)

    /** 空间不足时展示给用户的提示文案，包含画质与所需最小空间。 */
    fun shortageMessage(quality: VideoQuality): String =
        "存储空间不足，${quality.label} 录像至少需要 ${minFreeBytes(quality) / MB} MB 可用空间，请清理后再试"
}
