package com.zenkit.camera.domain

/**
 * 照片画幅比例。标签沿用相机习惯的横向比例名，界面固定竖屏，
 * 因此竖屏预览与成片按 [portraitWidth]:[portraitHeight] 输出。
 */
enum class PhotoAspectRatio(
    val label: String,
    val portraitWidth: Int,
    val portraitHeight: Int,
) {
    RATIO_4_3("4:3", 3, 4),
    RATIO_1_1("1:1", 1, 1),
    RATIO_16_9("16:9", 9, 16),
    ;

    /** 竖屏取景与成片的宽高比（宽 / 高）。 */
    val portraitAspect: Float
        get() = portraitWidth.toFloat() / portraitHeight.toFloat()

    /** 竖屏下的实际宽高比文案，例如 4:3 对应 3:4。 */
    val portraitLabel: String
        get() = "$portraitWidth:$portraitHeight"

    /** 快捷切换：按枚举顺序循环到下一个常见比例。 */
    fun next(): PhotoAspectRatio = entries[(ordinal + 1) % entries.size]

    companion object {
        val DEFAULT = RATIO_4_3
    }
}
