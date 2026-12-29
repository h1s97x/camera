package com.zenkit.camera.domain

/** 快门键按下的语义。 */
enum class ShutterAction {
    TAKE_PHOTO,
    START_VIDEO,
    STOP_VIDEO,
    NONE,
}

/** 录像时左侧辅助键语义。 */
enum class SecondaryAction {
    NONE,
    PAUSE,
    RESUME,
}

/** 相机交互规则：集中判断各操作在当前模式 / 录像状态下是否可用。 */
object ShutterPolicy {

    fun shutterAction(
        mode: CaptureMode,
        recording: RecordingStatus,
        photoBusy: Boolean,
    ): ShutterAction = when (mode) {
        CaptureMode.PHOTO -> if (photoBusy) ShutterAction.NONE else ShutterAction.TAKE_PHOTO
        CaptureMode.VIDEO -> when (recording) {
            RecordingStatus.IDLE -> ShutterAction.START_VIDEO
            RecordingStatus.RECORDING, RecordingStatus.PAUSED -> ShutterAction.STOP_VIDEO
        }
    }

    fun secondaryAction(mode: CaptureMode, recording: RecordingStatus): SecondaryAction = when {
        mode != CaptureMode.VIDEO -> SecondaryAction.NONE
        recording == RecordingStatus.RECORDING -> SecondaryAction.PAUSE
        recording == RecordingStatus.PAUSED -> SecondaryAction.RESUME
        else -> SecondaryAction.NONE
    }

    fun canSwitchLens(recording: RecordingStatus): Boolean = recording == RecordingStatus.IDLE

    fun canSwitchMode(recording: RecordingStatus): Boolean = recording == RecordingStatus.IDLE

    fun canOpenSettings(recording: RecordingStatus): Boolean = recording == RecordingStatus.IDLE

    /** 录像（含暂停）期间禁止打开最近拍摄预览，避免预览覆盖取景并干扰录像控制。 */
    fun canOpenPreview(recording: RecordingStatus): Boolean = recording == RecordingStatus.IDLE

    fun canSwitchLens(recording: RecordingStatus, lens: CameraLens, hasFront: Boolean, hasBack: Boolean): Boolean {
        if (!canSwitchLens(recording)) return false
        return when (lens) {
            CameraLens.BACK -> hasFront
            CameraLens.FRONT -> hasBack
        }
    }
}
