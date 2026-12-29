package com.zenkit.camera.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.zenkit.camera.ui.theme.CameraMotion as CameraMotionTokens

/**
 * 轻量触感反馈：通过 View 系统常量实现，不依赖 Compose 版本的 HapticFeedbackType 枚举；
 * 低版本系统对 confirm / reject 回退到 LONG_PRESS，全部 runCatching 防止个别 ROM 抛异常。
 */
class CameraHaptics(private val view: View) {
    /** 轻点 / 快门 / 切换选中。 */
    fun tick() {
        perform(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** 模式切换 / 分段选择 / 开关。 */
    fun select() {
        perform(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /** 长按。 */
    fun longPress() {
        perform(HapticFeedbackConstants.LONG_PRESS)
    }

    /** 操作完成（确认退出录像、重试等）。 */
    fun confirm() {
        perform(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            },
        )
    }

    /** 拒绝 / 取消类操作。 */
    fun reject() {
        perform(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            },
        )
    }

    private fun perform(constant: Int) {
        runCatching { view.performHapticFeedback(constant) }
    }
}

@Composable
fun rememberCameraHaptics(): CameraHaptics {
    val view = LocalView.current
    return remember(view) { CameraHaptics(view) }
}

/** 按压时轻微缩小、松手回弹，给可点击组件统一的触感反馈。 */
@Composable
fun Modifier.pressBounce(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
    enabled: Boolean = true,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = CameraMotionTokens.PressSpring,
        label = "pressBounce",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * 错峰入场容器：从 [slide] dp 处淡入并上移归位；[delayMs] 用于让页面内的区块依次出现。
 * 仅需在页面入场时由 false 置 true 触发一次（配合 LaunchedEffect(Unit) { entered = true }）。
 */
@Composable
fun CameraReveal(
    shown: Boolean,
    modifier: Modifier = Modifier,
    delayMs: Int = 0,
    slide: Int = 20,
    content: @Composable () -> Unit,
) {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(slide.toFloat()) }
    LaunchedEffect(shown) {
        if (shown) {
            if (delayMs > 0) delay(delayMs.toLong())
            coroutineScope {
                launch { alpha.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing)) }
                launch { offsetY.animateTo(0f, tween(durationMillis = 340, easing = FastOutSlowInEasing)) }
            }
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            translationY = offsetY.value.dp.toPx()
        },
    ) {
        content()
    }
}
