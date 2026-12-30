package com.zenkit.camera.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.PhotoDecodePolicy
import com.zenkit.camera.domain.PhotoNaming
import com.zenkit.camera.domain.PhotoQuality
import com.zenkit.camera.domain.PhotoResolution
import com.zenkit.camera.domain.WatermarkFormatter
import com.zenkit.camera.domain.WatermarkPosition
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.ZoneId

/** 拍照后处理：按旋转角度摆正、按分辨率档位降采样、按需叠加水印、重新编码 JPEG 并写入系统相册。 */
class PhotoSaver(
    private val outputStore: MediaOutputStore,
) {
    fun processAndSave(
        jpegBytes: ByteArray,
        rotationDegrees: Int,
        quality: PhotoQuality,
        watermarkEnabled: Boolean,
        takenAtMs: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        watermarkTitle: String = WatermarkFormatter.TITLE,
        watermarkPosition: WatermarkPosition = WatermarkPosition.BOTTOM_LEFT,
        resolution: PhotoResolution = PhotoResolution.ORIGINAL,
    ): LastCapture {
        // 第一遍只读尺寸，按分辨率档位计算解码采样倍率，避免高像素照片先整张解码再缩放
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, bounds)
        val sampleSize = PhotoDecodePolicy.sampleSize(bounds.outWidth, bounds.outHeight, resolution.maxLongEdge)
        val decoded = BitmapFactory.decodeByteArray(
            jpegBytes,
            0,
            jpegBytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                // 仅开启水印时才需要可写位图；未开启时由缩放 / 旋转生成新位图，必要时由 WatermarkPainter 自行复制
                inMutable = watermarkEnabled
            },
        ) ?: throw IOException("照片解码失败")

        var bitmap = rotateIfNeeded(decoded, rotationDegrees)
        val bytes: ByteArray
        try {
            val scaled = scaleIfNeeded(bitmap, resolution)
            if (scaled !== bitmap) {
                val previous = bitmap
                bitmap = scaled
                previous.recycle()
            }
            if (watermarkEnabled) {
                val watermarked = WatermarkPainter.apply(
                    bitmap,
                    WatermarkFormatter.format(takenAtMs, zone, watermarkTitle),
                    watermarkPosition,
                )
                if (watermarked !== bitmap) {
                    bitmap.recycle()
                    bitmap = watermarked
                }
            }
            val encoded = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, encoded)) {
                throw IOException("照片压缩失败")
            }
            bytes = encoded.toByteArray()
        } finally {
            // 叠加水印或压缩抛异常时也回收位图，避免大图内存泄漏
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        val name = PhotoNaming.photoName(takenAtMs, zone)
        return outputStore.saveImage(bytes, name, takenAtMs)
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == 0) return bitmap
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun scaleIfNeeded(bitmap: Bitmap, resolution: PhotoResolution): Bitmap {
        val (targetWidth, targetHeight) = resolution.targetSize(bitmap.width, bitmap.height)
        if (targetWidth == bitmap.width && targetHeight == bitmap.height) return bitmap
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
