package com.zenkit.camera.domain

/** 照片 JPEG 压缩质量。 */
enum class PhotoQuality(val jpegQuality: Int, val label: String) {
    STANDARD(90, "标准"),
    HIGH(98, "高清"),
}

/** 视频录制画质；实际不可用时由 CameraX 自动回退到相近档位。 */
enum class VideoQuality(val label: String, val resolution: String) {
    HD_720P("720P", "1280×720"),
    FHD_1080P("1080P", "1920×1080"),
    UHD_4K("4K", "3840×2160"),
}
