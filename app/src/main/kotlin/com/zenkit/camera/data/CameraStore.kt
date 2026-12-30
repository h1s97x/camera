package com.zenkit.camera.data

import android.content.Context
import com.zenkit.camera.domain.CameraPreferences
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.LastCaptureCodec
import com.zenkit.camera.domain.SettingsCodec

/** 相机偏好与最近一次拍摄结果的本地持久化（SharedPreferences）。 */
class CameraStore(context: Context) : CameraPreferences {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadSettings(): CameraSettings =
        SettingsCodec.decode(prefs.getString(KEY_SETTINGS, null))

    override fun saveSettings(settings: CameraSettings) {
        prefs.edit().putString(KEY_SETTINGS, SettingsCodec.encode(settings)).apply()
    }

    override fun loadLastCapture(): LastCapture? =
        LastCaptureCodec.decode(prefs.getString(KEY_LAST_CAPTURE, null))

    override fun saveLastCapture(capture: LastCapture) {
        prefs.edit().putString(KEY_LAST_CAPTURE, LastCaptureCodec.encode(capture)).apply()
    }

    override fun clearLastCapture() {
        prefs.edit().remove(KEY_LAST_CAPTURE).apply()
    }

    override fun wasPermissionRequested(): Boolean = prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)

    override fun markPermissionRequested() {
        prefs.edit().putBoolean(KEY_PERMISSION_REQUESTED, true).apply()
    }

    companion object {
        const val PREFS_NAME = "camera_prefs"
        const val KEY_SETTINGS = "camera_settings"
        const val KEY_LAST_CAPTURE = "last_capture"
        const val KEY_PERMISSION_REQUESTED = "permission_requested"
    }
}
