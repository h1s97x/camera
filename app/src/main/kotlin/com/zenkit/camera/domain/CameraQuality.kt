package com.zenkit.camera.domain

/** 照片 JPEG 压缩质量。 */
enum class PhotoQuality(val jpegQuality: Int, val label: String) {
    STANDARD(90, "标准"),
    HIGH(98, "高清"),
}

/** 视频录制分辨率档位；实际不可用时由 CameraX 自动回退到相近档位。 */
enum class VideoQuality(
    val label: String,
    val resolution: String,
    val standardBitrateMbps: Int,
    val highBitrateMbps: Int,
) {
    HD_720P("720P", "1280×720", 8, 10),
    FHD_1080P("1080P", "1920×1080", 16, 20),
    UHD_4K("4K", "3840×2160", 48, 60),
}

/** 视频码率档位：自动交由设备 / CameraX 决定，标准与高按分辨率取目标码率（Mbps）。 */
enum class VideoBitrate(val label: String) {
    AUTO("自动"),
    STANDARD("标准"),
    HIGH("高"),
    ;

    /** 返回目标码率（Mbps）；自动档返回 null，表示不显式指定。 */
    fun targetMbps(quality: VideoQuality): Int? = when (this) {
        AUTO -> null
        STANDARD -> quality.standardBitrateMbps
        HIGH -> quality.highBitrateMbps
    }

    /** 返回传给 CameraX 的目标码率（bps）；自动档返回 null。 */
    fun targetBitsPerSecond(quality: VideoQuality): Int? =
        targetMbps(quality)?.let { it * 1_000_000 }
}
