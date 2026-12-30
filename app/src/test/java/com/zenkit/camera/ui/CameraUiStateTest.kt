package com.zenkit.camera.ui

import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.PhotoAspectRatio
import com.zenkit.camera.domain.RecordingStatus
import com.zenkit.camera.domain.SecondaryAction
import com.zenkit.camera.domain.ShutterAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CameraUiStateTest {

    private val capture = LastCapture(
        uri = "content://media/photo/1",
        kind = MediaKind.PHOTO,
        displayName = "IMG_20261229_101500.jpg",
        createdAtMs = 1_796_000_000_000L,
    )

    @Test
    fun defaultsAreIdleEmpty() {
        val state = CameraUiState()
        assertEquals(CameraSettings(), state.settings)
        assertEquals(CaptureMode.PHOTO, state.mode)
        assertEquals(ShutterAction.TAKE_PHOTO, state.shutterAction)
        assertEquals(SecondaryAction.NONE, state.secondaryAction)
        assertFalse(state.isRecording)
        assertFalse(state.isCountingDown)
        assertFalse(state.screenFlashActive)
        assertFalse(state.controlsLocked)
        assertFalse(state.canOpenPreview)
        assertFalse(state.canOpenSettings)
        assertFalse(state.canChangeFlash)
        assertNull(state.remainingText)
        assertEquals("00:00", state.timerText)
        assertEquals("1.0x", state.zoomLabel)
        assertEquals("拍照", state.shutterLabel)
    }

    @Test
    fun recordingDerivesTimerRemainingAndLocksControls() {
        val state = CameraUiState(
            mode = CaptureMode.VIDEO,
            lens = com.zenkit.camera.domain.CameraLens.BACK,
            recording = RecordingStatus.RECORDING,
            elapsedMs = 65_000L,
            remainingMs = 125_000L,
            cameraReady = true,
            hasFrontCamera = true,
            hasBackCamera = true,
            lastCapture = capture,
        )
        assertTrue(state.isRecording)
        assertTrue(state.controlsLocked)
        assertEquals(ShutterAction.STOP_VIDEO, state.shutterAction)
        assertEquals(SecondaryAction.PAUSE, state.secondaryAction)
        assertEquals("01:05", state.timerText)
        assertEquals("剩余 02:05", state.remainingText)
        assertFalse(state.canOpenPreview)
        assertFalse(state.canOpenSettings)
        assertFalse(state.canSwitchLens)
        assertFalse(state.canSwitchMode)
    }

    @Test
    fun pausedRecordingOffersResumeAndStillLocksPreview() {
        val state = CameraUiState(
            mode = CaptureMode.VIDEO,
            recording = RecordingStatus.PAUSED,
            lastCapture = capture,
        )
        assertTrue(state.controlsLocked)
        assertEquals(SecondaryAction.RESUME, state.secondaryAction)
        assertEquals(ShutterAction.STOP_VIDEO, state.shutterAction)
        assertFalse(state.canOpenPreview)
    }

    @Test
    fun previewOpensOnlyWithCaptureAndIdleRecording() {
        assertTrue(CameraUiState(lastCapture = capture).canOpenPreview)
        assertTrue(CameraUiState(lastCapture = capture, recording = RecordingStatus.IDLE).canOpenPreview)
        assertFalse(CameraUiState(lastCapture = capture, recording = RecordingStatus.RECORDING).canOpenPreview)
        assertFalse(CameraUiState(recording = RecordingStatus.IDLE).canOpenPreview)
    }

    @Test
    fun countdownAndReadyFlags() {
        val state = CameraUiState(
            countdownSecondsLeft = 3,
            cameraReady = true,
            hasFlashUnit = true,
            photoBusy = true,
        )
        assertTrue(state.isCountingDown)
        assertTrue(state.canChangeFlash)
        assertTrue(state.canOpenSettings)
        assertEquals(ShutterAction.NONE, state.shutterAction)
    }

    @Test
    fun screenFlashDisablesShutterUntilCapture() {
        val state = CameraUiState(
            lens = com.zenkit.camera.domain.CameraLens.FRONT,
            flashMode = com.zenkit.camera.domain.FlashMode.ON,
            cameraReady = true,
            screenFlashActive = true,
        )
        assertEquals(ShutterAction.NONE, state.shutterAction)
        assertEquals(ShutterAction.TAKE_PHOTO, state.copy(screenFlashActive = false).shutterAction)
        assertEquals("正在补光", state.shutterLabel)
    }

    @Test
    fun shutterPressableOnlyWhenReadyOrStoppingRecording() {
        assertFalse(CameraUiState().canPressShutter)
        assertTrue(CameraUiState(cameraReady = true).canPressShutter)
        assertFalse(CameraUiState(cameraReady = true, photoBusy = true).canPressShutter)
        assertFalse(CameraUiState(cameraReady = true, screenFlashActive = true).canPressShutter)
        assertFalse(CameraUiState(mode = CaptureMode.VIDEO).canPressShutter)
        assertTrue(CameraUiState(mode = CaptureMode.VIDEO, cameraReady = true).canPressShutter)
        // 录像中相机短暂不可用仍允许按快门结束并保存
        assertTrue(
            CameraUiState(
                mode = CaptureMode.VIDEO,
                recording = RecordingStatus.RECORDING,
                cameraReady = false,
            ).canPressShutter,
        )
        assertTrue(
            CameraUiState(
                mode = CaptureMode.VIDEO,
                recording = RecordingStatus.PAUSED,
                cameraReady = false,
            ).canPressShutter,
        )
    }

    @Test
    fun shutterLabelFollowsActionAndPendingStates() {
        assertEquals("取消倒计时", CameraUiState(countdownSecondsLeft = 3).shutterLabel)
        assertEquals("正在处理照片", CameraUiState(photoBusy = true).shutterLabel)
        assertEquals("开始录像", CameraUiState(mode = CaptureMode.VIDEO).shutterLabel)
        assertEquals(
            "停止录像并保存",
            CameraUiState(mode = CaptureMode.VIDEO, recording = RecordingStatus.RECORDING).shutterLabel,
        )
        assertEquals(
            "停止录像并保存",
            CameraUiState(mode = CaptureMode.VIDEO, recording = RecordingStatus.PAUSED).shutterLabel,
        )
        // 倒计时 / 补光优先于快门动作，避免录像时出现歧义
        assertEquals(
            "取消倒计时",
            CameraUiState(countdownSecondsLeft = 10, photoBusy = true).shutterLabel,
        )
        assertEquals(
            "正在补光",
            CameraUiState(screenFlashActive = true, photoBusy = true).shutterLabel,
        )
    }

    @Test
    fun previewAspectFollowsPhotoRatioAndKeepsVideoPortraitAspect() {
        assertEquals(0.75f, CameraUiState().previewAspectRatio)
        for (ratio in PhotoAspectRatio.entries) {
            val state = CameraUiState(settings = CameraSettings(photoAspectRatio = ratio))
            assertEquals(ratio.portraitAspect, state.previewAspectRatio)
            assertTrue(state.canCyclePhotoAspect)
        }
        assertEquals(
            9f / 16f,
            CameraUiState(
                mode = CaptureMode.VIDEO,
                settings = CameraSettings(photoAspectRatio = PhotoAspectRatio.RATIO_1_1),
            ).previewAspectRatio,
        )
        assertFalse(
            CameraUiState(
                mode = CaptureMode.VIDEO,
                settings = CameraSettings(photoAspectRatio = PhotoAspectRatio.RATIO_1_1),
            ).canCyclePhotoAspect,
        )
        assertFalse(CameraUiState(recording = RecordingStatus.RECORDING).canCyclePhotoAspect)
    }

    @Test
    fun burstProgressAndShutterLabel() {
        val idle = CameraUiState()
        assertFalse(idle.isBursting)
        assertNull(idle.burstProgressText)

        val bursting = CameraUiState(burstTotal = 5, burstCompleted = 2, photoBusy = true)
        assertTrue(bursting.isBursting)
        assertEquals("连拍 3/5", bursting.burstProgressText)
        assertEquals("正在连拍", bursting.shutterLabel)

        val done = bursting.copy(burstCompleted = 5)
        assertFalse(done.isBursting)
        assertNull(done.burstProgressText)
        assertEquals("正在处理照片", done.shutterLabel)
    }

    @Test
    fun zoomDerivedValuesUsePolicy() {
        val state = CameraUiState(
            lens = com.zenkit.camera.domain.CameraLens.BACK,
            zoomRatio = 2f,
            minZoomRatio = 0.6f,
            maxZoomRatio = 5f,
            cameraReady = true,
            hasFrontCamera = true,
            hasBackCamera = true,
        )
        assertTrue(2f in state.zoomPresets)
        assertEquals(2f, state.selectedPreset)
        assertEquals("2.0x", state.zoomLabel)
        assertTrue(state.canSwitchLens)

        val nonPreset = state.copy(zoomRatio = 3.3f)
        assertNull(nonPreset.selectedPreset)
        assertEquals("3.3x", nonPreset.zoomLabel)
    }

    @Test
    fun exposureDerivedValuesFollowRangeAndReadiness() {
        val unsupported = CameraUiState(cameraReady = true)
        assertFalse(unsupported.exposureSupported)
        assertFalse(unsupported.canAdjustExposure)
        assertEquals("EV 0.0", unsupported.exposureLabel)
        assertEquals(0.5f, unsupported.exposureFraction)

        val notReady = CameraUiState(exposureMinIndex = -6, exposureMaxIndex = 6, exposureStepEv = 0.5f)
        assertTrue(notReady.exposureSupported)
        assertFalse(notReady.canAdjustExposure)

        val ready = notReady.copy(cameraReady = true, exposureIndex = 2)
        assertTrue(ready.canAdjustExposure)
        assertEquals("EV +1.0", ready.exposureLabel)
        assertEquals((2 + 6) / 12f, ready.exposureFraction)

        val dark = ready.copy(exposureIndex = -6)
        assertEquals("EV -3.0", dark.exposureLabel)
        assertEquals(0f, dark.exposureFraction)

        val bright = ready.copy(exposureIndex = 6)
        assertEquals(1f, bright.exposureFraction)
    }

    @Test
    fun videoStabilizationActiveOnlyInVideoModeWhenSupportedAndEnabled() {
        val photo = CameraUiState(hasVideoStabilization = true, cameraReady = true)
        assertFalse(photo.isVideoStabilizationActive)

        val video = photo.copy(mode = CaptureMode.VIDEO)
        assertTrue(video.isVideoStabilizationActive)

        assertFalse(video.copy(hasVideoStabilization = false).isVideoStabilizationActive)
        assertFalse(
            video.copy(settings = CameraSettings(videoStabilizationEnabled = false))
                .isVideoStabilizationActive,
        )
    }
}
