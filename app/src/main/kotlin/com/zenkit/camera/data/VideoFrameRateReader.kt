package com.zenkit.camera.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.zenkit.camera.domain.FrameStepPolicy

/** 读取视频每帧时长（毫秒），供预览逐帧步进使用；读取失败按 30fps 回退。 */
class VideoFrameRateReader(context: Context) {
    private val appContext = context.applicationContext

    fun readStepMs(uri: Uri): Long = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(appContext, uri)
            val rate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
                ?.toFloatOrNull()
            val frames = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)
                ?.toIntOrNull()
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
            FrameStepPolicy.resolveStepMs(frameRate = rate, frameCount = frames, durationMs = duration)
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrDefault(FrameStepPolicy.DEFAULT_STEP_MS)
}
