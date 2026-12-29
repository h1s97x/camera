package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LaunchActionTest {

    @Test
    fun modeForKnownActions() {
        assertEquals(CaptureMode.PHOTO, LaunchAction.modeFor(LaunchAction.ACTION_PHOTO))
        assertEquals(CaptureMode.VIDEO, LaunchAction.modeFor(LaunchAction.ACTION_VIDEO))
    }

    @Test
    fun unknownAndNullActionsReturnNull() {
        assertNull(LaunchAction.modeFor(null))
        assertNull(LaunchAction.modeFor("android.intent.action.MAIN"))
        assertNull(LaunchAction.modeFor(""))
    }

    @Test
    fun restoringSkipsLaunchAction() {
        assertNull(LaunchAction.modeForLaunch(LaunchAction.ACTION_PHOTO, restoring = true))
        assertNull(LaunchAction.modeForLaunch(LaunchAction.ACTION_VIDEO, restoring = true))
        assertEquals(CaptureMode.PHOTO, LaunchAction.modeForLaunch(LaunchAction.ACTION_PHOTO, restoring = false))
        assertEquals(CaptureMode.VIDEO, LaunchAction.modeForLaunch(LaunchAction.ACTION_VIDEO, restoring = false))
        assertNull(LaunchAction.modeForLaunch(null, restoring = false))
    }

    @Test
    fun actionConstantsAreDistinctCustomActions() {
        assertTrue(LaunchAction.ACTION_PHOTO != LaunchAction.ACTION_VIDEO)
        assertTrue(LaunchAction.ACTION_PHOTO.startsWith("com.zenkit.camera.action."))
        assertTrue(LaunchAction.ACTION_VIDEO.startsWith("com.zenkit.camera.action."))
        assertNull(LaunchAction.modeFor(LaunchAction.ACTION_PHOTO + "X"))
    }
}
