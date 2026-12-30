package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VolumeKeyPolicyTest {

    @Test
    fun identifiesVolumeKeysByPlatformKeyCodes() {
        assertTrue(VolumeKeyPolicy.isVolumeKey(24, 24, 25))
        assertTrue(VolumeKeyPolicy.isVolumeKey(25, 24, 25))
        assertFalse(VolumeKeyPolicy.isVolumeKey(4, 24, 25))
    }

    @Test
    fun triggersShutterOnCameraScreenWhenReady() {
        assertTrue(
            VolumeKeyPolicy.shouldTriggerShutter(
                isVolumeKey = true,
                isRepeat = false,
                previewVisible = false,
                settingsVisible = false,
                cameraAccess = true,
                canPressShutter = true,
            ),
        )
    }

    @Test
    fun ignoresNonVolumeKeysAndKeyRepeats() {
        val base = Base(isVolumeKey = true, isRepeat = false)
        assertFalse(base.copy(isVolumeKey = false).trigger())
        assertFalse(base.copy(isRepeat = true).trigger())
    }

    @Test
    fun ignoresWhenPreviewOrSettingsOpenOrNoCameraAccess() {
        val base = Base(isVolumeKey = true, isRepeat = false)
        assertFalse(base.copy(previewVisible = true).trigger())
        assertFalse(base.copy(settingsVisible = true).trigger())
        assertFalse(base.copy(cameraAccess = false).trigger())
        assertFalse(base.copy(canPressShutter = false).trigger())
    }

    private data class Base(
        val isVolumeKey: Boolean,
        val isRepeat: Boolean,
        val previewVisible: Boolean = false,
        val settingsVisible: Boolean = false,
        val cameraAccess: Boolean = true,
        val canPressShutter: Boolean = true,
    ) {
        fun trigger(): Boolean = VolumeKeyPolicy.shouldTriggerShutter(
            isVolumeKey = isVolumeKey,
            isRepeat = isRepeat,
            previewVisible = previewVisible,
            settingsVisible = settingsVisible,
            cameraAccess = cameraAccess,
            canPressShutter = canPressShutter,
        )
    }
}
