package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionPolicyTest {

    @Test
    fun requestedPermissionsBySdk() {
        assertEquals(
            listOf(PermissionPolicy.CAMERA, PermissionPolicy.RECORD_AUDIO, PermissionPolicy.WRITE_EXTERNAL_STORAGE),
            PermissionPolicy.requested(26),
        )
        assertEquals(
            listOf(PermissionPolicy.CAMERA, PermissionPolicy.RECORD_AUDIO, PermissionPolicy.WRITE_EXTERNAL_STORAGE),
            PermissionPolicy.requested(28),
        )
        assertEquals(
            listOf(PermissionPolicy.CAMERA, PermissionPolicy.RECORD_AUDIO),
            PermissionPolicy.requested(29),
        )
        assertEquals(
            listOf(PermissionPolicy.CAMERA, PermissionPolicy.RECORD_AUDIO),
            PermissionPolicy.requested(36),
        )
    }

    @Test
    fun cameraAccessRequiresCameraAndLegacyStorage() {
        assertTrue(PermissionPolicy.hasCameraAccess(29, setOf(PermissionPolicy.CAMERA)))
        assertTrue(PermissionPolicy.hasCameraAccess(34, setOf(PermissionPolicy.CAMERA)))
        assertFalse(PermissionPolicy.hasCameraAccess(34, setOf(PermissionPolicy.RECORD_AUDIO)))
        assertFalse(PermissionPolicy.hasCameraAccess(28, setOf(PermissionPolicy.CAMERA)))
        assertTrue(
            PermissionPolicy.hasCameraAccess(
                28,
                setOf(PermissionPolicy.CAMERA, PermissionPolicy.WRITE_EXTERNAL_STORAGE),
            ),
        )
    }

    @Test
    fun audioIsOptional() {
        assertTrue(PermissionPolicy.canRecordAudio(setOf(PermissionPolicy.RECORD_AUDIO)))
        assertFalse(PermissionPolicy.canRecordAudio(setOf(PermissionPolicy.CAMERA)))
    }

    @Test
    fun requiredPermissionsExcludeOptionalAudio() {
        assertEquals(listOf(PermissionPolicy.CAMERA), PermissionPolicy.required(29))
        assertEquals(listOf(PermissionPolicy.CAMERA), PermissionPolicy.required(36))
        assertEquals(
            listOf(PermissionPolicy.CAMERA, PermissionPolicy.WRITE_EXTERNAL_STORAGE),
            PermissionPolicy.required(28),
        )
        assertEquals(
            listOf(PermissionPolicy.CAMERA, PermissionPolicy.WRITE_EXTERNAL_STORAGE),
            PermissionPolicy.required(26),
        )
    }

    @Test
    fun permanentDenialNeedsRequestHistoryAndNoRationale() {
        // 首次进入尚未申请：不算永久拒绝
        assertFalse(PermissionPolicy.isPermanentlyDenied(hasAccess = false, everRequested = false, canShowRationale = false))
        // 已申请过但系统仍允许展示理由：还能再次弹窗申请
        assertFalse(PermissionPolicy.isPermanentlyDenied(hasAccess = false, everRequested = true, canShowRationale = true))
        // 已申请过且系统不再允许展示理由：判定永久拒绝
        assertTrue(PermissionPolicy.isPermanentlyDenied(hasAccess = false, everRequested = true, canShowRationale = false))
        // 已授权：无论历史如何都不进入拒绝分支
        assertFalse(PermissionPolicy.isPermanentlyDenied(hasAccess = true, everRequested = true, canShowRationale = false))
        assertFalse(PermissionPolicy.isPermanentlyDenied(hasAccess = true, everRequested = false, canShowRationale = false))
    }

    @Test
    fun sdkBoundaryBetween28And29() {
        val storage = PermissionPolicy.WRITE_EXTERNAL_STORAGE
        assertTrue(storage in PermissionPolicy.requested(28))
        assertTrue(storage !in PermissionPolicy.requested(29))
        assertTrue(storage in PermissionPolicy.required(28))
        assertTrue(storage !in PermissionPolicy.required(29))
        assertFalse(PermissionPolicy.hasCameraAccess(28, setOf(PermissionPolicy.CAMERA)))
        assertTrue(PermissionPolicy.hasCameraAccess(29, setOf(PermissionPolicy.CAMERA)))
    }

    @Test
    fun audioOnlyGrantDoesNotGiveCameraAccess() {
        assertFalse(PermissionPolicy.hasCameraAccess(34, setOf(PermissionPolicy.RECORD_AUDIO)))
        assertFalse(PermissionPolicy.hasCameraAccess(34, emptySet()))
        assertFalse(PermissionPolicy.canRecordAudio(emptySet()))
    }

    @Test
    fun guideChangesWithPermissionState() {
        val initial = PermissionPolicy.guide(denied = false, permanentlyDenied = false)
        assertEquals("需要相机权限", initial.title)
        assertTrue(initial.description.contains("不会上传"))

        val denied = PermissionPolicy.guide(denied = true, permanentlyDenied = false)
        assertEquals("开启相机权限后开始拍摄", denied.title)
        assertTrue(denied.description.contains("重新授权"))

        val blocked = PermissionPolicy.guide(denied = true, permanentlyDenied = true)
        assertEquals("相机权限已被关闭", blocked.title)
        assertTrue(blocked.description.contains("系统设置"))
    }

    @Test
    fun itemsMarkRequiredAndOptionalPermissions() {
        val modern = PermissionPolicy.items(34)
        assertEquals(listOf("相机", "麦克风"), modern.map { it.title })
        assertTrue(modern[0].required)
        assertFalse(modern[1].required)

        val legacy = PermissionPolicy.items(28)
        assertEquals(listOf("相机", "麦克风", "存储"), legacy.map { it.title })
        assertTrue(legacy.last().required)
    }
}
