package com.zenkit.camera.ui

import com.zenkit.camera.camera.CameraCapabilities
import com.zenkit.camera.camera.CameraController
import com.zenkit.camera.domain.CameraLens
import com.zenkit.camera.domain.CameraPreferences
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.PhotoAspectRatio
import com.zenkit.camera.domain.PhotoQuality
import com.zenkit.camera.domain.PhotoResolution
import com.zenkit.camera.domain.RecordingStatus
import com.zenkit.camera.domain.ScreenFlashPolicy
import com.zenkit.camera.domain.SecondaryAction
import com.zenkit.camera.domain.ShutterAction
import com.zenkit.camera.domain.VideoBitrate
import com.zenkit.camera.domain.VideoQuality
import com.zenkit.camera.domain.WatermarkPosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeController : CameraController {
    override var listener: CameraController.Listener? = null
    val calls = mutableListOf<String>()
    val zoomCalls = mutableListOf<Float>()
    val focusCalls = mutableListOf<Pair<Float, Float>>()
    val exposureCalls = mutableListOf<Int>()
    var receivedSettings: CameraSettings? = null
    var released = false

    override fun updateSettings(settings: CameraSettings) {
        receivedSettings = settings
        calls += "updateSettings"
    }

    override fun setLens(lens: CameraLens) {
        calls += "setLens:${lens.name}"
    }

    override fun setCaptureMode(mode: CaptureMode) {
        calls += "setCaptureMode:${mode.name}"
    }

    override fun setFlash(mode: FlashMode) {
        calls += "setFlash:${mode.name}"
    }

    override fun setTorch(enabled: Boolean) {
        calls += "setTorch:$enabled"
    }

    override fun setZoomRatio(ratio: Float) {
        zoomCalls += ratio
    }

    override fun focus(x: Float, y: Float) {
        focusCalls += x to y
    }

    override fun setExposureCompensationIndex(index: Int) {
        exposureCalls += index
    }

    override fun takePhoto() {
        calls += "takePhoto"
    }

    override fun startRecording(audioEnabled: Boolean) {
        calls += "startRecording:$audioEnabled"
    }

    override fun pauseRecording() {
        calls += "pauseRecording"
    }

    override fun resumeRecording() {
        calls += "resumeRecording"
    }

    override fun stopRecording() {
        calls += "stopRecording"
    }

    override fun release() {
        released = true
    }
}

private class FakePreferences(
    var settings: CameraSettings = CameraSettings(),
    var lastCapture: LastCapture? = null,
) : CameraPreferences {
    var settingsSaves = 0
    var captureSaves = 0
    var captureClears = 0
    var permissionRequested = false
    var permissionMarks = 0

    override fun loadSettings(): CameraSettings = settings

    override fun saveSettings(settings: CameraSettings) {
        this.settings = settings
        settingsSaves++
    }

    override fun loadLastCapture(): LastCapture? = lastCapture

    override fun saveLastCapture(capture: LastCapture) {
        lastCapture = capture
        captureSaves++
    }

    override fun clearLastCapture() {
        lastCapture = null
        captureClears++
    }

    override fun wasPermissionRequested(): Boolean = permissionRequested

    override fun markPermissionRequested() {
        permissionRequested = true
        permissionMarks++
    }
}

private val PHOTO_CAPTURE = LastCapture(
    uri = "content://media/external/images/media/1",
    kind = MediaKind.PHOTO,
    displayName = "IMG_20261228_101500.jpg",
    createdAtMs = 1_000L,
)

private val VIDEO_CAPTURE = LastCapture(
    uri = "content://media/external/video/media/2",
    kind = MediaKind.VIDEO,
    displayName = "VID_20261228_101600.mp4",
    createdAtMs = 2_000L,
    durationMs = 8_400L,
)

private fun bindFullCamera(
    controller: FakeController,
    lens: CameraLens = CameraLens.BACK,
    hasFlashUnit: Boolean = true,
    hasFront: Boolean = true,
    hasBack: Boolean = true,
    minZoom: Float = 0.6f,
    maxZoom: Float = 5f,
    exposureMinIndex: Int = 0,
    exposureMaxIndex: Int = 0,
    exposureStepEv: Float = 0f,
    hasVideoStabilization: Boolean = false,
) {
    controller.listener?.onCameraBound(
        CameraCapabilities(
            lens = lens,
            hasFlashUnit = hasFlashUnit,
            hasFrontCamera = hasFront,
            hasBackCamera = hasBack,
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom,
            exposureMinIndex = exposureMinIndex,
            exposureMaxIndex = exposureMaxIndex,
            exposureStepEv = exposureStepEv,
            hasVideoStabilization = hasVideoStabilization,
        ),
    )
}

class CameraViewModelTest {

    private val controller = FakeController()
    private val preferences = FakePreferences()
    private var now = 1_000L
    private val viewModel = CameraViewModel(controller, preferences) { now }

    @Test
    fun initialStateLoadsPreferencesAndRegistersListener() {
        val stored = CameraSettings(
            photoQuality = PhotoQuality.STANDARD,
            videoQuality = VideoQuality.UHD_4K,
            watermarkEnabled = true,
            gridEnabled = true,
        )
        val savedCapture = PHOTO_CAPTURE
        val prefs = FakePreferences(settings = stored, lastCapture = savedCapture)
        val vm = CameraViewModel(controller, prefs) { now }

        assertEquals(stored, vm.state.value.settings)
        assertEquals(savedCapture, vm.state.value.lastCapture)
        assertTrue(controller.listener === vm)
        assertEquals(stored, controller.receivedSettings)
        assertFalse(vm.state.value.cameraReady)
    }

    @Test
    fun photoShutterTakesPhotoAndIgnoresWhileBusy() {
        bindFullCamera(controller)
        controller.calls.clear()

        viewModel.onShutterClick(audioEnabled = true)
        assertEquals(listOf("takePhoto"), controller.calls)

        controller.listener!!.onPhotoBusyChanged(true)
        assertTrue(viewModel.state.value.photoBusy)
        assertEquals(ShutterAction.NONE, viewModel.state.value.shutterAction)

        viewModel.onShutterClick(audioEnabled = true)
        assertEquals(listOf("takePhoto"), controller.calls)
    }

    @Test
    fun photoSavedPersistsLastCaptureAndShowsMessage() {
        bindFullCamera(controller)
        controller.listener!!.onPhotoBusyChanged(true)
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)

        val state = viewModel.state.value
        assertEquals(PHOTO_CAPTURE, state.lastCapture)
        assertFalse(state.photoBusy)
        assertEquals(PHOTO_CAPTURE, preferences.lastCapture)
        assertEquals(1, preferences.captureSaves)
        assertNotNull(state.message)

