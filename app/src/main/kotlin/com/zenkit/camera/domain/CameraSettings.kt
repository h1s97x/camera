package com.zenkit.camera.domain

/** 相机偏好：画质、水印与网格线。 */
data class CameraSettings(
    val photoQuality: PhotoQuality = PhotoQuality.HIGH,
    val videoQuality: VideoQuality = VideoQuality.FHD_1080P,
    val watermarkEnabled: Boolean = false,
    val gridEnabled: Boolean = false,
)

/** 把 [CameraSettings] 编解码为单行字符串，便于 SharedPreferences 存储与单测。 */
object SettingsCodec {

    private const val VERSION = "v1"

    fun encode(settings: CameraSettings): String = listOf(
        VERSION,
        "pq=${settings.photoQuality.name}",
        "vq=${settings.videoQuality.name}",
        "wm=${if (settings.watermarkEnabled) 1 else 0}",
        "grid=${if (settings.gridEnabled) 1 else 0}",
    ).joinToString("|")

    /** 容错解析：缺失 / 非法字段逐项回退默认值，版本不匹配整体回退。 */
    fun decode(raw: String?): CameraSettings {
        if (raw.isNullOrBlank()) return CameraSettings()
        val tokens = raw.split("|")
        if (tokens.firstOrNull() != VERSION) return CameraSettings()
        val map = tokens.drop(1).mapNotNull { token ->
            val idx = token.indexOf('=')
            if (idx <= 0) null else token.substring(0, idx) to token.substring(idx + 1)
        }.toMap()
        val defaults = CameraSettings()
        return CameraSettings(
            photoQuality = enumOrNull<PhotoQuality>(map["pq"]) ?: defaults.photoQuality,
            videoQuality = enumOrNull<VideoQuality>(map["vq"]) ?: defaults.videoQuality,
            watermarkEnabled = when (map["wm"]) {
                "1" -> true
                "0" -> false
                else -> defaults.watermarkEnabled
            },
            gridEnabled = when (map["grid"]) {
                "1" -> true
                "0" -> false
                else -> defaults.gridEnabled
            },
        )
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
        enumValues<T>().firstOrNull { it.name == name }
}
