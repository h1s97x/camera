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

    private val controller: CameraXController by lazy {
        CameraXController(
            context = applicationContext,
            photoSaver = container.photoSaver,
            outputStore = container.mediaOutputStore,
        )
    }

    private val viewModel: CameraViewModel by viewModels {
        CameraViewModel.factory(controller, container.cameraStore, container.mediaOutputStore::availableBytes)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchIntent(intent)
        val previewLoader = container.previewLoader
        setContent {
            CameraApp(
                viewModel = viewModel,
                controller = controller,
                previewLoader = previewLoader,
                preferences = container.cameraStore,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    /** 桌面长按快捷方式（拍照 / 录像）启动时直接切到对应模式。 */
    private fun handleLaunchIntent(intent: Intent?) {
        val mode = LaunchAction.modeFor(intent?.action) ?: return
        viewModel.selectMode(mode)
    }
}
