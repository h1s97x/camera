package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShutterPolicyTest {

    @Test
    fun photoShutterTakesPhotoWhenIdle() {
        assertEquals(
            ShutterAction.TAKE_PHOTO,
            ShutterPolicy.shutterAction(CaptureMode.PHOTO, RecordingStatus.IDLE, photoBusy = false),
        )
    }

    @Test
    fun photoShutterIgnoredWhileBusy() {
        assertEquals(
            ShutterAction.NONE,
            ShutterPolicy.shutterAction(CaptureMode.PHOTO, RecordingStatus.IDLE, photoBusy = true),
        )
    }

    @Test
    fun videoShutterStartsAndStops() {
        assertEquals(
            ShutterAction.START_VIDEO,
            ShutterPolicy.shutterAction(CaptureMode.VIDEO, RecordingStatus.IDLE, photoBusy = false),
        )
        assertEquals(
            ShutterAction.STOP_VIDEO,
            ShutterPolicy.shutterAction(CaptureMode.VIDEO, RecordingStatus.RECORDING, photoBusy = false),
        )
        assertEquals(
            ShutterAction.STOP_VIDEO,
            ShutterPolicy.shutterAction(CaptureMode.VIDEO, RecordingStatus.PAUSED, photoBusy = false),
        )
    }

    @Test
    fun secondaryActionOnlyInVideoMode() {
        assertEquals(SecondaryAction.NONE, ShutterPolicy.secondaryAction(CaptureMode.PHOTO, RecordingStatus.RECORDING))
        assertEquals(SecondaryAction.PAUSE, ShutterPolicy.secondaryAction(CaptureMode.VIDEO, RecordingStatus.RECORDING))
        assertEquals(SecondaryAction.RESUME, ShutterPolicy.secondaryAction(CaptureMode.VIDEO, RecordingStatus.PAUSED))
        assertEquals(SecondaryAction.NONE, ShutterPolicy.secondaryAction(CaptureMode.VIDEO, RecordingStatus.IDLE))
    }

    @Test
    fun locksDuringRecording() {
        assertFalse(ShutterPolicy.canSwitchLens(RecordingStatus.RECORDING))
        assertFalse(ShutterPolicy.canSwitchLens(RecordingStatus.PAUSED))
        assertTrue(ShutterPolicy.canSwitchLens(RecordingStatus.IDLE))
        assertFalse(ShutterPolicy.canSwitchMode(RecordingStatus.RECORDING))
        assertFalse(ShutterPolicy.canOpenSettings(RecordingStatus.PAUSED))
        assertTrue(ShutterPolicy.canOpenSettings(RecordingStatus.IDLE))
    }

    @Test
    fun lensSwitchRequiresTargetCamera() {
        assertTrue(
            ShutterPolicy.canSwitchLens(
                RecordingStatus.IDLE, CameraLens.BACK, hasFront = true, hasBack = true,
            ),
        )
        assertFalse(
            ShutterPolicy.canSwitchLens(
                RecordingStatus.IDLE, CameraLens.BACK, hasFront = false, hasBack = true,
            ),
        )
        assertFalse(
            ShutterPolicy.canSwitchLens(
                RecordingStatus.RECORDING, CameraLens.BACK, hasFront = true, hasBack = true,
            ),
        )
    }

    @Test
    fun flashCyclesOffAutoOn() {
        assertEquals(FlashMode.AUTO, FlashMode.OFF.next())
        assertEquals(FlashMode.ON, FlashMode.AUTO.next())
        assertEquals(FlashMode.OFF, FlashMode.ON.next())
        assertTrue(FlashMode.ON.torchOn)
        assertFalse(FlashMode.AUTO.torchOn)
    }

    @Test
    fun lensToggles() {
        assertEquals(CameraLens.FRONT, CameraLens.BACK.toggled())
        assertEquals(CameraLens.BACK, CameraLens.FRONT.toggled())
    }

    @Test
    fun videoShutterIgnoresPhotoBusyFlag() {
        assertEquals(
            ShutterAction.START_VIDEO,
            ShutterPolicy.shutterAction(CaptureMode.VIDEO, RecordingStatus.IDLE, photoBusy = true),
        )
        assertEquals(
            ShutterAction.STOP_VIDEO,
            ShutterPolicy.shutterAction(CaptureMode.VIDEO, RecordingStatus.PAUSED, photoBusy = true),
        )
    }

    @Test
    fun lensSwitchFromFrontRequiresBackCamera() {
        assertTrue(ShutterPolicy.canSwitchLens(RecordingStatus.IDLE, CameraLens.FRONT, hasFront = true, hasBack = true))
        assertFalse(ShutterPolicy.canSwitchLens(RecordingStatus.IDLE, CameraLens.FRONT, hasFront = true, hasBack = false))
        assertFalse(ShutterPolicy.canSwitchLens(RecordingStatus.PAUSED, CameraLens.FRONT, hasFront = true, hasBack = true))
    }

    @Test
    fun settingsLockedWhilePaused() {
        assertFalse(ShutterPolicy.canOpenSettings(RecordingStatus.PAUSED))
        assertFalse(ShutterPolicy.canSwitchMode(RecordingStatus.PAUSED))
    }

    @Test
    fun previewLockedWhileRecordingOrPaused() {
        assertTrue(ShutterPolicy.canOpenPreview(RecordingStatus.IDLE))
        assertFalse(ShutterPolicy.canOpenPreview(RecordingStatus.RECORDING))
        assertFalse(ShutterPolicy.canOpenPreview(RecordingStatus.PAUSED))
    }
}
