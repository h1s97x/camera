package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CameraQualityTest {

    @Test
    fun photoQualityLabelsAndCompressionOrder() {
        assertEquals("标准", PhotoQuality.STANDARD.label)
        assertEquals("高清", PhotoQuality.HIGH.label)
        assertTrue(PhotoQuality.STANDARD.jpegQuality < PhotoQuality.HIGH.jpegQuality)
        assertEquals(90, PhotoQuality.STANDARD.jpegQuality)
        assertEquals(98, PhotoQuality.HIGH.jpegQuality)
    }

    @Test
    fun videoQualityLabelsAndResolutionOrder() {
        assertEquals(
            listOf("720P", "1080P", "4K"),
            VideoQuality.entries.map { it.label },
        )
        assertEquals(
            listOf("1280×720", "1920×1080", "3840×2160"),
            VideoQuality.entries.map { it.resolution },
        )
    }

    @Test
    fun videoBitrateTargetsFollowResolutionAndAutoIsUnset() {
        assertEquals(listOf("自动", "标准", "高"), VideoBitrate.entries.map { it.label })
        assertEquals(null, VideoBitrate.AUTO.targetMbps(VideoQuality.FHD_1080P))
        assertEquals(null, VideoBitrate.AUTO.targetBitsPerSecond(VideoQuality.FHD_1080P))
        for (quality in VideoQuality.entries) {
            val standard = VideoBitrate.STANDARD.targetMbps(quality)
            val high = VideoBitrate.HIGH.targetMbps(quality)
            assertTrue(standard != null && high != null)
            assertTrue(standard < high)
            assertEquals(standard * 1_000_000, VideoBitrate.STANDARD.targetBitsPerSecond(quality))
            assertEquals(high * 1_000_000, VideoBitrate.HIGH.targetBitsPerSecond(quality))
            assertEquals(standard * 5 / 4, high)
        }
    }

    @Test
    fun storageThresholdsGrowWithVideoQuality() {
        assertTrue(
            RecordingStoragePolicy.minFreeBytes(VideoQuality.HD_720P) <
                RecordingStoragePolicy.minFreeBytes(VideoQuality.FHD_1080P),
        )
        assertTrue(
            RecordingStoragePolicy.minFreeBytes(VideoQuality.FHD_1080P) <
                RecordingStoragePolicy.minFreeBytes(VideoQuality.UHD_4K),
        )
        assertTrue(
            RecordingStoragePolicy.estimatedBytesPerSecond(VideoQuality.HD_720P) <
                RecordingStoragePolicy.estimatedBytesPerSecond(VideoQuality.FHD_1080P),
        )
        assertTrue(
            RecordingStoragePolicy.estimatedBytesPerSecond(VideoQuality.FHD_1080P) <
                RecordingStoragePolicy.estimatedBytesPerSecond(VideoQuality.UHD_4K),
        )
    }
}
