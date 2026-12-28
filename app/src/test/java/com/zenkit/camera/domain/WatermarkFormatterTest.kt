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
        assertEquals("ZenKit 相机", text.title)
        assertEquals("2026年12月28日 周一 20:15", text.datetime)
    }

    @Test
    fun padsTimeAndHandlesSingleDigitMonth() {
        val millis = java.time.ZonedDateTime.of(1970, 1, 1, 8, 5, 0, 0, shanghai)
            .toInstant().toEpochMilli()
        val text = WatermarkFormatter.format(millis, shanghai)
        assertEquals("1970年1月1日 周四 08:05", text.datetime)
    }
}
