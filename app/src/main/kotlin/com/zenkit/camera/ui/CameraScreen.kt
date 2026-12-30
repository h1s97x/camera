package com.zenkit.camera.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zenkit.camera.camera.CameraController
import com.zenkit.camera.data.MediaPreviewLoader
import com.zenkit.camera.domain.CameraLens
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.ExposurePolicy
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.LevelPolicy
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.RecordingStatus
import com.zenkit.camera.domain.SecondaryAction
import com.zenkit.camera.domain.ShutterAction
import com.zenkit.camera.domain.ZoomPolicy
import com.zenkit.camera.ui.components.CameraCircleButton
import com.zenkit.camera.ui.components.CameraIcons
import com.zenkit.camera.ui.components.CameraPillButton
import com.zenkit.camera.ui.components.CameraReveal
import com.zenkit.camera.ui.components.CameraShimmerBox
import com.zenkit.camera.ui.components.CameraToolButton
import com.zenkit.camera.ui.components.pressBounce
import com.zenkit.camera.ui.components.rememberCameraHaptics
import com.zenkit.camera.ui.theme.CameraMotion
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette
import com.zenkit.camera.ui.theme.darkCameraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** 对焦圈 / 曝光刻度在松手后保留的时长（毫秒）。 */
private const val FOCUS_RING_VISIBLE_MS = 1600L

/**
 * 相机取景页：CameraX 预览 + 网格 / 对焦圈 / 变焦档位 / 模式与快门控制 + 设置面板。
 * 布局固定竖屏（Activity 已锁定 portrait），取景画幅与成片一致（照片跟随所选比例、视频 9:16，居中显示不裁切）。
 * 无论系统深浅色，取景界面始终固定相机黑场（[darkCameraPalette]），避免浅色模式下取景区发灰。
 */
@Composable
fun CameraScreen(
    state: CameraUiState,
    controller: CameraController,
    viewModel: CameraViewModel,
    previewLoader: MediaPreviewLoader,
    audioGranted: Boolean,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalCameraPalette provides remember { darkCameraPalette() }) {
        CameraScreenContent(
            state = state,
            controller = controller,
            viewModel = viewModel,
            previewLoader = previewLoader,
            audioGranted = audioGranted,
            modifier = modifier,
        )
    }
}

