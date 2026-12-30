package com.zenkit.camera.domain

/** 倒计时拍照可选秒数：0 表示关闭。 */
val COUNTDOWN_OPTIONS = listOf(0, 3, 5, 10)

/** 相机偏好：画幅比例、照片分辨率、画质、视频码率与防抖、水印、网格线、水平仪与倒计时 / 连拍拍照。 */
data class CameraSettings(
    val photoAspectRatio: PhotoAspectRatio = PhotoAspectRatio.DEFAULT,
    val photoResolution: PhotoResolution = PhotoResolution.ORIGINAL,
    val photoQuality: PhotoQuality = PhotoQuality.HIGH,
    val videoQuality: VideoQuality = VideoQuality.FHD_1080P,
    val videoBitrate: VideoBitrate = VideoBitrate.AUTO,
    val watermarkEnabled: Boolean = false,
    val watermarkTitle: String = WatermarkFormatter.TITLE,
    val watermarkPosition: WatermarkPosition = WatermarkPosition.BOTTOM_LEFT,
    val gridEnabled: Boolean = false,
    val countdownSeconds: Int = 0,
    val burstEnabled: Boolean = false,
    val burstCount: Int = BurstPolicy.SHOT_COUNT,
    val levelEnabled: Boolean = false,
    val videoStabilizationEnabled: Boolean = true,
)

/** 把 [CameraSettings] 编解码为单行字符串，便于 SharedPreferences 存储与单测。 */
object SettingsCodec {

    private const val VERSION = "v1"

    fun encode(settings: CameraSettings): String = listOf(
        VERSION,
        "ar=${settings.photoAspectRatio.name}",
        "pr=${settings.photoResolution.name}",
        "pq=${settings.photoQuality.name}",
        "vq=${settings.videoQuality.name}",
        "vb=${settings.videoBitrate.name}",
        "wm=${if (settings.watermarkEnabled) 1 else 0}",
        "wt=${escape(settings.watermarkTitle)}",
        "wp=${settings.watermarkPosition.name}",
        "grid=${if (settings.gridEnabled) 1 else 0}",
        "cd=${settings.countdownSeconds}",
        "burst=${if (settings.burstEnabled) 1 else 0}",
        "bn=${settings.burstCount}",
        "lv=${if (settings.levelEnabled) 1 else 0}",
        "stab=${if (settings.videoStabilizationEnabled) 1 else 0}",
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
            photoAspectRatio = enumOrNull<PhotoAspectRatio>(map["ar"]) ?: defaults.photoAspectRatio,
            photoResolution = enumOrNull<PhotoResolution>(map["pr"]) ?: defaults.photoResolution,
            photoQuality = enumOrNull<PhotoQuality>(map["pq"]) ?: defaults.photoQuality,
            videoQuality = enumOrNull<VideoQuality>(map["vq"]) ?: defaults.videoQuality,
            videoBitrate = enumOrNull<VideoBitrate>(map["vb"]) ?: defaults.videoBitrate,
            watermarkEnabled = when (map["wm"]) {
                "1" -> true
                "0" -> false
                else -> defaults.watermarkEnabled
            },
            watermarkTitle = map["wt"]?.let(::unescape)
                ?.let(WatermarkFormatter::replaceControlChars)
                ?.let(WatermarkFormatter::limitTitle)
                ?: defaults.watermarkTitle,
            watermarkPosition = enumOrNull<WatermarkPosition>(map["wp"]) ?: defaults.watermarkPosition,
            gridEnabled = when (map["grid"]) {
                "1" -> true
                "0" -> false
                else -> defaults.gridEnabled
            },
            countdownSeconds = map["cd"]?.toIntOrNull()?.takeIf { it in COUNTDOWN_OPTIONS }
                ?: defaults.countdownSeconds,
            burstEnabled = when (map["burst"]) {
                "1" -> true
                "0" -> false
                else -> defaults.burstEnabled
            },
            burstCount = map["bn"]?.toIntOrNull()?.takeIf(BurstPolicy::isValidCount)
                ?: defaults.burstCount,
            levelEnabled = when (map["lv"]) {
                "1" -> true
                "0" -> false
                else -> defaults.levelEnabled
            },
            videoStabilizationEnabled = when (map["stab"]) {
                "1" -> true
                "0" -> false
                else -> defaults.videoStabilizationEnabled
            },
        )
    }

    /** 字段值转义：% 与分隔符 | 不落在单行编码里。 */
    private fun escape(value: String): String =
        value.replace("%", "%25").replace("|", "%7C")

    private fun unescape(value: String): String =
        value.replace("%7C", "|").replace("%25", "%")

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? =
        enumValues<T>().firstOrNull { it.name == name }
}
