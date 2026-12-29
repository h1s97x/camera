package com.zenkit.camera.ui

import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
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
}
