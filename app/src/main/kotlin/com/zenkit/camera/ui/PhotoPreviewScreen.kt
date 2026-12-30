package com.zenkit.camera.ui

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.zenkit.camera.data.MediaPreviewLoader
import com.zenkit.camera.data.VideoFrameRateReader
import com.zenkit.camera.domain.CaptureActionPolicy
import com.zenkit.camera.domain.FrameStepPolicy
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.PhotoZoom
import com.zenkit.camera.domain.PhotoZoomPolicy
import com.zenkit.camera.domain.PlaybackSpeed
import com.zenkit.camera.domain.RecordingTimer
import com.zenkit.camera.domain.VideoVolumePolicy
import com.zenkit.camera.ui.components.CameraCircleButton
import com.zenkit.camera.ui.components.CameraEmptyBlock
import com.zenkit.camera.ui.components.CameraIcons
import com.zenkit.camera.ui.components.CameraLoadingBlock
import com.zenkit.camera.ui.components.CameraReveal
import com.zenkit.camera.ui.components.rememberCameraHaptics
import com.zenkit.camera.ui.theme.CameraMotion
import com.zenkit.camera.ui.theme.CameraShapes
import com.zenkit.camera.ui.theme.LocalCameraPalette
import com.zenkit.camera.ui.theme.darkCameraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.exp
import kotlin.math.hypot

/** 放大后单指拖动松手的惯性滑动参数：小于起始速度不滑动，低于停止速度或到达边缘结束。 */
private const val FLING_MIN_VELOCITY = 140f
private const val FLING_STOP_VELOCITY = 24f
private const val FLING_DECAY_PER_SECOND = 5.5f

private sealed interface ImageLoadState {
    data object Loading : ImageLoadState
    data class Loaded(val bitmap: Bitmap) : ImageLoadState
    data object Failed : ImageLoadState
}

/**
 * 最近一次拍摄的全屏快速预览：照片自适应显示；视频循环播放，支持点按暂停 / 继续、进度拖动、逐帧步进、静音与音量调节、1x / 1.5x / 2x 倍速切换。
 * 顶部支持分享与删除（删除前二次确认），固定深色背景。
 */
@Composable
fun PhotoPreviewScreen(
    capture: LastCapture,
    previewLoader: MediaPreviewLoader,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    deleting: Boolean = false,
) {
    CompositionLocalProvider(LocalCameraPalette provides remember { darkCameraPalette() }) {
        PhotoPreviewContent(
            capture = capture,
            previewLoader = previewLoader,
            onClose = onClose,
            onShare = onShare,
            onDelete = onDelete,
            deleting = deleting,
            modifier = modifier,
        )
    }
}

@Composable
private fun PhotoPreviewContent(
    capture: LastCapture,
    previewLoader: MediaPreviewLoader,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    deleting: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val haptics = rememberCameraHaptics()
    BackHandler(onBack = onClose)
    var confirmDelete by remember(capture.uri) { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (capture.kind) {
            MediaKind.PHOTO -> PhotoContent(capture = capture, previewLoader = previewLoader)
            MediaKind.VIDEO -> VideoContent(capture = capture)
        }

        // 顶部：关闭 + 文件名与时间信息
        CameraReveal(
            shown = entered,
            delayMs = 60,
            slide = -10,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp)
                    .padding(top = 6.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CameraCircleButton(
                    icon = CameraIcons.Close,
                    contentDescription = "关闭预览",
                    onClick = onClose,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                ) {
                    Text(
                        text = capture.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = captureMeta(capture),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
                CameraCircleButton(
                    icon = CameraIcons.Share,
                    contentDescription = "分享",
                    onClick = onShare,
                    size = 40.dp,
                    iconSize = 19.dp,
                    enabled = !deleting,
                    background = Color(0x66000000),
                )
                Spacer(Modifier.width(6.dp))
                CameraCircleButton(
                    icon = CameraIcons.Trash,
                    contentDescription = "删除",
                    onClick = { confirmDelete = true },
                    size = 40.dp,
                    iconSize = 19.dp,
                    enabled = !deleting,
                    background = Color(0x66000000),
                )
            }
        }

        // 底部：保存位置胶囊提示
        CameraReveal(
            shown = entered,
            delayMs = 120,
            slide = 14,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(CameraShapes.Pill)
                    .background(Color(0x80000000))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CameraShapes.Pill)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(palette.accent, CircleShape),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (deleting) "正在从系统相册删除…" else "已保存到 DCIM/Camera · 系统相册可直接查看",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                containerColor = palette.surface,
                titleContentColor = palette.text,
                textContentColor = palette.muted,
                title = {
                    Text(
                        text = CaptureActionPolicy.deleteConfirmTitle(capture.kind),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                text = {
                    Text(
                        text = CaptureActionPolicy.DELETE_WARNING,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            haptics.reject()
                            confirmDelete = false
                            onDelete()
                        },
                    ) {
                        Text(
                            text = "删除",
                            color = palette.danger,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptics.tick()
                            confirmDelete = false
                        },
                    ) {
                        Text(text = "取消", color = palette.muted)
                    }
                },
            )
        }
    }
}

