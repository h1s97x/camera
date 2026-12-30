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

    @Test
    fun remainingRecordableTimeFollowsFreeSpaceAndBitrate() {
        val mb = 1024L * 1024L
        // 1080P 约 2 MB/s：400 MB 可录约 200 秒
        assertEquals(200_000L, RecordingStoragePolicy.remainingRecordableMs(400 * mb, VideoQuality.FHD_1080P))
        // 4K 约 6 MB/s：400 MB 可录约 66 秒
        assertEquals(66_000L, RecordingStoragePolicy.remainingRecordableMs(400 * mb, VideoQuality.UHD_4K))
        assertEquals(0L, RecordingStoragePolicy.remainingRecordableMs(0L, VideoQuality.HD_720P))
        assertEquals(0L, RecordingStoragePolicy.remainingRecordableMs(-1L, VideoQuality.HD_720P))
        // 极大可用空间封顶 99:59:59
        assertEquals(
            (99L * 3600L + 59L * 60L + 59L) * 1000L,
            RecordingStoragePolicy.remainingRecordableMs(Long.MAX_VALUE, VideoQuality.HD_720P),
        )
    }

    @Test
    fun remainingTimePerQualityMatchesBitrate() {
        val mb = 1024L * 1024L
        assertEquals(100_000L, RecordingStoragePolicy.remainingRecordableMs(100 * mb, VideoQuality.HD_720P))
        assertEquals(100_000L, RecordingStoragePolicy.remainingRecordableMs(200 * mb, VideoQuality.FHD_1080P))
        assertEquals(100_000L, RecordingStoragePolicy.remainingRecordableMs(600 * mb, VideoQuality.UHD_4K))
        assertEquals(0L, RecordingStoragePolicy.remainingRecordableMs(mb - 1, VideoQuality.UHD_4K))
    }

    @Test
    fun shortageMessagesForEveryQualityMentionRequiredSpace() {
        assertTrue("720P" in RecordingStoragePolicy.shortageMessage(VideoQuality.HD_720P))
        assertTrue("100 MB" in RecordingStoragePolicy.shortageMessage(VideoQuality.HD_720P))
        assertTrue("1080P" in RecordingStoragePolicy.shortageMessage(VideoQuality.FHD_1080P))
        assertTrue("200 MB" in RecordingStoragePolicy.shortageMessage(VideoQuality.FHD_1080P))
    }

    @Test
    fun highBitrateRaisesSpaceThresholdAndShortensRemainingTime() {
        val mb = 1024L * 1024L
        for (quality in VideoQuality.entries) {
            val autoNeed = RecordingStoragePolicy.minFreeBytes(quality, VideoBitrate.AUTO)
            val standardNeed = RecordingStoragePolicy.minFreeBytes(quality, VideoBitrate.STANDARD)
            val highNeed = RecordingStoragePolicy.minFreeBytes(quality, VideoBitrate.HIGH)
            assertEquals(autoNeed, standardNeed)
            assertEquals(autoNeed * 5 / 4, highNeed)
            assertTrue(highNeed > autoNeed)

            val autoRate = RecordingStoragePolicy.estimatedBytesPerSecond(quality, VideoBitrate.AUTO)
            val standardRate = RecordingStoragePolicy.estimatedBytesPerSecond(quality, VideoBitrate.STANDARD)
            val highRate = RecordingStoragePolicy.estimatedBytesPerSecond(quality, VideoBitrate.HIGH)
            assertEquals(autoRate, standardRate)
            assertEquals(autoRate * 5 / 4, highRate)
            assertTrue(highRate > autoRate)
        }
        assertEquals(125L * mb, RecordingStoragePolicy.minFreeBytes(VideoQuality.HD_720P, VideoBitrate.HIGH))
        assertEquals(250L * mb, RecordingStoragePolicy.minFreeBytes(VideoQuality.FHD_1080P, VideoBitrate.HIGH))
        assertEquals(500L * mb, RecordingStoragePolicy.minFreeBytes(VideoQuality.UHD_4K, VideoBitrate.HIGH))
        assertEquals(160_000L, RecordingStoragePolicy.remainingRecordableMs(400 * mb, VideoQuality.FHD_1080P, VideoBitrate.HIGH))
        assertEquals(80_000L, RecordingStoragePolicy.remainingRecordableMs(100 * mb, VideoQuality.HD_720P, VideoBitrate.HIGH))
        assertEquals(53_000L, RecordingStoragePolicy.remainingRecordableMs(400 * mb, VideoQuality.UHD_4K, VideoBitrate.HIGH))
    }

    @Test
    fun highBitrateBoundaryAndShortageMessageIncludeBitrateLabel() {
        val needHigh = RecordingStoragePolicy.minFreeBytes(VideoQuality.FHD_1080P, VideoBitrate.HIGH)
        assertTrue(RecordingStoragePolicy.canStartRecording(needHigh, VideoQuality.FHD_1080P, VideoBitrate.HIGH))
        assertFalse(RecordingStoragePolicy.canStartRecording(needHigh - 1L, VideoQuality.FHD_1080P, VideoBitrate.HIGH))
        // 200 MB 足够自动档但不够高码率
        assertTrue(RecordingStoragePolicy.canStartRecording(200L * 1024 * 1024, VideoQuality.FHD_1080P))
        assertFalse(RecordingStoragePolicy.canStartRecording(200L * 1024 * 1024, VideoQuality.FHD_1080P, VideoBitrate.HIGH))
        val message = RecordingStoragePolicy.shortageMessage(VideoQuality.FHD_1080P, VideoBitrate.HIGH)
        assertTrue("1080P" in message)
        assertTrue("高码率" in message)
        assertTrue("250 MB" in message)
        assertTrue("标准码率" in RecordingStoragePolicy.shortageMessage(VideoQuality.FHD_1080P, VideoBitrate.STANDARD))
    }
}
