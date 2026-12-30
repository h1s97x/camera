package com.zenkit.camera.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zenkit.camera.camera.CameraCapabilities
import com.zenkit.camera.camera.CameraController
import com.zenkit.camera.domain.BurstPolicy
import com.zenkit.camera.domain.COUNTDOWN_OPTIONS
import com.zenkit.camera.domain.CameraPreferences
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureActionPolicy
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.ExposurePolicy
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.PhotoAspectRatio
import com.zenkit.camera.domain.PhotoQuality
import com.zenkit.camera.domain.PhotoResolution
import com.zenkit.camera.domain.RecordingStatus
import com.zenkit.camera.domain.RecordingStoragePolicy
import com.zenkit.camera.domain.RecordingTimer
import com.zenkit.camera.domain.ScreenFlashPolicy
import com.zenkit.camera.domain.SecondaryAction
import com.zenkit.camera.domain.ShutterAction
import com.zenkit.camera.domain.VideoBitrate
import com.zenkit.camera.domain.VideoQuality
import com.zenkit.camera.domain.WatermarkFormatter
import com.zenkit.camera.domain.WatermarkPosition
import com.zenkit.camera.domain.ZoomPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 相机页 ViewModel：把引擎回调归并成 [CameraUiState]，并把用户操作翻译为引擎调用。
 * 构造参数可注入假引擎 / 内存偏好 / 可用存储空间 / 单调时钟，便于 JVM 单测同步驱动。
 */
