package com.zenkit.camera.domain

/** 启动入口动作：桌面长按快捷方式指定打开后直接进入的拍摄模式。 */
object LaunchAction {

    const val ACTION_PHOTO = "com.zenkit.camera.action.PHOTO"
    const val ACTION_VIDEO = "com.zenkit.camera.action.VIDEO"

    /** 根据启动 Intent 的 action 解析目标拍摄模式；普通启动返回 null。 */
    fun modeFor(action: String?): CaptureMode? = when (action) {
        ACTION_PHOTO -> CaptureMode.PHOTO
        ACTION_VIDEO -> CaptureMode.VIDEO
        else -> null
    }

    /**
     * 解析界面启动时应应用的拍摄模式。Activity 因配置变化 / 进程恢复重建时（[restoring] 为 true）忽略启动 action，
     * 避免把用户在快捷方式启动后自行切换的模式又改回快捷方式对应的模式。
     */
    fun modeForLaunch(action: String?, restoring: Boolean): CaptureMode? =
        if (restoring) null else modeFor(action)
}
