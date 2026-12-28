package com.zenkit.camera.domain

/** 权限策略：Android 13+ 不再需要存储写权限，Android 10 及以下写公共目录需要 WRITE_EXTERNAL_STORAGE。 */
object PermissionPolicy {

    const val CAMERA = "android.permission.CAMERA"
    const val RECORD_AUDIO = "android.permission.RECORD_AUDIO"
    const val WRITE_EXTERNAL_STORAGE = "android.permission.WRITE_EXTERNAL_STORAGE"

    /** Android 10 (29) 起 MediaStore 插入自有媒体不再需要存储写权限。 */
    const val LEGACY_STORAGE_MAX_SDK = 28

    fun requested(sdkInt: Int): List<String> = buildList {
        add(CAMERA)
        add(RECORD_AUDIO)
        if (sdkInt <= LEGACY_STORAGE_MAX_SDK) add(WRITE_EXTERNAL_STORAGE)
    }

    /** 相机可用条件：已授权相机；旧系统还需存储写权限才能保存到系统相册。 */
    fun hasCameraAccess(sdkInt: Int, granted: Set<String>): Boolean {
        if (CAMERA !in granted) return false
        return sdkInt > LEGACY_STORAGE_MAX_SDK || WRITE_EXTERNAL_STORAGE in granted
    }

    /** 麦克风权限只影响录像是否带声音，不阻塞录制。 */
    fun canRecordAudio(granted: Set<String>): Boolean = RECORD_AUDIO in granted
}
