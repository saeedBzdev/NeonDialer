package com.neondialer.app.incall

import android.telecom.Call
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.incall.CallScene
import com.neondialer.app.ui.incall.callSceneOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure mapping Telecom calls -> call-screen scene (2.0.3 crash fix). */
class CallSceneTest {
    private fun call(state: Int, key: Int = 1) = CallUi(
        key = key, state = state, number = "5555", name = null, photoUri = null, connectTimeMs = 0,
        isConference = false, participants = 0, canHold = true, canMute = true, canMergeConference = false,
        canSwapConference = false, hasConferenceable = false, isIncoming = false, accountLabel = null,
        suggestedAccounts = emptyList(), disconnectLabel = null,
    )

    @Test fun dialingIsActiveWithTheCall() {
        val sc = callSceneOf(listOf(call(Call.STATE_DIALING)), null)
        assertTrue(sc is CallScene.Active)
        assertEquals(1, (sc as CallScene.Active).calls.size)
    }

    @Test fun onlyCallDisconnectingIsEnded() {
        val gone = call(Call.STATE_DISCONNECTING)
        val sc = callSceneOf(listOf(gone), null)
        assertTrue(sc is CallScene.Ended)
        assertEquals(gone, (sc as CallScene.Ended).call)
    }

    @Test fun noCallsAtAllIsEndedNeverActive() {
        val sc = callSceneOf(emptyList(), null)
        assertTrue(sc is CallScene.Ended)
        assertNull((sc as CallScene.Ended).call)
    }

    @Test fun ringingAloneIsIncoming() {
        assertTrue(callSceneOf(listOf(call(Call.STATE_RINGING)), null) is CallScene.Incoming)
    }

    @Test fun waitingCallKeepsActiveWithWaiting() {
        val sc = callSceneOf(listOf(call(Call.STATE_ACTIVE, 1), call(Call.STATE_RINGING, 2)), null)
        sc as CallScene.Active
        assertEquals(listOf(1), sc.calls.map { it.key })
        assertEquals(2, sc.waiting?.key)
    }

    @Test fun selectAccountIsPicker() {
        assertTrue(callSceneOf(listOf(call(Call.STATE_SELECT_PHONE_ACCOUNT)), null) is CallScene.Account)
    }

    @Test(expected = IllegalArgumentException::class)
    fun activeSceneCanNeverBeEmpty() {
        CallScene.Active(emptyList(), null)
    }
}
