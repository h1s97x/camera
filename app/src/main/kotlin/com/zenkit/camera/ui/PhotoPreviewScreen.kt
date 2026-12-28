package com.zenkit.camera.ui

import android.graphics.Bitmap
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.zenkit.camera.data.MediaPreviewLoader
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.RecordingTimer
import com.zenkit.camera.ui.components.CameraCircleButton
import com.zenkit.camera.ui.components.CameraIcons
import com.zenkit.camera.ui.theme.LocalCameraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface ImageLoadState {
    data object Loading : ImageLoadState
    data class Loaded(val bitmap: Bitmap) : ImageLoadState
    data object Failed : ImageLoadState
}

/** 最近一次拍摄的全屏快速预览：照片自适应显示，视频静音循环播放（点按暂停 / 继续）。 */
@Composable
fun PhotoPreviewScreen(
    capture: LastCapture,
    previewLoader: MediaPreviewLoader,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCameraPalette.current
    BackHandler(onBack = onClose)

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (capture.kind) {
            MediaKind.PHOTO -> PhotoContent(capture = capture, previewLoader = previewLoader)
            MediaKind.VIDEO -> VideoContent(capture = capture)
        }

        // 顶部：关闭 + 文件名与时间信息
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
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
        }

        // 底部：保存位置说明
        Text(
            text = "已保存到 DCIM/Camera · 系统相册可直接查看",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                .navigationBarsPadding()
                .padding(top = 22.dp, bottom = 18.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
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
    val palette = LocalCameraPalette.current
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
            ImageLoadState.Loading -> CircularProgressIndicator(color = palette.accent)
            ImageLoadState.Failed -> Text(
                text = "无法加载照片",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
            )
            is ImageLoadState.Loaded -> Image(
                bitmap = state.bitmap.asImageBitmap(),
                contentDescription = capture.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun VideoContent(capture: LastCapture) {
    val palette = LocalCameraPalette.current
    var videoView by remember { mutableStateOf<VideoView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        key(capture.uri) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(capture.uri))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            ready = true
                            playing = true
                            start()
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
                ) {
                    val view = videoView ?: return@clickable
                    if (!ready || failed) return@clickable
                    if (view.isPlaying) {
                        view.pause()
                        playing = false
                    } else {
                        view.start()
                        playing = true
                    }
                },
        )

        when {
            failed -> Text(
                text = "无法播放该视频",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
            )
            !ready -> CircularProgressIndicator(color = palette.accent)
            !playing -> CameraCircleButton(
                icon = CameraIcons.Play,
                contentDescription = "继续播放",
                onClick = {
                    val view = videoView
                    if (view != null) {
                        view.start()
                        playing = true
                    }
                },
                size = 64.dp,
                iconSize = 28.dp,
                background = Color(0x80000000),
            )
        }
    }
}
