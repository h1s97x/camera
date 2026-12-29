package com.zenkit.camera.domain

/**
 * 前置屏幕补光规则：照片模式、前置镜头、闪光灯设为「开」时，按下快门先将屏幕短暂点亮为纯白，
 * 作为前置无闪光灯单元时的补光；倒计时拍照在倒计时结束时同样先亮屏再触发拍照。
 */
object ScreenFlashPolicy {
    /** 屏幕点亮到触发拍照的提前量（毫秒）。 */
    const val LIGHT_MS = 350L

    fun shouldFlash(lens: CameraLens, flashMode: FlashMode, mode: CaptureMode): Boolean =
        mode == CaptureMode.PHOTO && lens == CameraLens.FRONT && flashMode == FlashMode.ON
}
