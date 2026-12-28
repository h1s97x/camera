package com.zenkit.camera.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 拍摄文件命名与 MediaStore 落盘约定：统一写入 DCIM/Camera，系统相册可直接看到。 */
object PhotoNaming {

    const val RELATIVE_DIR = "DCIM/Camera"
    const val PHOTO_PREFIX = "IMG"
    const val VIDEO_PREFIX = "VID"
    const val PHOTO_EXTENSION = "jpg"
    const val VIDEO_EXTENSION = "mp4"
    const val PHOTO_MIME = "image/jpeg"
    const val VIDEO_MIME = "video/mp4"

    private val stampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    fun photoName(timestampMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        "${PHOTO_PREFIX}_${stamp(timestampMs, zone)}.$PHOTO_EXTENSION"

    fun videoName(timestampMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        "${VIDEO_PREFIX}_${stamp(timestampMs, zone)}.$VIDEO_EXTENSION"

    private fun stamp(timestampMs: Long, zone: ZoneId): String =
        stampFormatter.format(Instant.ofEpochMilli(timestampMs).atZone(zone))
}
