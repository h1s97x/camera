package com.zenkit.camera.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut

/**
 * 全局动效令牌：统一时长、缓动与弹簧参数，与首批 v2 应用保持同一套节奏，
 * 避免取景、设置、预览、权限引导各写一套时长。
 */
object CameraMotion {
    const val FAST_MS = 160
    const val MEDIUM_MS = 260
    const val SLOW_MS = 380

    /** 标准减速曲线：起步快、收尾柔，贴近 ColorOS 的顺滑感。 */
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** 强调曲线：用于入场与转场，尾部更慢。 */
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    /** 按压缩放弹簧。 */
    val PressSpring = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)

    /** 选中标记 / 缩略图弹入。 */
    val BounceSpring = spring<Float>(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium)

    /** 对焦圈 / 空态回弹归位。 */
    val SettleSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 360f)

    fun <T> fastTween(delayMs: Int = 0): TweenSpec<T> = tween(FAST_MS, delayMs, easing = StandardEasing)

    fun <T> mediumTween(delayMs: Int = 0): TweenSpec<T> = tween(MEDIUM_MS, delayMs, easing = StandardEasing)

    fun <T> enterTween(delayMs: Int = 0): TweenSpec<T> = tween(SLOW_MS, delayMs, easing = EmphasizedEasing)

    /** 图标 / 文本切换：淡入淡出 + 轻微缩放，用于闪光灯档位、录制状态等原地内容变化。 */
    fun contentEnter(): EnterTransition =
        fadeIn(fastTween()) + scaleIn(initialScale = 0.82f, animationSpec = fastTween())

    fun contentExit(): ExitTransition =
        fadeOut(fastTween()) + scaleOut(targetScale = 0.86f, animationSpec = fastTween())

    /** 全屏预览等覆盖层：淡入 + 自 0.94 倍放大归位。 */
    fun overlayEnter(): EnterTransition =
        fadeIn(tween(durationMillis = 220, easing = StandardEasing)) +
            scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = SLOW_MS, easing = EmphasizedEasing))

    fun overlayExit(): ExitTransition =
        fadeOut(tween(durationMillis = 180, easing = StandardEasing)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(durationMillis = MEDIUM_MS, easing = EmphasizedEasing))

    /** 权限闸门 ↔ 取景页：淡入 + 极轻微放大，避免整屏硬切。 */
    fun gateEnter(): EnterTransition =
        fadeIn(tween(durationMillis = MEDIUM_MS, delayMillis = 40, easing = StandardEasing)) +
            scaleIn(initialScale = 0.985f, animationSpec = tween(durationMillis = SLOW_MS, easing = EmphasizedEasing))

    fun gateExit(): ExitTransition =
        fadeOut(tween(durationMillis = 180, easing = StandardEasing))
}
