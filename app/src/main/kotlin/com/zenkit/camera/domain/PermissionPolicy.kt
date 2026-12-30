package com.zenkit.camera.domain

/** 权限引导文案：随首次进入 / 被拒 / 永久拒绝切换，避免用户不知道下一步该做什么。 */
data class PermissionGuide(
    val title: String,
    val description: String,
)

/** 权限说明条目：区分必需与可选权限，展示在引导页上。 */
data class PermissionItem(
    val title: String,
    val description: String,
    val required: Boolean,
)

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

    /** 进入取景所需的最小权限集合（相机；旧系统还需存储写权限），不含可选的麦克风。 */
    fun required(sdkInt: Int): List<String> = buildList {
        add(CAMERA)
        if (sdkInt <= LEGACY_STORAGE_MAX_SDK) add(WRITE_EXTERNAL_STORAGE)
    }

    /** 相机可用条件：已授权相机；旧系统还需存储写权限才能保存到系统相册。 */
    fun hasCameraAccess(sdkInt: Int, granted: Set<String>): Boolean =
        required(sdkInt).all { it in granted }

    /**
     * 永久拒绝判定：未拿到访问权、至少申请过一次、且系统不再允许展示申请理由
     * （shouldShowRequestPermissionRationale 全为 false）。此时再次申请系统也不会弹窗，只能引导去系统设置。
     */
    fun isPermanentlyDenied(hasAccess: Boolean, everRequested: Boolean, canShowRationale: Boolean): Boolean =
        !hasAccess && everRequested && !canShowRationale

    /** 麦克风权限只影响录像是否带声音，不阻塞录制。 */
    fun canRecordAudio(granted: Set<String>): Boolean = RECORD_AUDIO in granted

    /** 按权限状态生成引导页标题与说明：首次申请 / 被拒仍可弹窗 / 永久拒绝只能去系统设置。 */
    fun guide(denied: Boolean, permanentlyDenied: Boolean): PermissionGuide = when {
        permanentlyDenied -> PermissionGuide(
            title = "相机权限已被关闭",
            description = "系统已不再弹出授权窗口。请前往系统设置 → 权限，允许「相机」访问相机（麦克风可选），返回后即可开始拍摄。",
        )
        denied -> PermissionGuide(
            title = "开启相机权限后开始拍摄",
            description = "未授予相机权限，暂时无法预览和拍摄。点击「重新授权」再次申请；如果系统不再弹窗，可前往系统设置手动开启。",
        )
        else -> PermissionGuide(
            title = "需要相机权限",
            description = "「相机」需要相机权限来预览画面、拍照和录像；麦克风权限用于录制带声音的视频。拍摄的照片和视频只保存在本机相册，不会上传，也不会联网。",
        )
    }

    /** 当前系统版本需要说明的权限条目（麦克风为可选，旧系统补充存储权限）。 */
    fun items(sdkInt: Int): List<PermissionItem> = buildList {
        add(
            PermissionItem(
                title = "相机",
                description = "用于取景预览、拍照与录像",
                required = true,
            ),
        )
        add(
            PermissionItem(
                title = "麦克风",
                description = "用于录制带声音的视频；不授权也可静音录像",
                required = false,
            ),
        )
        if (sdkInt <= LEGACY_STORAGE_MAX_SDK) {
            add(
                PermissionItem(
                    title = "存储",
                    description = "旧版系统保存照片、视频到系统相册所必需",
                    required = true,
                ),
            )
        }
    }
}
