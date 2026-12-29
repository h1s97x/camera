package com.zenkit.camera.domain

/** 拍摄模式。 */
enum class CaptureMode(val label: String) {
    PHOTO("拍照"),
    VIDEO("视频"),
}

/** 摄像头朝向。 */
enum class CameraLens(val label: String) {
    BACK("后置摄像头"),
    FRONT("前置摄像头"),
    ;

    fun toggled(): CameraLens = if (this == BACK) FRONT else BACK
}

/** 录像状态机：空闲 / 录制中 / 已暂停。 */
enum class RecordingStatus {
    IDLE,
    RECORDING,
    PAUSED,
}

/** 闪光灯模式，拍照模式下映射到 ImageCapture，录像模式下仅 ON 表示常亮补光。 */
enum class FlashMode(val label: String, val shortLabel: String) {
    OFF("闪光灯关闭", "关"),
    AUTO("自动闪光", "自动"),
    ON("闪光灯开启", "开"),
    ;

    fun next(): FlashMode = when (this) {
        OFF -> AUTO
        AUTO -> ON
        ON -> OFF
    }

    val torchOn: Boolean get() = this == ON
}
