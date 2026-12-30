package com.zenkit.camera.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.net.Uri
import android.util.Rational
import android.view.Surface
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.zenkit.camera.data.MediaOutputStore
import com.zenkit.camera.data.PhotoSaver
import com.zenkit.camera.domain.CameraErrorPolicy
import com.zenkit.camera.domain.CameraLens
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.ExposurePolicy
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture
import com.zenkit.camera.domain.MediaKind
import com.zenkit.camera.domain.PhotoAspectRatio
import com.zenkit.camera.domain.PhotoNaming
import com.zenkit.camera.domain.VideoQuality
import com.zenkit.camera.domain.ZoomPolicy
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * 基于 CameraX 的相机引擎实现。
 *
 * 线程约定：所有公开方法及 CameraX 回调都在主线程执行；拍照后的解码 / 水印 / 压缩放到单线程 IO 线程池，
 * 完成后切回主线程回调 [Listener]。由 ViewModel 在 onCleared 时调用 [release]。
 */
class CameraXController(
    context: Context,
    private val photoSaver: PhotoSaver,
    private val outputStore: MediaOutputStore,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : CameraController {

    override var listener: CameraController.Listener? = null

    private val appContext = context.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val ioExecutor = Executors.newSingleThreadExecutor()

    private var settings = CameraSettings()
    private var lens = CameraLens.BACK
    private var captureMode = CaptureMode.PHOTO
    private var flashMode = FlashMode.OFF
    private var torchRequested = false

    private var lifecycleOwner: LifecycleOwner? = null
    private var previewView: PreviewView? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null

    private var observedCamera: Camera? = null
    private val zoomObserver = Observer<ZoomState> { state ->
        minZoomRatio = state.minZoomRatio
        maxZoomRatio = state.maxZoomRatio
        currentZoomRatio = state.zoomRatio
        listener?.onZoomChanged(state.zoomRatio, state.minZoomRatio, state.maxZoomRatio)
    }

    private var currentZoomRatio = 1f
    private var minZoomRatio = 1f
    private var maxZoomRatio = 1f
    private var exposureMinIndex = 0
    private var exposureMaxIndex = 0
    private var exposureStepEv = ExposurePolicy.DEFAULT_STEP_EV
    private var requestedExposureIndex = 0
    private var videoStabilizationSupported = false
    private var photoInFlight = false
    private var pendingRebind = false

    @Volatile
    private var released = false
    private var pendingZoom: Float? = null

    /** 绑定预览；需在主线程调用。重复调用会重新绑定当前 [PreviewView]。 */
    override fun attach(owner: LifecycleOwner, view: PreviewView) {
        if (released) return
        lifecycleOwner = owner
        previewView = view
        view.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        // 预览容器由界面按成片画幅约束，这里不再裁切，保证取景与成片视野一致
        view.scaleType = PreviewView.ScaleType.FIT_CENTER
        val existing = cameraProvider
        if (existing != null) {
            bindCamera(existing)
            return
        }
        val future = ProcessCameraProvider.getInstance(appContext)
        future.addListener({
            val provider = runCatching { future.get() }.getOrNull()
            if (provider == null) {
                listener?.onCameraUnavailable(CameraErrorPolicy.SERVICE_INIT_FAILED)
                return@addListener
            }
            cameraProvider = provider
            if (lifecycleOwner != null && previewView != null) bindCamera(provider)
        }, mainExecutor)
    }

    /** 解绑预览并停止正在进行的录像；不负责清空 [listener]，由 ViewModel 的 onCleared 调用 [release]。 */
    override fun detach() {
        val active = recording
        recording = null
        if (active != null) runCatching { active.stop() }
        val provider = cameraProvider
        if (provider != null) runCatching { provider.unbindAll() }
        clearCameraReferences()
        lifecycleOwner = null
        previewView = null
    }

    /** 释放监听与绑定，关闭后处理线程池，进程内不再使用该实例。 */
    override fun release() {
        if (released) return
        released = true
        detach()
        listener = null
        ioExecutor.shutdown()
    }

    /** 打开相机失败后由界面「重试」按钮触发：重新初始化或重新绑定。 */
    override fun retry() {
        if (released) return
        val owner = lifecycleOwner ?: return
        val view = previewView ?: return
        val provider = cameraProvider
        if (provider != null) {
            bindCamera(provider)
        } else {
            attach(owner, view)
        }
    }

    override fun updateSettings(settings: CameraSettings) {
        val previous = this.settings
        val rebindNeeded = settings.videoQuality != previous.videoQuality ||
            (captureMode == CaptureMode.PHOTO && settings.photoAspectRatio != previous.photoAspectRatio) ||
            (captureMode == CaptureMode.VIDEO && settings.videoBitrate != previous.videoBitrate) ||
            (
                captureMode == CaptureMode.VIDEO &&
                    settings.videoStabilizationEnabled != previous.videoStabilizationEnabled &&
                    videoStabilizationSupported
                )
        this.settings = settings
        if (!rebindNeeded) return
        val provider = cameraProvider ?: return
        if (recording != null || photoInFlight) {
            pendingRebind = true
        } else if (lifecycleOwner != null && previewView != null) {
            bindCamera(provider)
        }
    }

    override fun setLens(lens: CameraLens) {
        if (recording != null || photoInFlight) return
        if (this.lens == lens) return
        this.lens = lens
        // 切换镜头后视角变化大，回到 1x 且曝光补偿归零更符合直觉。
        pendingZoom = 1f
        requestedExposureIndex = 0
        cameraProvider?.let { provider ->
            if (lifecycleOwner != null && previewView != null) bindCamera(provider)
        }
    }

    override fun setCaptureMode(mode: CaptureMode) {
        if (captureMode == mode) return
        captureMode = mode
        val provider = cameraProvider ?: return
        if (recording != null || photoInFlight) {
            pendingRebind = true
        } else if (lifecycleOwner != null && previewView != null) {
            bindCamera(provider)
        }
    }

    override fun setFlash(mode: FlashMode) {
        flashMode = mode
        imageCapture?.flashMode = mode.toImageCaptureFlashMode()
    }

    override fun setTorch(enabled: Boolean) {
        torchRequested = enabled
        applyTorch(camera)
    }

    override fun setZoomRatio(ratio: Float) {
        val cam = camera
        if (cam == null) {
            pendingZoom = ratio
            return
        }
        val clamped = ZoomPolicy.clamp(ratio, minZoomRatio, maxZoomRatio)
        currentZoomRatio = clamped
        runCatching { cam.cameraControl.setZoomRatio(clamped) }
    }

    override fun focus(x: Float, y: Float) {
        val cam = camera ?: return
        val view = previewView ?: return
        runCatching {
            val point = view.meteringPointFactory.createPoint(x, y)
            val action = FocusMeteringAction.Builder(point)
                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                .build()
            cam.cameraControl.startFocusAndMetering(action)
        }
    }

    override fun setExposureCompensationIndex(index: Int) {
        if (exposureMaxIndex <= exposureMinIndex) {
            requestedExposureIndex = 0
            return
        }
        val clamped = ExposurePolicy.clampIndex(index, exposureMinIndex, exposureMaxIndex)
        requestedExposureIndex = clamped
        val cam = camera ?: return
        runCatching { cam.cameraControl.setExposureCompensationIndex(clamped) }
    }

    override fun takePhoto() {
        if (released) return
        val capture = imageCapture
        if (capture == null) {
            listener?.onPhotoFailed(CameraErrorPolicy.PHOTO_NOT_READY)
            return
        }
        if (photoInFlight || recording != null) return
        photoInFlight = true
        listener?.onPhotoBusyChanged(true)
        val settingsSnapshot = settings
        val takenAtMs = clock()
        try {
            capture.takePicture(
                mainExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val rotation = image.imageInfo.rotationDegrees
                        val bytes = readJpegBytes(image)
                        image.close()
                        if (released) {
                            photoInFlight = false
                            return
                        }
                        if (bytes == null) {
                            finishPhotoFailure("照片数据读取失败")
                            return
                        }
                        try {
                            ioExecutor.execute {
                                val result = runCatching {
                                    photoSaver.processAndSave(
                                        jpegBytes = bytes,
                                        rotationDegrees = rotation,
                                        quality = settingsSnapshot.photoQuality,
                                        watermarkEnabled = settingsSnapshot.watermarkEnabled,
                                        watermarkTitle = settingsSnapshot.watermarkTitle,
                                        watermarkPosition = settingsSnapshot.watermarkPosition,
                                        resolution = settingsSnapshot.photoResolution,
                                        takenAtMs = takenAtMs,
                                    )
                                }
                                mainExecutor.execute {
                                    photoInFlight = false
                                    if (released) return@execute
                                    listener?.onPhotoBusyChanged(false)
                                    result.onSuccess { saved ->
                                        listener?.onPhotoSaved(saved)
                                    }.onFailure { error ->
                                        listener?.onPhotoFailed("照片保存失败：${error.message ?: "未知错误"}")
                                    }
                                    if (pendingRebind && !photoInFlight) {
                                        pendingRebind = false
                                        cameraProvider?.let { provider ->
                                            if (recording == null && lifecycleOwner != null && previewView != null) {
                                                bindCamera(provider)
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (error: RejectedExecutionException) {
                            // 页面销毁后控制器已释放、IO 线程池已关闭，忽略迟到的拍照回调
                            photoInFlight = false
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        finishPhotoFailure("拍照失败：${exception.message ?: "未知错误"}")
                    }
                },
            )
        } catch (error: Exception) {
            // takePicture 自身抛异常时也要复位拍照状态，避免快门一直卡在「正在处理照片」
            finishPhotoFailure("拍照失败：${error.message ?: "未知错误"}")
        }
    }

    override fun startRecording(audioEnabled: Boolean) {
        if (recording != null) return
        val video = videoCapture
        if (video == null) {
            listener?.onError("相机尚未就绪，请稍候再试")
            return
        }
        val startedAtMs = clock()
        val displayName = PhotoNaming.videoName(startedAtMs)
        val options = runCatching { outputStore.videoOutputOptions(displayName, startedAtMs) }.getOrNull()
        if (options == null) {
            listener?.onError("无法创建录像文件，请检查存储空间")
            return
        }
        val audioGranted = ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val pendingRecording = runCatching {
            val pending = video.output.prepareRecording(appContext, options)
            if (audioEnabled && audioGranted) pending.withAudioEnabled() else pending
        }.getOrElse { error ->
            listener?.onError("无法准备录像：${error.message ?: "未知错误"}")
            return
        }
        val started = runCatching {
            pendingRecording.start(mainExecutor) { event ->
                handleVideoEvent(event, displayName, startedAtMs)
            }
        }.getOrElse { error ->
            listener?.onError("无法开始录像：${error.message ?: "未知错误"}")
            return
        }
        recording = started
    }

    override fun pauseRecording() {
        val active = recording ?: return
        runCatching { active.pause() }.onFailure {
            listener?.onError("当前设备不支持暂停录像")
        }
    }

    override fun resumeRecording() {
        val active = recording ?: return
        runCatching { active.resume() }.onFailure {
            listener?.onError("无法继续录像")
        }
    }

    override fun stopRecording() {
        val active = recording ?: return
        runCatching { active.stop() }.onFailure {
            recording = null
            listener?.onVideoFinalized(null, "停止录像失败")
        }
    }

    private fun bindCamera(provider: ProcessCameraProvider) {
        val owner = lifecycleOwner ?: return
        val view = previewView ?: return
        if (recording != null) return
        try {
            provider.unbindAll()
            clearCameraReferences()
            val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            val actualLens = when {
                lens == CameraLens.BACK && hasBack -> CameraLens.BACK
                lens == CameraLens.FRONT && hasFront -> CameraLens.FRONT
                hasBack -> CameraLens.BACK
                hasFront -> CameraLens.FRONT
                else -> {
                    listener?.onCameraUnavailable(CameraErrorPolicy.NO_CAMERA)
                    return
                }
            }
            lens = actualLens
            val selector = if (actualLens == CameraLens.BACK) {
                CameraSelector.DEFAULT_BACK_CAMERA
            } else {
                CameraSelector.DEFAULT_FRONT_CAMERA
            }
            val previewUseCase = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setFlashMode(flashMode.toImageCaptureFlashMode())
                .build()
            val quality = settings.videoQuality.toCameraXQuality()
            val qualitySelector = QualitySelector.from(quality, FallbackStrategy.lowerQualityOrHigherThan(quality))
            val recorderBuilder = Recorder.Builder().setQualitySelector(qualitySelector)
            settings.videoBitrate.targetBitsPerSecond(settings.videoQuality)?.let { bitRate ->
                // 个别设备 / 编码器可能拒绝指定码率，失败时退回自动码率，避免整个录像用例绑定失败
                runCatching { recorderBuilder.setTargetVideoEncodingBitRate(bitRate) }
            }
            val recorder = recorderBuilder.build()
            // 先按镜头查询防抖能力再构建录像用例；查询失败或设备不支持时静默降级为不启用防抖
            val cameraInfo = runCatching { provider.getCameraInfo(selector) }.getOrNull()
            videoStabilizationSupported = cameraInfo?.let { info ->
                runCatching { Recorder.getVideoCapabilities(info).isStabilizationSupported }.getOrDefault(false)
            } ?: false
            val videoBuilder = VideoCapture.Builder(recorder)
            if (videoStabilizationSupported && settings.videoStabilizationEnabled) {
                runCatching { videoBuilder.setVideoStabilizationEnabled(true) }
            }
            val videoUseCase = videoBuilder.build()
            val bound = bindWithViewPort(provider, owner, selector, view, previewUseCase, capture, videoUseCase)

            camera = bound
            imageCapture = capture
            videoCapture = videoUseCase
            applyTorch(bound)

            val zoom = bound.cameraInfo.zoomState.value
            if (zoom != null) {
                minZoomRatio = zoom.minZoomRatio
                maxZoomRatio = zoom.maxZoomRatio
                val target = ZoomPolicy.clamp(pendingZoom ?: currentZoomRatio, minZoomRatio, maxZoomRatio)
                pendingZoom = null
                currentZoomRatio = target
                if (abs(target - zoom.zoomRatio) > 0.005f) {
                    runCatching { bound.cameraControl.setZoomRatio(target) }
                }
                listener?.onZoomChanged(target, minZoomRatio, maxZoomRatio)
            }
            observedCamera = bound
            bound.cameraInfo.zoomState.observe(owner, zoomObserver)

            val exposureState = bound.cameraInfo.exposureState
            val exposureRange = exposureState.exposureCompensationRange
            val exposureSupported = exposureState.isExposureCompensationSupported &&
                exposureRange.upper > exposureRange.lower
            exposureMinIndex = if (exposureSupported) exposureRange.lower else 0
            exposureMaxIndex = if (exposureSupported) exposureRange.upper else 0
            exposureStepEv = readExposureStep(bound.cameraInfo)
            if (exposureSupported) {
                requestedExposureIndex = ExposurePolicy.clampIndex(
                    requestedExposureIndex,
                    exposureMinIndex,
                    exposureMaxIndex,
                )
                runCatching { bound.cameraControl.setExposureCompensationIndex(requestedExposureIndex) }
            } else {
                requestedExposureIndex = 0
            }

            listener?.onCameraBound(
                CameraCapabilities(
                    lens = actualLens,
                    hasFlashUnit = bound.cameraInfo.hasFlashUnit(),
                    hasFrontCamera = hasFront,
                    hasBackCamera = hasBack,
                    minZoomRatio = minZoomRatio,
                    maxZoomRatio = maxZoomRatio,
                    exposureMinIndex = exposureMinIndex,
                    exposureMaxIndex = exposureMaxIndex,
                    exposureStepEv = exposureStepEv,
                    hasVideoStabilization = videoStabilizationSupported,
                ),
            )
        } catch (error: Exception) {
            clearCameraReferences()
            listener?.onCameraUnavailable(CameraErrorPolicy.openFailureMessage(error.message))
        }
    }

    /**
     * 按成片画幅绑定 ViewPort（照片跟随所选画幅、视频固定 9:16），让预览、拍照与录像共享同一裁剪区域，取景即所得。
     * 个别设备不接受该画幅时退回默认绑定，至少保证相机可用。
     */
    private fun bindWithViewPort(
        provider: ProcessCameraProvider,
        owner: LifecycleOwner,
        selector: CameraSelector,
        view: PreviewView,
        preview: Preview,
        capture: ImageCapture,
        video: VideoCapture<Recorder>,
    ): Camera {
        val rotation = view.display?.rotation ?: Surface.ROTATION_0
        val viewPort = ViewPort.Builder(viewPortAspect(captureMode, settings.photoAspectRatio, rotation), rotation)
            .setScaleType(ViewPort.FILL_CENTER)
            .build()
        val group = UseCaseGroup.Builder()
            .addUseCase(preview)
            .addUseCase(capture)
            .addUseCase(video)
            .setViewPort(viewPort)
            .build()
        return try {
            provider.bindToLifecycle(owner, selector, group)
        } catch (error: IllegalArgumentException) {
            provider.unbindAll()
            provider.bindToLifecycle(owner, selector, preview, capture, video)
        }
    }

    /** ViewPort 比例按目标旋转方向给出：照片按所选竖屏画幅（4:3→3:4、1:1、16:9→9:16），视频 9:16；横屏时交换宽高。 */
    private fun viewPortAspect(mode: CaptureMode, photoAspectRatio: PhotoAspectRatio, rotation: Int): Rational {
        val portrait = when (mode) {
            CaptureMode.PHOTO -> Rational(photoAspectRatio.portraitWidth, photoAspectRatio.portraitHeight)
            CaptureMode.VIDEO -> Rational(9, 16)
        }
        return if (rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_180) {
            portrait
        } else {
            Rational(portrait.denominator, portrait.numerator)
        }
    }

    private fun clearCameraReferences() {
        val previous = observedCamera
        val owner = lifecycleOwner
        if (previous != null && owner != null) {
            runCatching { previous.cameraInfo.zoomState.removeObserver(zoomObserver) }
        }
        observedCamera = null
        camera = null
        imageCapture = null
        videoCapture = null
        minZoomRatio = 1f
        maxZoomRatio = 1f
        exposureMinIndex = 0
        exposureMaxIndex = 0
        exposureStepEv = ExposurePolicy.DEFAULT_STEP_EV
        videoStabilizationSupported = false
    }

    /** 读取每档曝光补偿对应的 EV 步长（如 1/3 EV）；读取失败时退回常见默认值。 */
    @OptIn(ExperimentalCamera2Interop::class)
    private fun readExposureStep(info: androidx.camera.core.CameraInfo): Float {
        val rational = runCatching {
            Camera2CameraInfo.from(info)
                .getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)
        }.getOrNull() ?: return ExposurePolicy.DEFAULT_STEP_EV
        val step = runCatching { rational.toFloat() }.getOrNull() ?: return ExposurePolicy.DEFAULT_STEP_EV
        return ExposurePolicy.stepEv(step)
    }

    private fun applyTorch(target: Camera?) {
        if (target == null) return
        if (!target.cameraInfo.hasFlashUnit()) return
        runCatching { target.cameraControl.enableTorch(torchRequested) }
    }

    private fun finishPhotoFailure(message: String) {
        photoInFlight = false
        listener?.onPhotoBusyChanged(false)
        listener?.onPhotoFailed(message)
        if (pendingRebind) {
            pendingRebind = false
            cameraProvider?.let { provider ->
                if (recording == null && lifecycleOwner != null && previewView != null) {
                    bindCamera(provider)
                }
            }
        }
    }

    private fun readJpegBytes(image: ImageProxy): ByteArray? {
        if (image.format != ImageFormat.JPEG) return null
        val buffer = image.planes.firstOrNull()?.buffer ?: return null
        return ByteArray(buffer.remaining()).also { buffer.get(it) }
    }

    private fun handleVideoEvent(event: VideoRecordEvent, displayName: String, startedAtMs: Long) {
        when (event) {
            is VideoRecordEvent.Start -> listener?.onVideoStarted()
            is VideoRecordEvent.Pause -> listener?.onVideoPaused()
            is VideoRecordEvent.Resume -> listener?.onVideoResumed()
            is VideoRecordEvent.Finalize -> {
                recording = null
                if (event.hasError()) {
                    listener?.onVideoFinalized(null, finalizeErrorMessage(event.error))
                } else {
                    val uri = event.outputResults.outputUri
                    if (uri == Uri.EMPTY) {
                        listener?.onVideoFinalized(null, "录像未保存")
                    } else {
                        val durationMs = (event.recordingStats.recordedDurationNanos / 1_000_000L).coerceAtLeast(0L)
                        listener?.onVideoFinalized(
                            LastCapture(
                                uri = uri.toString(),
                                kind = MediaKind.VIDEO,
                                displayName = displayName,
                                createdAtMs = startedAtMs,
                                durationMs = durationMs,
                            ),
                            null,
                        )
                    }
                }
                if (pendingRebind) {
                    pendingRebind = false
                    cameraProvider?.let { provider ->
                        if (lifecycleOwner != null && previewView != null) bindCamera(provider)
                    }
                }
            }
            else -> Unit
        }
    }

    private fun finalizeErrorMessage(error: Int): String = when (error) {
        VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA -> "录像时间过短，未保存"
        VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE -> "存储空间不足，录像已中断"
        VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE -> "录像被系统中断，已保存的部分可能不完整"
        VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED -> "录像文件达到大小上限，已停止"
        VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED -> "录像达到时长上限，已停止"
        VideoRecordEvent.Finalize.ERROR_ENCODING_FAILED -> "视频编码失败"
        VideoRecordEvent.Finalize.ERROR_RECORDER_ERROR -> "录像器异常，录像失败"
        else -> "录像失败（错误码 $error）"
    }

    private fun FlashMode.toImageCaptureFlashMode(): Int = when (this) {
        FlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
        FlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashMode.ON -> ImageCapture.FLASH_MODE_ON
    }

    private fun VideoQuality.toCameraXQuality(): Quality = when (this) {
        VideoQuality.HD_720P -> Quality.HD
        VideoQuality.FHD_1080P -> Quality.FHD
        VideoQuality.UHD_4K -> Quality.UHD
    }
}
