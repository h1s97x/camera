package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoVolumePolicyTest {

    @Test
    fun initialIsFullVolume() {
        val state = VideoVolumePolicy.initial()
        assertEquals(1f, VideoVolumePolicy.effectiveVolume(state))
        assertEquals(100, VideoVolumePolicy.percent(state))
        assertEquals("100%", VideoVolumePolicy.label(state))
        assertFalse(VideoVolumePolicy.isMuted(state))
    }

    @Test
    fun toggleMuteRemembersAndRestoresAudibleVolume() {
        val lowered = VideoVolumePolicy.withVolume(VideoVolumePolicy.initial(), 0.6f)
        val muted = VideoVolumePolicy.toggleMute(lowered)
        assertEquals(0f, VideoVolumePolicy.effectiveVolume(muted))
        assertTrue(VideoVolumePolicy.isMuted(muted))
        assertEquals("0%", VideoVolumePolicy.label(muted))

        val restored = VideoVolumePolicy.toggleMute(muted)
        assertEquals(0.6f, VideoVolumePolicy.effectiveVolume(restored))
        assertFalse(VideoVolumePolicy.isMuted(restored))
        assertEquals("60%", VideoVolumePolicy.label(restored))
    }

    @Test
    fun togglingMuteFromZeroRestoresFullVolumeWhenNoHistory() {
        val zero = VideoVolumePolicy.State(volume = 0f, lastAudible = 0f)
        val restored = VideoVolumePolicy.toggleMute(zero)
        assertEquals(1f, VideoVolumePolicy.effectiveVolume(restored))
    }

    @Test
    fun draggingToZeroMutesAndKeepsLastAudibleForRestore() {
        val base = VideoVolumePolicy.State(volume = 0.4f, lastAudible = 0.4f)
        val zero = VideoVolumePolicy.withVolume(base, 0f)
        assertTrue(VideoVolumePolicy.isMuted(zero))
        assertEquals(0.4f, zero.lastAudible)

        val restored = VideoVolumePolicy.toggleMute(zero)
        assertEquals(0.4f, VideoVolumePolicy.effectiveVolume(restored))
    }

    @Test
    fun draggingAboveZeroUnmutesAndClampsRange() {
        val muted = VideoVolumePolicy.toggleMute(VideoVolumePolicy.initial())
        val raised = VideoVolumePolicy.withVolume(muted, 0.35f)
        assertFalse(VideoVolumePolicy.isMuted(raised))
        assertEquals(0.35f, VideoVolumePolicy.effectiveVolume(raised))
        assertEquals(35, VideoVolumePolicy.percent(raised))

        assertEquals(1f, VideoVolumePolicy.effectiveVolume(VideoVolumePolicy.withVolume(raised, 3f)))
        assertEquals(0f, VideoVolumePolicy.effectiveVolume(VideoVolumePolicy.withVolume(raised, -2f)))
    }

    @Test
    fun nonFiniteVolumeIsIgnored() {
        val base = VideoVolumePolicy.State(volume = 0.5f, lastAudible = 0.5f)
        assertEquals(base, VideoVolumePolicy.withVolume(base, Float.NaN))
        assertEquals(0f, VideoVolumePolicy.effectiveVolume(VideoVolumePolicy.State(volume = Float.NaN)))
        assertEquals(0, VideoVolumePolicy.percent(VideoVolumePolicy.State(volume = Float.POSITIVE_INFINITY)))
    }
}
