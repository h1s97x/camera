package com.zenkit.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.zenkit.camera.camera.CameraXController
import com.zenkit.camera.domain.LaunchAction
import com.zenkit.camera.domain.VolumeKeyPolicy
import com.zenkit.camera.ui.CameraApp
import com.zenkit.camera.ui.CameraViewModel

class MainActivity : ComponentActivity() {

    private val container get() = (application as CameraApplication).container

    /** 本次音量键按下是否已被消费为快门，用于配套消费抬起事件，避免触发系统音量条。 */
    private var volumeKeyHandled = false

    private val viewModel: CameraViewModel by viewModels {
        // 控制器与 ViewModel 生命周期绑定：配置重建（深浅色、字号、语言切换）时复用同一实例，避免界面与
        // ViewModel 各持有一个控制器导致预览绑定失效；Activity 真正销毁时由 ViewModel.onCleared 释放。
        CameraViewModel.factory(
            controller = CameraXController(
                context = applicationContext,
                photoSaver = container.photoSaver,
                outputStore = container.mediaOutputStore,
            ),
            preferences = container.cameraStore,
            availableBytes = container.mediaOutputStore::availableBytes,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 仅首次创建时应用快捷方式模式；配置变化 / 状态恢复重建时保留用户当前模式
        handleLaunchIntent(intent, restoring = savedInstanceState != null)
        val previewLoader = container.previewLoader
        setContent {
            CameraApp(
                viewModel = viewModel,
                previewLoader = previewLoader,
                preferences = container.cameraStore,
                deleteCapture = container.mediaOutputStore::deleteCapture,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent, restoring = false)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val isVolumeKey = VolumeKeyPolicy.isVolumeKey(
            keyCode = keyCode,
            volumeUpKeyCode = KeyEvent.KEYCODE_VOLUME_UP,
            volumeDownKeyCode = KeyEvent.KEYCODE_VOLUME_DOWN,
        )
        if (volumeKeyHandled && isVolumeKey) return true
        val state = viewModel.state.value
        val cameraAccess = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (
            VolumeKeyPolicy.shouldTriggerShutter(
                isVolumeKey = isVolumeKey,
                isRepeat = event?.repeatCount?.let { it > 0 } ?: false,
                previewVisible = state.previewVisible,
                settingsVisible = state.settingsVisible,
                cameraAccess = cameraAccess,
                canPressShutter = state.canPressShutter,
            )
        ) {
            volumeKeyHandled = true
            viewModel.onShutterClick(audioEnabled = canRecordAudio())
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        val isVolumeKey = VolumeKeyPolicy.isVolumeKey(
            keyCode = keyCode,
            volumeUpKeyCode = KeyEvent.KEYCODE_VOLUME_UP,
            volumeDownKeyCode = KeyEvent.KEYCODE_VOLUME_DOWN,
        )
        if (volumeKeyHandled && isVolumeKey) {
            volumeKeyHandled = false
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onPause() {
        super.onPause()
        // 切到后台时复位，避免漏掉抬起事件后下次音量键被直接吞掉
        volumeKeyHandled = false
    }

    private fun canRecordAudio(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /** 桌面长按快捷方式（拍照 / 录像）启动时直接切到对应模式。 */
    private fun handleLaunchIntent(intent: Intent?, restoring: Boolean) {
        val mode = LaunchAction.modeForLaunch(intent?.action, restoring) ?: return
        viewModel.selectMode(mode)
    }
}