@Composable
private fun CameraScreenContent(
    state: CameraUiState,
    controller: CameraController,
    viewModel: CameraViewModel,
    previewLoader: MediaPreviewLoader,
    audioGranted: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val ringPx = with(density) { 52.dp.toPx() }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }
    }
    DisposableEffect(lifecycleOwner, previewView) {
        controller.attach(lifecycleOwner, previewView)
        onDispose { controller.detach() }
    }
    // 退到后台时取消进行中的倒计时，避免回到前台或后台期间突然触发拍照
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.cancelCountdown()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 页面入场：顶部 / 底部控件错峰浮现
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var lastFocusPoint by remember { mutableStateOf(Offset.Zero) }
    var focusTick by remember { mutableIntStateOf(0) }
    var evDragging by remember { mutableStateOf(false) }
    var evDragBaseIndex by remember { mutableIntStateOf(0) }
    var evDragTotalPx by remember { mutableFloatStateOf(0f) }
    var zoomHintVisible by remember { mutableStateOf(false) }
    var zoomHintTick by remember { mutableIntStateOf(0) }
    val screenHaptics = rememberCameraHaptics()
    val exposureDragPxPerEv = with(density) { ExposurePolicy.DRAG_DP_PER_EV.dp.toPx() }
    val currentExposureIndex by rememberUpdatedState(state.exposureIndex)
    val currentExposureMin by rememberUpdatedState(state.exposureMinIndex)
    val currentExposureMax by rememberUpdatedState(state.exposureMaxIndex)
    val currentExposureStep by rememberUpdatedState(state.exposureStepEv)
    var lastCaptureBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var lastCaptureLoading by remember { mutableStateOf(false) }
    var lastCaptureFailed by remember { mutableStateOf(false) }

    // 录像中（含暂停）按返回键不直接退出，先确认是否结束并保存当前视频；录像结束后自动收起确认框
    var showExitConfirm by remember { mutableStateOf(false) }
    BackHandler(enabled = state.isRecording) { showExitConfirm = true }
    LaunchedEffect(state.isRecording) {
        if (!state.isRecording) showExitConfirm = false
    }

    // 镜头切换：图标累计旋转 180°，而不是瞬间跳变
    var lensTurn by remember { mutableFloatStateOf(if (state.lens == CameraLens.FRONT) 180f else 0f) }
    LaunchedEffect(state.lens) {
        val target = if (state.lens == CameraLens.FRONT) 180f else 0f
        if (lensTurn != target) {
            lensTurn += 180f
        }
    }
    val lensAngle by animateFloatAsState(
        targetValue = lensTurn,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 280f),
        label = "lensAngle",
    )

    // 缩略图随最近拍摄变化重新解码；加载阶段先清掉旧图展示闪光占位
    LaunchedEffect(state.lastCapture) {
        val capture = state.lastCapture
        if (capture == null) {
            lastCaptureBitmap = null
            lastCaptureLoading = false
            lastCaptureFailed = false
        } else {
            lastCaptureBitmap = null
            lastCaptureFailed = false
            lastCaptureLoading = true
            val loaded = withContext(Dispatchers.IO) {
                val uri = android.net.Uri.parse(capture.uri)
                when (capture.kind) {
                    MediaKind.PHOTO -> previewLoader.loadBitmap(uri, 256)
                    MediaKind.VIDEO -> previewLoader.loadVideoFrame(uri, 256)
                }
            }
            lastCaptureBitmap = loaded
            lastCaptureFailed = loaded == null
            lastCaptureLoading = false
        }
    }

    // 倒计时 / 屏幕补光 / 录像计时：倒计时、补光或录制 / 暂停期间周期刷新，空闲时停掉
    LaunchedEffect(state.recording, state.isCountingDown, state.screenFlashActive) {
        if (state.recording == RecordingStatus.IDLE && !state.isCountingDown && !state.screenFlashActive) {
            return@LaunchedEffect
        }
        while (true) {
            viewModel.tick()
            delay(100L)
        }
    }

    // 对焦圈短暂显示后自动消失；曝光拖动期间保持显示，松手后重新计时
    LaunchedEffect(focusTick, evDragging) {
        if (focusTick > 0 && !evDragging) {
            delay(FOCUS_RING_VISIBLE_MS)
            focusPoint = null
        }
    }

    // 双指变焦手势期间显示倍率提示，松手后短暂保留再隐藏
    LaunchedEffect(zoomHintTick) {
        if (zoomHintTick > 0) {
            delay(900L)
            zoomHintVisible = false
        }
    }

    val currentZoom by rememberUpdatedState(state.zoomRatio)
    val minZoom by rememberUpdatedState(state.minZoomRatio)
    val maxZoom by rememberUpdatedState(state.maxZoomRatio)
    val focusActive = focusPoint != null && state.canAdjustExposure

    // 取景画幅跟随成片：照片按所选画幅（4:3→3:4、1:1、16:9→9:16）、录像固定 9:16，切换时平滑过渡
    val previewAspect by animateFloatAsState(
        targetValue = state.previewAspectRatio,
        animationSpec = CameraMotion.mediumTween(),
        label = "previewAspect",
    )

    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        // 取景画面 + 手势层（双指缩放 / 单击对焦 / 对焦后上下拖动调曝光）：容器按成片画幅居中排布，预览不再被全屏拉伸裁切
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .aspectRatio(previewAspect)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            viewModel.onZoomChange(ZoomPolicy.applyPinch(currentZoom, zoom, minZoom, maxZoom))
                            zoomHintVisible = true
                            zoomHintTick += 1
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        focusPoint = offset
                        lastFocusPoint = offset
                        focusTick += 1
                        screenHaptics.tick()
                        viewModel.onTapFocus(offset.x, offset.y)
                    }
                }
                .then(
                    if (focusActive) {
                        Modifier.pointerInput(focusActive) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    evDragging = true
                                    evDragBaseIndex = currentExposureIndex
                                    evDragTotalPx = 0f
                                    focusTick += 1
                                    screenHaptics.tick()
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    evDragTotalPx += dragAmount
                                    val next = ExposurePolicy.indexForDrag(
                                        startIndex = evDragBaseIndex,
                                        totalDragPx = evDragTotalPx,
                                        dragPixelsPerEv = exposureDragPxPerEv,
                                        stepEv = currentExposureStep,
                                        minIndex = currentExposureMin,
                                        maxIndex = currentExposureMax,
                                    )
                                    if (next != currentExposureIndex) {
                                        screenHaptics.tick()
                                        viewModel.onExposureChange(next)
                                    }
                                },
                                onDragEnd = {
                                    evDragging = false
                                    focusTick += 1
                                },
                                onDragCancel = {
                                    evDragging = false
                                    focusTick += 1
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
            AnimatedVisibility(
                visible = state.settings.gridEnabled,
                enter = fadeIn(CameraMotion.mediumTween()),
                exit = fadeOut(CameraMotion.fastTween()),
            ) {
                GridOverlay(modifier = Modifier.fillMaxSize())
            }
            LevelIndicator(
                enabled = state.settings.levelEnabled,
                modifier = Modifier.align(Alignment.Center),
            )
            AnimatedVisibility(
                visible = focusPoint != null,
                enter = fadeIn(CameraMotion.fastTween()) +
                    scaleIn(initialScale = 1.35f, animationSpec = CameraMotion.SettleSpring),
                exit = fadeOut(CameraMotion.fastTween()) +
                    scaleOut(targetScale = 1.12f, animationSpec = CameraMotion.fastTween()),
                modifier = Modifier.offset {
                    IntOffset(
                        (lastFocusPoint.x - ringPx / 2f).roundToInt(),
                        (lastFocusPoint.y - ringPx / 2f).roundToInt(),
                    )
                },
            ) {
                FocusRing()
            }
            // 对焦 / 测光后上下拖动调曝光：右侧竖向 EV 刻度条，标签可点击归零
            AnimatedVisibility(
                visible = state.canAdjustExposure && (focusPoint != null || evDragging || state.exposureIndex != 0),
                enter = fadeIn(CameraMotion.fastTween()),
                exit = fadeOut(CameraMotion.fastTween()),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
            ) {
                ExposureScale(
                    fraction = state.exposureFraction,
                    label = state.exposureLabel,
                    onReset = {
                        if (state.exposureIndex != 0) {
                            screenHaptics.tick()
                            viewModel.resetExposure()
                        }
                    },
                )
            }
            AnimatedVisibility(
                visible = focusActive && !evDragging && state.exposureIndex == 0,
                enter = fadeIn(CameraMotion.fastTween()),
                exit = fadeOut(CameraMotion.fastTween()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp),
            ) {
                Text(
                    text = "上下拖动调整曝光",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .clip(CameraShapes.Pill)
                        .background(Color(0x99000000))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            // 倒计时拍照：取景中央大号倒计时数字
            AnimatedVisibility(
                visible = state.isCountingDown,
                enter = fadeIn(CameraMotion.fastTween()) +
                    scaleIn(initialScale = 1.25f, animationSpec = CameraMotion.SettleSpring),
                exit = fadeOut(CameraMotion.fastTween()) +
                    scaleOut(targetScale = 0.85f, animationSpec = CameraMotion.fastTween()),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .background(Color(0x99000000), CircleShape)
                        .border(2.dp, palette.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.countdownSecondsLeft.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            AnimatedVisibility(
                visible = state.isBursting,
                enter = fadeIn(CameraMotion.fastTween()) +
                    scaleIn(initialScale = 0.9f, animationSpec = CameraMotion.fastTween()),
                exit = fadeOut(CameraMotion.fastTween()) +
                    scaleOut(targetScale = 0.9f, animationSpec = CameraMotion.fastTween()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CameraShapes.Pill)
                        .background(Color(0x99000000))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CameraShapes.Pill)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = state.burstProgressText.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
            AnimatedVisibility(
                visible = !state.cameraReady && state.cameraError == null,
                enter = fadeIn(
                    tween(durationMillis = 240, delayMillis = 120, easing = CameraMotion.StandardEasing),
                ),
                exit = fadeOut(CameraMotion.fastTween()),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = palette.accent,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "正在打开相机…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
            }
        }

        // 顶部栏：闪光灯 / 录像计时 / 设置
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xB3000000), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(top = 6.dp, bottom = 22.dp),
        ) {
            if (state.hasFlashUnit) {
                CameraReveal(
                    shown = entered,
                    delayMs = 0,
                    slide = -12,
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    CameraToolButton(
                        icon = when (state.flashMode) {
                            FlashMode.OFF -> CameraIcons.FlashOff
                            FlashMode.AUTO -> CameraIcons.FlashAuto
                            FlashMode.ON -> CameraIcons.FlashOn
                        },
                        contentDescription = state.flashMode.label,
                        label = if (state.mode == CaptureMode.VIDEO) {
                            if (state.flashMode.torchOn) "补光" else "关"
                        } else {
                            state.flashMode.shortLabel
                        },
                        active = state.flashMode != FlashMode.OFF,
                        enabled = state.canChangeFlash,
                        onClick = viewModel::cycleFlash,
                    )
                }
            }
            // 拍照画幅快捷切换：点击在 4:3 / 1:1 / 16:9 间循环，录像模式隐藏
            if (state.mode == CaptureMode.PHOTO) {
                CameraReveal(
                    shown = entered,
                    delayMs = 20,
                    slide = -12,
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    CameraToolButton(
                        icon = CameraIcons.AspectRatio,
                        contentDescription = "切换照片画幅，当前 ${state.settings.photoAspectRatio.label}",
                        label = state.settings.photoAspectRatio.label,
                        enabled = state.canCyclePhotoAspect,
                        onClick = viewModel::cyclePhotoAspectRatio,
                    )
                }
            }
            AnimatedVisibility(
                visible = state.isRecording,
                enter = fadeIn(CameraMotion.fastTween()) +
                    scaleIn(initialScale = 0.86f, animationSpec = CameraMotion.BounceSpring),
                exit = fadeOut(CameraMotion.fastTween()) +
                    scaleOut(targetScale = 0.9f, animationSpec = CameraMotion.fastTween()),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                RecordingPill(state = state)
            }
            CameraReveal(
                shown = entered,
                delayMs = 40,
                slide = -12,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                CameraToolButton(
                    icon = CameraIcons.Settings,
                    contentDescription = "相机设置",
                    enabled = state.canOpenSettings,
                    onClick = viewModel::openSettings,
                )
            }
        }

        // 底部控制区：变焦档位 / 模式选择 / 缩略图 + 辅助键 + 快门 + 切换镜头
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000))))
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.cameraReady && state.zoomPresets.size > 1) {
                CameraReveal(shown = entered, delayMs = 40, slide = 16) {
                    ZoomBar(state = state, showLabel = zoomHintVisible, onZoom = viewModel::onZoomPresetClick)
                }
                Spacer(Modifier.height(12.dp))
            }
            CameraReveal(shown = entered, delayMs = 90, slide = 16) {
                ModeSelector(
                    mode = state.mode,
                    enabled = state.canSwitchMode,
                    onSelect = viewModel::selectMode,
                )
            }
            Spacer(Modifier.height(12.dp))
            CameraReveal(shown = entered, delayMs = 140, slide = 20, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .padding(horizontal = 22.dp),
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThumbnailButton(
                            capture = state.lastCapture,
                            bitmap = lastCaptureBitmap,
                            loading = lastCaptureLoading,
                            loadFailed = lastCaptureFailed,
                            enabled = state.canOpenPreview,
                            onClick = viewModel::openPreview,
                        )
                        if (state.secondaryAction != SecondaryAction.NONE) {
                            val pausing = state.secondaryAction == SecondaryAction.PAUSE
                            CameraCircleButton(
                                icon = if (pausing) CameraIcons.Pause else CameraIcons.Play,
                                contentDescription = if (pausing) "暂停录像" else "继续录像",
                                onClick = viewModel::onSecondaryClick,
                                size = 48.dp,
                            )
                        }
                    }
                    ShutterButton(
                        state = state,
                        onClick = { viewModel.onShutterClick(audioGranted) },
                        onLongClick = viewModel::onShutterLongPress,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    if (state.hasFrontCamera && state.hasBackCamera) {
                        CameraCircleButton(
                            icon = CameraIcons.SwitchCamera,
                            contentDescription = if (state.lens == CameraLens.BACK) "切换到前置摄像头" else "切换到后置摄像头",
                            onClick = viewModel::switchLens,
                            enabled = state.canSwitchLens,
                            size = 50.dp,
                            iconSize = 24.dp,
                            modifier = Modifier.align(Alignment.CenterEnd),
                            iconModifier = Modifier.graphicsLayer { rotationZ = lensAngle },
                        )
                    }
                }
            }
        }

        // 前置屏幕补光：亮屏期间全屏纯白并拦截触控，避免重复触发快门或误切设置
        if (state.screenFlashActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .pointerInput(Unit) { detectTapGestures { } },
            )
        }

        // 相机不可用提示卡片
        val cameraError = state.cameraError
        AnimatedVisibility(
            visible = !state.cameraReady && cameraError != null,
            enter = fadeIn(CameraMotion.mediumTween()) +
                scaleIn(initialScale = 0.94f, animationSpec = CameraMotion.SettleSpring),
            exit = fadeOut(CameraMotion.fastTween()) +
                scaleOut(targetScale = 0.96f, animationSpec = CameraMotion.fastTween()),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 36.dp)
                    .clip(CameraShapes.Card)
                    .background(palette.surfaceHigh.copy(alpha = 0.96f))
                    .border(1.dp, palette.hairline, CameraShapes.Card)
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(palette.dangerSoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CameraIcons.Camera,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "相机暂时不可用",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text,
                )
                if (cameraError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = cameraError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))
                CameraPillButton(
                    text = "重试",
                    onClick = { controller.retry() },
                    height = 44.dp,
                )
            }
        }

        // 录像中按返回键的退出确认
        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                containerColor = palette.surfaceHigh,
                shape = CameraShapes.Card,
                title = {
                    Text(
                        text = "结束录制并保存？",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                    )
                },
                text = {
                    Text(
                        text = "退出应用会停止当前录像。是否结束并保存这段视频？",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                    )
                },
                confirmButton = {
                    CameraPillButton(
                        text = "结束并保存",
                        onClick = {
                            showExitConfirm = false
                            viewModel.stopRecording()
                        },
                        height = 44.dp,
                    )
                },
                dismissButton = {
                    CameraPillButton(
                        text = "继续录制",
                        primary = false,
                        onClick = { showExitConfirm = false },
                        height = 44.dp,
                    )
                },
            )
        }
    }
}

