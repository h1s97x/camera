package com.zenkit.camera.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * 水平仪角度换算：把重力传感器加速度换算成画面倾斜角（度）。
 * 约定 a.x 为屏幕横向、a.y 为屏幕纵向；角度为 0 表示设备端平，正值 / 负值表示左右倾斜方向。
 */
object LevelPolicy {

    /** 加速度模长低于该值视为传感器无效 / 自由落体，不显示水平仪。 */
    const val DEAD_ZONE_G = 0.5f

    /** 取景水平线最大旋转角度，避免极端倾斜时线条竖起来遮挡画面。 */
    const val MAX_DISPLAY_DEGREES = 30f

    /** 判定「已水平」的容差（度）。 */
    const val LEVEL_TOLERANCE_DEGREES = 1.5f

    /** 由三轴加速度计算倾斜角（-180..180）；数据非法或模长过小时返回 null（静默降级）。 */
    fun tiltDegrees(x: Float, y: Float, z: Float = 0f): Float? {
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return null
        val magnitude = sqrt(x * x + y * y + z * z)
        if (magnitude < DEAD_ZONE_G) return null
        return Math.toDegrees(atan2(x.toDouble(), y.toDouble())).toFloat()
    }

    /** 取景水平线显示角度：夹取到 ±[MAX_DISPLAY_DEGREES]。 */
    fun displayAngle(degrees: Float): Float =
        if (!degrees.isFinite()) 0f else degrees.coerceIn(-MAX_DISPLAY_DEGREES, MAX_DISPLAY_DEGREES)

    /** 是否已水平（在容差内）。 */
    fun isLevel(degrees: Float): Boolean =
        degrees.isFinite() && abs(degrees) <= LEVEL_TOLERANCE_DEGREES

    /** 无障碍描述：读屏用。 */
    fun accessibilityLabel(degrees: Float): String =
        if (isLevel(degrees)) {
            "水平仪，已水平"
        } else {
            val rounded = abs(degrees).roundToInt().coerceAtLeast(1)
            "水平仪，倾斜 $rounded 度"
        }
}
