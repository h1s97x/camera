package com.zenkit.camera.domain

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class WatermarkFormatterTest {

    private val shanghai = ZoneId.of("Asia/Shanghai")

    @Test
    fun formatsChineseDateWithWeekday() {
        // 2026-12-28 20:15 (Asia/Shanghai)，星期一
        val millis = java.time.ZonedDateTime.of(2026, 12, 28, 20, 15, 0, 0, shanghai)
            .toInstant().toEpochMilli()
        val text = WatermarkFormatter.format(millis, shanghai)
        assertEquals("相机", text.title)
        assertEquals("2026年12月28日 周一 20:15", text.datetime)
    }

    @Test
    fun padsTimeAndHandlesSingleDigitMonth() {
        val millis = java.time.ZonedDateTime.of(1970, 1, 1, 8, 5, 0, 0, shanghai)
            .toInstant().toEpochMilli()
        val text = WatermarkFormatter.format(millis, shanghai)
        assertEquals("1970年1月1日 周四 08:05", text.datetime)
    }

    @Test
    fun customTitleOverridesDefaultAndIsSanitized() {
        val millis = 0L
        assertEquals("我的相机", WatermarkFormatter.format(millis, shanghai, "  我的相机 ").title)
        assertEquals("相机", WatermarkFormatter.format(millis, shanghai, "   ").title)
        assertEquals("第一行 第二行", WatermarkFormatter.sanitizeTitle("第一行\n第二行"))
        assertEquals("相机", WatermarkFormatter.sanitizeTitle(""))
        val long = "一".repeat(30)
        assertEquals(WatermarkFormatter.MAX_TITLE_LENGTH, WatermarkFormatter.sanitizeTitle(long).length)
    }

    @Test
    fun sanitizeTitleCollapsesControlCharsAndTrims() {
        assertEquals("相机", WatermarkFormatter.sanitizeTitle(" \t\n "))
        assertEquals("A B C", WatermarkFormatter.sanitizeTitle("A\tB\nC"))
        assertEquals("一二三四五六七八九十甲乙", WatermarkFormatter.sanitizeTitle("一二三四五六七八九十甲乙丙"))
        assertEquals("相机", WatermarkFormatter.sanitizeTitle(null))
    }

    @Test
    fun sanitizeTitleTrimsAfterTruncation() {
        assertEquals("一二三四五六七八九十甲乙", WatermarkFormatter.sanitizeTitle("  一二三四五六七八九十甲乙  "))
        assertEquals("一二三四五六七八九十甲", WatermarkFormatter.sanitizeTitle("一二三四五六七八九十甲 乙"))
    }

    @Test
    fun sanitizeTitleReplacesAllControlCharacters() {
        assertEquals("A B C", WatermarkFormatter.sanitizeTitle("A\u0000B\u000BC"))
        assertEquals("相机", WatermarkFormatter.sanitizeTitle("\u0000\u001F\u007F"))
        assertEquals("A B", WatermarkFormatter.replaceControlChars("A\nB"))
        assertEquals("保留首位", WatermarkFormatter.replaceControlChars(" 保留首位 ").trim())
        assertEquals("旅行 拍摄", WatermarkFormatter.sanitizeTitle("旅行\u001C拍摄"))
    }

    @Test
    fun limitTitleCountsCodePointsWithoutSplittingEmoji() {
        assertEquals("短标题", WatermarkFormatter.limitTitle("短标题"))
        val boundary = "一二三四五六七八九十甲😀" // 11 个汉字 + 1 个 emoji = 12 个码点（13 个 UTF-16 字符）
        assertEquals(boundary, WatermarkFormatter.limitTitle(boundary))
        assertEquals(boundary, WatermarkFormatter.limitTitle(boundary + "乙"))
        assertEquals("😀".repeat(WatermarkFormatter.MAX_TITLE_LENGTH), WatermarkFormatter.limitTitle("😀".repeat(13)))
    }

    @Test
    fun sanitizeTitleKeepsSurrogatePairsIntact() {
        val title = "一二三四五六七八九十甲😀"
        assertEquals(title, WatermarkFormatter.sanitizeTitle(title))
        val truncated = WatermarkFormatter.sanitizeTitle("$title 乙")
        assertEquals(title, truncated)
        assertEquals(13, truncated.length)
    }

    @Test
    fun customTitleIsUsedInFormattedText() {
        val text = WatermarkFormatter.format(0L, shanghai, " 旅行 ")
        assertEquals("旅行", text.title)
        assertEquals(WatermarkFormatter.format(0L, shanghai).datetime, text.datetime)
    }
}
