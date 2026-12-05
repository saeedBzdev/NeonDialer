package com.neondialer.app.incall

import android.telecom.Call
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.data.SettingsState
import com.neondialer.app.telecom.AudioUi
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.incall.InCallScreen
import com.neondialer.app.ui.incall.NoopInCallActions
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.NeonTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Regression test for the 2.0.2 crash (NoSuchElementException "List is empty" in ActiveContent):
 * the only call (dialing 5555) ends while the "active" content is still on screen / animating out.
 * The exiting child must keep its own snapshot instead of being recomposed with the empty list.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class InCallEndDuringAnimationTest {

    @get:Rule val compose = createComposeRule()

    private fun call(state: Int) = CallUi(
        key = 7, state = state, number = "5555", name = null, photoUri = null, connectTimeMs = 0,
        isConference = false, participants = 0, canHold = true, canMute = true, canMergeConference = false,
        canSwapConference = false, hasConferenceable = false, isIncoming = false, accountLabel = null,
        suggestedAccounts = emptyList(), disconnectLabel = null,
    )

    private fun run(style: InCallButtonStyle, end: (CallUi) -> Pair<List<CallUi>, CallUi?>) {
        var calls by mutableStateOf(listOf(call(Call.STATE_DIALING)))
        var ended by mutableStateOf<CallUi?>(null)
        val settings = SettingsState(onboarded = true, inCallStyle = style)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) {
                NeonTheme(settings) { InCallScreen(calls, AudioUi(), ended, NoopInCallActions, nowProvider = { 0L }) }
            }
        }
        compose.mainClock.advanceTimeBy(600)
        val s = settings.strings
        assertTrue(compose.onAllNodesWithText(s.dialing, substring = true).fetchSemanticsNodes().isNotEmpty())

        // the call ends: Telecom reports DISCONNECTED (or drops it) while "active" is up
        val (next, last) = end(call(Call.STATE_DISCONNECTED))
        compose.runOnIdle { calls = next; ended = last }
        // step through the whole cross-fade frame by frame: the exiting "active" child composes
        // every frame; with 2.0.2 the first of these frames threw NoSuchElementException.
        repeat(20) { compose.mainClock.advanceTimeBy(16) }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        // the exiting "active" child is gone and "Call ended" is up
        assertTrue(compose.onAllNodesWithText(s.callEnded, substring = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(s.dialing, substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test fun endOnlyCallWhileDialing_disconnected() = run(InCallButtonStyle.IOS26) { c -> listOf(c) to c }

    @Test fun endOnlyCallWhileDialing_removedFromList() = run(InCallButtonStyle.IOS26) { _ -> emptyList<CallUi>() to null }

    @Test fun endOnlyCallWhileDialing_classicPanel() = run(InCallButtonStyle.CLASSIC) { c -> emptyList<CallUi>() to c }

    @Test fun endOnlyCallWhileDialing_nothing() = run(InCallButtonStyle.NOTHING) { c -> listOf(c) to null }
}
