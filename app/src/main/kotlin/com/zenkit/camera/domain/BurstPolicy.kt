package com.zenkit.camera.domain

/** 连拍规则：张数选项与会话触发条件。 */
object BurstPolicy {

    /** 一次连拍连续拍摄的默认照片张数。 */
    const val SHOT_COUNT = 5

    /** 设置面板可选的连拍张数。 */
    val COUNT_OPTIONS = listOf(3, 5, 10)

    /** 连拍张数是否在可选范围内。 */
    fun isValidCount(count: Int): Boolean = count in COUNT_OPTIONS

    /** 仅拍照模式空闲、未倒计时 / 补光且相机就绪时可以发起连拍（长按快门或开启连拍开关）。 */
    fun canStartBurst(
        mode: CaptureMode,
        recording: RecordingStatus,
        photoBusy: Boolean,
        countingDown: Boolean,
        cameraReady: Boolean,
    ): Boolean =
        mode == CaptureMode.PHOTO &&
            recording == RecordingStatus.IDLE &&
            !photoBusy &&
            !countingDown &&
            cameraReady

    /** 连拍进度文案，如「连拍 3/5」；未在连拍时返回 null。 */
    fun progressText(total: Int, completed: Int): String? {
        if (total <= 1 || completed >= total) return null
        val current = (completed + 1).coerceAtLeast(1)
        return "连拍 $current/$total"
    }
}
