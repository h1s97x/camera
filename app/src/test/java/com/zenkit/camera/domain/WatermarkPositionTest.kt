package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WatermarkPositionTest {

    @Test
    fun labelsAndDirectionsMatchCorners() {
        assertEquals(listOf("左下", "右下", "左上", "右上"), WatermarkPosition.entries.map { it.label })
        assertTrue(!WatermarkPosition.BOTTOM_LEFT.isRight && !WatermarkPosition.BOTTOM_LEFT.isTop)
        assertTrue(WatermarkPosition.BOTTOM_RIGHT.isRight && !WatermarkPosition.BOTTOM_RIGHT.isTop)
        assertTrue(!WatermarkPosition.TOP_LEFT.isRight && WatermarkPosition.TOP_LEFT.isTop)
        assertTrue(WatermarkPosition.TOP_RIGHT.isRight && WatermarkPosition.TOP_RIGHT.isTop)
    }

    @Test
    fun bottomLeftMatchesLegacyGeometry() {
        val layout = WatermarkGeometry.compute(width = 1000f, height = 1333f, textWidth = 300f, position = WatermarkPosition.BOTTOM_LEFT)
        assertEquals(45f, layout.barLeft)
        assertEquals(45f + 8f, layout.barRight)
        assertEquals(45f + 8f + 18f, layout.textLeft)
        assertEquals(1333f - 45f, layout.dateBaseline)
        assertEquals(layout.dateBaseline - 30f * 1.65f, layout.titleBaseline)
        assertEquals(layout.titleBaseline - 40f * 0.92f, layout.barTop)
        assertEquals(layout.dateBaseline + 30f * 0.22f, layout.barBottom)
    }

    @Test
    fun rightCornersMirrorTextAndBarInsideBounds() {
        val wide = WatermarkGeometry.compute(1000f, 1333f, textWidth = 300f, position = WatermarkPosition.BOTTOM_RIGHT)
        assertEquals(1000f - 45f - 300f, wide.textLeft)
        assertEquals(wide.textLeft - 18f - 8f, wide.barLeft)
        assertTrue(wide.barLeft >= 45f)
        assertTrue(wide.textLeft + 300f <= 1000f - 45f + 0.01f)

        // 文本超出可用宽度时仍保证竖条与文字不越出左边距
        val overflow = WatermarkGeometry.compute(1000f, 1333f, textWidth = 2000f, position = WatermarkPosition.TOP_RIGHT)
        assertEquals(45f + 8f + 18f, overflow.textLeft)
        assertEquals(45f, overflow.barLeft)
    }

    @Test
    fun topCornersMirrorVerticalBounds() {
        val bottom = WatermarkGeometry.compute(1080f, 1440f, textWidth = 400f, position = WatermarkPosition.BOTTOM_LEFT)
        val top = WatermarkGeometry.compute(1080f, 1440f, textWidth = 400f, position = WatermarkPosition.TOP_LEFT)
        val margin = 1080f * 0.045f
        assertTrue(kotlin.math.abs(top.barTop - margin) < 0.01f)
        assertTrue(top.dateBaseline > top.titleBaseline)
        assertTrue(top.barBottom > top.dateBaseline)
        assertTrue(top.barTop < bottom.barTop)
        assertEquals(bottom.barLeft, top.barLeft)
        assertEquals(bottom.textLeft, top.textLeft)
    }

    @Test
    fun negativeTextWidthIsSanitized() {
        val layout = WatermarkGeometry.compute(1000f, 1333f, textWidth = -100f, position = WatermarkPosition.BOTTOM_RIGHT)
        assertEquals(1000f - 45f, layout.textLeft)
        assertEquals(layout.textLeft - 18f - 8f, layout.barLeft)
    }
}
