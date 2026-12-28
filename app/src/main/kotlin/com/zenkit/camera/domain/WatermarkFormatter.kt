package com.zenkit.camera.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WatermarkText(
    val title: String,
    val datetime: String,
)

/** 照片水印文案：机型 + 中文日期时间与星期。 */
object WatermarkFormatter {

    const val TITLE = "ZenKit 相机"
    private const val PATTERN = "yyyy年M月d日 EEE HH:mm"

    fun format(timestampMs: Long, zone: ZoneId = ZoneId.systemDefault()): WatermarkText {
        val formatter = DateTimeFormatter.ofPattern(PATTERN, Locale.CHINA)
        val datetime = formatter.format(Instant.ofEpochMilli(timestampMs).atZone(zone))
        return WatermarkText(title = TITLE, datetime = datetime)
    }
}
