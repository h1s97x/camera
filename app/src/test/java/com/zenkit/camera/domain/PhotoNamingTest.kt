package com.zenkit.camera.domain

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoNamingTest {

    private val zone = ZoneId.of("Asia/Shanghai")
    private val timestamp = ZonedDateTime.of(2026, 12, 28, 20, 15, 30, 0, zone).toInstant().toEpochMilli()

    @Test
    fun photoNameUsesLocalTimestamp() {
        assertEquals("IMG_20261228_201530.jpg", PhotoNaming.photoName(timestamp, zone))
    }

    @Test
    fun videoNameUsesLocalTimestamp() {
        assertEquals("VID_20261228_201530.mp4", PhotoNaming.videoName(timestamp, zone))
    }

    @Test
    fun outputConstants() {
        assertEquals("DCIM/Camera", PhotoNaming.RELATIVE_DIR)
        assertEquals("image/jpeg", PhotoNaming.PHOTO_MIME)
        assertEquals("video/mp4", PhotoNaming.VIDEO_MIME)
        assertTrue(PhotoNaming.photoName(timestamp, zone).endsWith(".jpg"))
    }

    @Test
    fun timestampUsesGivenZoneAcrossDayBoundary() {
        val utcMillis = java.time.ZonedDateTime.of(2026, 12, 28, 23, 30, 0, 0, java.time.ZoneOffset.UTC)
            .toInstant().toEpochMilli()
        assertEquals("IMG_20261229_073000.jpg", PhotoNaming.photoName(utcMillis, zone))
        assertEquals("VID_20261228_233000.mp4", PhotoNaming.videoName(utcMillis, java.time.ZoneOffset.UTC))
    }
}
