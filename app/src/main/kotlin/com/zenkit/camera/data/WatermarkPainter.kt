package com.zenkit.camera.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.zenkit.camera.domain.WatermarkText

/** 在照片位图左下角绘制水印：橙色竖条 + 机型标题 + 中文日期时间。 */
object WatermarkPainter {

    private const val ACCENT_COLOR = 0xFFFE8B28.toInt()
    private const val SHADOW_COLOR = 0xB3000000.toInt()

    fun apply(bitmap: Bitmap, text: WatermarkText): Bitmap {
        val target = if (bitmap.isMutable) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, true) ?: bitmap
        val width = target.width.toFloat()
        val height = target.height.toFloat()
        val canvas = Canvas(target)

        val margin = width * 0.045f
        val titleSize = width * 0.040f
        val dateSize = width * 0.030f
        val shadowRadius = width * 0.005f
        val shadowOffset = width * 0.002f

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = dateSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            setShadowLayer(shadowRadius, 0f, shadowOffset, SHADOW_COLOR)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = titleSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(shadowRadius, 0f, shadowOffset, SHADOW_COLOR)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ACCENT_COLOR
            setShadowLayer(shadowRadius, 0f, shadowOffset, SHADOW_COLOR)
        }

        val dateBaseline = height - margin
        val titleBaseline = dateBaseline - dateSize * 1.65f
        val barWidth = width * 0.008f
        val barTop = titleBaseline - titleSize * 0.92f
        val barBottom = dateBaseline + dateSize * 0.22f
        val barLeft = margin
        val barRight = barLeft + barWidth
        val radius = barWidth / 2f
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), radius, radius, accentPaint)

        val textLeft = barRight + width * 0.018f
        canvas.drawText(text.title, textLeft, titleBaseline, titlePaint)
        canvas.drawText(text.datetime, textLeft, dateBaseline, datePaint)
        return target
    }
}
