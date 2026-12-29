package com.zenkit.camera

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.zenkit.camera.camera.CameraXController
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
}
