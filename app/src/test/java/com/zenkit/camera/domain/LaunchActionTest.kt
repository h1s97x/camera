package com.zenkit.camera.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
