package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoAspectRatioTest {

    @Test
    fun labelsAndPortraitDimensionsCoverCommonRatios() {
        assertEquals(
            listOf("4:3", "1:1", "16:9"),
            PhotoAspectRatio.entries.map { it.label },
        )
        assertEquals(
            listOf("3:4", "1:1", "9:16"),
            PhotoAspectRatio.entries.map { it.portraitLabel },
        )
        assertEquals(PhotoAspectRatio.RATIO_4_3, PhotoAspectRatio.DEFAULT)
        assertEquals(PhotoAspectRatio.DEFAULT, CameraSettings().photoAspectRatio)
    }

    @Test
    fun portraitAspectMatchesWidthOverHeight() {
        assertEquals(0.75f, PhotoAspectRatio.RATIO_4_3.portraitAspect)
        assertEquals(1f, PhotoAspectRatio.RATIO_1_1.portraitAspect)
        assertEquals(9f / 16f, PhotoAspectRatio.RATIO_16_9.portraitAspect)
        for (ratio in PhotoAspectRatio.entries) {
            assertTrue(ratio.portraitWidth > 0 && ratio.portraitHeight > 0)
        }
    }

    @Test
    fun nextCyclesThroughAllRatiosAndWraps() {
        assertEquals(PhotoAspectRatio.RATIO_1_1, PhotoAspectRatio.RATIO_4_3.next())
        assertEquals(PhotoAspectRatio.RATIO_16_9, PhotoAspectRatio.RATIO_1_1.next())
        assertEquals(PhotoAspectRatio.RATIO_4_3, PhotoAspectRatio.RATIO_16_9.next())
    }
}
