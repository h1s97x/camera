package com.zenkit.camera.domain

/** 相机异常文案策略：把引擎抛出的英文 / 原始错误归类为可操作的中文提示。 */
object CameraErrorPolicy {

    const val SERVICE_INIT_FAILED = "相机服务初始化失败，请重启应用后重试"
    const val NO_CAMERA = "未检测到可用摄像头"
    const val PHOTO_NOT_READY = "相机尚未就绪，请稍候再试"

    /** 打开相机失败：常见占用 / 停用 / 权限问题给出处理建议，其余保留原始原因便于排查。 */
    fun openFailureMessage(detail: String?): String {
        val raw = detail?.trim().orEmpty()
        if (raw.isEmpty()) return "无法打开相机，请稍后重试"
        val lower = raw.lowercase()
        return when {
            listOf("in use", "in_use", "already opened", "being used", "max cameras").any { it in lower } ->
                "相机正被其他应用占用，请关闭占用相机的应用后重试"
            "disabled" in lower ->
                "系统已停用相机，请在系统设置中启用相机后重试"
            listOf("permission", "denied", "securityexception").any { it in lower } ->
                "没有相机访问权限，请在系统设置中允许相机权限后重试"
            listOf("no camera", "unavailable", "not available").any { it in lower } ->
                NO_CAMERA
            else -> "无法打开相机：$raw"
        }
    }
}
