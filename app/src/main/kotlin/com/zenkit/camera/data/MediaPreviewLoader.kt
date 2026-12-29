package com.zenkit.camera.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri

/** 最近拍摄缩略图与预览图的采样解码（只读自己写入的 MediaStore Uri）。 */
class MediaPreviewLoader(context: Context) {
    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    /** 采样解码图片，最长边不超过 [maxSize]（非正数视为非法请求返回 null），避免大图 OOM。 */
    fun loadBitmap(uri: Uri, maxSize: Int): Bitmap? = runCatching {
        if (maxSize <= 0) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null
        var sample = 1
        while (longest / (sample * 2) >= maxSize) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()

    /** 取视频首帧作为缩略图；[maxSize] 非正数时返回 null。 */
    fun loadVideoFrame(uri: Uri, maxSize: Int): Bitmap? = runCatching {
        if (maxSize <= 0) return null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(appContext, uri)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()?.let { frame ->
        val longest = maxOf(frame.width, frame.height)
        if (longest <= maxSize) {
            frame
        } else {
            val ratio = maxSize.toFloat() / longest
            val scaled = Bitmap.createScaledBitmap(
                frame,
                (frame.width * ratio).toInt().coerceAtLeast(1),
                (frame.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
            if (scaled !== frame) frame.recycle()
            scaled
        }
    }
}
