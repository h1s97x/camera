package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelPolicyTest {

    @Test
    fun uprightDeviceIsLevel() {
        val degrees = LevelPolicy.tiltDegrees(0f, 9.8f, 0f)
        assertEquals(0f, degrees)
        assertTrue(LevelPolicy.isLevel(degrees!!))
        assertEquals("水平仪，已水平", LevelPolicy.accessibilityLabel(degrees))
    }

    @Test
    fun tiltDirectionAndMagnitudeFollowAccelerometer() {
        // 横向重力约 4.9、纵向约 8.49 → 约 30°
        val degrees = LevelPolicy.tiltDegrees(4.9f, 8.49f)
        assertEquals(30f, degrees!!, absoluteTolerance = 0.1f)
        assertFalse(LevelPolicy.isLevel(degrees))

        val negative = LevelPolicy.tiltDegrees(-4.9f, 8.49f)
        assertEquals(-30f, negative!!, absoluteTolerance = 0.1f)
        assertEquals(-30f, LevelPolicy.displayAngle(negative), absoluteTolerance = 0.01f)
        assertEquals("水平仪，倾斜 30 度", LevelPolicy.accessibilityLabel(negative))
    }

    @Test
    fun invalidOrWeightlessInputDegradesSilently() {
        assertNull(LevelPolicy.tiltDegrees(Float.NaN, 9.8f))
        assertNull(LevelPolicy.tiltDegrees(0f, Float.POSITIVE_INFINITY))
        assertNull(LevelPolicy.tiltDegrees(0f, 0f, 0f))
        assertNull(LevelPolicy.tiltDegrees(0.1f, 0.2f, 0.1f))
    }

    @Test
    fun displayAngleClampsToVisibleRange() {
        assertEquals(LevelPolicy.MAX_DISPLAY_DEGREES, LevelPolicy.displayAngle(75f))
        assertEquals(-LevelPolicy.MAX_DISPLAY_DEGREES, LevelPolicy.displayAngle(-120f))
        assertEquals(12.5f, LevelPolicy.displayAngle(12.5f))
        assertEquals(0f, LevelPolicy.displayAngle(Float.NaN))
    }

    @Test
    fun levelToleranceBoundary() {
        assertTrue(LevelPolicy.isLevel(0f))
        assertTrue(LevelPolicy.isLevel(1.5f))
        assertTrue(LevelPolicy.isLevel(-1.5f))
        assertFalse(LevelPolicy.isLevel(1.6f))
        assertFalse(LevelPolicy.isLevel(Float.NaN))
        assertEquals("水平仪，倾斜 2 度", LevelPolicy.accessibilityLabel(1.8f))
        assertEquals("水平仪，倾斜 2 度", LevelPolicy.accessibilityLabel(-1.6f))
    }
}
