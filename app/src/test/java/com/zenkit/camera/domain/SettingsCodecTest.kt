package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsCodecTest {

    @Test
    fun roundTripAllFields() {
        val settings = CameraSettings(
            photoQuality = PhotoQuality.STANDARD,
            videoQuality = VideoQuality.UHD_4K,
            watermarkEnabled = true,
            gridEnabled = true,
        )
        assertEquals(settings, SettingsCodec.decode(SettingsCodec.encode(settings)))
        assertEquals(CameraSettings(), SettingsCodec.decode(SettingsCodec.encode(CameraSettings())))
    }

    @Test
    fun missingOrNullFallsBackToDefaults() {
        assertEquals(CameraSettings(), SettingsCodec.decode(null))
        assertEquals(CameraSettings(), SettingsCodec.decode(""))
        assertEquals(CameraSettings(), SettingsCodec.decode("v2|pq=STANDARD"))
    }

    @Test
    fun invalidFieldsFallBackIndividually() {
        val decoded = SettingsCodec.decode("v1|pq=ULTRA|vq=HD_720P|wm=yes|grid=1")
        assertEquals(CameraSettings().photoQuality, decoded.photoQuality)
        assertEquals(VideoQuality.HD_720P, decoded.videoQuality)
        assertEquals(CameraSettings().watermarkEnabled, decoded.watermarkEnabled)
        assertTrue(decoded.gridEnabled)
    }

    @Test
    fun jpegQualitiesAreValid() {
        for (quality in PhotoQuality.entries) {
            assertTrue(quality.jpegQuality in 1..100)
        }
    }
}
