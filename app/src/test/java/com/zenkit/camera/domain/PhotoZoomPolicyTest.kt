package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhotoZoomPolicyTest {

    @Test
    fun clampScaleKeepsRangeAndSanitizesNonFinite() {
        assertEquals(1f, PhotoZoomPolicy.clampScale(0.2f))
        assertEquals(4f, PhotoZoomPolicy.clampScale(9f))
        assertEquals(1f, PhotoZoomPolicy.clampScale(Float.NaN))
        assertEquals(1f, PhotoZoomPolicy.clampScale(Float.NEGATIVE_INFINITY))
        assertEquals(2f, PhotoZoomPolicy.clampScale(2f))
    }

    @Test
    fun pinchZoomRespectsMinAndMax() {
        val zoomedOut = PhotoZoomPolicy.transform(
            current = PhotoZoom(scale = 1f),
            zoomDelta = 0.1f,
            panX = 50f,
            panY = 50f,
            viewWidth = 1000f,
            viewHeight = 2000f,
        )
        assertEquals(1f, zoomedOut.scale)
        assertEquals(0f, zoomedOut.offsetX)
        assertEquals(0f, zoomedOut.offsetY)

        val zoomedIn = PhotoZoomPolicy.transform(PhotoZoom(), 10f, 0f, 0f, 1000f, 2000f)
        assertEquals(4f, zoomedIn.scale)
        assertTrue(zoomedIn.isZoomed)
    }

    @Test
    fun panIsClampedWithinZoomedBounds() {
        val zoomed = PhotoZoom(scale = 2f)
        val moved = PhotoZoomPolicy.transform(zoomed, 1f, 2000f, -3000f, 1000f, 2000f)
        assertEquals(2f, moved.scale)
        assertEquals(500f, moved.offsetX)
        assertEquals(-1000f, moved.offsetY)

        val partial = PhotoZoomPolicy.transform(zoomed, 1f, 120f, -80f, 1000f, 2000f)
        assertEquals(120f, partial.offsetX)
        assertEquals(-80f, partial.offsetY)
    }

    @Test
    fun zoomingBackToOneResetsOffset() {
        val result = PhotoZoomPolicy.transform(PhotoZoom(scale = 3f, offsetX = 500f, offsetY = -400f), 0.1f, 0f, 0f, 1000f, 2000f)
        assertEquals(1f, result.scale)
        assertEquals(0f, result.offsetX)
        assertEquals(0f, result.offsetY)
        assertFalse(result.isZoomed)
    }

    @Test
    fun invalidDeltasAreIgnored() {
        val current = PhotoZoom(scale = 2f, offsetX = 100f, offsetY = -60f)
        val result = PhotoZoomPolicy.transform(current, Float.NaN, Float.POSITIVE_INFINITY, Float.NaN, 1000f, 2000f)
        assertEquals(current, result)
    }

    @Test
    fun transformSanitizesNonFiniteStateAndViewSize() {
        val dirty = PhotoZoom(scale = 2f, offsetX = Float.NaN, offsetY = Float.POSITIVE_INFINITY)
        val result = PhotoZoomPolicy.transform(dirty, 1f, 80f, -40f, Float.NaN, -500f)
        assertEquals(2f, result.scale)
        assertEquals(0f, result.offsetX)
        assertEquals(0f, result.offsetY)
        assertTrue(result.offsetX.isFinite())
        assertTrue(result.offsetY.isFinite())

        val infiniteSize = PhotoZoomPolicy.transform(
            dirty,
            Float.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY,
            Float.POSITIVE_INFINITY,
            Float.POSITIVE_INFINITY,
            Float.NEGATIVE_INFINITY,
        )
        assertEquals(dirty.scale, infiniteSize.scale)
        assertEquals(0f, infiniteSize.offsetX)
        assertEquals(0f, infiniteSize.offsetY)
        assertTrue(infiniteSize.offsetX.isFinite())
        assertTrue(infiniteSize.offsetY.isFinite())
    }

    @Test
    fun doubleTapTogglesBetweenFitAndZoomed() {
        val zoomed = PhotoZoomPolicy.toggle(PhotoZoom())
        assertEquals(PhotoZoomPolicy.DOUBLE_TAP_SCALE, zoomed.scale)
        assertTrue(zoomed.isZoomed)
        val reset = PhotoZoomPolicy.toggle(zoomed)
        assertEquals(PhotoZoom(), reset)
        assertFalse(reset.isZoomed)
    }

    @Test
    fun doubleTapAtPointKeepsTappedPointFixed() {
        val viewWidth = 1000f
        val viewHeight = 2000f
        val tapX = 750f
        val tapY = 500f
        val zoomed = PhotoZoomPolicy.toggle(PhotoZoom(), tapX, tapY, viewWidth, viewHeight)
        val scale = PhotoZoomPolicy.DOUBLE_TAP_SCALE
        assertEquals(scale, zoomed.scale)
        assertEquals(-(scale - 1f) * (tapX - viewWidth / 2f), zoomed.offsetX, 0.001f)
        assertEquals(-(scale - 1f) * (tapY - viewHeight / 2f), zoomed.offsetY, 0.001f)
        // 变换后点击点仍落在原屏幕位置：屏幕 = 中心 + 偏移 + 缩放 * (原坐标 - 中心)
        val screenX = viewWidth / 2f + zoomed.offsetX + scale * (tapX - viewWidth / 2f)
        val screenY = viewHeight / 2f + zoomed.offsetY + scale * (tapY - viewHeight / 2f)
        assertEquals(tapX, screenX, 0.001f)
        assertEquals(tapY, screenY, 0.001f)
    }

    @Test
    fun doubleTapNearEdgeClampsOffsetWithinBounds() {
        val viewWidth = 1000f
        val viewHeight = 2000f
        val zoomed = PhotoZoomPolicy.toggle(PhotoZoom(), 0f, 0f, viewWidth, viewHeight)
        val scale = PhotoZoomPolicy.DOUBLE_TAP_SCALE
        assertEquals(viewWidth * (scale - 1f) / 2f, zoomed.offsetX, 0.001f)
        assertEquals(viewHeight * (scale - 1f) / 2f, zoomed.offsetY, 0.001f)
        val maxX = viewWidth * (scale - 1f) / 2f
        val maxY = viewHeight * (scale - 1f) / 2f
        val zoomedBottomRight = PhotoZoomPolicy.toggle(PhotoZoom(), viewWidth, viewHeight, viewWidth, viewHeight)
        assertEquals(-maxX, zoomedBottomRight.offsetX, 0.001f)
        assertEquals(-maxY, zoomedBottomRight.offsetY, 0.001f)
    }

    @Test
    fun doubleTapWithInvalidPointFallsBackToCenteredZoom() {
        val centered = PhotoZoom(scale = PhotoZoomPolicy.DOUBLE_TAP_SCALE)
        assertEquals(centered, PhotoZoomPolicy.toggle(PhotoZoom(), Float.NaN, 100f, 1000f, 2000f))
        assertEquals(centered, PhotoZoomPolicy.toggle(PhotoZoom(), 100f, 100f, 0f, 2000f))
        assertEquals(centered, PhotoZoomPolicy.toggle(PhotoZoom(), 100f, 100f, -10f, 2000f))
        assertEquals(centered, PhotoZoomPolicy.toggle(PhotoZoom(), Float.POSITIVE_INFINITY, 100f, 1000f, 2000f))
    }

    @Test
    fun doubleTapWhenZoomedResetsRegardlessOfPoint() {
        val zoomed = PhotoZoom(scale = 3f, offsetX = 120f, offsetY = -80f)
        assertEquals(PhotoZoom(), PhotoZoomPolicy.toggle(zoomed, 10f, 20f, 1000f, 2000f))
    }

    @Test
    fun rotationWrapsQuarterTurnsAndReportsDegrees() {
        assertEquals(0, PhotoZoomPolicy.nextRotation(0))
        assertEquals(1, PhotoZoomPolicy.nextRotation(1))
        assertEquals(3, PhotoZoomPolicy.nextRotation(3))
        assertEquals(0, PhotoZoomPolicy.nextRotation(4))
        assertEquals(1, PhotoZoomPolicy.nextRotation(5))
        assertEquals(3, PhotoZoomPolicy.nextRotation(-1))
        assertEquals(0, PhotoZoomPolicy.nextRotation(-4))
        assertEquals(0, PhotoZoomPolicy.rotationDegrees(0))
        assertEquals(90, PhotoZoomPolicy.rotationDegrees(1))
        assertEquals(180, PhotoZoomPolicy.rotationDegrees(2))
        assertEquals(270, PhotoZoomPolicy.rotationDegrees(3))
        assertEquals(90, PhotoZoomPolicy.rotationDegrees(-3))
        assertFalse(PhotoZoomPolicy.isQuarterTurn(0))
        assertTrue(PhotoZoomPolicy.isQuarterTurn(1))
        assertFalse(PhotoZoomPolicy.isQuarterTurn(2))
        assertTrue(PhotoZoomPolicy.isQuarterTurn(3))
        assertTrue(PhotoZoomPolicy.isQuarterTurn(-1))
    }

    @Test
    fun clampOffsetLimitsPanAndSanitizesInvalidValues() {
        val zoomed = PhotoZoom(scale = 2f)
        val clamped = PhotoZoomPolicy.clampOffset(zoomed, 2000f, -3000f, 1000f, 2000f)
        assertEquals(PhotoZoom(scale = 2f, offsetX = 500f, offsetY = -1000f), clamped)

        val within = PhotoZoomPolicy.clampOffset(zoomed, 120f, -80f, 1000f, 2000f)
        assertEquals(PhotoZoom(scale = 2f, offsetX = 120f, offsetY = -80f), within)

        val atOne = PhotoZoomPolicy.clampOffset(PhotoZoom(scale = 1f), 300f, -200f, 1000f, 2000f)
        assertEquals(PhotoZoom(), atOne)

        val dirty = PhotoZoomPolicy.clampOffset(
            current = PhotoZoom(scale = Float.POSITIVE_INFINITY),
            offsetX = Float.NaN,
            offsetY = Float.POSITIVE_INFINITY,
            viewWidth = Float.NaN,
            viewHeight = -10f,
        )
        assertEquals(PhotoZoom(scale = 1f), dirty)

        val extreme = PhotoZoomPolicy.clampOffset(zoomed, 2000f, 2000f, 1000f, 2000f)
        assertEquals(500f, extreme.offsetX)
        assertEquals(1000f, extreme.offsetY)
        assertEquals(2f, extreme.scale)
    }
}
