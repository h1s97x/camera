package com.zenkit.camera.domain

/**
 * 音量键快门策略：在取景页且快门可用时，音量加 / 减键等同于按一次快门；
 * 预览、设置面板打开、无相机权限或快门不可用时交还系统处理（如调节音量）。
 */
object VolumeKeyPolicy {

    /** 本次按键是否为音量键（由界面层按平台键值判断后传入）。 */
    fun isVolumeKey(keyCode: Int, volumeUpKeyCode: Int, volumeDownKeyCode: Int): Boolean =
        keyCode == volumeUpKeyCode || keyCode == volumeDownKeyCode

    /**
     * 是否应由音量键触发快门：仅在相机可用、预览与设置未打开、快门可按下且非长按重复事件时触发。
     * 返回 false 时交还系统，不拦截按键。
     */
    fun shouldTriggerShutter(
        isVolumeKey: Boolean,
        isRepeat: Boolean,
        previewVisible: Boolean,
        settingsVisible: Boolean,
        cameraAccess: Boolean,
        canPressShutter: Boolean,
    ): Boolean {
        if (!isVolumeKey || isRepeat) return false
        if (!cameraAccess || previewVisible || settingsVisible) return false
        return canPressShutter
    }
}
