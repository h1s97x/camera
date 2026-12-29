package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ZoomPolicyTest {

    @Test
    fun clampKeepsRatioWithinBounds() {
        assertEquals(1f, ZoomPolicy.clamp(1f, 1f, 10f))
        assertEquals(1f, ZoomPolicy.clamp(0.5f, 1f, 10f))
        assertEquals(10f, ZoomPolicy.clamp(50f, 1f, 10f))
        assertEquals(1f, ZoomPolicy.clamp(Float.NaN, 1f, 10f))
        assertEquals(2f, ZoomPolicy.clamp(2f, 0.6f, 5f))
    }

    @Test
    fun pinchMultipliesAndClamps() {
        assertEquals(2f, ZoomPolicy.applyPinch(1.5f, 4f / 3f, 1f, 5f), 0.0001f)
        assertEquals(5f, ZoomPolicy.applyPinch(4f, 2f, 1f, 5f))
        assertEquals(1f, ZoomPolicy.applyPinch(1f, 0.5f, 1f, 5f))
        assertEquals(1.5f, ZoomPolicy.applyPinch(1.5f, 0f, 1f, 5f))
        assertEquals(1.5f, ZoomPolicy.applyPinch(1.5f, Float.NaN, 1f, 5f))
    }

    @Test
    fun linearZoomFollowsFieldOfView() {
        // 0.6x 超广角到 6x：linear=0.5 时 ratio = 0.6 * sqrt(10)
        val mid = ZoomPolicy.ratioForLinear(0.5f, 0.6f, 6f)
        assertEquals(0.6f * kotlin.math.sqrt(10f), mid, 0.001f)
        assertEquals(0.6f, ZoomPolicy.ratioForLinear(0f, 0.6f, 6f), 0.001f)
        assertEquals(6f, ZoomPolicy.ratioForLinear(1f, 0.6f, 6f), 0.001f)
        assertEquals(0.5f, ZoomPolicy.linearForRatio(mid, 0.6f, 6f), 0.001f)
        assertEquals(0f, ZoomPolicy.linearForRatio(0.6f, 0.6f, 6f), 0.001f)
        assertEquals(1f, ZoomPolicy.linearForRatio(6f, 0.6f, 6f), 0.001f)
    }

    @Test
    fun linearZoomDegradesWhenNoRange() {
        assertEquals(1f, ZoomPolicy.ratioForLinear(0.7f, 1f, 1f))
        assertEquals(0f, ZoomPolicy.linearForRatio(1f, 1f, 1f))
    }

    @Test
    fun labels() {
        assertEquals("1.0x", ZoomPolicy.formatLabel(1f))
        assertEquals("2.4x", ZoomPolicy.formatLabel(2.44f))
        assertEquals("12x", ZoomPolicy.formatLabel(12.3f))
        assertEquals("1x", ZoomPolicy.formatChip(1f))
        assertEquals("2x", ZoomPolicy.formatChip(2.02f))
        assertEquals("0.6x", ZoomPolicy.formatChip(0.6f))
        assertEquals("1.4x", ZoomPolicy.formatChip(1.4f))
    }

    @Test
    fun presetsByCapability() {
        assertEquals(listOf(0.6f, 1f, 2f, 5f), ZoomPolicy.presets(0.6f, 10f))
        assertEquals(listOf(1f, 2f, 5f), ZoomPolicy.presets(1f, 8f))
        assertEquals(listOf(1f, 2f), ZoomPolicy.presets(1f, 4.9f))
        assertEquals(listOf(1f), ZoomPolicy.presets(1f, 1.5f))
        assertEquals(listOf(1f), ZoomPolicy.presets(1f, 1f))
        assertTrue(ZoomPolicy.presets(0.5f, 4f).contains(0.5f))
    }

    @Test
    fun selectedPresetWithinTolerance() {
        val presets = listOf(1f, 2f)
        assertEquals(2f, ZoomPolicy.selectedPreset(1.9f, presets))
        assertEquals(1f, ZoomPolicy.selectedPreset(1.1f, presets))
        assertNull(ZoomPolicy.selectedPreset(1.5f, presets))
        assertNull(ZoomPolicy.selectedPreset(1f, emptyList()))
    }

    @Test
    fun clampSanitizesInvalidBoundsAndRatio() {
        assertEquals(1f, ZoomPolicy.clamp(0f, 1f, 5f))
        assertEquals(1f, ZoomPolicy.clamp(-3f, 1f, 5f))
        assertEquals(5f, ZoomPolicy.clamp(9f, 5f, 2f))
        assertEquals(1f, ZoomPolicy.clamp(2f, Float.NaN, Float.POSITIVE_INFINITY))
        assertEquals(1f, ZoomPolicy.clamp(Float.NEGATIVE_INFINITY, 1f, 2f))
    }

    @Test
    fun linearZoomClampsOutOfRangeInputs() {
        assertEquals(0.6f, ZoomPolicy.ratioForLinear(-2f, 0.6f, 6f), 0.0001f)
        assertEquals(6f, ZoomPolicy.ratioForLinear(3f, 0.6f, 6f), 0.0001f)
        assertEquals(0f, ZoomPolicy.linearForRatio(0.1f, 0.6f, 6f))
        assertEquals(1f, ZoomPolicy.linearForRatio(99f, 0.6f, 6f))
        assertEquals(0f, ZoomPolicy.linearForRatio(Float.NaN, 0.6f, 6f))
    }

    @Test
    fun formatLabelSanitizesNonPositiveValues() {
        assertEquals("1.0x", ZoomPolicy.formatLabel(0f))
        assertEquals("1.0x", ZoomPolicy.formatLabel(-2f))
        assertEquals("1.0x", ZoomPolicy.formatLabel(Float.NaN))
        assertEquals("10x", ZoomPolicy.formatLabel(9.96f))
    }

    @Test
    fun ratioForLinearSanitizesNaNInput() {
        assertEquals(0.6f, ZoomPolicy.ratioForLinear(Float.NaN, 0.6f, 6f), 0.0001f)
        assertEquals(6f, ZoomPolicy.ratioForLinear(Float.POSITIVE_INFINITY, 0.6f, 6f), 0.0001f)
        assertEquals(0.6f, ZoomPolicy.ratioForLinear(Float.NEGATIVE_INFINITY, 0.6f, 6f), 0.0001f)
        assertTrue(ZoomPolicy.ratioForLinear(Float.NaN, 0.6f, 6f).isFinite())
    }

    @Test
    fun presetsClampWhenMaxZoomBelowOne() {
        assertEquals(listOf(0.5f, 0.8f), ZoomPolicy.presets(0.5f, 0.8f))
        assertEquals(listOf(1f), ZoomPolicy.presets(Float.NaN, Float.NaN))
    }
}
