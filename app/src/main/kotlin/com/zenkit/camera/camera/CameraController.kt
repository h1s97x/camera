package com.zenkit.camera.camera

import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import com.zenkit.camera.domain.CameraLens
import com.zenkit.camera.domain.CameraSettings
import com.zenkit.camera.domain.CaptureMode
import com.zenkit.camera.domain.FlashMode
import com.zenkit.camera.domain.LastCapture

/** 当前绑定的摄像头能力，供界面决定闪光灯 / 切换镜头按钮是否可用。 */
data class CameraCapabilities(
    val lens: CameraLens,
    val hasFlashUnit: Boolean,
    val hasFrontCamera: Boolean,
    val hasBackCamera: Boolean,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    val exposureMinIndex: Int = 0,
    val exposureMaxIndex: Int = 0,
    val exposureStepEv: Float = 0f,
    val hasVideoStabilization: Boolean = false,
)

/** 相机引擎抽象：把 CameraX 的异步回调整理成与界面无关的回调接口，便于 ViewModel 单测。 */
interface CameraController {
    interface Listener {
        fun onCameraBound(capabilities: CameraCapabilities)
        fun onCameraUnavailable(message: String)
        fun onZoomChanged(ratio: Float, minRatio: Float, maxRatio: Float)
        fun onPhotoBusyChanged(busy: Boolean) {}
        fun onPhotoSaved(capture: LastCapture)
        fun onPhotoFailed(message: String)
        fun onVideoStarted()
        fun onVideoPaused()
        fun onVideoResumed()
        fun onVideoFinalized(capture: LastCapture?, errorMessage: String?)
        fun onError(message: String)
    }

    var listener: Listener?

    /** 绑定预览视图与生命周期；重复调用会重新绑定到新的视图 / 生命周期（配置重建后复用同一实例）。 */
    fun attach(owner: LifecycleOwner, view: PreviewView) {}

    /** 解绑预览并停止正在进行的录像；不负责清空 [listener]。 */
    fun detach() {}

    /** 打开相机失败后重试：重新初始化或重新绑定。 */
    fun retry() {}

    /** 画质等设置变化时调用；引擎内部只在需要时重新绑定用例。 */
    fun updateSettings(settings: CameraSettings)

    fun setLens(lens: CameraLens)

    /** 切换拍照 / 视频模式；引擎按模式重建取景画幅（照片跟随所选画幅、视频 9:16），空闲时立即重绑，忙碌时延后。 */
    fun setCaptureMode(mode: CaptureMode)

    fun setFlash(mode: FlashMode)

    fun setTorch(enabled: Boolean)

    fun setZoomRatio(ratio: Float)

    /** 点击对焦，坐标相对于预览视图（像素）。 */
    fun focus(x: Float, y: Float)

    /** 对对焦 / 测光区域应用曝光补偿档位（CameraX 曝光补偿索引）；设备不支持时忽略。 */
    fun setExposureCompensationIndex(index: Int) {}

    fun takePhoto()

    fun startRecording(audioEnabled: Boolean)

    fun pauseRecording()

    fun resumeRecording()

    fun stopRecording()

    /** ViewModel 销毁时调用：释放相机资源，之后不再使用该实例。 */
    fun release() {}
}
