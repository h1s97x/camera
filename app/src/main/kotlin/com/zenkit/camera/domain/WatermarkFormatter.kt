package com.zenkit.camera.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WatermarkText(
    val title: String,
    val datetime: String,
)

/** 照片水印文案：标题（默认「相机」，可自定义）+ 中文日期时间与星期。 */
object WatermarkFormatter {

    const val TITLE = "相机"
    const val MAX_TITLE_LENGTH = 12
    private const val PATTERN = "yyyy年M月d日 EEE HH:mm"

    /** 规整水印标题：换行 / 制表符折成空格、去首尾空白、限制长度，空则回退默认 [TITLE]。 */
    fun sanitizeTitle(raw: String?): String {
        val cleaned = raw.orEmpty()
            .replace(Regex("[\\r\\n\\t]"), " ")
            .trim()
            .take(MAX_TITLE_LENGTH)
            .trim()
        return cleaned.ifEmpty { TITLE }
    }

    fun format(
        timestampMs: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        title: String = TITLE,
    ): WatermarkText {
        val formatter = DateTimeFormatter.ofPattern(PATTERN, Locale.CHINA)
        val datetime = formatter.format(Instant.ofEpochMilli(timestampMs).atZone(zone))
        return WatermarkText(title = sanitizeTitle(title), datetime = datetime)
    }
}
