package com.zenkit.camera.domain

/** 相机偏好与最近拍摄的本地读写抽象（真实实现为 SharedPreferences，测试用内存实现）。 */
interface CameraPreferences {
    fun loadSettings(): CameraSettings
    fun saveSettings(settings: CameraSettings)
    fun loadLastCapture(): LastCapture?
    fun saveLastCapture(capture: LastCapture)

    /** 清除最近一次拍摄记录（拍后删除成功时调用）。 */
    fun clearLastCapture() {}

    /** 是否曾经发起过权限申请（用于区分首次引导与永久拒绝）。 */
    fun wasPermissionRequested(): Boolean

    fun markPermissionRequested()
}
