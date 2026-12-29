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
    private val CONTROL_CHARS = Regex("[\\x00-\\x1F\\x7F]")

    /** 把换行、制表符与其他控制字符统一折成空格；保留首尾空白，便于输入框边输边编辑。 */
    fun replaceControlChars(raw: String): String = raw.replace(CONTROL_CHARS, " ")

    /** 规整水印标题：控制字符折成空格、去首尾空白、限制长度，空则回退默认 [TITLE]。 */
    fun sanitizeTitle(raw: String?): String {
        val cleaned = limitTitle(
            replaceControlChars(raw.orEmpty()).trim(),
        ).trim()
        return cleaned.ifEmpty { TITLE }
    }

    /**
     * 按码点截断到最多 [MAX_TITLE_LENGTH] 个字，避免按 UTF-16 字符数截断把 emoji 等代理对切成半个字符。
     */
    fun limitTitle(raw: String): String {
        if (raw.codePointCount(0, raw.length) <= MAX_TITLE_LENGTH) return raw
        return raw.substring(0, raw.offsetByCodePoints(0, MAX_TITLE_LENGTH))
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
