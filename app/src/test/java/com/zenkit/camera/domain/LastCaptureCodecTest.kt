package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LastCaptureCodecTest {

    @Test
    fun roundTripPhotoAndVideo() {
        val photo = LastCapture(
            uri = "content://media/external/images/media/42",
            kind = MediaKind.PHOTO,
            displayName = "IMG_20261228_201530.jpg",
            createdAtMs = 1_797_000_000_000L,
        )
        assertEquals(photo, LastCaptureCodec.decode(LastCaptureCodec.encode(photo)))

        val video = LastCapture(
            uri = "content://media/external/video/media/7",
            kind = MediaKind.VIDEO,
            displayName = "VID_20261228_201530.mp4",
            createdAtMs = 1_797_000_000_000L,
            durationMs = 12_345L,
        )
        assertEquals(video, LastCaptureCodec.decode(LastCaptureCodec.encode(video)))
    }

    @Test
    fun rejectsMalformedInput() {
        assertNull(LastCaptureCodec.decode(null))
        assertNull(LastCaptureCodec.decode(""))
        assertNull(LastCaptureCodec.decode("v1"))
        assertNull(LastCaptureCodec.decode("v2\nuri\nPHOTO\nname\n1\n0"))
        assertNull(LastCaptureCodec.decode("v1\n\nPHOTO\nname\n1\n0"))
        assertNull(LastCaptureCodec.decode("v1\nuri\nAUDIO\nname\n1\n0"))
        assertNull(LastCaptureCodec.decode("v1\nuri\nPHOTO\nname\nabc\n0"))
    }

    @Test
    fun clampsNegativeDuration() {
        val decoded = LastCaptureCodec.decode("v1\nuri\nVIDEO\nclip.mp4\n100\n-5")
        assertEquals(0L, decoded?.durationMs)
    }

    @Test
    fun rejectsExtraLinesAndUnknownKindCase() {
        assertNull(LastCaptureCodec.decode("v1\nuri\nPHOTO\nname\n1\n0\nextra"))
        assertNull(LastCaptureCodec.decode("v1\nuri\nphoto\nname\n1\n0"))
        assertNull(LastCaptureCodec.decode("v1\nuri\nVIDEO\nname\n1\nabc"))
        assertNull(LastCaptureCodec.decode("v1\n   \nPHOTO\nname\n1\n0"))
    }

    @Test
    fun blankDisplayNameIsAcceptedButDurationKeepsNonNegative() {
        val decoded = LastCaptureCodec.decode("v1\ncontent://x\nVIDEO\n\n42\n7")
        assertEquals("", decoded?.displayName)
        assertEquals(42L, decoded?.createdAtMs)
        assertEquals(7L, decoded?.durationMs)
    }
}
