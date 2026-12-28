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
}