private fun captureMeta(capture: LastCapture): String {
    val formatter = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm", Locale.CHINA)
    val time = formatter.format(Instant.ofEpochMilli(capture.createdAtMs).atZone(ZoneId.systemDefault()))
    return if (capture.kind == MediaKind.VIDEO && capture.durationMs > 0) {
        "$time · 时长 ${RecordingTimer.formatDuration(capture.durationMs)}"
    } else {
        time
    }
}

@Composable
private fun PhotoContent(capture: LastCapture, previewLoader: MediaPreviewLoader) {
    var loadState by remember(capture.uri) { mutableStateOf<ImageLoadState>(ImageLoadState.Loading) }

    LaunchedEffect(capture.uri) {
        loadState = ImageLoadState.Loading
        val bitmap = withContext(Dispatchers.IO) {
            previewLoader.loadBitmap(Uri.parse(capture.uri), 2048)
        }
        loadState = if (bitmap != null) ImageLoadState.Loaded(bitmap) else ImageLoadState.Failed
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val state = loadState) {
            ImageLoadState.Loading -> CameraLoadingBlock(text = "正在加载照片…")
            ImageLoadState.Failed -> CameraEmptyBlock(
                icon = CameraIcons.Camera,
                title = "无法加载照片",
                description = "照片可能已被移动或删除，可到系统相册中查看",
            )
            is ImageLoadState.Loaded -> {
                val haptics = rememberCameraHaptics()
                val scope = rememberCoroutineScope()
                var appeared by remember(state) { mutableStateOf(false) }
                LaunchedEffect(state) { appeared = true }
                var zoom by remember(state) { mutableStateOf(PhotoZoom()) }
                var rotationTurns by remember(state) { mutableStateOf(0) }
                var rotationTarget by remember(state) { mutableStateOf(0f) }
                var flingJob by remember(state) { mutableStateOf<Job?>(null) }
                val alpha by animateFloatAsState(
                    targetValue = if (appeared) 1f else 0f,
                    animationSpec = CameraMotion.mediumTween(),
                    label = "photoAlpha",
                )
                val enterScale by animateFloatAsState(
                    targetValue = if (appeared) 1f else 1.03f,
                    animationSpec = CameraMotion.enterTween(),
                    label = "photoScale",
                )
                val rotation by animateFloatAsState(
                    targetValue = rotationTarget,
                    animationSpec = CameraMotion.mediumTween(),
                    label = "photoRotation",
                )
                val startFling: (Float, Float, Float, Float) -> Unit = { vx, vy, viewWidth, viewHeight ->
                    flingJob?.cancel()
                    val currentZoom = zoom
                    val speed = hypot(vx, vy)
                    if (currentZoom.isZoomed && viewWidth > 0f && viewHeight > 0f && speed >= FLING_MIN_VELOCITY) {
                        flingJob = scope.launch {
                            var velocityX = vx
                            var velocityY = vy
                            var lastFrame = withFrameNanos { it }
                            while (isActive) {
                                val frame = withFrameNanos { it }
                                val dt = ((frame - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                lastFrame = frame
                                val decay = exp(-FLING_DECAY_PER_SECOND * dt)
                                val dx = velocityX * (1f - decay) / FLING_DECAY_PER_SECOND
                                val dy = velocityY * (1f - decay) / FLING_DECAY_PER_SECOND
                                velocityX *= decay
                                velocityY *= decay
                                val before = zoom
                                val next = PhotoZoomPolicy.clampOffset(
                                    current = before,
                                    offsetX = before.offsetX + dx,
                                    offsetY = before.offsetY + dy,
                                    viewWidth = viewWidth,
                                    viewHeight = viewHeight,
                                )
                                // 已到达某方向边缘时停止该方向速度，另一方向继续自然减速
                                if (next.offsetX == before.offsetX) velocityX = 0f
                                if (next.offsetY == before.offsetY) velocityY = 0f
                                zoom = next
                                if (hypot(velocityX, velocityY) < FLING_STOP_VELOCITY) break
                            }
                        }
                    }
                }
                val rotatePhoto: () -> Unit = {
                    flingJob?.cancel()
                    zoom = PhotoZoom()
                    rotationTurns = PhotoZoomPolicy.nextRotation(rotationTurns)
                    rotationTarget += PhotoZoomPolicy.ROTATION_STEP_DEGREES.toFloat()
                    haptics.tick()
                }
                Image(
                    bitmap = state.bitmap.asImageBitmap(),
                    contentDescription = "${capture.displayName}，双指缩放、双击放大或拖动查看",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(state.bitmap) {
                            detectTransformGestures { _, pan, zoomDelta, _ ->
                                flingJob?.cancel()
                                zoom = PhotoZoomPolicy.transform(
                                    current = zoom,
                                    zoomDelta = zoomDelta,
                                    panX = pan.x,
                                    panY = pan.y,
                                    viewWidth = size.width.toFloat(),
                                    viewHeight = size.height.toFloat(),
                                )
                            }
                        }
                        .pointerInput(state.bitmap) {
                            detectTapGestures(
                                onDoubleTap = { tap ->
                                    flingJob?.cancel()
                                    zoom = PhotoZoomPolicy.toggle(
                                        current = zoom,
                                        tapX = tap.x,
                                        tapY = tap.y,
                                        viewWidth = size.width.toFloat(),
                                        viewHeight = size.height.toFloat(),
                                    )
                                    haptics.tick()
                                },
                            )
                        }
                        // 仅旁路观测单指拖动速度（不消费事件，不影响缩放 / 双击），松手后按速度惯性滑动
                        .pointerInput(state.bitmap) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                flingJob?.cancel()
                                val tracker = VelocityTracker()
                                tracker.addPosition(down.uptimeMillis, down.position)
                                var multiTouch = false
                                var pressedCount = 1
                                while (pressedCount > 0) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    var count = 0
                                    var sumX = 0f
                                    var sumY = 0f
                                    var time = down.uptimeMillis
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            count += 1
                                            sumX += change.position.x
                                            sumY += change.position.y
                                            if (change.uptimeMillis >= time) time = change.uptimeMillis
                                        }
                                    }
                                    pressedCount = count
                                    if (count > 1) multiTouch = true
                                    if (count > 0) {
                                        tracker.addPosition(time, Offset(sumX / count, sumY / count))
                                    }
                                }
                                // 双指捏合结束的手势不触发惯性，避免抬手瞬间的质心跳变误判速度
                                if (!multiTouch) {
                                    val velocity = tracker.calculateVelocity()
                                    startFling(
                                        velocity.x,
                                        velocity.y,
                                        size.width.toFloat(),
                                        size.height.toFloat(),
                                    )
                                }
                            }
                        }
                        .graphicsLayer {
                            val bitmap = state.bitmap
                            // 旋转 90° / 270° 后宽高互换，按相反方向补偿 Fit 缩放比例，避免画面超出屏幕
                            val rotatedFitScale = if (
                                PhotoZoomPolicy.isQuarterTurn(rotationTurns) &&
                                bitmap.width > 0 &&
                                bitmap.height > 0 &&
                                size.width > 0f &&
                                size.height > 0f
                            ) {
                                val bitmapWidth = bitmap.width.toFloat()
                                val bitmapHeight = bitmap.height.toFloat()
                                val fitScale = minOf(size.width / bitmapWidth, size.height / bitmapHeight)
                                val rotatedFit = minOf(size.width / bitmapHeight, size.height / bitmapWidth)
                                if (fitScale > 0f && rotatedFit.isFinite()) rotatedFit / fitScale else 1f
                            } else {
                                1f
                            }
                            this.alpha = alpha
                            scaleX = enterScale * zoom.scale * rotatedFitScale
                            scaleY = enterScale * zoom.scale * rotatedFitScale
                            translationX = zoom.offsetX
                            translationY = zoom.offsetY
                            rotationZ = rotation
                        },
                )
                CameraCircleButton(
                    icon = CameraIcons.Rotate,
                    contentDescription = "旋转照片（当前 ${PhotoZoomPolicy.rotationDegrees(rotationTurns)}°）",
                    onClick = rotatePhoto,
                    size = 44.dp,
                    iconSize = 21.dp,
                    background = Color(0x80000000),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 72.dp),
                )
            }
        }
    }
}

