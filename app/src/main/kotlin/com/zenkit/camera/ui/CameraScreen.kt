package com.zenkit.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.camera.view.PreviewView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zenkit.camera.camera.CameraXController
import com.zenkit.camera.data.MediaPreviewLoader
import com.zenkit.camera.domain.CameraLens
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.RecordingStatus
import com.zenkit.camera.domain.SecondaryAction
import com.zenkit.camera.domain.ShutterAction
import com.zenkit.camera.domain.ZoomPolicy
import com.zenkit.camera.ui.components.CameraCircleButton
import com.zenkit.camera.ui.components.CameraIcons
import com.zenkit.camera.ui.components.CameraToolButton
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 相机取景页：CameraX 预览 + 网格 / 对焦圈 / 变焦档位 / 模式与快门控制 + 设置面板。
 * 布局固定竖屏（Activity 已锁定 portrait），预览采用全屏裁切（FILL_CENTER）。
 */
@Composable
fun CameraScreen(
    state: CameraUiState,
    controller: CameraXController,
    viewModel: CameraViewModel,
    previewLoader: MediaPreviewLoader,
    audioGranted: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    DisposableEffect(lifecycleOwner, previewView) {
        controller.attach(lifecycleOwner, previewView)
        onDispose { controller.detach() }
    }

    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var lastCaptureBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var lastCaptureFailed by remember { mutableStateOf(false) }

    // 缩略图随最近拍摄变化重新解码
    LaunchedEffect(state.lastCapture) {
        val capture = state.lastCapture
        if (capture == null) {
            lastCaptureBitmap = null
            lastCaptureFailed = false
        } else {
            lastCaptureFailed = false
            val loaded = withContext(Dispatchers.IO) {
                val uri = android.net.Uri.parse(capture.uri)
                when (capture.kind) {
                    MediaKind.PHOTO -> previewLoader.loadBitmap(uri, 256)
                    MediaKind.VIDEO -> previewLoader.loadVideoFrame(uri, 256)
                }
            }
            lastCaptureBitmap = loaded
            lastCaptureFailed = loaded == null
        }
    }

    // 录像计时：录制 / 暂停期间周期刷新，空闲时停掉
    LaunchedEffect(state.recording) {
        if (state.recording == RecordingStatus.IDLE) return@LaunchedEffect
        while (true) {
            viewModel.tick()
            delay(200L)
        }
    }

    // 对焦圈短暂显示后自动消失
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1200L)
            focusPoint = null
        }
    }

    val currentZoom by rememberUpdatedState(state.zoomRatio)
    val minZoom by rememberUpdatedState(state.minZoomRatio)
    val maxZoom by rememberUpdatedState(state.maxZoomRatio)

    Box(modifier = modifier.fillMaxSize().background(palette.background)) {
        // 预览画面 + 手势层（双指缩放 / 单击对焦）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            viewModel.onZoomChange(ZoomPolicy.applyPinch(currentZoom, zoom, minZoom, maxZoom))
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        focusPoint = offset
                        viewModel.onTapFocus(offset.x, offset.y)
                    }
                },
        ) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
            if (state.settings.gridEnabled) {
                GridOverlay(modifier = Modifier.fillMaxSize())
            }
            focusPoint?.let { point ->
                FocusRing(point = point)
            }
            if (!state.cameraReady && state.cameraError == null) {
                Text(
                    text = "正在打开相机…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.Center),
                )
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
                    modifier = Modifier.align(Alignment.TopStart),
                )
            }
            if (state.isRecording) {
                RecordingPill(state = state, modifier = Modifier.align(Alignment.TopCenter))
            }
            CameraToolButton(
                icon = CameraIcons.Settings,
                contentDescription = "相机设置",
                enabled = state.canOpenSettings,
                onClick = viewModel::openSettings,
                modifier = Modifier.align(Alignment.TopEnd),
            )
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
                ZoomBar(state = state, onZoom = viewModel::onZoomPresetClick)
                Spacer(Modifier.height(12.dp))
            }
            ModeSelector(
                mode = state.mode,
                enabled = state.canSwitchMode,
                onSelect = viewModel::selectMode,
            )
            Spacer(Modifier.height(12.dp))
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
                        loadFailed = lastCaptureFailed,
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
                    )
                }
            }
        }

        // 相机不可用提示
        val cameraError = state.cameraError
        if (!state.cameraReady && cameraError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 36.dp)
                    .clip(CameraShapes.Card)
                    .background(Color(0xE62A2A2D))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = CameraIcons.Camera,
                    contentDescription = null,
                    tint = palette.muted,
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = cameraError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { controller.retry() },
                    shape = CameraShapes.Pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent,
                    ),
                ) {
                    Text(text = "重试", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (state.settingsVisible) {
            SettingsSheet(
                settings = state.settings,
                onPhotoQuality = viewModel::setPhotoQuality,
                onVideoQuality = viewModel::setVideoQuality,
                onWatermark = viewModel::setWatermarkEnabled,
                onGrid = viewModel::setGridEnabled,
                onDismiss = viewModel::closeSettings,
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

@Composable
private fun FocusRing(point: Offset, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val ringSize = 52.dp
    val ringPx = with(density) { ringSize.toPx() }
    Box(
        modifier = modifier
            .offset { IntOffset((point.x - ringPx / 2f).roundToInt(), (point.y - ringPx / 2f).roundToInt()) }
            .size(ringSize)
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
    Row(
        modifier = modifier
            .clip(CameraShapes.Pill)
            .background(Color(0x99000000))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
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
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
    }
}

@Composable
private fun ZoomBar(
    state: CameraUiState,
    onZoom: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (state.selectedPreset == null) {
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
            Spacer(Modifier.height(8.dp))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.zoomPresets.forEach { preset ->
                val selected = state.selectedPreset == preset
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color(0xCC000000) else Color(0x66000000))
                        .border(1.dp, if (selected) palette.accent else Color.Transparent, CircleShape)
                        .clickable(role = Role.Button) { onZoom(preset) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ZoomPolicy.formatChip(preset),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) palette.accent else Color.White,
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
    Row(
        modifier = modifier.alpha(if (enabled) 1f else 0.45f),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CaptureMode.entries.forEach { item ->
            val selected = item == mode
            Column(
                modifier = Modifier
                    .clickable(enabled = enabled, role = Role.Tab) { onSelect(item) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = item.label,
                    style = if (selected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) palette.accent else Color.White.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(if (selected) palette.accent else Color.Transparent, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun ThumbnailButton(
    capture: LastCapture?,
    bitmap: android.graphics.Bitmap?,
    loadFailed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(shape)
            .background(Color(0x66000000))
            .border(1.dp, palette.hairline, shape)
            .clickable(enabled = capture != null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            capture == null -> Icon(
                imageVector = CameraIcons.Camera,
                contentDescription = "最近拍摄（暂无）",
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp),
            )
            bitmap != null -> {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "查看最近拍摄",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (capture.kind == MediaKind.VIDEO) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color(0x40000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CameraIcons.Play,
                            contentDescription = "视频",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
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

@Composable
private fun ShutterButton(
    state: CameraUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val enabled = state.cameraReady && state.shutterAction != ShutterAction.NONE
    Box(
        modifier = modifier
            .size(78.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .border(3.5.dp, Color.White.copy(alpha = 0.92f), CircleShape),
        )
        when {
            state.mode == CaptureMode.PHOTO -> {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (state.photoBusy) 0.55f else 1f)),
                )
                if (state.photoBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = palette.onAccent,
                        strokeWidth = 2.5.dp,
                    )
                }
            }
            state.recording == RecordingStatus.IDLE -> {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(palette.danger),
                )
            }
            else -> {
                // 录制中 / 已暂停：内圈变为圆角方块，表示停止并保存
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.danger),
                )
            }
        }
    }
}