        viewModel.consumeMessage()
        assertNull(viewModel.state.value.message)
    }

    @Test
    fun photoFailedClearsBusyAndShowsError() {
        bindFullCamera(controller)
        controller.listener!!.onPhotoBusyChanged(true)
        controller.listener!!.onPhotoFailed("照片保存失败：存储空间不足")

        assertFalse(viewModel.state.value.photoBusy)
        assertEquals("照片保存失败：存储空间不足", viewModel.state.value.message)
        assertNull(viewModel.state.value.lastCapture)
        assertEquals(0, preferences.captureSaves)
    }

    @Test
    fun videoRecordingLifecycleAndTimer() {
        bindFullCamera(controller)
        controller.calls.clear()
        viewModel.selectMode(CaptureMode.VIDEO)
        assertEquals(CaptureMode.VIDEO, viewModel.state.value.mode)

        viewModel.onShutterClick(audioEnabled = true)
        assertTrue("startRecording:true" in controller.calls)
        assertEquals(RecordingStatus.IDLE, viewModel.state.value.recording)

        controller.listener!!.onVideoStarted()
        assertEquals(RecordingStatus.RECORDING, viewModel.state.value.recording)
        assertEquals("00:00", viewModel.state.value.timerText)
        assertEquals(ShutterAction.STOP_VIDEO, viewModel.state.value.shutterAction)
        assertEquals(SecondaryAction.PAUSE, viewModel.state.value.secondaryAction)

        now = 6_400L
        viewModel.tick()
        assertEquals(5_400L, viewModel.state.value.elapsedMs)
        assertEquals("00:05", viewModel.state.value.timerText)

        viewModel.onSecondaryClick()
        assertTrue("pauseRecording" in controller.calls)
        now = 7_400L
        controller.listener!!.onVideoPaused()
        assertEquals(RecordingStatus.PAUSED, viewModel.state.value.recording)
        assertEquals(6_400L, viewModel.state.value.elapsedMs)
        assertEquals(SecondaryAction.RESUME, viewModel.state.value.secondaryAction)

        // 暂停期间计时冻结
        now = 17_400L
        viewModel.tick()
        assertEquals(6_400L, viewModel.state.value.elapsedMs)

        viewModel.onSecondaryClick()
        assertTrue("resumeRecording" in controller.calls)
        controller.listener!!.onVideoResumed()
        assertEquals(RecordingStatus.RECORDING, viewModel.state.value.recording)
        assertEquals(6_400L, viewModel.state.value.elapsedMs)

        now = 19_400L
        viewModel.tick()
        assertEquals(8_400L, viewModel.state.value.elapsedMs)
        assertEquals("00:08", viewModel.state.value.timerText)

        viewModel.onShutterClick(audioEnabled = true)
        assertTrue("stopRecording" in controller.calls)
        controller.listener!!.onVideoFinalized(VIDEO_CAPTURE, null)

        val state = viewModel.state.value
        assertEquals(RecordingStatus.IDLE, state.recording)
        assertEquals(0L, state.elapsedMs)
        assertEquals("00:00", state.timerText)
        assertEquals(VIDEO_CAPTURE, state.lastCapture)
        assertEquals(VIDEO_CAPTURE, preferences.lastCapture)
        assertEquals(1, preferences.captureSaves)
        assertEquals("视频已保存到系统相册", state.message)
    }

    @Test
    fun stopRecordingHelperOnlyStopsWhileRecordingOrPaused() {
        bindFullCamera(controller)
        controller.calls.clear()

        // 空闲拍照态：忽略
        viewModel.stopRecording()
        assertFalse("stopRecording" in controller.calls)

        // 录像中：停止
        viewModel.selectMode(CaptureMode.VIDEO)
        viewModel.onShutterClick(audioEnabled = true)
        controller.listener!!.onVideoStarted()
        controller.calls.clear()
        viewModel.stopRecording()
        assertEquals(listOf("stopRecording"), controller.calls)

        // 暂停中：同样可以结束保存
        controller.listener!!.onVideoPaused()
        controller.calls.clear()
        viewModel.stopRecording()
        assertEquals(listOf("stopRecording"), controller.calls)
    }

    @Test
    fun videoFinalizedWithErrorShowsMessageAndKeepsLastCapture() {
        val prefs = FakePreferences(lastCapture = PHOTO_CAPTURE)
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        vm.selectMode(CaptureMode.VIDEO)
        vm.onShutterClick(audioEnabled = true)
        controller.listener!!.onVideoStarted()
        controller.listener!!.onVideoFinalized(null, "录像时间过短，未保存")

        val state = vm.state.value
        assertEquals(RecordingStatus.IDLE, state.recording)
        assertEquals(0L, state.elapsedMs)
        assertEquals("录像时间过短，未保存", state.message)
        assertEquals(PHOTO_CAPTURE, state.lastCapture)
        assertEquals(0, prefs.captureSaves)
    }

    @Test
    fun recordingLocksLensModeAndSettings() {
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        viewModel.onShutterClick(audioEnabled = true)
        controller.listener!!.onVideoStarted()
        controller.calls.clear()

        assertTrue(viewModel.state.value.controlsLocked)
        assertFalse(viewModel.state.value.canSwitchLens)
        assertFalse(viewModel.state.value.canSwitchMode)
        assertFalse(viewModel.state.value.canOpenSettings)

        viewModel.switchLens()
        viewModel.selectMode(CaptureMode.PHOTO)
        viewModel.openSettings()

        assertTrue(controller.calls.isEmpty())
        assertEquals(CaptureMode.VIDEO, viewModel.state.value.mode)
        assertEquals(CameraLens.BACK, viewModel.state.value.lens)
        assertFalse(viewModel.state.value.settingsVisible)

        controller.listener!!.onVideoFinalized(VIDEO_CAPTURE, null)
        assertTrue(viewModel.state.value.canSwitchLens)
        assertTrue(viewModel.state.value.canSwitchMode)
        assertTrue(viewModel.state.value.canOpenSettings)
    }

    @Test
    fun pausedRecordingStillLocksControls() {
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        controller.listener!!.onVideoStarted()
        controller.listener!!.onVideoPaused()
        controller.calls.clear()

        viewModel.switchLens()
        viewModel.selectMode(CaptureMode.PHOTO)
        viewModel.openSettings()

        assertTrue(controller.calls.isEmpty())
        assertEquals(RecordingStatus.PAUSED, viewModel.state.value.recording)
    }

    @Test
    fun flashCyclesAndTorchFollowsMode() {
        bindFullCamera(controller)
        controller.calls.clear()

        viewModel.cycleFlash()
        assertEquals(FlashMode.AUTO, viewModel.state.value.flashMode)
        assertEquals(listOf("setFlash:AUTO", "setTorch:false"), controller.calls)

        viewModel.cycleFlash()
        assertEquals(FlashMode.ON, viewModel.state.value.flashMode)
        assertEquals(listOf("setFlash:AUTO", "setTorch:false", "setFlash:ON", "setTorch:false"), controller.calls)

        controller.calls.clear()
        viewModel.selectMode(CaptureMode.VIDEO)
        assertEquals(listOf("setFlash:ON", "setTorch:true", "setCaptureMode:VIDEO"), controller.calls)

        controller.calls.clear()
        viewModel.cycleFlash()
        assertEquals(FlashMode.OFF, viewModel.state.value.flashMode)
        assertEquals(listOf("setFlash:OFF", "setTorch:false"), controller.calls)

        controller.calls.clear()
        viewModel.selectMode(CaptureMode.PHOTO)
        assertEquals(listOf("setFlash:OFF", "setTorch:false", "setCaptureMode:PHOTO"), controller.calls)
    }

    @Test
    fun selectModeForwardsCaptureModeOnlyOnActualChange() {
        bindFullCamera(controller)
        controller.calls.clear()

        // 当前已是拍照模式：重复点击不触发任何引擎调用
        viewModel.selectMode(CaptureMode.PHOTO)
        assertTrue(controller.calls.isEmpty())

        viewModel.selectMode(CaptureMode.VIDEO)
        assertEquals(CaptureMode.VIDEO, viewModel.state.value.mode)
        assertEquals("setCaptureMode:VIDEO", controller.calls.last())

        controller.calls.clear()
        viewModel.selectMode(CaptureMode.VIDEO)
        assertTrue(controller.calls.isEmpty())

        viewModel.selectMode(CaptureMode.PHOTO)
        assertEquals(CaptureMode.PHOTO, viewModel.state.value.mode)
        assertEquals("setCaptureMode:PHOTO", controller.calls.last())
    }

    @Test
    fun flashIgnoredWithoutFlashUnit() {
        bindFullCamera(controller, hasFlashUnit = false)
        controller.calls.clear()

        viewModel.cycleFlash()
        assertEquals(FlashMode.OFF, viewModel.state.value.flashMode)
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun switchLensOnlyWhenAlternativeExistsAndIdle() {
        bindFullCamera(controller)
        controller.calls.clear()

        viewModel.switchLens()
        assertEquals(CameraLens.FRONT, viewModel.state.value.lens)
        assertEquals(listOf("setLens:FRONT"), controller.calls)
        assertEquals(1f, viewModel.state.value.zoomRatio)

        val onlyBackController = FakeController()
        val vm = CameraViewModel(onlyBackController, FakePreferences()) { now }
        bindFullCamera(onlyBackController, hasFront = false)
        onlyBackController.calls.clear()
        assertFalse(vm.state.value.canSwitchLens)
        vm.switchLens()
        assertTrue(onlyBackController.calls.isEmpty())
        assertEquals(CameraLens.BACK, vm.state.value.lens)
    }

    @Test
    fun cameraBoundReappliesFlashAndTorchForCurrentMode() {
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        viewModel.cycleFlash()
        viewModel.cycleFlash()
        assertEquals(FlashMode.ON, viewModel.state.value.flashMode)
        controller.calls.clear()

        bindFullCamera(controller, lens = CameraLens.FRONT, hasFlashUnit = true)

        assertEquals(CameraLens.FRONT, viewModel.state.value.lens)
        assertEquals(listOf("setFlash:ON", "setTorch:true"), controller.calls)
    }

    @Test
    fun cameraUnavailableSetsErrorAndDisablesControls() {
        controller.listener!!.onCameraUnavailable("无法打开相机：设备被占用")

        val state = viewModel.state.value
        assertFalse(state.cameraReady)
        assertEquals("无法打开相机：设备被占用", state.cameraError)
        assertFalse(state.canOpenSettings)
        assertFalse(state.canSwitchLens)
        assertFalse(state.canChangeFlash)
    }

    @Test
    fun zoomIsClampedAndDelegated() {
        bindFullCamera(controller)
        controller.zoomCalls.clear()

        viewModel.onZoomChange(10f)
        assertEquals(5f, viewModel.state.value.zoomRatio)
        assertEquals(5f, controller.zoomCalls.last())

        viewModel.onZoomChange(0.1f)
        assertEquals(0.6f, viewModel.state.value.zoomRatio)
        assertEquals(0.6f, controller.zoomCalls.last())

        viewModel.onZoomPresetClick(2f)
        assertEquals(2f, viewModel.state.value.zoomRatio)
        assertEquals(2f, controller.zoomCalls.last())

        controller.listener!!.onZoomChanged(1.4f, 0.6f, 5f)
        assertEquals(1.4f, viewModel.state.value.zoomRatio)
        assertNull(viewModel.state.value.selectedPreset)

        controller.listener!!.onZoomChanged(2.05f, 0.6f, 5f)
        assertEquals(2f, viewModel.state.value.selectedPreset)
        assertEquals(listOf(0.6f, 1f, 2f, 5f), viewModel.state.value.zoomPresets)
        assertEquals("2.0x", viewModel.state.value.zoomLabel)
    }

    @Test
    fun tapFocusDelegatesToController() {
        bindFullCamera(controller)
        viewModel.onTapFocus(120f, 340f)
        assertEquals(listOf(120f to 340f), controller.focusCalls)
    }

    @Test
    fun settingsUpdatePersistsAndForwardsToController() {
        val initial = preferences.settings
        viewModel.setPhotoAspectRatio(PhotoAspectRatio.RATIO_1_1)
        viewModel.setPhotoResolution(PhotoResolution.STANDARD)
        viewModel.setPhotoQuality(PhotoQuality.STANDARD)
        viewModel.setVideoQuality(VideoQuality.UHD_4K)
        viewModel.setVideoBitrate(VideoBitrate.HIGH)
        viewModel.setWatermarkEnabled(true)
        viewModel.setGridEnabled(true)

        val expected = CameraSettings(
            photoAspectRatio = PhotoAspectRatio.RATIO_1_1,
            photoResolution = PhotoResolution.STANDARD,
            photoQuality = PhotoQuality.STANDARD,
            videoQuality = VideoQuality.UHD_4K,
            videoBitrate = VideoBitrate.HIGH,
            watermarkEnabled = true,
            gridEnabled = true,
        )
        assertEquals(expected, viewModel.state.value.settings)
        assertEquals(expected, preferences.settings)
        assertEquals(expected, controller.receivedSettings)
        assertEquals(7, preferences.settingsSaves)
        assertTrue(initial != expected)

        // 相同取值不重复保存
        viewModel.setGridEnabled(true)
        assertEquals(7, preferences.settingsSaves)
    }

    @Test
    fun photoResolutionPersistsForwardsAndIgnoresNoop() {
        val saves = preferences.settingsSaves
        viewModel.setPhotoResolution(PhotoResolution.HIGH)
        assertEquals(PhotoResolution.HIGH, viewModel.state.value.settings.photoResolution)
        assertEquals(PhotoResolution.HIGH, preferences.settings.photoResolution)
        assertEquals(PhotoResolution.HIGH, controller.receivedSettings?.photoResolution)
        assertEquals(saves + 1, preferences.settingsSaves)

        viewModel.setPhotoResolution(PhotoResolution.HIGH)
        assertEquals(saves + 1, preferences.settingsSaves)
    }

    @Test
    fun highVideoBitrateUsesHigherStorageThresholdAndShorterRemainingTime() {
        val mb = 1024L * 1024L
        val prefs = FakePreferences(settings = CameraSettings(videoBitrate = VideoBitrate.HIGH))
        val vm = CameraViewModel(controller, prefs, availableBytes = { 210L * mb }) { now }
        bindFullCamera(controller)
        vm.selectMode(CaptureMode.VIDEO)
        controller.calls.clear()

        // 210 MB 足够自动码率 1080P，但低于高码率 250 MB 门槛
        vm.onShutterClick(audioEnabled = true)
        assertTrue(controller.calls.isEmpty())
        assertEquals(
            "存储空间不足，1080P 高码率 录像至少需要 250 MB 可用空间，请清理后再试",
            vm.state.value.message,
        )

        val enoughPrefs = FakePreferences(settings = CameraSettings(videoBitrate = VideoBitrate.HIGH))
        val enoughVm = CameraViewModel(controller, enoughPrefs, availableBytes = { 400L * mb }) { now }
        bindFullCamera(controller)
        enoughVm.selectMode(CaptureMode.VIDEO)
        controller.calls.clear()
        enoughVm.onShutterClick(audioEnabled = true)
        controller.listener!!.onVideoStarted()
        assertEquals(160_000L, enoughVm.state.value.remainingMs)
        assertEquals("剩余 02:40", enoughVm.state.value.remainingText)
    }

    @Test
    fun videoBitrateSettingPersistsForwardsAndIgnoresNoop() {
        val saves = preferences.settingsSaves
        viewModel.setVideoBitrate(VideoBitrate.STANDARD)
        assertEquals(VideoBitrate.STANDARD, viewModel.state.value.settings.videoBitrate)
        assertEquals(VideoBitrate.STANDARD, preferences.settings.videoBitrate)
        assertEquals(VideoBitrate.STANDARD, controller.receivedSettings?.videoBitrate)
        assertEquals(saves + 1, preferences.settingsSaves)

        viewModel.setVideoBitrate(VideoBitrate.STANDARD)
        assertEquals(saves + 1, preferences.settingsSaves)
    }

    @Test
    fun cyclePhotoAspectRatioOnlyInIdlePhotoMode() {
        val saves = preferences.settingsSaves
        viewModel.cyclePhotoAspectRatio()
        assertEquals(PhotoAspectRatio.RATIO_1_1, viewModel.state.value.settings.photoAspectRatio)
        assertEquals(PhotoAspectRatio.RATIO_1_1, preferences.settings.photoAspectRatio)
        assertEquals(PhotoAspectRatio.RATIO_1_1, controller.receivedSettings?.photoAspectRatio)
        assertEquals(saves + 1, preferences.settingsSaves)

        viewModel.cyclePhotoAspectRatio()
        assertEquals(PhotoAspectRatio.RATIO_16_9, viewModel.state.value.settings.photoAspectRatio)
        viewModel.cyclePhotoAspectRatio()
        assertEquals(PhotoAspectRatio.RATIO_4_3, viewModel.state.value.settings.photoAspectRatio)

        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        controller.calls.clear()
        val savesInVideo = preferences.settingsSaves
        viewModel.cyclePhotoAspectRatio()
        assertEquals(PhotoAspectRatio.RATIO_4_3, viewModel.state.value.settings.photoAspectRatio)
        assertEquals(savesInVideo, preferences.settingsSaves)
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun watermarkPositionPersistsAndForwards() {
        assertEquals(WatermarkPosition.BOTTOM_LEFT, viewModel.state.value.settings.watermarkPosition)
        val saves = preferences.settingsSaves
        viewModel.setWatermarkPosition(WatermarkPosition.TOP_RIGHT)
        assertEquals(WatermarkPosition.TOP_RIGHT, viewModel.state.value.settings.watermarkPosition)
        assertEquals(WatermarkPosition.TOP_RIGHT, preferences.settings.watermarkPosition)
        assertEquals(WatermarkPosition.TOP_RIGHT, controller.receivedSettings?.watermarkPosition)
        assertEquals(saves + 1, preferences.settingsSaves)
        // 相同取值不重复保存
        viewModel.setWatermarkPosition(WatermarkPosition.TOP_RIGHT)
        assertEquals(saves + 1, preferences.settingsSaves)
    }

    @Test
    fun watermarkTitlePersistsForwardsAndIsTruncated() {
        viewModel.setWatermarkTitle("我的相机")
        assertEquals("我的相机", viewModel.state.value.settings.watermarkTitle)
        assertEquals("我的相机", preferences.settings.watermarkTitle)
        assertEquals("我的相机", controller.receivedSettings?.watermarkTitle)

        viewModel.setWatermarkTitle("一二三四五六七八九十甲乙丙")
        assertEquals(12, viewModel.state.value.settings.watermarkTitle.length)
    }

    @Test
    fun watermarkTitleTruncationKeepsEmojiIntact() {
        val boundary = "一二三四五六七八九十甲😀"
        viewModel.setWatermarkTitle(boundary)
        assertEquals(boundary, viewModel.state.value.settings.watermarkTitle)
        assertEquals(boundary, preferences.settings.watermarkTitle)
        assertEquals(boundary, controller.receivedSettings?.watermarkTitle)

        viewModel.setWatermarkTitle("$boundary 乙")
        assertEquals(boundary, viewModel.state.value.settings.watermarkTitle)
        assertEquals(boundary, preferences.settings.watermarkTitle)
    }

    @Test
    fun settingsPanelOpensOnlyWhenCameraReadyAndIdle() {
        assertFalse(viewModel.state.value.canOpenSettings)
        viewModel.openSettings()
        assertFalse(viewModel.state.value.settingsVisible)

        bindFullCamera(controller)
        viewModel.openSettings()
        assertTrue(viewModel.state.value.settingsVisible)
        viewModel.closeSettings()
        assertFalse(viewModel.state.value.settingsVisible)

        viewModel.selectMode(CaptureMode.VIDEO)
        controller.listener!!.onVideoStarted()
        viewModel.openSettings()
        assertFalse(viewModel.state.value.settingsVisible)
    }

    @Test
    fun previewBlockedWhileRecordingAndRestoredAfterStop() {
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        controller.listener!!.onVideoStarted()
        assertFalse(viewModel.state.value.canOpenPreview)
        viewModel.openPreview()
        assertFalse(viewModel.state.value.previewVisible)

        controller.listener!!.onVideoPaused()
        viewModel.openPreview()
        assertFalse(viewModel.state.value.previewVisible)

        controller.listener!!.onVideoFinalized(VIDEO_CAPTURE, null)
        assertTrue(viewModel.state.value.canOpenPreview)
        viewModel.openPreview()
        assertTrue(viewModel.state.value.previewVisible)
    }

    @Test
    fun previewTogglesOnlyWithLastCapture() {
        viewModel.openPreview()
        assertFalse(viewModel.state.value.previewVisible)

        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        viewModel.openPreview()
        assertTrue(viewModel.state.value.previewVisible)
        viewModel.closePreview()
        assertFalse(viewModel.state.value.previewVisible)
    }

    @Test
    fun missingAudioPermissionStillStartsMutedRecordingWithNotice() {
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        controller.calls.clear()

        viewModel.onShutterClick(audioEnabled = false)

        assertTrue("startRecording:false" in controller.calls)
        assertEquals("未授予麦克风权限，将录制无声视频", viewModel.state.value.message)
        viewModel.consumeMessage()
        assertNull(viewModel.state.value.message)
    }

    @Test
    fun recordingBlockedWhenFreeSpaceIsInsufficient() {
        bindFullCamera(controller)
        val lowSpaceVm = CameraViewModel(
            controller,
            FakePreferences(),
            availableBytes = { 150L * 1024 * 1024 },
        ) { now }
        lowSpaceVm.selectMode(CaptureMode.VIDEO)
        controller.calls.clear()

        lowSpaceVm.onShutterClick(audioEnabled = true)

        assertTrue(controller.calls.isEmpty())
        assertEquals(RecordingStatus.IDLE, lowSpaceVm.state.value.recording)
        assertEquals(
            "存储空间不足，1080P 录像至少需要 200 MB 可用空间，请清理后再试",
            lowSpaceVm.state.value.message,
        )
    }

    @Test
    fun recordingStartsWhenFreeSpaceIsSufficient() {
        val exactSpaceVm = CameraViewModel(
            controller,
            FakePreferences(),
            availableBytes = { 200L * 1024 * 1024 },
        ) { now }
        bindFullCamera(controller)
        exactSpaceVm.selectMode(CaptureMode.VIDEO)
        controller.calls.clear()

        exactSpaceVm.onShutterClick(audioEnabled = true)

        assertEquals(listOf("startRecording:true"), controller.calls)
        assertNull(exactSpaceVm.state.value.message)
    }

    @Test
    fun recordingShowsRemainingRecordableTimeAndClearsAfterFinalize() {
        val mb = 1024L * 1024L
        val spaceVm = CameraViewModel(
            controller,
            FakePreferences(),
            availableBytes = { 400L * mb },
        ) { now }
        bindFullCamera(controller)
        spaceVm.selectMode(CaptureMode.VIDEO)
        spaceVm.onShutterClick(audioEnabled = true)
        controller.listener!!.onVideoStarted()

        assertEquals(200_000L, spaceVm.state.value.remainingMs)
        assertEquals("剩余 03:20", spaceVm.state.value.remainingText)

        now = 2_000L
        spaceVm.tick()
        assertEquals(200_000L, spaceVm.state.value.remainingMs)
        assertEquals(1_000L, spaceVm.state.value.elapsedMs)

        controller.listener!!.onVideoFinalized(VIDEO_CAPTURE, null)
        assertNull(spaceVm.state.value.remainingMs)
        assertNull(spaceVm.state.value.remainingText)
    }

    @Test
    fun countdownPhotoDelaysCaptureAndSecondTapCancels() {
        val prefs = FakePreferences(settings = CameraSettings(countdownSeconds = 3))
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertTrue(controller.calls.isEmpty())
        assertTrue(vm.state.value.isCountingDown)
        assertEquals(3, vm.state.value.countdownSecondsLeft)

        now = 2_200L
        vm.tick()
        assertEquals(2, vm.state.value.countdownSecondsLeft)
        now = 3_100L
        vm.tick()
        assertEquals(1, vm.state.value.countdownSecondsLeft)
        now = 4_000L
        vm.tick()
        assertFalse(vm.state.value.isCountingDown)
        assertEquals(listOf("takePhoto"), controller.calls)

        // 倒计时中再按一次快门：取消，不拍照
        controller.calls.clear()
        now = 5_000L
        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)
        vm.onShutterClick(audioEnabled = true)
        assertFalse(vm.state.value.isCountingDown)
        now = 20_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun countdownCancelledWhenSwitchingModeAndSettingValidatesOptions() {
        val prefs = FakePreferences(settings = CameraSettings(countdownSeconds = 10))
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)

        vm.selectMode(CaptureMode.VIDEO)
        assertFalse(vm.state.value.isCountingDown)
        controller.calls.clear()
        now = 100_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())

        vm.setCountdownSeconds(7)
        assertEquals(10, vm.state.value.settings.countdownSeconds)
        vm.setCountdownSeconds(3)
        assertEquals(3, vm.state.value.settings.countdownSeconds)
    }

    @Test
    fun controllerErrorSurfacesAsMessage() {
        controller.listener!!.onError("当前设备不支持暂停录像")
        assertEquals("当前设备不支持暂停录像", viewModel.state.value.message)
    }

    @Test
    fun burstEnabledTapTakesFivePhotosSequentially() {
        val burstPrefs = FakePreferences(settings = CameraSettings(burstEnabled = true))
        val vm = CameraViewModel(controller, burstPrefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertEquals(listOf("takePhoto"), controller.calls)
        assertEquals(5, vm.state.value.burstTotal)
        assertEquals(0, vm.state.value.burstCompleted)
        assertTrue(vm.state.value.isBursting)
        controller.listener!!.onPhotoBusyChanged(true)

        for (saved in 1..4) {
            controller.listener!!.onPhotoBusyChanged(false)
            controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
            assertEquals(saved, vm.state.value.burstCompleted)
            assertTrue(vm.state.value.photoBusy)
            assertTrue(vm.state.value.isBursting)
            assertEquals("连拍 ${saved + 1}/5", vm.state.value.burstProgressText)
            assertEquals(saved + 1, controller.calls.count { it == "takePhoto" })
            assertNull(vm.state.value.message)
        }

        controller.listener!!.onPhotoBusyChanged(false)
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        val state = vm.state.value
        assertFalse(state.photoBusy)
        assertFalse(state.isBursting)
        assertEquals(0, state.burstTotal)
        assertEquals(0, state.burstCompleted)
        assertNull(state.burstProgressText)
        assertEquals("已连拍 5 张照片", state.message)
        assertEquals(5, controller.calls.count { it == "takePhoto" })
        assertEquals(5, burstPrefs.captureSaves)
    }

    @Test
    fun customBurstCountAppliesToTapAndLongPressAndRejectsInvalid() {
        val threePrefs = FakePreferences(settings = CameraSettings(burstEnabled = true, burstCount = 3))
        val threeVm = CameraViewModel(controller, threePrefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()
        threeVm.onShutterClick(audioEnabled = true)
        assertEquals(3, threeVm.state.value.burstTotal)
        assertEquals("连拍 1/3", threeVm.state.value.burstProgressText)
        controller.listener!!.onPhotoBusyChanged(true)
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        assertEquals("已连拍 3 张照片", threeVm.state.value.message)
        assertEquals(3, controller.calls.count { it == "takePhoto" })

        val longPressController = FakeController()
        val longPressPrefs = FakePreferences(settings = CameraSettings(burstCount = 10))
        val longPressVm = CameraViewModel(longPressController, longPressPrefs) { now }
        bindFullCamera(longPressController)
        longPressVm.onShutterLongPress()
        assertEquals(10, longPressVm.state.value.burstTotal)
        assertEquals("连拍 1/10", longPressVm.state.value.burstProgressText)

        val saves = preferences.settingsSaves
        viewModel.setBurstCount(6)
        assertEquals(5, viewModel.state.value.settings.burstCount)
        assertEquals(saves, preferences.settingsSaves)
        viewModel.setBurstCount(10)
        assertEquals(10, viewModel.state.value.settings.burstCount)
        assertEquals(10, preferences.settings.burstCount)
        assertEquals(saves + 1, preferences.settingsSaves)
    }

    @Test
    fun longPressStartsBurstAndIgnoresInvalidStates() {
        bindFullCamera(controller)
        controller.calls.clear()

        // 连拍开关关闭时长按快门仍会连拍
        viewModel.onShutterLongPress()
        assertFalse(viewModel.state.value.settings.burstEnabled)
        assertEquals(listOf("takePhoto"), controller.calls)
        assertEquals(5, viewModel.state.value.burstTotal)
        assertTrue(viewModel.state.value.isBursting)

        // 连拍进行中再次长按忽略
        controller.listener!!.onPhotoBusyChanged(true)
        viewModel.onShutterLongPress()
        assertEquals(1, controller.calls.count { it == "takePhoto" })

        // 录像模式长按忽略
        val videoController = FakeController()
        val videoVm = CameraViewModel(videoController, FakePreferences()) { now }
        bindFullCamera(videoController)
        videoVm.selectMode(CaptureMode.VIDEO)
        videoController.calls.clear()
        videoVm.onShutterLongPress()
        assertTrue(videoController.calls.isEmpty())
        assertFalse(videoVm.state.value.isBursting)

        // 相机关闭 / 倒计时中长按忽略
        val idleVm = CameraViewModel(FakeController(), FakePreferences()) { now }
        idleVm.onShutterLongPress()
        assertFalse(idleVm.state.value.isBursting)
    }

    @Test
    fun burstFailureReportsAlreadySavedCountAndClearsProgress() {
        val burstPrefs = FakePreferences(settings = CameraSettings(burstEnabled = true))
        val vm = CameraViewModel(controller, burstPrefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        controller.listener!!.onPhotoBusyChanged(true)
        controller.listener!!.onPhotoBusyChanged(false)
        controller.listener!!.onPhotoSaved(PHOTO_CAPTURE)
        assertEquals(1, vm.state.value.burstCompleted)

        controller.listener!!.onPhotoBusyChanged(false)
        controller.listener!!.onPhotoFailed("照片保存失败：存储空间不足")
        val state = vm.state.value
        assertFalse(state.photoBusy)
        assertFalse(state.isBursting)
        assertEquals(0, state.burstTotal)
        assertEquals(0, state.burstCompleted)
        assertEquals("照片保存失败：存储空间不足，已保存 1 张", state.message)
    }

    @Test
    fun burstTogglePersistsAndForwardsWithNoopGuard() {
        val saves = preferences.settingsSaves
        viewModel.setBurstEnabled(true)
        assertTrue(viewModel.state.value.settings.burstEnabled)
        assertTrue(preferences.settings.burstEnabled)
        assertEquals(true, controller.receivedSettings?.burstEnabled)
        assertEquals(saves + 1, preferences.settingsSaves)

        viewModel.setBurstEnabled(true)
        assertEquals(saves + 1, preferences.settingsSaves)
    }

    @Test
    fun levelTogglePersistsAndForwardsWithNoopGuard() {
        val saves = preferences.settingsSaves
        viewModel.setLevelEnabled(true)
        assertTrue(viewModel.state.value.settings.levelEnabled)
        assertTrue(preferences.settings.levelEnabled)
        assertEquals(true, controller.receivedSettings?.levelEnabled)
        assertEquals(saves + 1, preferences.settingsSaves)

        viewModel.setLevelEnabled(true)
        assertEquals(saves + 1, preferences.settingsSaves)

        viewModel.setLevelEnabled(false)
        assertFalse(viewModel.state.value.settings.levelEnabled)
        assertFalse(preferences.settings.levelEnabled)
        assertEquals(false, controller.receivedSettings?.levelEnabled)
    }

    @Test
    fun burstWithCountdownStartsAfterCountdownCompletes() {
        val burstPrefs = FakePreferences(
            settings = CameraSettings(countdownSeconds = 3, burstEnabled = true),
        )
        val vm = CameraViewModel(controller, burstPrefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)
        assertTrue(controller.calls.isEmpty())

        // 倒计时中取消不应在之后触发连拍
        vm.onShutterClick(audioEnabled = true)
        assertFalse(vm.state.value.isCountingDown)
        now += 10_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())

        now = 20_000L
        vm.onShutterClick(audioEnabled = true)
        now += 3_000L
        vm.tick()
        assertFalse(vm.state.value.isCountingDown)
        assertEquals(listOf("takePhoto"), controller.calls)
        assertEquals(5, vm.state.value.burstTotal)
    }

    @Test
    fun countdownCancelledBySettingsPreviewAndCameraUnavailable() {
        val prefs = FakePreferences(settings = CameraSettings(countdownSeconds = 3), lastCapture = PHOTO_CAPTURE)
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)
        vm.openSettings()
        assertFalse(vm.state.value.isCountingDown)
        assertTrue(vm.state.value.settingsVisible)
        now = 20_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())

        now = 30_000L
        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)
        vm.openPreview()
        assertFalse(vm.state.value.isCountingDown)
        assertTrue(vm.state.value.previewVisible)
        now = 50_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())

        now = 60_000L
        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)
        controller.listener!!.onCameraUnavailable("无法打开相机")
        assertFalse(vm.state.value.isCountingDown)
        now = 80_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())
    }

    @Test
    fun cancelCountdownOnIdleIsSafeAndTickWhenIdleDoesNothing() {
        bindFullCamera(controller)
        val before = viewModel.state.value
        viewModel.cancelCountdown()
        now = 99_999L
        viewModel.tick()
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun watermarkTitleStripsControlChars() {
        viewModel.setWatermarkTitle("旅行\n拍摄\t2026")
        assertEquals("旅行 拍摄 2026", viewModel.state.value.settings.watermarkTitle)
        assertEquals("旅行 拍摄 2026", preferences.settings.watermarkTitle)
        assertEquals("旅行 拍摄 2026", controller.receivedSettings?.watermarkTitle)
    }

    @Test
    fun watermarkTitleReplacesAllControlChars() {
        viewModel.setWatermarkTitle("旅行\u0000拍摄\u007F2026")
        assertEquals("旅行 拍摄 2026", viewModel.state.value.settings.watermarkTitle)
        assertEquals("旅行 拍摄 2026", preferences.settings.watermarkTitle)
        assertEquals("旅行 拍摄 2026", controller.receivedSettings?.watermarkTitle)
    }

    @Test
    fun videoFinalizedWithoutCaptureFallsBackToNotSavedMessage() {
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        controller.listener!!.onVideoStarted()
        controller.listener!!.onVideoFinalized(null, null)

        val state = viewModel.state.value
        assertEquals(RecordingStatus.IDLE, state.recording)
        assertEquals(0L, state.elapsedMs)
        assertEquals("录像未保存", state.message)
        assertEquals(0, preferences.captureSaves)
    }

    @Test
    fun countdownSettingPersistsAndForwardsOnlyValidValues() {
        viewModel.setCountdownSeconds(5)
        assertEquals(5, viewModel.state.value.settings.countdownSeconds)
        assertEquals(5, preferences.settings.countdownSeconds)
        assertEquals(5, controller.receivedSettings?.countdownSeconds)
        assertEquals(1, preferences.settingsSaves)

        viewModel.setCountdownSeconds(3)
        assertEquals(3, viewModel.state.value.settings.countdownSeconds)
        assertEquals(2, preferences.settingsSaves)

        viewModel.setCountdownSeconds(7)
        assertEquals(3, viewModel.state.value.settings.countdownSeconds)
        assertEquals(2, preferences.settingsSaves)
    }

    @Test
    fun fiveSecondCountdownConsumesFiveSecondsBeforeCapture() {
        val prefs = FakePreferences(settings = CameraSettings(countdownSeconds = 5))
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertEquals(5, vm.state.value.countdownSecondsLeft)
        assertTrue(controller.calls.isEmpty())

        now += 4_999L
        vm.tick()
        assertEquals(1, vm.state.value.countdownSecondsLeft)
        assertTrue(controller.calls.isEmpty())

        now += 1L
        vm.tick()
        assertFalse(vm.state.value.isCountingDown)
        assertEquals(listOf("takePhoto"), controller.calls)
    }

    @Test
    fun remainingTimeUpdatesAsFreeSpaceChangesDuringRecording() {
        val mb = 1024L * 1024L
        var free = 400L * mb
        val vm = CameraViewModel(controller, FakePreferences(), availableBytes = { free }) { now }
        bindFullCamera(controller)
        vm.selectMode(CaptureMode.VIDEO)
        vm.onShutterClick(audioEnabled = true)
        controller.listener!!.onVideoStarted()
        assertEquals(200_000L, vm.state.value.remainingMs)

        free = 200L * mb
        now = 2_000L
        vm.tick()
        assertEquals(100_000L, vm.state.value.remainingMs)
        assertEquals("剩余 01:40", vm.state.value.remainingText)

        free = 0L
        now = 3_000L
        vm.tick()
        assertEquals(0L, vm.state.value.remainingMs)
        assertEquals("剩余 00:00", vm.state.value.remainingText)
    }

    @Test
    fun cameraErrorClearsAfterSuccessfulBind() {
        controller.listener!!.onCameraUnavailable("无法打开相机：设备被占用")
        assertFalse(viewModel.state.value.cameraReady)
        assertNotNull(viewModel.state.value.cameraError)

        bindFullCamera(controller)
        val state = viewModel.state.value
        assertTrue(state.cameraReady)
        assertNull(state.cameraError)
    }

    @Test
    fun videoFinalizedWithCaptureAndWarningShowsWarning() {
        bindFullCamera(controller)
        viewModel.selectMode(CaptureMode.VIDEO)
        controller.listener!!.onVideoStarted()
        controller.listener!!.onVideoFinalized(VIDEO_CAPTURE, "录像被系统中断，已保存的部分可能不完整")

        val state = viewModel.state.value
        assertEquals(RecordingStatus.IDLE, state.recording)
        assertEquals(VIDEO_CAPTURE, state.lastCapture)
        assertEquals("录像被系统中断，已保存的部分可能不完整", state.message)
        assertEquals(1, preferences.captureSaves)
    }

    @Test
    fun countdownResumesCorrectlyAfterPauseStyleElapsedJumps() {
        val prefs = FakePreferences(settings = CameraSettings(countdownSeconds = 10))
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        controller.calls.clear()
        vm.onShutterClick(audioEnabled = true)
        assertEquals(10, vm.state.value.countdownSecondsLeft)

        now += 5_000L
        vm.tick()
        assertEquals(5, vm.state.value.countdownSecondsLeft)

        now += 4_001L
        vm.tick()
        assertEquals(1, vm.state.value.countdownSecondsLeft)
        assertTrue(controller.calls.isEmpty())

        now += 1_000L
        vm.tick()
        assertFalse(vm.state.value.isCountingDown)
        assertEquals(listOf("takePhoto"), controller.calls)
    }

    @Test
    fun frontScreenFlashLightsBeforePhotoAndIgnoresRepeatedShutter() {
        val vm = CameraViewModel(controller, preferences) { now }
        bindFullCamera(controller)
        vm.cycleFlash()
        vm.cycleFlash()
        assertEquals(FlashMode.ON, vm.state.value.flashMode)
        vm.switchLens()
        bindFullCamera(controller, lens = CameraLens.FRONT, hasFlashUnit = false)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.screenFlashActive)
        assertEquals(ShutterAction.NONE, vm.state.value.shutterAction)
        assertTrue(controller.calls.isEmpty())

        // 亮屏期间重复点击快门被忽略
        vm.onShutterClick(audioEnabled = true)
        now += ScreenFlashPolicy.LIGHT_MS - 1
        vm.tick()
        assertTrue(vm.state.value.screenFlashActive)
        assertTrue(controller.calls.isEmpty())

        now += 1
        vm.tick()
        assertFalse(vm.state.value.screenFlashActive)
        assertEquals(listOf("takePhoto"), controller.calls)
    }

    @Test
    fun screenFlashTriggersAfterCountdownAndCancelStopsPendingCapture() {
        val prefs = FakePreferences(settings = CameraSettings(countdownSeconds = 3))
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        vm.cycleFlash()
        vm.cycleFlash()
        vm.switchLens()
        bindFullCamera(controller, lens = CameraLens.FRONT, hasFlashUnit = false)
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertTrue(vm.state.value.isCountingDown)
        assertFalse(vm.state.value.screenFlashActive)

        now += 3_000L
        vm.tick()
        assertFalse(vm.state.value.isCountingDown)
        assertTrue(vm.state.value.screenFlashActive)
        assertTrue(controller.calls.isEmpty())

        // 亮屏期间打开设置会取消补光，不应在面板后方拍照
        vm.openSettings()
        assertFalse(vm.state.value.screenFlashActive)
        now += 1_000L
        vm.tick()
        assertTrue(controller.calls.isEmpty())

        // 再次倒计时拍照并让补光自然完成
        vm.closeSettings()
        vm.onShutterClick(audioEnabled = true)
        now += 3_000L
        vm.tick()
        assertTrue(vm.state.value.screenFlashActive)
        now += ScreenFlashPolicy.LIGHT_MS
        vm.tick()
        assertFalse(vm.state.value.screenFlashActive)
        assertEquals(listOf("takePhoto"), controller.calls)
    }

    @Test
    fun viewModelExposesControllerAndReleasesItOnCleared() {
        val vm = CameraViewModel(controller, preferences) { now }
        assertTrue(vm.controller === controller)
        assertFalse(controller.released)

        val onCleared = CameraViewModel::class.java.getDeclaredMethod("onCleared")
        onCleared.isAccessible = true
        onCleared.invoke(vm)
        assertTrue(controller.released)
    }

    @Test
    fun backCameraFlashOnTakesPhotoImmediatelyWithoutScreenFlash() {
        val vm = CameraViewModel(controller, preferences) { now }
        bindFullCamera(controller)
        vm.cycleFlash()
        vm.cycleFlash()
        controller.calls.clear()

        vm.onShutterClick(audioEnabled = true)
        assertFalse(vm.state.value.screenFlashActive)
        assertEquals(listOf("takePhoto"), controller.calls)
    }

    @Test
    fun exposureChangeClampsForwardsAndFormatsLabel() {
        val vm = CameraViewModel(controller, preferences) { now }
        bindFullCamera(controller, exposureMinIndex = -6, exposureMaxIndex = 6, exposureStepEv = 0.5f)
        controller.exposureCalls.clear()

        assertTrue(vm.state.value.exposureSupported)
        assertTrue(vm.state.value.canAdjustExposure)
        assertEquals("EV 0.0", vm.state.value.exposureLabel)
        assertEquals(0.5f, vm.state.value.exposureFraction)

        vm.onExposureChange(3)
        assertEquals(3, vm.state.value.exposureIndex)
        assertEquals("EV +1.5", vm.state.value.exposureLabel)
        assertEquals(listOf(3), controller.exposureCalls)

        // 超出范围按边界夹取
        vm.onExposureChange(99)
        assertEquals(6, vm.state.value.exposureIndex)
        assertEquals("EV +3.0", vm.state.value.exposureLabel)
        assertEquals(listOf(3, 6), controller.exposureCalls)

        // 重复档位不重复下发
        vm.onExposureChange(6)
        assertEquals(listOf(3, 6), controller.exposureCalls)

        vm.resetExposure()
        assertEquals(0, vm.state.value.exposureIndex)
        assertEquals("EV 0.0", vm.state.value.exposureLabel)
        assertEquals(listOf(3, 6, 0), controller.exposureCalls)

        // 已是 0 EV 时归零不产生额外调用
        vm.resetExposure()
        assertEquals(listOf(3, 6, 0), controller.exposureCalls)
    }

    @Test
    fun exposureChangeIgnoredWhenUnsupportedOrCameraNotReady() {
        val vm = CameraViewModel(controller, preferences) { now }
        // 尚未绑定相机
        vm.onExposureChange(2)
        assertEquals(0, vm.state.value.exposureIndex)
        assertTrue(controller.exposureCalls.isEmpty())

        bindFullCamera(controller, exposureMinIndex = 0, exposureMaxIndex = 0)
        assertFalse(vm.state.value.exposureSupported)
        assertFalse(vm.state.value.canAdjustExposure)
        vm.onExposureChange(2)
        assertEquals(0, vm.state.value.exposureIndex)
        assertTrue(controller.exposureCalls.isEmpty())
    }

    @Test
    fun cameraBoundWithNoExposureSupportResetsPreviousExposure() {
        val vm = CameraViewModel(controller, preferences) { now }
        bindFullCamera(controller, exposureMinIndex = -4, exposureMaxIndex = 4, exposureStepEv = 0.5f)
        vm.onExposureChange(3)
        assertEquals(3, vm.state.value.exposureIndex)

        bindFullCamera(controller, lens = CameraLens.FRONT, hasFlashUnit = false)
        assertEquals(0, vm.state.value.exposureIndex)
        assertFalse(vm.state.value.exposureSupported)
        // 不支持曝光的镜头绑定后，仅状态归零，不再向引擎下发
        assertEquals(listOf(3), controller.exposureCalls)
    }

    @Test
    fun cameraBoundClampsStoredExposureAndForwardsWhenNonZero() {
        val vm = CameraViewModel(controller, preferences) { now }
        bindFullCamera(controller, exposureMinIndex = -8, exposureMaxIndex = 8, exposureStepEv = 0.5f)
        vm.onExposureChange(8)
        controller.exposureCalls.clear()

        // 重绑到范围更窄的相机：原档位被夹到新上限并重新下发
        bindFullCamera(controller, exposureMinIndex = -2, exposureMaxIndex = 2, exposureStepEv = 0.5f)
        assertEquals(2, vm.state.value.exposureIndex)
        assertEquals("EV +1.0", vm.state.value.exposureLabel)
        assertEquals(listOf(2), controller.exposureCalls)
    }

    @Test
    fun captureDeletedClearsLastCaptureAndClosesPreview() {
        val prefs = FakePreferences(lastCapture = PHOTO_CAPTURE)
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        vm.openPreview()
        assertTrue(vm.state.value.previewVisible)

        vm.onCaptureDeleted(PHOTO_CAPTURE)
        val state = vm.state.value
        assertNull(state.lastCapture)
        assertFalse(state.previewVisible)
        assertNull(prefs.lastCapture)
        assertEquals(1, prefs.captureClears)
        assertEquals("已删除照片", state.message)
    }

    @Test
    fun captureDeletedStaleCaptureDoesNotClearNewerOne() {
        val prefs = FakePreferences(lastCapture = VIDEO_CAPTURE)
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        vm.openPreview()

        vm.onCaptureDeleted(PHOTO_CAPTURE)
        val state = vm.state.value
        assertEquals(VIDEO_CAPTURE, state.lastCapture)
        assertFalse(state.previewVisible)
        assertEquals(VIDEO_CAPTURE, prefs.lastCapture)
        assertEquals(0, prefs.captureClears)
        assertNull(state.message)
    }

    @Test
    fun captureDeleteFailureKeepsCaptureAndReportsReason() {
        val prefs = FakePreferences(lastCapture = VIDEO_CAPTURE)
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller)
        vm.openPreview()

        vm.onCaptureDeleteFailed(VIDEO_CAPTURE, "文件被占用")
        assertEquals(VIDEO_CAPTURE, vm.state.value.lastCapture)
        assertTrue(vm.state.value.previewVisible)
        assertEquals("删除失败：文件被占用", vm.state.value.message)
        assertEquals(0, prefs.captureClears)

        vm.onCaptureDeleteFailed(PHOTO_CAPTURE, "忽略")
        assertEquals("删除失败：文件被占用", vm.state.value.message)
    }

    @Test
    fun shareUnavailableShowsMessage() {
        val vm = CameraViewModel(controller, preferences) { now }
        vm.onShareUnavailable()
        assertEquals("没有可用于分享的应用", vm.state.value.message)
    }

    @Test
    fun switchLensResetsExposureAndForwardsZero() {
        val vm = CameraViewModel(controller, preferences) { now }
        bindFullCamera(controller, exposureMinIndex = -4, exposureMaxIndex = 4, exposureStepEv = 0.5f)
        vm.onExposureChange(2)
        controller.exposureCalls.clear()

        vm.switchLens()
        assertEquals(CameraLens.FRONT, vm.state.value.lens)
        assertEquals(0, vm.state.value.exposureIndex)
        assertEquals(listOf(0), controller.exposureCalls)

        // 从 0 EV 切换镜头不额外下发归零
        bindFullCamera(controller, lens = CameraLens.FRONT, exposureMinIndex = -4, exposureMaxIndex = 4)
        controller.exposureCalls.clear()
        vm.switchLens()
        assertEquals(CameraLens.BACK, vm.state.value.lens)
        assertTrue(controller.exposureCalls.isEmpty())
    }

    @Test
    fun videoStabilizationTogglePersistsAndForwardsWhenSupported() {
        val prefs = FakePreferences()
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller, hasVideoStabilization = true)
        assertTrue(vm.state.value.hasVideoStabilization)
        assertTrue(vm.state.value.settings.videoStabilizationEnabled)
        assertFalse(vm.state.value.isVideoStabilizationActive)
        val saves = prefs.settingsSaves

        vm.selectMode(CaptureMode.VIDEO)
        assertTrue(vm.state.value.isVideoStabilizationActive)

        vm.setVideoStabilizationEnabled(false)
        assertFalse(vm.state.value.settings.videoStabilizationEnabled)
        assertFalse(prefs.settings.videoStabilizationEnabled)
        assertFalse(vm.state.value.isVideoStabilizationActive)
        assertEquals(false, controller.receivedSettings?.videoStabilizationEnabled)
        assertEquals(saves + 1, prefs.settingsSaves)

        vm.setVideoStabilizationEnabled(false)
        assertEquals(saves + 1, prefs.settingsSaves)

        vm.setVideoStabilizationEnabled(true)
        assertTrue(vm.state.value.settings.videoStabilizationEnabled)
        assertTrue(vm.state.value.isVideoStabilizationActive)
        assertEquals(true, controller.receivedSettings?.videoStabilizationEnabled)
    }

    @Test
    fun videoStabilizationIgnoredAndInactiveWhenDeviceUnsupported() {
        val prefs = FakePreferences()
        val vm = CameraViewModel(controller, prefs) { now }
        bindFullCamera(controller, hasVideoStabilization = false)
        assertFalse(vm.state.value.hasVideoStabilization)
        assertFalse(vm.state.value.isVideoStabilizationActive)
        val saves = prefs.settingsSaves

        vm.selectMode(CaptureMode.VIDEO)
        assertFalse(vm.state.value.isVideoStabilizationActive)
        // 设备不支持时开关置灰，直接调用也不改变偏好
        vm.setVideoStabilizationEnabled(false)
        assertTrue(vm.state.value.settings.videoStabilizationEnabled)
        assertEquals(saves, prefs.settingsSaves)
        assertTrue(controller.receivedSettings?.videoStabilizationEnabled == true)
    }

    @Test
    fun cameraBoundUpdatesVideoStabilizationCapabilityAcrossLenses() {
        val vm = CameraViewModel(controller, preferences) { now }
        vm.selectMode(CaptureMode.VIDEO)
        bindFullCamera(controller, hasVideoStabilization = true)
        assertTrue(vm.state.value.hasVideoStabilization)
        assertTrue(vm.state.value.isVideoStabilizationActive)

        bindFullCamera(controller, lens = CameraLens.FRONT, hasFlashUnit = false, hasVideoStabilization = false)
        assertFalse(vm.state.value.hasVideoStabilization)
        assertFalse(vm.state.value.isVideoStabilizationActive)
    }
}
