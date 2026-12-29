package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class RecordingTimerTest {

    @Test
    fun idleHasNoElapsed() {
        val timer = RecordingTimer()
        assertEquals(0L, timer.elapsed(1000L))
        assertEquals(RecordingStatus.IDLE, timer.status)
    }

    @Test
    fun elapsedGrowsWhileRecording() {
        val timer = RecordingTimer().start(1000L)
        assertEquals(RecordingStatus.RECORDING, timer.status)
        assertEquals(0L, timer.elapsed(1000L))
        assertEquals(2500L, timer.elapsed(3500L))
    }

    @Test
    fun pauseFreezesElapsedAndResumeContinues() {
        val started = RecordingTimer().start(1000L)
        val paused = started.pause(3500L)
        assertEquals(RecordingStatus.PAUSED, paused.status)
        assertEquals(2500L, paused.elapsed(9000L))

        val resumed = paused.resume(9000L)
        assertEquals(RecordingStatus.RECORDING, resumed.status)
        assertEquals(2500L, resumed.elapsed(9000L))
        assertEquals(4500L, resumed.elapsed(11000L))

        val pausedAgain = resumed.pause(11000L)
        assertEquals(4500L, pausedAgain.elapsed(20000L))
    }

    @Test
    fun repeatedPauseOrResumeIsIdempotent() {
        val started = RecordingTimer().start(0L)
        val paused = started.pause(1000L)
        assertEquals(paused, paused.pause(5000L))
        assertEquals(started, started.resume(2000L))
        val resumed = paused.resume(1000L)
        assertEquals(resumed, resumed.resume(2000L))
        assertEquals(RecordingTimer(), started.stop())
    }

    @Test
    fun negativeClockDeltaClampsToZero() {
        val started = RecordingTimer().start(5000L)
        assertEquals(0L, started.elapsed(4000L))
        val paused = started.pause(4000L)
        assertEquals(0L, paused.elapsed(9000L))
    }

    @Test
    fun formatsDuration() {
        assertEquals("00:00", RecordingTimer.formatDuration(0L))
        assertEquals("00:59", RecordingTimer.formatDuration(59_999L))
        assertEquals("01:00", RecordingTimer.formatDuration(60_000L))
        assertEquals("12:34", RecordingTimer.formatDuration(754_000L))
        assertEquals("1:00:00", RecordingTimer.formatDuration(3_600_000L))
        assertEquals("1:02:03", RecordingTimer.formatDuration(3_723_000L))
        assertEquals("00:00", RecordingTimer.formatDuration(-5L))
    }

    @Test
    fun startResetsAccumulatedTime() {
        val paused = RecordingTimer().start(0L).pause(5000L)
        val restarted = paused.start(9000L)
        assertEquals(RecordingStatus.RECORDING, restarted.status)
        assertEquals(0L, restarted.elapsed(9000L))
        assertEquals(1500L, restarted.elapsed(10500L))
    }

    @Test
    fun pauseAndResumeOnIdleOrPausedStatesAreNoOps() {
        val idle = RecordingTimer()
        assertEquals(idle, idle.pause(1000L))
        assertEquals(idle, idle.resume(1000L))
        assertEquals(RecordingTimer(), idle.start(1000L).stop())
    }

    @Test
    fun formatsLongDurations() {
        assertEquals("99:59:59", RecordingTimer.formatDuration((99L * 3600L + 59L * 60L + 59L) * 1000L))
        assertEquals("10:00:00", RecordingTimer.formatDuration(10L * 3600L * 1000L))
        assertEquals("00:01", RecordingTimer.formatDuration(1_999L))
    }
}
