package com.zenkit.camera.domain

/** 相机偏好与最近拍摄的本地读写抽象（真实实现为 SharedPreferences，测试用内存实现）。 */
interface CameraPreferences {
    fun loadSettings(): CameraSettings
    fun saveSettings(settings: CameraSettings)
    fun loadLastCapture(): LastCapture?
    fun saveLastCapture(capture: LastCapture)
}
