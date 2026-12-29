package com.zenkit.camera.domain

/** 照片水印在画面中的四个角落位置。 */
enum class WatermarkPosition(val label: String) {
    BOTTOM_LEFT("左下"),
    BOTTOM_RIGHT("右下"),
    TOP_LEFT("左上"),
    TOP_RIGHT("右上"),
    ;

    val isRight: Boolean get() = this == BOTTOM_RIGHT || this == TOP_RIGHT
    val isTop: Boolean get() = this == TOP_LEFT || this == TOP_RIGHT
}

/** 水印绘制几何信息（像素坐标）：竖条矩形、文字左边界与两行基线。 */
data class WatermarkLayout(
    val barLeft: Float,
    val barTop: Float,
    val barRight: Float,
    val barBottom: Float,
    val textLeft: Float,
    val titleBaseline: Float,
    val dateBaseline: Float,
)

/** 按画布尺寸、文本宽度与角落位置计算水印坐标，便于纯逻辑单测。 */
object WatermarkGeometry {

    private const val MARGIN_RATIO = 0.045f
    private const val TITLE_SIZE_RATIO = 0.040f
    private const val DATE_SIZE_RATIO = 0.030f
    private const val BAR_WIDTH_RATIO = 0.008f
    private const val GAP_RATIO = 0.018f
    private const val DATE_LINE_RATIO = 1.65f
    private const val TITLE_ASCENT_RATIO = 0.92f
    private const val DATE_DESCENT_RATIO = 0.22f

    fun compute(
        width: Float,
        height: Float,
        textWidth: Float,
        position: WatermarkPosition,
    ): WatermarkLayout {
        val margin = width * MARGIN_RATIO
        val titleSize = width * TITLE_SIZE_RATIO
        val dateSize = width * DATE_SIZE_RATIO
        val barWidth = width * BAR_WIDTH_RATIO
        val gap = width * GAP_RATIO

        val textLeft = if (position.isRight) {
            (width - margin - textWidth.coerceAtLeast(0f))
                .coerceAtLeast(margin + barWidth + gap)
        } else {
            margin + barWidth + gap
        }
        val barLeft = if (position.isRight) {
            (textLeft - gap - barWidth).coerceAtLeast(margin)
        } else {
            margin
        }

        val titleBaseline: Float
        val dateBaseline: Float
        if (position.isTop) {
            titleBaseline = margin + titleSize * TITLE_ASCENT_RATIO
            dateBaseline = titleBaseline + dateSize * DATE_LINE_RATIO
        } else {
            dateBaseline = height - margin
            titleBaseline = dateBaseline - dateSize * DATE_LINE_RATIO
        }
        val barTop = titleBaseline - titleSize * TITLE_ASCENT_RATIO
        val barBottom = dateBaseline + dateSize * DATE_DESCENT_RATIO
        return WatermarkLayout(
            barLeft = barLeft,
            barTop = barTop,
            barRight = barLeft + barWidth,
            barBottom = barBottom,
            textLeft = textLeft,
            titleBaseline = titleBaseline,
            dateBaseline = dateBaseline,
        )
    }
}
