package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecordingStoragePolicyTest {

    @Test
    fun higherQualityRequiresMoreFreeSpace() {
        val hd = RecordingStoragePolicy.minFreeBytes(VideoQuality.HD_720P)
        val fhd = RecordingStoragePolicy.minFreeBytes(VideoQuality.FHD_1080P)
        val uhd = RecordingStoragePolicy.minFreeBytes(VideoQuality.UHD_4K)
        assertTrue(hd > 0L)
        assertTrue(hd < fhd)
        assertTrue(fhd < uhd)
    }

    @Test
    fun canStartRecordingAtExactBoundaryOnly() {
        val need = RecordingStoragePolicy.minFreeBytes(VideoQuality.FHD_1080P)
        assertTrue(RecordingStoragePolicy.canStartRecording(need, VideoQuality.FHD_1080P))
        assertTrue(RecordingStoragePolicy.canStartRecording(need + 1L, VideoQuality.FHD_1080P))
        assertFalse(RecordingStoragePolicy.canStartRecording(need - 1L, VideoQuality.FHD_1080P))
        assertFalse(RecordingStoragePolicy.canStartRecording(0L, VideoQuality.HD_720P))
    }

    @Test
    fun shortageMessageNamesQualityAndRequiredMegabytes() {
        val message = RecordingStoragePolicy.shortageMessage(VideoQuality.UHD_4K)
        assertTrue("4K" in message)
        assertTrue("400 MB" in message)
        assertEquals(message, RecordingStoragePolicy.shortageMessage(VideoQuality.UHD_4K))
    }
}
