package com.zenkit.camera

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.zenkit.camera.camera.CameraXController
import com.zenkit.camera.domain.LaunchAction
import com.zenkit.camera.ui.CameraApp
import com.zenkit.camera.ui.CameraViewModel

class MainActivity : ComponentActivity() {

    private val container get() = (application as CameraApplication).container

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

    /** 桌面长按快捷方式（拍照 / 录像）启动时直接切到对应模式。 */
    private fun handleLaunchIntent(intent: Intent?, restoring: Boolean) {
        val mode = LaunchAction.modeForLaunch(intent?.action, restoring) ?: return
        viewModel.selectMode(mode)
    }
}
