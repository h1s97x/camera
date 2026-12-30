package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExposurePolicyTest {

    @Test
    fun rangeSupportAndClamp() {
        assertFalse(ExposurePolicy.isSupported(0, 0))
        assertFalse(ExposurePolicy.isSupported(2, 2))
        assertTrue(ExposurePolicy.isSupported(-6, 6))
        assertEquals(-6, ExposurePolicy.clampIndex(-99, -6, 6))
        assertEquals(6, ExposurePolicy.clampIndex(99, -6, 6))
        assertEquals(2, ExposurePolicy.clampIndex(2, 6, -6))
    }

    @Test
    fun evConversionUsesStepAndRoundsToIndex() {
        assertEquals(1f / 3f, ExposurePolicy.stepEv(0f))
        assertEquals(1f / 3f, ExposurePolicy.stepEv(-1f))
        assertEquals(1f / 3f, ExposurePolicy.stepEv(Float.NaN))
        assertEquals(0.5f, ExposurePolicy.stepEv(0.5f))

        assertEquals(1.5f, ExposurePolicy.evForIndex(3, 0.5f), 0.0001f)
        assertEquals(3, ExposurePolicy.indexForEv(1.5f, 0.5f, -6, 6))
        assertEquals(0, ExposurePolicy.indexForEv(0f, 0.5f, -6, 6))
        assertEquals(-5, ExposurePolicy.indexForEv(-2.4f, 0.5f, -6, 6))
        assertEquals(6, ExposurePolicy.indexForEv(99f, 0.5f, -6, 6))
        assertEquals(-6, ExposurePolicy.indexForEv(-99f, 0.5f, -6, 6))
        assertEquals(0, ExposurePolicy.indexForEv(Float.NaN, 0.5f, -6, 6))
    }

    @Test
    fun verticalDragUpBrightensAndDownDarkens() {
        val step = 0.5f
        // 向上拖动（dy 为负）增加曝光：拖动 100px 且 200px/EV => +0.5EV => +1 档
        assertEquals(2, ExposurePolicy.indexForDrag(1, -100f, 200f, step, -6, 6))
        // 向下拖动降低曝光
        assertEquals(0, ExposurePolicy.indexForDrag(1, 100f, 200f, step, -6, 6))
        // 无位移保持原档
        assertEquals(3, ExposurePolicy.indexForDrag(3, 0f, 200f, step, -6, 6))
        // 超出设备范围时夹取
        assertEquals(6, ExposurePolicy.indexForDrag(0, -5000f, 200f, step, -6, 6))
        assertEquals(-6, ExposurePolicy.indexForDrag(0, 5000f, 200f, step, -6, 6))
        // 非法像素比例回退默认值（-200px / 200px = +1EV，起始 2 档 1.0EV → 2.0EV → 索引 4）、NaN 位移不改变起始档
        assertEquals(1, ExposurePolicy.indexForDrag(1, Float.NaN, 0f, step, 0, 6))
        assertEquals(4, ExposurePolicy.indexForDrag(2, -200f, -1f, step, 0, 6))
    }

    @Test
    fun labelFormatsSignAndOneDecimal() {
        assertEquals("EV 0.0", ExposurePolicy.label(0, 0.5f))
        assertEquals("EV +1.5", ExposurePolicy.label(3, 0.5f))
        assertEquals("EV -1.0", ExposurePolicy.label(-2, 0.5f))
        assertEquals("EV +0.3", ExposurePolicy.label(1, 1f / 3f))
        assertEquals("EV 0.0", ExposurePolicy.label(0, 0f))
    }

    @Test
    fun fractionMapsRangeFromBottomToTop() {
        assertEquals(0f, ExposurePolicy.fraction(-6, -6, 6))
        assertEquals(1f, ExposurePolicy.fraction(6, -6, 6))
        assertEquals(0.5f, ExposurePolicy.fraction(0, -6, 6))
        assertEquals(0.5f, ExposurePolicy.fraction(0, 0, 0))
        assertEquals(0f, ExposurePolicy.fraction(-99, -6, 6))
        assertEquals(1f, ExposurePolicy.fraction(99, -6, 6))
    }
}
