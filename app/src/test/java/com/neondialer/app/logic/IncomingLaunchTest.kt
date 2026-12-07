package com.neondialer.app.logic

import com.neondialer.app.telecom.shouldLaunchInCall
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.1.0: the incoming-call display setting decides between the full-screen screen and the banner. */
class IncomingLaunchTest {
    @Test fun outgoingAlwaysOpensInCall() {
        assertTrue(shouldLaunchInCall(ringing = false, banner = true, inUse = true))
        assertTrue(shouldLaunchInCall(ringing = false, banner = false, inUse = false))
    }

    @Test fun fullScreenModeOpensScreen() {
        assertTrue(shouldLaunchInCall(ringing = true, banner = false, inUse = true))
        assertTrue(shouldLaunchInCall(ringing = true, banner = false, inUse = false))
    }

    @Test fun bannerModeInUseShowsOnlyBanner() = assertFalse(shouldLaunchInCall(ringing = true, banner = true, inUse = true))

    @Test fun bannerModeLockedOpensScreen() = assertTrue(shouldLaunchInCall(ringing = true, banner = true, inUse = false))
}
