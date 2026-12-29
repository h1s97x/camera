package com.zenkit.camera.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.zenkit.camera.domain.WatermarkGeometry
import com.zenkit.camera.domain.WatermarkPosition
import com.zenkit.camera.domain.WatermarkText

/** 在照片指定角落绘制水印：橙色竖条 + 标题 + 中文日期时间（默认左下角）。 */
object WatermarkPainter {

    private const val ACCENT_COLOR = 0xFFFE8B28.toInt()
    private const val SHADOW_COLOR = 0xB3000000.toInt()

    fun apply(
        bitmap: Bitmap,
        text: WatermarkText,
        position: WatermarkPosition = WatermarkPosition.BOTTOM_LEFT,
    ): Bitmap {
        val target = if (bitmap.isMutable) bitmap else bitmap.copy(Bitmap.Config.ARGB_8888, true) ?: bitmap
        val width = target.width.toFloat()
        val height = target.height.toFloat()
        val canvas = Canvas(target)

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

        val textWidth = maxOf(titlePaint.measureText(text.title), datePaint.measureText(text.datetime))
        val layout = WatermarkGeometry.compute(width, height, textWidth, position)
        val radius = (layout.barRight - layout.barLeft) / 2f
        canvas.drawRoundRect(
            RectF(layout.barLeft, layout.barTop, layout.barRight, layout.barBottom),
            radius,
            radius,
            accentPaint,
        )

        canvas.drawText(text.title, layout.textLeft, layout.titleBaseline, titlePaint)
        canvas.drawText(text.datetime, layout.textLeft, layout.dateBaseline, datePaint)
        return target
    }
}
