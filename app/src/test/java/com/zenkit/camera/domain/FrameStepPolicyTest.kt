package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class FrameStepPolicyTest {

    @Test
    fun resolvesStepFromCaptureFrameRate() {
        assertEquals(33L, FrameStepPolicy.resolveStepMs(frameRate = 30f))
        assertEquals(17L, FrameStepPolicy.resolveStepMs(frameRate = 60f))
        assertEquals(42L, FrameStepPolicy.resolveStepMs(frameRate = 24f))
        assertEquals(8L, FrameStepPolicy.resolveStepMs(frameRate = 120f))
    }

    @Test
    fun fallsBackToFrameCountThenDefaultForInvalidRate() {
        assertEquals(33L, FrameStepPolicy.resolveStepMs(frameRate = 0f, frameCount = 600, durationMs = 20_000L))
        assertEquals(40L, FrameStepPolicy.resolveStepMs(frameRate = Float.NaN, frameCount = 500, durationMs = 20_000L))
        assertEquals(33L, FrameStepPolicy.resolveStepMs(frameRate = 500f, frameCount = 0, durationMs = 0L))
        assertEquals(33L, FrameStepPolicy.resolveStepMs())
        assertEquals(7L, FrameStepPolicy.resolveStepMs(frameCount = 1000, durationMs = 7_000L))
    }

    @Test
    fun stepsForwardAndBackwardWithinDuration() {
        assertEquals(1033L, FrameStepPolicy.step(positionMs = 1000L, deltaFrames = 1, durationMs = 5000L))
        assertEquals(967L, FrameStepPolicy.step(positionMs = 1000L, deltaFrames = -1, durationMs = 5000L))
        assertEquals(1017L, FrameStepPolicy.step(1000L, 1, 5000L, 17L))
    }

    @Test
    fun clampsAtStartAndEndAndSanitizesInputs() {
        assertEquals(0L, FrameStepPolicy.step(positionMs = 5L, deltaFrames = -1, durationMs = 5000L))
        assertEquals(5000L, FrameStepPolicy.step(positionMs = 4990L, deltaFrames = 1, durationMs = 5000L))
        assertEquals(0L, FrameStepPolicy.step(positionMs = -100L, deltaFrames = 0, durationMs = 5000L))
        assertEquals(5000L, FrameStepPolicy.step(positionMs = 9000L, deltaFrames = 0, durationMs = 5000L))
        assertEquals(1033L, FrameStepPolicy.step(positionMs = 1000L, deltaFrames = 1, durationMs = 5000L, stepMs = 0L))
        assertEquals(0L, FrameStepPolicy.step(positionMs = 100L, deltaFrames = -1, durationMs = -5L))
    }
}
