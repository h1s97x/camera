package com.zenkit.camera.domain

/** 最近一次拍摄的媒体类型。 */
enum class MediaKind {
    PHOTO,
    VIDEO,
}

/** 最近一次拍摄结果，用于相机页缩略图与快速预览。 */
data class LastCapture(
    val uri: String,
    val kind: MediaKind,
    val displayName: String,
    val createdAtMs: Long,
    val durationMs: Long = 0L,
)

/** [LastCapture] 的行式编解码，用于 SharedPreferences 持久化。 */
object LastCaptureCodec {

    private const val VERSION = "v1"
    private const val SEPARATOR = "\n"

    fun encode(capture: LastCapture): String = listOf(
        VERSION,
        capture.uri,
        capture.kind.name,
        capture.displayName,
        capture.createdAtMs.toString(),
        capture.durationMs.toString(),
    ).joinToString(SEPARATOR)

    fun decode(raw: String?): LastCapture? {
        if (raw.isNullOrBlank()) return null
        val lines = raw.split(SEPARATOR)
        if (lines.size != 6 || lines[0] != VERSION) return null
        val uri = lines[1]
        if (uri.isBlank()) return null
        val kind = enumValues<MediaKind>().firstOrNull { it.name == lines[2] } ?: return null
        val createdAt = lines[4].toLongOrNull() ?: return null
        val duration = lines[5].toLongOrNull() ?: return null
        return LastCapture(
            uri = uri,
            kind = kind,
            displayName = lines[3],
            createdAtMs = createdAt,
            durationMs = duration.coerceAtLeast(0L),
        )
    }
}
