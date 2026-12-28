package com.zenkit.camera.data

import android.content.Context

/** 手动依赖注入容器。 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val cameraStore: CameraStore by lazy { CameraStore(appContext) }
    val mediaOutputStore: MediaOutputStore by lazy { MediaOutputStore(appContext) }
    val photoSaver: PhotoSaver by lazy { PhotoSaver(mediaOutputStore) }
    val previewLoader: MediaPreviewLoader by lazy { MediaPreviewLoader(appContext) }
}
