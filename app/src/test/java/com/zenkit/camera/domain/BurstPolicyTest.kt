package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BurstPolicyTest {

    @Test
    fun burstShotCountIsFive() {
        assertEquals(5, BurstPolicy.SHOT_COUNT)
    }

    @Test
    fun countOptionsCoverThreeFiveTenAndValidate() {
        assertEquals(listOf(3, 5, 10), BurstPolicy.COUNT_OPTIONS)
        assertTrue(BurstPolicy.isValidCount(3))
        assertTrue(BurstPolicy.isValidCount(5))
        assertTrue(BurstPolicy.isValidCount(10))
        assertFalse(BurstPolicy.isValidCount(1))
        assertFalse(BurstPolicy.isValidCount(6))
        assertFalse(BurstPolicy.isValidCount(0))
        assertFalse(BurstPolicy.isValidCount(-5))
    }

    @Test
    fun canStartBurstOnlyInReadyIdlePhotoMode() {
        assertTrue(
            BurstPolicy.canStartBurst(
                mode = CaptureMode.PHOTO,
                recording = RecordingStatus.IDLE,
                photoBusy = false,
                countingDown = false,
                cameraReady = true,
            ),
        )
        assertFalse(
            BurstPolicy.canStartBurst(
                mode = CaptureMode.VIDEO,
                recording = RecordingStatus.IDLE,
                photoBusy = false,
                countingDown = false,
                cameraReady = true,
            ),
        )
        assertFalse(
            BurstPolicy.canStartBurst(
                mode = CaptureMode.PHOTO,
                recording = RecordingStatus.RECORDING,
                photoBusy = false,
                countingDown = false,
                cameraReady = true,
            ),
        )
        assertFalse(
            BurstPolicy.canStartBurst(
                mode = CaptureMode.PHOTO,
                recording = RecordingStatus.IDLE,
                photoBusy = true,
                countingDown = false,
                cameraReady = true,
            ),
        )
        assertFalse(
            BurstPolicy.canStartBurst(
                mode = CaptureMode.PHOTO,
                recording = RecordingStatus.IDLE,
                photoBusy = false,
                countingDown = true,
                cameraReady = true,
            ),
        )
        assertFalse(
            BurstPolicy.canStartBurst(
                mode = CaptureMode.PHOTO,
                recording = RecordingStatus.IDLE,
                photoBusy = false,
                countingDown = false,
                cameraReady = false,
            ),
        )
    }

    @Test
    fun progressTextShowsCurrentShotAndHidesWhenDone() {
        assertEquals("连拍 1/5", BurstPolicy.progressText(total = 5, completed = 0))
        assertEquals("连拍 3/5", BurstPolicy.progressText(total = 5, completed = 2))
        assertNull(BurstPolicy.progressText(total = 5, completed = 5))
        assertNull(BurstPolicy.progressText(total = 1, completed = 0))
        assertNull(BurstPolicy.progressText(total = 0, completed = 0))
    }
}
