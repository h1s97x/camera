package com.zenkit.camera.domain

/** 拍后回看页删除 / 分享的文案与 MIME 规则。 */
object CaptureActionPolicy {

    const val DELETE_WARNING = "删除后无法恢复，将从系统相册中移除。"
    const val SHARE_UNAVAILABLE_MESSAGE = "没有可用于分享的应用"

    /** 分享 Intent 使用的 MIME 类型。 */
    fun mimeType(kind: MediaKind): String = when (kind) {
        MediaKind.PHOTO -> "image/jpeg"
        MediaKind.VIDEO -> "video/mp4"
    }

    fun deleteConfirmTitle(kind: MediaKind): String = when (kind) {
        MediaKind.PHOTO -> "删除这张照片？"
        MediaKind.VIDEO -> "删除这段视频？"
    }

    fun deletedMessage(kind: MediaKind): String = when (kind) {
        MediaKind.PHOTO -> "已删除照片"
        MediaKind.VIDEO -> "已删除视频"
    }

    fun shareChooserTitle(kind: MediaKind): String = when (kind) {
        MediaKind.PHOTO -> "分享照片"
        MediaKind.VIDEO -> "分享视频"
    }

    fun deleteFailedMessage(detail: String?): String {
        val reason = detail?.trim()?.takeIf { it.isNotEmpty() } ?: "未知错误"
        return "删除失败：$reason"
    }
}
