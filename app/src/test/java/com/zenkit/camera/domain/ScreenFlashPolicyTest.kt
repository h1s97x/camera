package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreenFlashPolicyTest {

    @Test
    fun frontPhotoWithFlashOnUsesScreenFlash() {
        assertTrue(ScreenFlashPolicy.shouldFlash(CameraLens.FRONT, FlashMode.ON, CaptureMode.PHOTO))
        assertTrue(ScreenFlashPolicy.LIGHT_MS > 0L)
    }

    @Test
    fun backCameraNeverUsesScreenFlash() {
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.BACK, FlashMode.ON, CaptureMode.PHOTO))
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.BACK, FlashMode.AUTO, CaptureMode.PHOTO))
    }

    @Test
    fun frontPhotoRequiresFlashOn() {
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.FRONT, FlashMode.OFF, CaptureMode.PHOTO))
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.FRONT, FlashMode.AUTO, CaptureMode.PHOTO))
    }

    @Test
    fun videoModeNeverUsesScreenFlash() {
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.FRONT, FlashMode.ON, CaptureMode.VIDEO))
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.FRONT, FlashMode.AUTO, CaptureMode.VIDEO))
        assertFalse(ScreenFlashPolicy.shouldFlash(CameraLens.BACK, FlashMode.ON, CaptureMode.VIDEO))
    }
}
