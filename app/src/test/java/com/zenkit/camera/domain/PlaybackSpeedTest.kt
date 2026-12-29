package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackSpeedTest {

    @Test
    fun cyclesThroughOptions() {
        assertEquals(1.5f, PlaybackSpeed.next(1f))
        assertEquals(2f, PlaybackSpeed.next(1.5f))
        assertEquals(1f, PlaybackSpeed.next(2f))
    }

    @Test
    fun unknownOrNonFiniteFallsBackToDefault() {
        assertEquals(1f, PlaybackSpeed.next(3f))
        assertEquals(1f, PlaybackSpeed.next(Float.NaN))
        assertEquals(1f, PlaybackSpeed.normalize(Float.NaN))
        assertEquals(1.5f, PlaybackSpeed.normalize(1.4f))
        assertEquals(2f, PlaybackSpeed.normalize(8f))
        assertEquals(1f, PlaybackSpeed.DEFAULT)
    }

    @Test
    fun labelsSupportedOptions() {
        assertEquals("1x", PlaybackSpeed.label(1f))
        assertEquals("1.5x", PlaybackSpeed.label(1.5f))
        assertEquals("2x", PlaybackSpeed.label(2f))
        assertEquals("1x", PlaybackSpeed.label(Float.NaN))
    }
}
