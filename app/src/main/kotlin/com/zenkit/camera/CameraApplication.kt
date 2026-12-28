package com.zenkit.camera

import android.app.Application
import com.zenkit.camera.data.AppContainer

class CameraApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