class CameraViewModel(
    val controller: CameraController,
    private val preferences: CameraPreferences,
    private val availableBytes: () -> Long = { Long.MAX_VALUE },
    private val elapsedClock: () -> Long = { System.nanoTime() / 1_000_000L },
) : ViewModel(), CameraController.Listener {

    private val _state = MutableStateFlow(
        CameraUiState(
            settings = preferences.loadSettings(),
            lastCapture = preferences.loadLastCapture(),
        ),
    )
    val state: StateFlow<CameraUiState> = _state.asStateFlow()

    private var timer = RecordingTimer()
    private var countdownEndsAt: Long? = null
    private var screenFlashUntil: Long? = null
    private var pendingBurst = 0
    private var burstRemaining = 0

    init {
        controller.listener = this
        controller.updateSettings(_state.value.settings)
    }

    override fun onCleared() {
        controller.release()
    }

    // ---------- 用户操作 ----------

    /** 切换闪光灯档位；拍照模式控制拍照闪光，录像模式 ON 表示常亮补光。 */
    fun cycleFlash() {
        val current = _state.value
        if (!current.canChangeFlash) return
        val next = current.flashMode.next()
        _state.update { it.copy(flashMode = next) }
        applyFlashAndTorch(next, current.mode)
    }

    fun switchLens() {
        val current = _state.value
        if (!current.canSwitchLens) return
        cancelCountdown()
        val target = current.lens.toggled()
        val resetExposure = current.canAdjustExposure && current.exposureIndex != 0
        _state.update { it.copy(lens = target, zoomRatio = 1f, exposureIndex = 0) }
        controller.setLens(target)
        if (resetExposure) controller.setExposureCompensationIndex(0)
    }

    fun selectMode(mode: CaptureMode) {
        val current = _state.value
        if (!current.canSwitchMode || current.mode == mode) return
        cancelCountdown()
        _state.update { it.copy(mode = mode) }
        applyFlashAndTorch(current.flashMode, mode)
        controller.setCaptureMode(mode)
    }

    /** 快门键。[audioEnabled] 为 false 时仍可静音录像，并提示一次。 */
    fun onShutterClick(audioEnabled: Boolean) {
        when (_state.value.shutterAction) {
            ShutterAction.TAKE_PHOTO -> {
                if (countdownEndsAt != null) {
                    cancelCountdown()
                } else {
                    val settings = _state.value.settings
                    pendingBurst = if (settings.burstEnabled) settings.burstCount else 0
                    val seconds = settings.countdownSeconds
                    if (seconds > 0) {
                        startCountdown(seconds)
                    } else if (usesScreenFlash()) {
                        startScreenFlash()
                    } else {
                        dispatchPhoto()
                    }
                }
            }
            ShutterAction.START_VIDEO -> {
                val settings = _state.value.settings
                val quality = settings.videoQuality
                val bitrate = settings.videoBitrate
                if (!RecordingStoragePolicy.canStartRecording(availableBytes(), quality, bitrate)) {
                    postMessage(RecordingStoragePolicy.shortageMessage(quality, bitrate))
                } else {
                    if (!audioEnabled) postMessage("未授予麦克风权限，将录制无声视频")
                    controller.startRecording(audioEnabled)
                }
            }
            ShutterAction.STOP_VIDEO -> stopRecording()
            ShutterAction.NONE -> Unit
        }
    }

    /** 长按快门：拍照模式空闲时按当前设置的连拍张数立即连拍（不受倒计时与连拍开关影响）；其他状态忽略。 */
    fun onShutterLongPress() {
        val current = _state.value
        if (!BurstPolicy.canStartBurst(
                mode = current.mode,
                recording = current.recording,
                photoBusy = current.photoBusy,
                countingDown = current.isCountingDown || current.screenFlashActive,
                cameraReady = current.cameraReady,
            )
        ) {
            return
        }
        if (countdownEndsAt != null || screenFlashUntil != null) return
        startBurst(current.settings.burstCount)
    }

    /** 结束当前录像并保存（录制中或暂停中均可）；空闲时忽略，避免退出确认等入口误触发。 */
    fun stopRecording() {
        if (_state.value.shutterAction != ShutterAction.STOP_VIDEO) return
        controller.stopRecording()
    }

    /** 录像中左侧辅助键：暂停 / 继续。 */
    fun onSecondaryClick() {
        when (_state.value.secondaryAction) {
            SecondaryAction.PAUSE -> controller.pauseRecording()
            SecondaryAction.RESUME -> controller.resumeRecording()
            SecondaryAction.NONE -> Unit
        }
    }

    /** 双指缩放或点击变焦档位；界面先按夹取结果回显，引擎回调再校准。 */
    fun onZoomChange(ratio: Float) {
        val current = _state.value
        val clamped = ZoomPolicy.clamp(ratio, current.minZoomRatio, current.maxZoomRatio)
        _state.update { it.copy(zoomRatio = clamped) }
        controller.setZoomRatio(clamped)
    }

    fun onZoomPresetClick(preset: Float) {
        onZoomChange(preset)
    }

    fun onTapFocus(x: Float, y: Float) {
        controller.focus(x, y)
    }

    /** 对焦 / 测光后拖动曝光补偿：界面先按夹取结果回显，再通知引擎；设备不支持时忽略。 */
    fun onExposureChange(index: Int) {
        val current = _state.value
        if (!current.canAdjustExposure) return
        val clamped = ExposurePolicy.clampIndex(index, current.exposureMinIndex, current.exposureMaxIndex)
        if (clamped == current.exposureIndex) return
        _state.update { it.copy(exposureIndex = clamped) }
        controller.setExposureCompensationIndex(clamped)
    }

    /** 曝光补偿归零（点击 EV 标签或切换镜头时调用）。 */
    fun resetExposure() {
        if (_state.value.exposureIndex != 0) onExposureChange(0)
    }

    /** 倒计时、前置屏幕补光与录像计时 / 剩余可录时长刷新，由界面在倒计时、补光或录制期间周期调用。 */
    fun tick() {
        val endsAt = countdownEndsAt
        if (endsAt != null) {
            val remaining = endsAt - elapsedClock()
            if (remaining <= 0L) {
                countdownEndsAt = null
                _state.update { it.copy(countdownSecondsLeft = 0) }
                if (usesScreenFlash()) startScreenFlash() else dispatchPhoto()
            } else {
                val left = ((remaining + 999L) / 1000L).toInt()
                if (left != _state.value.countdownSecondsLeft) {
                    _state.update { it.copy(countdownSecondsLeft = left) }
                }
            }
        }
        val flashUntil = screenFlashUntil
        if (flashUntil != null && elapsedClock() >= flashUntil) {
            screenFlashUntil = null
            _state.update { it.copy(screenFlashActive = false) }
            dispatchPhoto()
        }
        val current = _state.value
        if (current.recording == RecordingStatus.IDLE) return
        val elapsed = timer.elapsed(elapsedClock())
        val remaining = RecordingStoragePolicy.remainingRecordableMs(
            availableBytes(),
            current.settings.videoQuality,
            current.settings.videoBitrate,
        )
        if (elapsed != current.elapsedMs || remaining != current.remainingMs) {
            _state.update { it.copy(elapsedMs = elapsed, remainingMs = remaining) }
        }
    }

    fun openSettings() {
        if (!_state.value.canOpenSettings) return
        cancelCountdown()
        _state.update { it.copy(settingsVisible = true) }
    }

    fun closeSettings() {
        _state.update { it.copy(settingsVisible = false) }
    }

    fun setPhotoAspectRatio(ratio: PhotoAspectRatio) = updateSettings { it.copy(photoAspectRatio = ratio) }

    /** 取景页画幅快捷按钮：仅在拍照模式空闲时循环切换下一个比例。 */
    fun cyclePhotoAspectRatio() {
        if (!_state.value.canCyclePhotoAspect) return
        setPhotoAspectRatio(_state.value.settings.photoAspectRatio.next())
    }

    fun setPhotoResolution(resolution: PhotoResolution) = updateSettings {
        it.copy(photoResolution = resolution)
    }

    fun setPhotoQuality(quality: PhotoQuality) = updateSettings { it.copy(photoQuality = quality) }

    fun setVideoQuality(quality: VideoQuality) = updateSettings { it.copy(videoQuality = quality) }

    fun setVideoBitrate(bitrate: VideoBitrate) = updateSettings { it.copy(videoBitrate = bitrate) }

    fun setWatermarkEnabled(enabled: Boolean) = updateSettings { it.copy(watermarkEnabled = enabled) }

    fun setWatermarkTitle(title: String) = updateSettings {
        // 输入框单行显示：粘贴进来的换行、制表符与其他控制字符折成空格，并按最大长度截断（按码点，避免切坏 emoji）
        val cleaned = WatermarkFormatter.limitTitle(
            WatermarkFormatter.replaceControlChars(title),
        )
        it.copy(watermarkTitle = cleaned)
    }

    fun setWatermarkPosition(position: WatermarkPosition) = updateSettings {
        it.copy(watermarkPosition = position)
    }

    fun setGridEnabled(enabled: Boolean) = updateSettings { it.copy(gridEnabled = enabled) }

    fun setCountdownSeconds(seconds: Int) {
        if (seconds !in COUNTDOWN_OPTIONS) return
        updateSettings { it.copy(countdownSeconds = seconds) }
    }

    fun setBurstEnabled(enabled: Boolean) = updateSettings { it.copy(burstEnabled = enabled) }

    /** 连拍张数：仅接受 3 / 5 / 10，其他值忽略。 */
    fun setBurstCount(count: Int) {
        if (!BurstPolicy.isValidCount(count)) return
        updateSettings { it.copy(burstCount = count) }
    }

    fun setLevelEnabled(enabled: Boolean) = updateSettings { it.copy(levelEnabled = enabled) }

    /** 录像防抖开关；当前镜头不支持时忽略（界面开关置灰并提示已降级）。 */
    fun setVideoStabilizationEnabled(enabled: Boolean) {
        if (!_state.value.hasVideoStabilization) return
        updateSettings { it.copy(videoStabilizationEnabled = enabled) }
    }

    fun openPreview() {
        if (!_state.value.canOpenPreview) return
        cancelCountdown()
        _state.update { it.copy(previewVisible = true) }
    }

    fun closePreview() {
        _state.update { it.copy(previewVisible = false) }
    }

    /** 拍后删除成功：仅当删除的仍是当前最近一次拍摄时清空状态与持久化记录，避免误清刚拍的新素材。 */
    fun onCaptureDeleted(capture: LastCapture) {
        val current = _state.value
        if (current.lastCapture?.uri != capture.uri) {
            _state.update { it.copy(previewVisible = false) }
            return
        }
        preferences.clearLastCapture()
        _state.update {
            it.copy(
                lastCapture = null,
                previewVisible = false,
                message = CaptureActionPolicy.deletedMessage(capture.kind),
            )
        }
    }

    /** 拍后删除失败：保留预览与最近拍摄记录，提示原因以便重试。 */
    fun onCaptureDeleteFailed(capture: LastCapture, detail: String?) {
        if (_state.value.lastCapture?.uri != capture.uri) return
        postMessage(CaptureActionPolicy.deleteFailedMessage(detail))
    }

    /** 设备上没有可接收分享的应用时提示。 */
    fun onShareUnavailable() {
        postMessage(CaptureActionPolicy.SHARE_UNAVAILABLE_MESSAGE)
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    // ---------- 引擎回调 ----------

    override fun onCameraBound(capabilities: CameraCapabilities) {
        val previous = _state.value
        val exposureSupported = ExposurePolicy.isSupported(capabilities.exposureMinIndex, capabilities.exposureMaxIndex)
        val clampedExposure = if (exposureSupported) {
            ExposurePolicy.clampIndex(previous.exposureIndex, capabilities.exposureMinIndex, capabilities.exposureMaxIndex)
        } else {
            0
        }
        _state.update {
            it.copy(
                lens = capabilities.lens,
                hasFlashUnit = capabilities.hasFlashUnit,
                hasFrontCamera = capabilities.hasFrontCamera,
                hasBackCamera = capabilities.hasBackCamera,
                minZoomRatio = capabilities.minZoomRatio,
                maxZoomRatio = capabilities.maxZoomRatio,
                exposureIndex = clampedExposure,
                exposureMinIndex = capabilities.exposureMinIndex,
                exposureMaxIndex = capabilities.exposureMaxIndex,
                exposureStepEv = ExposurePolicy.stepEv(capabilities.exposureStepEv),
                hasVideoStabilization = capabilities.hasVideoStabilization,
                cameraReady = true,
                cameraError = null,
            )
        }
        if (exposureSupported && clampedExposure != 0) {
            controller.setExposureCompensationIndex(clampedExposure)
        }
        val current = _state.value
        applyFlashAndTorch(current.flashMode, current.mode)
    }

    override fun onCameraUnavailable(message: String) {
        cancelCountdown()
        _state.update { it.copy(cameraReady = false, cameraError = message) }
    }

    override fun onZoomChanged(ratio: Float, minRatio: Float, maxRatio: Float) {
        _state.update {
            it.copy(zoomRatio = ratio, minZoomRatio = minRatio, maxZoomRatio = maxRatio)
        }
    }

    override fun onPhotoBusyChanged(busy: Boolean) {
        // 连拍过程中单张完成会短暂触发 busy=false，保持忙碌直到整组连拍结束
        if (!busy && burstRemaining > 0) return
        _state.update { it.copy(photoBusy = busy) }
    }

    override fun onPhotoSaved(capture: LastCapture) {
        preferences.saveLastCapture(capture)
        val total = _state.value.burstTotal
        if (burstRemaining > 0) {
            burstRemaining -= 1
            val completed = total - burstRemaining
            if (burstRemaining > 0) {
                _state.update { it.copy(photoBusy = true, burstCompleted = completed, lastCapture = capture) }
                controller.takePhoto()
            } else {
                _state.update {
                    it.copy(
                        photoBusy = false,
                        burstTotal = 0,
                        burstCompleted = 0,
                        lastCapture = capture,
                        message = "已连拍 $total 张照片",
                    )
                }
            }
        } else {
            _state.update {
                it.copy(photoBusy = false, lastCapture = capture, message = "照片已保存到系统相册")
            }
        }
    }

    override fun onPhotoFailed(message: String) {
        val total = _state.value.burstTotal
        val completed = _state.value.burstCompleted
        burstRemaining = 0
        val suffix = if (total > 0 && completed > 0) "，已保存 $completed 张" else ""
        _state.update {
            it.copy(
                photoBusy = false,
                burstTotal = 0,
                burstCompleted = 0,
                message = "$message$suffix",
            )
        }
    }

    override fun onVideoStarted() {
        val now = elapsedClock()
        timer = RecordingTimer().start(now)
        val remaining = RecordingStoragePolicy.remainingRecordableMs(
            availableBytes(),
            _state.value.settings.videoQuality,
            _state.value.settings.videoBitrate,
        )
        _state.update {
            it.copy(recording = RecordingStatus.RECORDING, elapsedMs = 0L, remainingMs = remaining)
        }
    }

    override fun onVideoPaused() {
        val now = elapsedClock()
        timer = timer.pause(now)
        _state.update { it.copy(recording = RecordingStatus.PAUSED, elapsedMs = timer.elapsed(now)) }
    }

    override fun onVideoResumed() {
        val now = elapsedClock()
        timer = timer.resume(now)
        _state.update { it.copy(recording = RecordingStatus.RECORDING, elapsedMs = timer.elapsed(now)) }
    }

    override fun onVideoFinalized(capture: LastCapture?, errorMessage: String?) {
        timer = timer.stop()
        if (capture != null) {
            preferences.saveLastCapture(capture)
            _state.update {
                it.copy(
                    recording = RecordingStatus.IDLE,
                    elapsedMs = 0L,
                    remainingMs = null,
                    lastCapture = capture,
                    message = errorMessage ?: "视频已保存到系统相册",
                )
            }
        } else {
            _state.update {
                it.copy(
                    recording = RecordingStatus.IDLE,
                    elapsedMs = 0L,
                    remainingMs = null,
                    message = errorMessage ?: "录像未保存",
                )
            }
        }
    }

    override fun onError(message: String) {
        postMessage(message)
    }

    // ---------- 内部 ----------

    private fun startCountdown(seconds: Int) {
        val totalMs = seconds * 1000L
        countdownEndsAt = elapsedClock() + totalMs
        _state.update { it.copy(countdownSecondsLeft = seconds) }
    }

    /** 倒计时或屏幕补光完成后按快门语义触发单拍或连拍。 */
    private fun dispatchPhoto() {
        val count = pendingBurst
        pendingBurst = 0
        if (count > 0) startBurst(count) else controller.takePhoto()
    }

    private fun startBurst(count: Int) {
        if (count <= 1) {
            controller.takePhoto()
            return
        }
        burstRemaining = count
        _state.update { it.copy(burstTotal = count, burstCompleted = 0) }
        controller.takePhoto()
    }

    private fun usesScreenFlash(): Boolean {
        val current = _state.value
        return ScreenFlashPolicy.shouldFlash(current.lens, current.flashMode, current.mode)
    }

    private fun startScreenFlash() {
        screenFlashUntil = elapsedClock() + ScreenFlashPolicy.LIGHT_MS
        _state.update { it.copy(screenFlashActive = true) }
    }

    /** 取消进行中的倒计时或前置屏幕补光（切换模式 / 镜头、打开设置或预览、退到后台、相机不可用时调用）。 */
    fun cancelCountdown() {
        if (countdownEndsAt == null && screenFlashUntil == null && pendingBurst == 0) return
        countdownEndsAt = null
        screenFlashUntil = null
        pendingBurst = 0
        _state.update { it.copy(countdownSecondsLeft = 0, screenFlashActive = false) }
    }

    private fun applyFlashAndTorch(flash: FlashMode, mode: CaptureMode) {
        controller.setFlash(flash)
        controller.setTorch(mode == CaptureMode.VIDEO && flash.torchOn)
    }

    private inline fun updateSettings(transform: (CameraSettings) -> CameraSettings) {
        val current = _state.value
        val updated = transform(current.settings)
        if (updated == current.settings) return
        _state.update { it.copy(settings = updated) }
        preferences.saveSettings(updated)
        controller.updateSettings(updated)
    }

    private fun postMessage(message: String) {
        _state.update { it.copy(message = message) }
    }

    companion object {
        fun factory(
            controller: CameraController,
            preferences: CameraPreferences,
            availableBytes: () -> Long = { Long.MAX_VALUE },
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { CameraViewModel(controller, preferences, availableBytes) }
            }
    }
}
