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
}
