package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SettingsCodecTest {

    @Test
    fun roundTripAllFields() {
        val settings = CameraSettings(
            photoAspectRatio = PhotoAspectRatio.RATIO_1_1,
            photoResolution = PhotoResolution.STANDARD,
            photoQuality = PhotoQuality.STANDARD,
            videoQuality = VideoQuality.UHD_4K,
            videoBitrate = VideoBitrate.HIGH,
            watermarkEnabled = true,
            watermarkTitle = "旅行 100%|自拍",
            gridEnabled = true,
            countdownSeconds = 3,
            burstEnabled = true,
            burstCount = 10,
            levelEnabled = true,
        )
        assertEquals(settings, SettingsCodec.decode(SettingsCodec.encode(settings)))
        assertEquals(CameraSettings(), SettingsCodec.decode(SettingsCodec.encode(CameraSettings())))
    }

    @Test
    fun legacyEncodedStringWithoutTitleFallsBackToDefaultTitle() {
        val decoded = SettingsCodec.decode("v1|pq=STANDARD|vq=HD_720P|wm=1|grid=1")
        assertEquals("相机", decoded.watermarkTitle)
        assertEquals(PhotoAspectRatio.RATIO_4_3, decoded.photoAspectRatio)
        assertEquals(PhotoResolution.ORIGINAL, decoded.photoResolution)
        assertEquals(PhotoQuality.STANDARD, decoded.photoQuality)
        assertEquals(VideoQuality.HD_720P, decoded.videoQuality)
        assertEquals(VideoBitrate.AUTO, decoded.videoBitrate)
        assertTrue(decoded.watermarkEnabled)
        assertTrue(decoded.gridEnabled)
        assertTrue(!decoded.burstEnabled)
        assertEquals(5, decoded.burstCount)
        assertTrue(!decoded.levelEnabled)
        assertTrue(decoded.videoStabilizationEnabled)
    }

    @Test
    fun missingOrNullFallsBackToDefaults() {
        assertEquals(CameraSettings(), SettingsCodec.decode(null))
        assertEquals(CameraSettings(), SettingsCodec.decode(""))
        assertEquals(CameraSettings(), SettingsCodec.decode("v2|pq=STANDARD"))
    }

    @Test
    fun invalidFieldsFallBackIndividually() {
        val decoded = SettingsCodec.decode(
            "v1|ar=LANDSCAPE|pr=ULTRA|pq=ULTRA|vq=HD_720P|vb=TURBO|wm=yes|grid=1|cd=7|burst=yes|bn=7|lv=yes|stab=yes",
        )
        assertEquals(PhotoAspectRatio.RATIO_4_3, decoded.photoAspectRatio)
        assertEquals(PhotoResolution.ORIGINAL, decoded.photoResolution)
        assertEquals(CameraSettings().photoQuality, decoded.photoQuality)
        assertEquals(VideoQuality.HD_720P, decoded.videoQuality)
        assertEquals(VideoBitrate.AUTO, decoded.videoBitrate)
        assertEquals(CameraSettings().watermarkEnabled, decoded.watermarkEnabled)
        assertTrue(decoded.gridEnabled)
        assertEquals(0, decoded.countdownSeconds)
        assertTrue(!decoded.burstEnabled)
        assertEquals(5, decoded.burstCount)
        assertTrue(!decoded.levelEnabled)
        assertTrue(decoded.videoStabilizationEnabled)
    }

    @Test
    fun jpegQualitiesAreValid() {
        for (quality in PhotoQuality.entries) {
            assertTrue(quality.jpegQuality in 1..100)
        }
    }

    @Test
    fun escapesPercentAndPipeInTitle() {
        val settings = CameraSettings(watermarkTitle = "100%|%7C%25")
        val encoded = SettingsCodec.encode(settings)
        assertTrue("%25" in encoded)
        assertEquals(settings, SettingsCodec.decode(encoded))
        assertEquals("A|B%", SettingsCodec.decode("v1|wt=A%7CB%25").watermarkTitle)
    }

    @Test
    fun overlongStoredTitleIsTruncatedOnDecode() {
        val decoded = SettingsCodec.decode("v1|wt=${"字".repeat(30)}")
        assertEquals(WatermarkFormatter.MAX_TITLE_LENGTH, decoded.watermarkTitle.length)
        assertEquals("字".repeat(WatermarkFormatter.MAX_TITLE_LENGTH), decoded.watermarkTitle)
    }

    @Test
    fun overlongStoredTitleWithEmojiTruncatesByCodePoints() {
        val decoded = SettingsCodec.decode("v1|wt=${"😀".repeat(14)}")
        assertEquals("😀".repeat(WatermarkFormatter.MAX_TITLE_LENGTH), decoded.watermarkTitle)
        val boundary = "一二三四五六七八九十甲😀"
        assertEquals(boundary, SettingsCodec.decode("v1|wt=$boundary").watermarkTitle)
    }

    @Test
    fun storedTitleControlCharsAreReplacedOnDecode() {
        assertEquals("A B C", SettingsCodec.decode("v1|wt=A\u0000B\u007FC").watermarkTitle)
        assertEquals("旅行 拍摄", SettingsCodec.decode("v1|wt=旅行\n拍摄").watermarkTitle)
        assertEquals(WatermarkFormatter.MAX_TITLE_LENGTH, SettingsCodec.decode("v1|wt=${"\u0000".repeat(20)}").watermarkTitle.length)
    }

    @Test
    fun photoAspectRatioRoundTripsAllValues() {
        for (ratio in PhotoAspectRatio.entries) {
            val settings = CameraSettings(photoAspectRatio = ratio)
            assertEquals(ratio, SettingsCodec.decode(SettingsCodec.encode(settings)).photoAspectRatio)
            assertEquals(ratio, SettingsCodec.decode("v1|ar=${ratio.name}").photoAspectRatio)
        }
    }

    @Test
    fun photoResolutionRoundTripsAllValues() {
        for (resolution in PhotoResolution.entries) {
            val settings = CameraSettings(photoResolution = resolution)
            assertEquals(resolution, SettingsCodec.decode(SettingsCodec.encode(settings)).photoResolution)
            assertEquals(resolution, SettingsCodec.decode("v1|pr=${resolution.name}").photoResolution)
        }
    }

    @Test
    fun videoBitrateRoundTripsAllValues() {
        for (bitrate in VideoBitrate.entries) {
            val settings = CameraSettings(videoBitrate = bitrate)
            assertEquals(bitrate, SettingsCodec.decode(SettingsCodec.encode(settings)).videoBitrate)
            assertEquals(bitrate, SettingsCodec.decode("v1|vb=${bitrate.name}").videoBitrate)
        }
    }

    @Test
    fun countdownOnlyAcceptsKnownOptions() {
        assertEquals(0, SettingsCodec.decode("v1|cd=0").countdownSeconds)
        assertEquals(3, SettingsCodec.decode("v1|cd=3").countdownSeconds)
        assertEquals(5, SettingsCodec.decode("v1|cd=5").countdownSeconds)
        assertEquals(10, SettingsCodec.decode("v1|cd=10").countdownSeconds)
        assertEquals(0, SettingsCodec.decode("v1|cd=-1").countdownSeconds)
        assertEquals(0, SettingsCodec.decode("v1|cd=999").countdownSeconds)
        assertEquals(0, SettingsCodec.decode("v1|cd=abc").countdownSeconds)
    }

    @Test
    fun booleanTokensRequireExactZeroOrOne() {
        val decoded = SettingsCodec.decode("v1|wm=2|grid=TRUE")
        assertTrue(!decoded.watermarkEnabled)
        assertTrue(!decoded.gridEnabled)
        assertEquals(CameraSettings(), decoded)
    }

    @Test
    fun malformedTokensAreIgnoredWithoutCrashing() {
        val decoded = SettingsCodec.decode("v1|=bad|noeq|pq=|vq=FHD_1080P|wm=1|grid=0|cd=")
        assertEquals(VideoQuality.FHD_1080P, decoded.videoQuality)
        assertEquals(CameraSettings().photoQuality, decoded.photoQuality)
        assertTrue(decoded.watermarkEnabled)
        assertEquals(0, decoded.countdownSeconds)
    }

    @Test
    fun burstFlagRoundTripsAndRequiresExactTokens() {
        assertTrue(SettingsCodec.decode("v1|burst=1").burstEnabled)
        assertTrue(!SettingsCodec.decode("v1|burst=0").burstEnabled)
        assertTrue(!SettingsCodec.decode("v1|burst=TRUE").burstEnabled)
        assertTrue(!SettingsCodec.decode("v1").burstEnabled)
        val settings = CameraSettings(burstEnabled = true)
        assertEquals(settings, SettingsCodec.decode(SettingsCodec.encode(settings)))
    }

    @Test
    fun burstCountRoundTripsAllowedValuesAndRejectsOthers() {
        assertEquals(3, SettingsCodec.decode("v1|bn=3").burstCount)
        assertEquals(5, SettingsCodec.decode("v1|bn=5").burstCount)
        assertEquals(10, SettingsCodec.decode("v1|bn=10").burstCount)
        assertEquals(5, SettingsCodec.decode("v1|bn=6").burstCount)
        assertEquals(5, SettingsCodec.decode("v1|bn=abc").burstCount)
        assertEquals(5, SettingsCodec.decode("v1|bn=0").burstCount)
        assertEquals(5, SettingsCodec.decode("v1").burstCount)
        val settings = CameraSettings(burstEnabled = true, burstCount = 10)
        assertEquals(settings, SettingsCodec.decode(SettingsCodec.encode(settings)))
    }

    @Test
    fun levelFlagRoundTripsAndRequiresExactTokens() {
        assertTrue(SettingsCodec.decode("v1|lv=1").levelEnabled)
        assertTrue(!SettingsCodec.decode("v1|lv=0").levelEnabled)
        assertTrue(!SettingsCodec.decode("v1|lv=true").levelEnabled)
        assertTrue(!SettingsCodec.decode("v1").levelEnabled)
        assertEquals(
            CameraSettings(levelEnabled = true),
            SettingsCodec.decode(SettingsCodec.encode(CameraSettings(levelEnabled = true))),
        )
    }

    @Test
    fun videoStabilizationDefaultsOnAndRoundTripsBothStates() {
        assertTrue(CameraSettings().videoStabilizationEnabled)
        assertTrue(SettingsCodec.decode("v1").videoStabilizationEnabled)
        assertTrue(SettingsCodec.decode("v1|stab=1").videoStabilizationEnabled)
        assertTrue(!SettingsCodec.decode("v1|stab=0").videoStabilizationEnabled)
        assertTrue(SettingsCodec.decode("v1|stab=TRUE").videoStabilizationEnabled)
        assertTrue(SettingsCodec.decode("v1|stab=2").videoStabilizationEnabled)
        for (enabled in listOf(true, false)) {
            val settings = CameraSettings(videoStabilizationEnabled = enabled)
            assertEquals(enabled, SettingsCodec.decode(SettingsCodec.encode(settings)).videoStabilizationEnabled)
        }
    }

    @Test
    fun watermarkPositionDefaultsAndInvalidValueFallsBack() {
        assertEquals(WatermarkPosition.BOTTOM_LEFT, CameraSettings().watermarkPosition)
        assertEquals(WatermarkPosition.BOTTOM_LEFT, SettingsCodec.decode("v1|wm=1|wt=旅行").watermarkPosition)
        assertEquals(WatermarkPosition.BOTTOM_LEFT, SettingsCodec.decode("v1|wp=DIAGONAL").watermarkPosition)
        for (position in WatermarkPosition.entries) {
            val settings = CameraSettings(watermarkPosition = position)
            assertEquals(position, SettingsCodec.decode(SettingsCodec.encode(settings)).watermarkPosition)
        }
    }
}
