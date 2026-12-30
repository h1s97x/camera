package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoResolutionTest {

    @Test
    fun labelsDetailsAndDefaultMatchTiers() {
        assertEquals(
            listOf("标准", "高清", "原图"),
            PhotoResolution.entries.map { it.label },
        )
        assertEquals(listOf(1920, 4096, null), PhotoResolution.entries.map { it.maxLongEdge })
        assertEquals(PhotoResolution.ORIGINAL, CameraSettings().photoResolution)
        assertEquals("保留相机原始分辨率", PhotoResolution.ORIGINAL.detail)
        assertTrue("1920" in PhotoResolution.STANDARD.detail)
        assertTrue("4096" in PhotoResolution.HIGH.detail)
    }

    @Test
    fun targetSizeDownscalesLongEdgeEquallyWithoutUpscaling() {
        assertEquals(1440 to 1920, PhotoResolution.STANDARD.targetSize(3000, 4000))
        assertEquals(1920 to 1440, PhotoResolution.STANDARD.targetSize(4000, 3000))
        assertEquals(1920 to 1080, PhotoResolution.STANDARD.targetSize(3840, 2160))
        assertEquals(1920 to 1440, PhotoResolution.STANDARD.targetSize(1920, 1440))
        assertEquals(4096 to 3072, PhotoResolution.HIGH.targetSize(8000, 6000))
        assertEquals(1280 to 720, PhotoResolution.HIGH.targetSize(1280, 720))
        assertEquals(3000 to 4000, PhotoResolution.ORIGINAL.targetSize(3000, 4000))
    }

    @Test
    fun targetSizeKeepsSquareAndSmallOrInvalidDimensionsSafe() {
        assertEquals(1920 to 1920, PhotoResolution.STANDARD.targetSize(3000, 3000))
        assertEquals(1 to 1, PhotoResolution.STANDARD.targetSize(1, 1))
        assertEquals(0 to 0, PhotoResolution.STANDARD.targetSize(0, 0))
        assertEquals(-10 to 20, PhotoResolution.HIGH.targetSize(-10, 20))
    }
}
