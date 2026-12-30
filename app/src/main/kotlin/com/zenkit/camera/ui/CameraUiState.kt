package com.zenkit.camera.ui

import com.zenkit.camera.domain.BurstPolicy
import com.zenkit.camera.domain.CameraLens
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.ExposurePolicy
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.RecordingStatus
import com.zenkit.camera.domain.RecordingTimer
import com.zenkit.camera.domain.SecondaryAction
import com.zenkit.camera.domain.ShutterAction
import com.zenkit.camera.domain.ShutterPolicy
import com.zenkit.camera.domain.ZoomPolicy

/** 相机页完整界面状态；派生属性统一复用 domain 规则，界面只负责展示。 */
data class CameraUiState(
    val settings: CameraSettings = CameraSettings(),
    val mode: CaptureMode = CaptureMode.PHOTO,
    val lens: CameraLens = CameraLens.BACK,
    val flashMode: FlashMode = FlashMode.OFF,
    val recording: RecordingStatus = RecordingStatus.IDLE,
    val elapsedMs: Long = 0L,
    /** 录像中按剩余存储估算的可录时长（毫秒）；未录像时为 null。 */
    val remainingMs: Long? = null,
    /** 倒计时拍照剩余秒数；0 表示未在倒计时。 */
    val countdownSecondsLeft: Int = 0,
    /** 前置屏幕补光是否正在点亮（亮屏期间快门不可重复触发）。 */
    val screenFlashActive: Boolean = false,
    val photoBusy: Boolean = false,
    /** 连拍总张数；未在连拍时为 0。 */
    val burstTotal: Int = 0,
    /** 连拍已保存张数。 */
    val burstCompleted: Int = 0,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    /** 曝光补偿当前档位索引（0 表示 0 EV）。 */
    val exposureIndex: Int = 0,
    val exposureMinIndex: Int = 0,
    val exposureMaxIndex: Int = 0,
    val exposureStepEv: Float = ExposurePolicy.DEFAULT_STEP_EV,
    val hasFlashUnit: Boolean = false,
    val hasFrontCamera: Boolean = false,
    val hasBackCamera: Boolean = false,
    /** 当前镜头是否支持录像防抖（设备不支持时设置项降级为不可用）。 */
    val hasVideoStabilization: Boolean = false,
    val cameraReady: Boolean = false,
    val cameraError: String? = null,
    val lastCapture: LastCapture? = null,
    val previewVisible: Boolean = false,
    val settingsVisible: Boolean = false,
    /** 一次性提示文案（Snackbar），展示结束后调用 consumeMessage 清除。 */
    val message: String? = null,
) {
    val shutterAction: ShutterAction
        get() = if (screenFlashActive) ShutterAction.NONE else ShutterPolicy.shutterAction(mode, recording, photoBusy)

    val secondaryAction: SecondaryAction
        get() = ShutterPolicy.secondaryAction(mode, recording)

    /** 快门是否可点击：相机就绪且动作有效；录制中即使相机短暂不可用也允许停止并保存。 */
    val canPressShutter: Boolean
        get() = shutterAction != ShutterAction.NONE &&
            (cameraReady || shutterAction == ShutterAction.STOP_VIDEO)

    /** 快门按钮的无障碍朗读文案，随倒计时 / 处理中 / 屏幕补光 / 录像状态变化。 */
    val shutterLabel: String
        get() = when {
            screenFlashActive -> "正在补光"
            isCountingDown -> "取消倒计时"
            isBursting -> "正在连拍"
            photoBusy -> "正在处理照片"
            else -> when (shutterAction) {
                ShutterAction.TAKE_PHOTO -> "拍照"
                ShutterAction.START_VIDEO -> "开始录像"
                ShutterAction.STOP_VIDEO -> "停止录像并保存"
                ShutterAction.NONE -> "快门"
            }
        }

    val canSwitchLens: Boolean
        get() = cameraReady && !photoBusy &&
            ShutterPolicy.canSwitchLens(recording, lens, hasFrontCamera, hasBackCamera)

    val canSwitchMode: Boolean
        get() = ShutterPolicy.canSwitchMode(recording)

    val canOpenSettings: Boolean
        get() = cameraReady && ShutterPolicy.canOpenSettings(recording)

    val canOpenPreview: Boolean
        get() = lastCapture != null && ShutterPolicy.canOpenPreview(recording)

    val canChangeFlash: Boolean
        get() = cameraReady && hasFlashUnit

    /** 录像防抖是否实际生效：当前为录像模式、镜头支持且开关开启。 */
    val isVideoStabilizationActive: Boolean
        get() = mode == CaptureMode.VIDEO && hasVideoStabilization && settings.videoStabilizationEnabled

    /** 取景容器宽高比：照片跟随所选画幅，视频固定竖屏 9:16。 */
    val previewAspectRatio: Float
        get() = if (mode == CaptureMode.VIDEO) 9f / 16f else settings.photoAspectRatio.portraitAspect

    /** 取景页快捷画幅按钮只在拍照模式空闲时可用。 */
    val canCyclePhotoAspect: Boolean
        get() = mode == CaptureMode.PHOTO && !controlsLocked

    val zoomPresets: List<Float>
        get() = ZoomPolicy.presets(minZoomRatio, maxZoomRatio)

    val selectedPreset: Float?
        get() = ZoomPolicy.selectedPreset(zoomRatio, zoomPresets)

    val zoomLabel: String
        get() = ZoomPolicy.formatLabel(zoomRatio)

    /** 设备是否支持曝光补偿（补偿索引范围跨至少 1 档）。 */
    val exposureSupported: Boolean
        get() = ExposurePolicy.isSupported(exposureMinIndex, exposureMaxIndex)

    /** 是否允许在对焦后拖动调整曝光：相机就绪且设备支持曝光补偿。 */
    val canAdjustExposure: Boolean
        get() = cameraReady && exposureSupported

    /** 曝光补偿文案，如 "EV +0.7" / "EV 0.0" / "EV -1.0"。 */
    val exposureLabel: String
        get() = ExposurePolicy.label(exposureIndex, exposureStepEv)

    /** 曝光档位在竖向刻度条上的 0..1 位置（min 在底部 0，max 在顶部 1）。 */
    val exposureFraction: Float
        get() = ExposurePolicy.fraction(exposureIndex, exposureMinIndex, exposureMaxIndex)

    val timerText: String
        get() = RecordingTimer.formatDuration(elapsedMs)

    /** 录制中剩余可录时长文案，如「剩余 03:20」；空闲时为 null。 */
    val remainingText: String?
        get() = remainingMs?.let { "剩余 ${RecordingTimer.formatDuration(it)}" }

    val isRecording: Boolean
        get() = recording != RecordingStatus.IDLE

    val isCountingDown: Boolean
        get() = countdownSecondsLeft > 0

    /** 正在连续拍摄多张照片（至少还有一张未完成）。 */
    val isBursting: Boolean
        get() = burstTotal > 1 && burstCompleted < burstTotal

    /** 连拍进度文案，如「连拍 2/5」；未在连拍时为 null。 */
    val burstProgressText: String?
        get() = if (isBursting) BurstPolicy.progressText(burstTotal, burstCompleted) else null

    /** 正在录像或暂停时锁定镜头切换 / 模式切换 / 设置入口。 */
    val controlsLocked: Boolean
        get() = recording != RecordingStatus.IDLE
}