@Composable
private fun GridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val line = Color.White.copy(alpha = 0.32f)
        val stroke = 1.dp.toPx()
        val w = size.width
        val h = size.height
        for (i in 1..2) {
            val x = w * i / 3f
            drawLine(line, Offset(x, 0f), Offset(x, h), strokeWidth = stroke)
            val y = h * i / 3f
            drawLine(line, Offset(0f, y), Offset(w, y), strokeWidth = stroke)
        }
    }
}

/**
 * 水平仪：开启后订阅重力传感器（加速度计），在取景中央显示一条随设备倾斜旋转的水平参考线；
 * 已水平时高亮主题色。设备没有传感器、注册失败或读数无效时静默不显示，不影响拍照与其他功能。
 */
@Composable
private fun LevelIndicator(enabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val palette = LocalCameraPalette.current
    var tilt by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(enabled, context) {
        if (!enabled) {
            tilt = null
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            tilt = null
            return@DisposableEffect onDispose { }
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values.getOrNull(0) ?: return
                val y = event.values.getOrNull(1) ?: return
                val z = event.values.getOrNull(2) ?: 0f
                tilt = LevelPolicy.tiltDegrees(x, y, z)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = runCatching {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }.getOrDefault(false)
        if (!registered) tilt = null
        onDispose {
            runCatching { sensorManager.unregisterListener(listener) }
        }
    }

    val degrees = tilt
    val show = enabled && degrees != null
    val displayAngle = LevelPolicy.displayAngle(degrees ?: 0f)
    val leveled = degrees != null && LevelPolicy.isLevel(degrees)
    val animatedAngle by animateFloatAsState(
        targetValue = displayAngle,
        animationSpec = CameraMotion.fastTween(),
        label = "levelAngle",
    )
    val lineColor by animateColorAsState(
        targetValue = if (leveled) palette.accent else Color.White.copy(alpha = 0.88f),
        animationSpec = CameraMotion.fastTween(),
        label = "levelColor",
    )
    AnimatedVisibility(
        visible = show,
        enter = fadeIn(CameraMotion.fastTween()),
        exit = fadeOut(CameraMotion.fastTween()),
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .size(width = 184.dp, height = 64.dp)
                .semantics {
                    contentDescription = LevelPolicy.accessibilityLabel(degrees ?: 0f)
                },
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val half = 74.dp.toPx()
            val stroke = 2.5.dp.toPx()
            // 固定底线：始终水平，便于对照倾斜方向与幅度
            drawLine(
                color = Color.White.copy(alpha = 0.32f),
                start = Offset(center.x - half * 0.72f, center.y),
                end = Offset(center.x + half * 0.72f, center.y),
                strokeWidth = 1.dp.toPx(),
            )
            val radians = Math.toRadians(animatedAngle.toDouble())
            val dx = cos(radians).toFloat() * half
            val dy = sin(radians).toFloat() * half
            drawLine(
                color = lineColor,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
            drawCircle(color = lineColor, radius = 3.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun ExposureScale(
    fraction: Float,
    label: String,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = CameraMotion.fastTween(),
        label = "exposureFraction",
    )
    Column(
        modifier = modifier
            .width(54.dp)
            .clip(CameraShapes.Card)
            .background(Color(0x99000000))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CameraShapes.Card)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "+",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(112.dp)
                .semantics { contentDescription = "曝光补偿刻度" },
        ) {
            val cx = size.width / 2f
            val top = 6.dp.toPx()
            val bottom = size.height - 6.dp.toPx()
            val span = bottom - top
            for (i in 0..4) {
                val y = bottom - span * i / 4f
                val half = if (i == 2) 4.dp.toPx() else 2.5.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = if (i == 2) 0.55f else 0.3f),
                    start = Offset(cx - half, y),
                    end = Offset(cx + half, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(cx, top),
                end = Offset(cx, bottom),
                strokeWidth = 1.dp.toPx(),
            )
            val thumbY = bottom - span * animatedFraction.coerceIn(0f, 1f)
            drawCircle(color = Color.White.copy(alpha = 0.35f), radius = 6.dp.toPx(), center = Offset(cx, thumbY))
            drawCircle(color = palette.accent, radius = 4.dp.toPx(), center = Offset(cx, thumbY))
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "-",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .clip(CameraShapes.Pill)
                .clickable(role = Role.Button, onClick = onReset)
                .semantics { contentDescription = "曝光补偿 $label，点击归零" }
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun FocusRing(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(52.dp)
            .border(1.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(Color.White, CircleShape),
        )
    }
}

@Composable
private fun RecordingPill(state: CameraUiState, modifier: Modifier = Modifier) {
    val palette = LocalCameraPalette.current
    val paused = state.recording == RecordingStatus.PAUSED
    // 录制中红点呼吸闪烁；暂停时改为静止的半透明灰点
    val pulse = rememberInfiniteTransition(label = "recPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "recDotAlpha",
    )
    Row(
        modifier = modifier
            .clip(CameraShapes.Pill)
            .background(Color(0x99000000))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CameraShapes.Pill)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(if (paused) 0.55f else dotAlpha)
                .background(if (paused) palette.muted else palette.danger, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        if (paused) {
            Text(
                text = "已暂停",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = state.timerText,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        val remaining = state.remainingText
        if (remaining != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = remaining,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.75f),
            )
        }
        if (state.isVideoStabilizationActive) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "防抖",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .clip(CameraShapes.Pill)
                    .background(Color.White.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun ZoomBar(
    state: CameraUiState,
    showLabel: Boolean,
    onZoom: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedVisibility(
            visible = state.selectedPreset == null || showLabel,
            enter = fadeIn(CameraMotion.fastTween()) +
                scaleIn(initialScale = 0.9f, animationSpec = CameraMotion.fastTween()),
            exit = fadeOut(CameraMotion.fastTween()) +
                scaleOut(targetScale = 0.9f, animationSpec = CameraMotion.fastTween()),
        ) {
            Text(
                text = state.zoomLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .clip(CameraShapes.Pill)
                    .background(Color(0x99000000))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.zoomPresets.forEach { preset ->
                val selected = state.selectedPreset == preset
                val interaction = remember(preset) { MutableInteractionSource() }
                val background by animateColorAsState(
                    targetValue = if (selected) Color(0xCC000000) else Color(0x66000000),
                    animationSpec = CameraMotion.mediumTween(),
                    label = "zoomChipBg",
                )
                val borderColor by animateColorAsState(
                    targetValue = if (selected) palette.accent else Color.Transparent,
                    animationSpec = CameraMotion.mediumTween(),
                    label = "zoomChipBorder",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) palette.accent else Color.White,
                    animationSpec = CameraMotion.mediumTween(),
                    label = "zoomChipText",
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .widthIn(min = 40.dp)
                        .pressBounce(interaction, pressedScale = 0.88f)
                        .clip(CircleShape)
                        .background(background)
                        .border(1.dp, borderColor, CircleShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(color = Color.White.copy(alpha = 0.2f)),
                            role = Role.RadioButton,
                            onClick = {
                                if (!selected) {
                                    haptics.tick()
                                    onZoom(preset)
                                }
                            },
                        )
                        .semantics { this.selected = selected }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ZoomPolicy.formatChip(preset),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSelector(
    mode: CaptureMode,
    enabled: Boolean,
    onSelect: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val modes = CaptureMode.entries
    val itemWidth = 64.dp
    val gap = 2.dp
    val selectedIndex = modes.indexOf(mode).coerceAtLeast(0)
    // 选中底板在模式间平滑滑动，点击切换时只移动胶囊与文字颜色，避免整行重排
    val indicatorOffset by animateDpAsState(
        targetValue = (itemWidth + gap) * selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "modeIndicator",
    )
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(CameraShapes.Pill)
            .background(Color(0x59000000))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CameraShapes.Pill)
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(itemWidth)
                .height(36.dp)
                .clip(CameraShapes.Pill)
                .background(palette.accent),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            modes.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val interaction = remember(item) { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = if (selected) palette.onAccent else Color.White.copy(alpha = 0.82f),
                    animationSpec = CameraMotion.mediumTween(),
                    label = "modeText",
                )
                Box(
                    modifier = Modifier
                        .width(itemWidth)
                        .height(36.dp)
                        .pressBounce(interaction, pressedScale = 0.94f, enabled = enabled)
                        .clip(CameraShapes.Pill)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(color = Color.White.copy(alpha = 0.16f)),
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = {
                                if (!selected) {
                                    haptics.select()
                                    onSelect(item)
                                }
                            },
                        )
                        .semantics { this.selected = selected },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThumbnailButton(
    capture: LastCapture?,
    bitmap: android.graphics.Bitmap?,
    loading: Boolean,
    loadFailed: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val shape = CameraShapes.Tile
    val interaction = remember { MutableInteractionSource() }
    val canClick = capture != null && enabled
    Box(
        modifier = modifier
            .size(52.dp)
            .pressBounce(interaction, pressedScale = 0.9f, enabled = canClick)
            .clip(shape)
            .background(Color(0x66000000))
            .border(1.dp, palette.hairline, shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = Color.White.copy(alpha = 0.2f)),
                enabled = canClick,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            capture == null -> Icon(
                imageVector = CameraIcons.Camera,
                contentDescription = "最近拍摄（暂无）",
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp),
            )
            loading -> {
                CameraShimmerBox(modifier = Modifier.fillMaxSize())
                Icon(
                    imageVector = CameraIcons.Camera,
                    contentDescription = "正在加载缩略图",
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp),
                )
            }
            bitmap != null -> {
                val bmp = bitmap
                var appeared by remember(bmp) { mutableStateOf(false) }
                LaunchedEffect(bmp) { appeared = true }
                val thumbAlpha by animateFloatAsState(
                    targetValue = if (appeared) 1f else 0f,
                    animationSpec = CameraMotion.mediumTween(),
                    label = "thumbAlpha",
                )
                val thumbScale by animateFloatAsState(
                    targetValue = if (appeared) 1f else 0.8f,
                    animationSpec = CameraMotion.BounceSpring,
                    label = "thumbScale",
                )
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "查看最近拍摄",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = thumbAlpha
                            scaleX = thumbScale
                            scaleY = thumbScale
                        },
                )
                if (capture.kind == MediaKind.VIDEO) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x40000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(Color(0x99000000), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CameraIcons.Play,
                                contentDescription = "视频",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
            else -> Icon(
                imageVector = CameraIcons.Camera,
                contentDescription = if (loadFailed) "最近拍摄（缩略图不可用）" else "查看最近拍摄",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShutterButton(
    state: CameraUiState,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    val interaction = remember { MutableInteractionSource() }
    val action = state.shutterAction
    val enabled = state.canPressShutter
    val isPhoto = state.mode == CaptureMode.PHOTO
    val recording = state.recording != RecordingStatus.IDLE

    // 拍照白圆 ↔ 录像红圆 ↔ 录制中圆角方块：尺寸、圆角、颜色都走弹簧过渡，避免生硬切换
    val innerColor by animateColorAsState(
        targetValue = if (isPhoto) Color.White else palette.danger,
        animationSpec = CameraMotion.mediumTween(),
        label = "shutterColor",
    )
    val innerSize by animateDpAsState(
        targetValue = when {
            isPhoto -> 60.dp
            recording -> 54.dp
            else -> 58.dp
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "shutterSize",
    )
    val innerCorner by animateDpAsState(
        targetValue = if (!isPhoto && recording) 12.dp else 30.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "shutterCorner",
    )
    val innerAlpha by animateFloatAsState(
        targetValue = if (isPhoto && state.photoBusy) 0.55f else 1f,
        animationSpec = CameraMotion.fastTween(),
        label = "shutterAlpha",
    )
    val onClickLabel = when (action) {
        ShutterAction.TAKE_PHOTO -> if (state.isCountingDown) "取消倒计时" else "拍照"
        ShutterAction.START_VIDEO -> "开始录像"
        ShutterAction.STOP_VIDEO -> "停止录像并保存"
        ShutterAction.NONE -> null
    }
    Box(
        modifier = modifier
            .size(78.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .pressBounce(interaction, pressedScale = 0.9f, enabled = enabled)
            .clip(CircleShape)
            .semantics { contentDescription = state.shutterLabel }
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = Color.White.copy(alpha = 0.2f), radius = 39.dp),
                enabled = enabled,
                onClickLabel = onClickLabel,
                onLongClickLabel = "连拍",
                role = Role.Button,
                onLongClick = {
                    if (isPhoto) {
                        haptics.tick()
                        onLongClick()
                    }
                },
                onClick = {
                    if (action == ShutterAction.STOP_VIDEO) haptics.confirm() else haptics.tick()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .border(3.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(innerSize)
                .alpha(innerAlpha)
                .clip(RoundedCornerShape(innerCorner))
                .background(innerColor),
        )
        AnimatedVisibility(
            visible = isPhoto && state.photoBusy,
            enter = fadeIn(CameraMotion.fastTween()) +
                scaleIn(initialScale = 0.7f, animationSpec = CameraMotion.SettleSpring),
            exit = fadeOut(CameraMotion.fastTween()) +
                scaleOut(targetScale = 0.7f, animationSpec = CameraMotion.fastTween()),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = palette.onAccent,
                strokeWidth = 2.5.dp,
            )
        }
    }
}
