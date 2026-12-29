package com.zenkit.camera.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.video.MediaStoreOutputOptions
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.PhotoNaming
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 把照片 / 视频写入系统相册（DCIM/Camera）。
 * Android 10+ 走 MediaStore RELATIVE_PATH + IS_PENDING；Android 9 及以下落到公共 DCIM/Camera 并写 DATA 列。
 */
class MediaOutputStore(
    private val context: Context,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) {
    private val resolver = context.applicationContext.contentResolver

    fun saveImage(jpegBytes: ByteArray, displayName: String, takenAtMs: Long): LastCapture {
        val saved = if (sdkInt >= Build.VERSION_CODES.Q) {
            SavedImage(saveImageScoped(jpegBytes, displayName, takenAtMs), displayName)
        } else {
            saveImageLegacy(jpegBytes, displayName, takenAtMs)
        }
        return LastCapture(
            uri = saved.uri.toString(),
            kind = MediaKind.PHOTO,
            displayName = saved.displayName,
            createdAtMs = takenAtMs,
        )
    }

    /**
     * 相册输出所在外部存储的可用字节数，供录像前检查剩余空间。
     * 取不到时返回 [Long.MAX_VALUE]，交给 CameraX 在写入阶段处理失败。
     */
    fun availableBytes(): Long {
        val candidates = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
        // usableSpace 在目录不存在 / 不可访问时可能返回 0；取不到正数时按未知处理，交给 CameraX 写入阶段报错
        return candidates.firstNotNullOfOrNull { dir ->
            runCatching { dir.usableSpace }.getOrNull()?.takeIf { it > 0L }
        } ?: Long.MAX_VALUE
    }

    fun videoOutputOptions(displayName: String, createdAtMs: Long): MediaStoreOutputOptions {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, PhotoNaming.VIDEO_MIME)
            put(MediaStore.MediaColumns.DATE_TAKEN, createdAtMs)
            if (sdkInt >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, PhotoNaming.RELATIVE_DIR)
            } else {
                @Suppress("DEPRECATION")
                val dir = cameraDir()
                if (!dir.exists() && !dir.mkdirs()) throw IOException("无法创建相机目录")
                val target = uniqueFile(dir, displayName)
                put(MediaStore.MediaColumns.DISPLAY_NAME, target.name)
                put(MediaStore.MediaColumns.DATA, target.absolutePath)
            }
        }
        return MediaStoreOutputOptions.Builder(resolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(values)
            .build()
    }

    private fun saveImageScoped(bytes: ByteArray, displayName: String, takenAtMs: Long): android.net.Uri {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, PhotoNaming.PHOTO_MIME)
            put(MediaStore.MediaColumns.RELATIVE_PATH, PhotoNaming.RELATIVE_DIR)
            put(MediaStore.MediaColumns.DATE_TAKEN, takenAtMs)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val uri = resolver.insert(collection, values) ?: throw IOException("无法写入系统相册")
        try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: throw IOException("无法打开相册输出流")
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
        return uri
    }

    @Suppress("DEPRECATION")
    private fun saveImageLegacy(bytes: ByteArray, displayName: String, takenAtMs: Long): SavedImage {
        val dir = cameraDir()
        if (!dir.exists() && !dir.mkdirs()) throw IOException("无法创建相机目录")
        val file = uniqueFile(dir, displayName)
        try {
            FileOutputStream(file).use { it.write(bytes) }
        } catch (error: IOException) {
            // 写入失败时清理残留的半截文件，避免在相册目录留下无法打开的孤立照片
            file.delete()
            throw error
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, PhotoNaming.PHOTO_MIME)
            put(MediaStore.MediaColumns.DATA, file.absolutePath)
            put(MediaStore.MediaColumns.DATE_TAKEN, takenAtMs)
        }
        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (error: Exception) {
            // 写入相册索引失败（如权限被撤销）时清理已落盘的孤立文件
            file.delete()
            throw error
        }
        if (uri == null) {
            file.delete()
            throw IOException("无法写入系统相册")
        }
        // 旧系统同名冲突时会追加 _1 等后缀，返回实际落盘文件名，避免最近拍摄展示的文件名与相册不一致
        return SavedImage(uri, file.name)
    }

    @Suppress("DEPRECATION")
    private fun cameraDir(): File = File(
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
        "Camera",
    )

    private data class SavedImage(val uri: android.net.Uri, val displayName: String)

    private fun uniqueFile(dir: File, displayName: String): File {
        val base = displayName.substringBeforeLast('.', displayName)
        val ext = displayName.substringAfterLast('.', "")
        var candidate = File(dir, displayName)
        var index = 1
        while (candidate.exists()) {
            val name = if (ext.isEmpty()) "${base}_$index" else "${base}_$index.$ext"
            candidate = File(dir, name)
            index++
        }
        return candidate
    }
}
