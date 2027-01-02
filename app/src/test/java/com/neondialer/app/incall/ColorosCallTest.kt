package com.neondialer.app.incall

import android.telecom.Call
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.i18n.Lang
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
 * ColorOS 17 in-call screen (one-dialer layout): it must draw without crashing (round glass
 * actions with labels, the red End pill, the bottom Speaker / Dial pad circles) in dark, light
 * and Material You themes, and on a short screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class ColorosCallTest {

    @get:Rule val compose = createComposeRule()

    private fun call() = CallUi(
        key = 7, state = Call.STATE_ACTIVE, number = "09121234567", name = "Arash Rezaei", photoUri = null,
        connectTimeMs = 1_000, isConference = false, participants = 0, canHold = true, canMute = true,
        canMergeConference = false, canSwapConference = false, hasConferenceable = false,
        isIncoming = false, accountLabel = null, suggestedAccounts = emptyList(), disconnectLabel = null,
    )

    private fun has(text: String): Boolean =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun render(settings: SettingsState) {
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) {
                NeonTheme(settings) {
                    InCallScreen(listOf(call()), AudioUi(), null, NoopInCallActions, nowProvider = { 4_000L })
                }
            }
        }
        compose.waitForIdle()
        val s = settings.strings
        // bottom row + labels of the configured action buttons
        assertTrue(has(s.speaker))
        assertTrue(has(s.endCall))
        assertTrue(has(s.keypad))
        assertTrue(has(s.mute))
        assertTrue(has(s.hold))
        assertTrue(has(s.addCall))
        assertTrue(has(s.merge))
        // forces a real draw of every glass/pill path
        val img = compose.onRoot().captureToImage()
        val px = img.toPixelMap()
        assertTrue(px.width > 100 && px.height > 100)
    }

    private fun settings(dark: ThemeMode, style: UiStyle = UiStyle.GLASS) = SettingsState(
        onboarded = true, lang = Lang.EN, inCallStyle = InCallButtonStyle.COLOROS, style = style, theme = dark,
    )

    @Test fun dark() = render(settings(ThemeMode.DARK))

    @Test fun light() = render(settings(ThemeMode.LIGHT))

    @Test fun expressiveDark() = render(settings(ThemeMode.DARK, UiStyle.EXPRESSIVE))

    @Test fun neonLight() = render(settings(ThemeMode.LIGHT, UiStyle.NEON))

    @Test @Config(sdk = [35], qualifiers = "w360dp-h560dp-port-xhdpi")
    fun shortScreen() = render(settings(ThemeMode.DARK))
}