@Composable
private fun VideoContent(capture: LastCapture) {
    val context = LocalContext.current
    val haptics = rememberCameraHaptics()
    val frameRateReader = remember { VideoFrameRateReader(context) }
    var videoView by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var volumeState by remember(capture.uri) { mutableStateOf(VideoVolumePolicy.initial()) }
    val currentVolume by rememberUpdatedState(volumeState)
    var speed by remember(capture.uri) { mutableStateOf(PlaybackSpeed.DEFAULT) }
    var durationMs by remember { mutableStateOf(0) }
    var positionMs by remember { mutableStateOf(0) }
    var frameStepMs by remember(capture.uri) { mutableStateOf(FrameStepPolicy.DEFAULT_STEP_MS) }

    LaunchedEffect(capture.uri) {
        frameStepMs = withContext(Dispatchers.IO) { frameRateReader.readStepMs(Uri.parse(capture.uri)) }
    }
    // 拖动进度条期间显示拖动位置，松手后再 seek，避免进度轮询把滑块拉回去
    var scrubMs by remember { mutableStateOf<Float?>(null) }

    // 播放中周期同步当前进度；暂停 / 拖动时不覆盖滑块
    LaunchedEffect(ready, playing, failed) {
        if (!ready || failed || !playing) return@LaunchedEffect
        while (playing) {
            if (scrubMs == null) {
                videoView?.let { view -> positionMs = view.currentPosition }
            }
            delay(150L)
        }
    }

    // 退到后台或锁屏时暂停播放并同步界面状态，避免 VideoView 在后台继续出声
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val view = videoView
                if (view != null && view.isPlaying) {
                    runCatching { view.pause() }
                    playing = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val togglePlayback: () -> Unit = {
        val view = videoView
        if (view != null && ready && !failed) {
            haptics.tick()
            if (view.isPlaying) {
                view.pause()
                playing = false
            } else {
                view.start()
                playing = true
            }
        }
    }

    val applyVolume: (VideoVolumePolicy.State) -> Unit = { state ->
        val volume = VideoVolumePolicy.effectiveVolume(state)
        runCatching { mediaPlayer?.setVolume(volume, volume) }
    }

    val toggleMute: () -> Unit = {
        val next = VideoVolumePolicy.toggleMute(volumeState)
        volumeState = next
        applyVolume(next)
        haptics.tick()
    }

    val changeVolume: (Float) -> Unit = { fraction ->
        val next = VideoVolumePolicy.withVolume(volumeState, fraction)
        if (next != volumeState) {
            volumeState = next
            applyVolume(next)
        }
    }

    // 逐帧步进：先暂停再按每帧时长精确 seek，步进过程中同步进度状态
    val stepFrame: (Int) -> Unit = { delta ->
        val view = videoView
        if (view != null && ready && !failed) {
            val basePosition = if (playing) {
                runCatching { view.currentPosition }.getOrDefault(positionMs)
            } else {
                positionMs
            }
            if (playing) {
                runCatching { view.pause() }
                playing = false
            }
            val target = FrameStepPolicy.step(
                positionMs = basePosition.toLong(),
                deltaFrames = delta,
                durationMs = durationMs.toLong(),
                stepMs = frameStepMs,
            )
            val mp = mediaPlayer
            if (mp != null) {
                runCatching { mp.seekTo(target.toInt(), MediaPlayer.SEEK_CLOSEST) }
            } else {
                runCatching { view.seekTo(target.toInt()) }
            }
            positionMs = target.toInt()
            scrubMs = null
            haptics.tick()
        }
    }

    val toggleSpeed: () -> Unit = {
        val next = PlaybackSpeed.next(speed)
        speed = next
        val mp = mediaPlayer
        if (mp != null && ready && !failed) {
            val wasPlaying = playing
            runCatching {
                val params = runCatching { mp.playbackParams }.getOrNull() ?: PlaybackParams()
                params.speed = next
                mp.playbackParams = params
            }
            // 部分机型设置 playbackParams 会自动恢复播放，这里恢复之前的播放 / 暂停状态
            runCatching { if (wasPlaying) videoView?.start() else videoView?.pause() }
        }
        haptics.tick()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        key(capture.uri) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(capture.uri))
                        setOnPreparedListener { mp ->
                            mediaPlayer = mp
                            mp.isLooping = true
                            val volume = VideoVolumePolicy.effectiveVolume(currentVolume)
                            mp.setVolume(volume, volume)
                            runCatching {
                                val params = runCatching { mp.playbackParams }.getOrNull() ?: PlaybackParams()
                                params.speed = speed
                                mp.playbackParams = params
                            }
                            durationMs = if (mp.duration > 0) mp.duration else capture.durationMs.toInt().coerceAtLeast(0)
                            ready = true
                            // 准备完成时如果页面已退到后台（ON_STOP），不要自动开始播放，避免后台出声
                            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                                playing = true
                                start()
                            } else {
                                playing = false
                            }
                        }
                        setOnErrorListener { _, _, _ ->
                            failed = true
                            true
                        }
                    }.also { videoView = it }
                },
                modifier = Modifier.fillMaxSize(),
                onRelease = { view ->
                    runCatching { view.stopPlayback() }
                    videoView = null
                    mediaPlayer = null
                    ready = false
                    failed = false
                    scrubMs = null
                    positionMs = 0
                },
            )
        }

        // 点按任意位置切换播放 / 暂停
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { togglePlayback() },
        )

        when {
            failed -> CameraEmptyBlock(
                icon = CameraIcons.Play,
                title = "无法播放该视频",
                description = "视频可能已被移动或删除，可到系统相册中查看",
            )
            !ready -> CameraLoadingBlock(text = "正在准备播放…")
            else -> {
                AnimatedVisibility(
                    visible = !playing,
                    enter = fadeIn(CameraMotion.fastTween()) +
                        scaleIn(initialScale = 0.8f, animationSpec = CameraMotion.BounceSpring),
                    exit = fadeOut(CameraMotion.fastTween()) +
                        scaleOut(targetScale = 0.86f, animationSpec = CameraMotion.fastTween()),
                ) {
                    CameraCircleButton(
                        icon = CameraIcons.Play,
                        contentDescription = "继续播放",
                        onClick = togglePlayback,
                        size = 64.dp,
                        iconSize = 28.dp,
                        background = Color(0x80000000),
                    )
                }
                VideoControlBar(
                    playing = playing,
                    volume = VideoVolumePolicy.effectiveVolume(volumeState),
                    muted = VideoVolumePolicy.isMuted(volumeState),
                    volumeLabel = VideoVolumePolicy.label(volumeState),
                    speed = speed,
                    durationMs = durationMs,
                    positionMs = positionMs,
                    scrubMs = scrubMs,
                    onTogglePlay = togglePlayback,
                    onToggleMute = toggleMute,
                    onVolumeChange = changeVolume,
                    onStepFrame = stepFrame,
                    onToggleSpeed = toggleSpeed,
                    onScrub = { target ->
                        scrubMs = target.coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f))
                    },
                    onSeekFinished = {
                        val target = scrubMs
                        val view = videoView
                        if (target != null && view != null) {
                            val ms = target.toInt()
                            runCatching { view.seekTo(ms) }
                            positionMs = ms
                            haptics.tick()
                        }
                        scrubMs = null
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 78.dp)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

/** 视频预览控制条：播放 / 暂停、进度滑块、逐帧步进、已播 / 总时长、倍速、静音切换与音量滑块。 */
@Composable
private fun VideoControlBar(
    playing: Boolean,
    volume: Float,
    muted: Boolean,
    volumeLabel: String,
    speed: Float,
    durationMs: Int,
    positionMs: Int,
    scrubMs: Float?,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onStepFrame: (Int) -> Unit,
    onToggleSpeed: () -> Unit,
    onScrub: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    val total = durationMs.coerceAtLeast(1)
    val shownPosition = (scrubMs ?: positionMs.toFloat()).coerceIn(0f, total.toFloat())
    Column(
        modifier = modifier
            .clip(CameraShapes.Card)
            .background(Color(0x99000000))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CameraShapes.Card)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Slider(
                value = shownPosition / total,
                onValueChange = { fraction -> onScrub(fraction * total) },
                onValueChangeFinished = onSeekFinished,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .semantics { contentDescription = "播放进度" },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
            )
            Spacer(Modifier.width(2.dp))
            CameraCircleButton(
                icon = CameraIcons.ChevronLeft,
                contentDescription = "上一帧",
                onClick = { onStepFrame(-1) },
                size = 34.dp,
                iconSize = 15.dp,
                background = Color.White.copy(alpha = 0.10f),
            )
            CameraCircleButton(
                icon = CameraIcons.ChevronRight,
                contentDescription = "下一帧",
                onClick = { onStepFrame(1) },
                size = 34.dp,
                iconSize = 15.dp,
                background = Color.White.copy(alpha = 0.10f),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "${RecordingTimer.formatDuration(shownPosition.toLong())} / ${RecordingTimer.formatDuration(durationMs.toLong())}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CameraCircleButton(
                icon = if (playing) CameraIcons.Pause else CameraIcons.Play,
                contentDescription = if (playing) "暂停播放" else "继续播放",
                onClick = onTogglePlay,
                size = 38.dp,
                iconSize = 18.dp,
                background = Color.White.copy(alpha = 0.12f),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(CameraShapes.Pill)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(role = Role.Button, onClick = onToggleSpeed)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "播放倍速 ${PlaybackSpeed.label(speed)}，点击切换" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = PlaybackSpeed.label(speed),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(6.dp))
            CameraCircleButton(
                icon = if (muted) CameraIcons.VolumeOff else CameraIcons.VolumeOn,
                contentDescription = if (muted) "取消静音" else "静音",
                onClick = onToggleMute,
                size = 38.dp,
                iconSize = 18.dp,
                background = Color.White.copy(alpha = 0.12f),
            )
            Slider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = onVolumeChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .semantics { contentDescription = "播放音量 $volumeLabel" },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.28f),
                ),
            )
            Text(
                text = volumeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}
