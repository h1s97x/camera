package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CaptureActionPolicyTest {

    @Test
    fun mimeTypesMatchMediaKind() {
        assertEquals("image/jpeg", CaptureActionPolicy.mimeType(MediaKind.PHOTO))
        assertEquals("video/mp4", CaptureActionPolicy.mimeType(MediaKind.VIDEO))
    }

    @Test
    fun deleteTextsMatchMediaKind() {
        assertEquals("删除这张照片？", CaptureActionPolicy.deleteConfirmTitle(MediaKind.PHOTO))
        assertEquals("删除这段视频？", CaptureActionPolicy.deleteConfirmTitle(MediaKind.VIDEO))
        assertEquals("已删除照片", CaptureActionPolicy.deletedMessage(MediaKind.PHOTO))
        assertEquals("已删除视频", CaptureActionPolicy.deletedMessage(MediaKind.VIDEO))
    }

    @Test
    fun shareChooserTitleMatchesMediaKind() {
        assertEquals("分享照片", CaptureActionPolicy.shareChooserTitle(MediaKind.PHOTO))
        assertEquals("分享视频", CaptureActionPolicy.shareChooserTitle(MediaKind.VIDEO))
    }

    @Test
    fun deleteFailureUsesFallbackForBlankDetail() {
        assertEquals("删除失败：文件被占用", CaptureActionPolicy.deleteFailedMessage("文件被占用"))
        assertEquals("删除失败：未知错误", CaptureActionPolicy.deleteFailedMessage(null))
        assertEquals("删除失败：未知错误", CaptureActionPolicy.deleteFailedMessage("   "))
    }
}
