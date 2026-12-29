package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CameraModeTest {

    @Test
    fun lensToggleSwitchesBetweenFrontAndBack() {
        assertEquals(CameraLens.FRONT, CameraLens.BACK.toggled())
        assertEquals(CameraLens.BACK, CameraLens.FRONT.toggled())
        assertEquals("后置摄像头", CameraLens.BACK.label)
        assertEquals("前置摄像头", CameraLens.FRONT.label)
    }

    @Test
    fun flashModeCyclesOffAutoOn() {
        assertEquals(FlashMode.AUTO, FlashMode.OFF.next())
        assertEquals(FlashMode.ON, FlashMode.AUTO.next())
        assertEquals(FlashMode.OFF, FlashMode.ON.next())
        // 连续循环三次回到原点
        var mode = FlashMode.OFF
        repeat(3) { mode = mode.next() }
        assertEquals(FlashMode.OFF, mode)
    }

    @Test
    fun onlyOnTurnsTorchOn() {
        assertFalse(FlashMode.OFF.torchOn)
        assertFalse(FlashMode.AUTO.torchOn)
        assertTrue(FlashMode.ON.torchOn)
        assertEquals("关", FlashMode.OFF.shortLabel)
        assertEquals("自动", FlashMode.AUTO.shortLabel)
        assertEquals("开", FlashMode.ON.shortLabel)
        assertEquals("闪光灯关闭", FlashMode.OFF.label)
        assertEquals("自动闪光", FlashMode.AUTO.label)
        assertEquals("闪光灯开启", FlashMode.ON.label)
    }

    @Test
    fun captureModeLabels() {
        assertEquals("拍照", CaptureMode.PHOTO.label)
        assertEquals("视频", CaptureMode.VIDEO.label)
        assertEquals(RecordingStatus.IDLE, RecordingStatus.entries.first())
        assertEquals(RecordingStatus.PAUSED, RecordingStatus.entries.last())
    }
}
