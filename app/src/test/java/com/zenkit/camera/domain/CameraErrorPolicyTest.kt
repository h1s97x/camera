package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CameraErrorPolicyTest {

    @Test
    fun busyCameraMapsToOccupiedGuidance() {
        assertEquals(
            "相机正被其他应用占用，请关闭占用相机的应用后重试",
            CameraErrorPolicy.openFailureMessage("Camera device is in use"),
        )
        assertEquals(
            "相机正被其他应用占用，请关闭占用相机的应用后重试",
            CameraErrorPolicy.openFailureMessage("MAX_CAMERAS_IN_USE"),
        )
    }

    @Test
    fun disabledAndPermissionErrorsMapToActionableMessages() {
        assertEquals(
            "系统已停用相机，请在系统设置中启用相机后重试",
            CameraErrorPolicy.openFailureMessage("Camera is disabled by device policy"),
        )
        assertEquals(
            "没有相机访问权限，请在系统设置中允许相机权限后重试",
            CameraErrorPolicy.openFailureMessage("Permission denied"),
        )
    }

    @Test
    fun unavailableAndBlankErrorsHaveFallbacks() {
        assertEquals(CameraErrorPolicy.NO_CAMERA, CameraErrorPolicy.openFailureMessage("No camera available"))
        assertEquals("无法打开相机，请稍后重试", CameraErrorPolicy.openFailureMessage(null))
        assertEquals("无法打开相机，请稍后重试", CameraErrorPolicy.openFailureMessage("   "))
    }

    @Test
    fun unknownErrorsKeepOriginalReason() {
        val message = CameraErrorPolicy.openFailureMessage("IllegalArgumentException: bad surface")
        assertTrue(message.startsWith("无法打开相机："))
        assertTrue(message.contains("bad surface"))
    }
}
