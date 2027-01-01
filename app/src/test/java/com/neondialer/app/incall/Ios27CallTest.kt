package com.neondialer.app.incall

import android.telecom.Call
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.neondialer.app.data.CallBg
import com.neondialer.app.data.CallButton
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.data.WALLPAPER_IOS27
import com.neondialer.app.i18n.Lang
import com.neondialer.app.telecom.AudioUi
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.incall.InCallScreen
import com.neondialer.app.ui.incall.NoopInCallActions
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.NeonTheme
import com.neondialer.app.ui.theme.Wallpapers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * iOS 27 in-call look: the default settings now use IOS27 buttons on the new warm brown iOS 27
 * wallpaper. It must draw without crashing (dark see-through glass discs with a hairline rim, the
 * flat matte End disc in the middle of the second row, brown backdrop) in dark, light (matte) and
 * Material You themes, and the defaults must stay what we ship.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class Ios27CallTest {

    @get:Rule val compose = createComposeRule()

    private fun call() = CallUi(
        key = 7, state = Call.STATE_ACTIVE, number = "09121234567", name = "Arash Rezaei", photoUri = null,
        connectTimeMs = 1_000, isConference = false, participants = 0, canHold = true, canMute = true,
        canMergeConference = false, canSwapConference = false, hasConferenceable = false,
        isIncoming = false, accountLabel = null, suggestedAccounts = emptyList(), disconnectLabel = null,
    )

    private fun has(text: String): Boolean =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    @Test fun defaultsAreIos27() {
        val d = SettingsState()
        assertEquals(InCallButtonStyle.IOS27, d.inCallStyle)
        assertEquals(CallBg.WALLPAPER, d.callBg)
        assertEquals(7, Wallpapers.COUNT)
        assertEquals(WallpaperIos27Index, d.wallpaper)
        assertEquals(d.wallpaper, Wallpapers.IOS27)
        // the new wallpaper is named in every language we test
        for (l in listOf(Lang.EN, Lang.FA, Lang.TR)) {
            assertTrue(SettingsState(lang = l).strings.wpIos27.isNotBlank())
        }
    }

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
        assertTrue(has(s.speaker))
        // (the iOS 27 End disc has no text label under it; it is drawn and hit-tested by the same grid)
        assertTrue(has(s.keypad))
        assertTrue(has(s.mute))
        assertTrue(has(s.hold))
        // iOS 27 draws the short End label under its red disc, like the reference
        assertTrue(has(s.endLabel))
        // forces a real draw of the milky buttons, the matte End disc and the wallpaper
        val img = compose.onRoot().captureToImage()
        val px = img.toPixelMap()
        assertTrue(px.width > 100 && px.height > 100)
        // End disc: flat matte red (#CB1D20) in the centre column, second row - scan the centre
        // column of the lower half for an opaque red pixel block.
        var redRun = 0
        val cx = px.width / 2
        for (y in (px.height * 0.55f).toInt()..(px.height * 0.95f).toInt()) {
            val c = px[cx, y]
            if (c.red > 0.70f && c.green < 0.22f && c.blue < 0.22f) redRun++
        }
        assertTrue("expected the red End disc on the centre column of row 2, found $redRun red px", redRun > px.height * 0.02f)
        if (settings.callBg == CallBg.WALLPAPER) {
            // the default backdrop is the warm brown iOS 27 wallpaper: red > blue near the top,
            // and bright enough that the photo scrim (which darkens heavily) is not applied
            val c = px[px.width / 2, (px.height * 0.12f).toInt()]
            assertTrue("top backdrop should be warm brown, was $c", c.red > c.blue && c.red > 0.25f)
            // ...while the foot of the backdrop has cooled into slate-violet
            val foot = px[px.width / 2, (px.height * 0.97f).toInt()]
            assertTrue("bottom backdrop should be cool slate, was $foot", foot.blue >= foot.red - 0.01f)
        }
    }

    @Test fun defaultDark() = render(SettingsState(onboarded = true, lang = Lang.EN, theme = ThemeMode.DARK))

    @Test fun defaultSystem() = render(SettingsState(onboarded = true, lang = Lang.FA, theme = ThemeMode.SYSTEM))

    /** Matte call background in the light theme: dark icons on the milky discs, dark matte End text-free look. */
    @Test fun matteLight() = render(SettingsState(onboarded = true, lang = Lang.EN, theme = ThemeMode.LIGHT, callBg = CallBg.MATTE))

    @Test fun expressiveDark() = render(SettingsState(onboarded = true, lang = Lang.EN, theme = ThemeMode.DARK, style = UiStyle.EXPRESSIVE))

    @Test fun turkish() = render(SettingsState(onboarded = true, lang = Lang.TR, theme = ThemeMode.DARK))

    /** With 5 configured controls the grid is two full rows (x3 + x2 + End) and no "More" disc shows. */
    @Test fun fiveControlsFitTheGridWithoutMore() {
        val settings = SettingsState(
            onboarded = true, lang = Lang.EN, theme = ThemeMode.DARK,
            callButtons = listOf(CallButton.MUTE, CallButton.KEYPAD, CallButton.AUDIO, CallButton.HOLD, CallButton.ADD_CALL),
        )
        val s = settings.strings
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) {
                NeonTheme(settings) {
                    InCallScreen(listOf(call()), AudioUi(), null, NoopInCallActions, nowProvider = { 4_000L })
                }
            }
        }
        compose.waitForIdle()
        assertTrue(has(s.hold))
        assertTrue("add call is a normal disc at 5 controls", has(s.addCall))
        assertTrue("no More disc when everything fits", !has(s.more))
    }

    /** Tapping the More disc opens the glass sheet with the overflow controls (add call, merge). */
    @Test fun moreDiscOpensOverflowSheet() {
        val settings = SettingsState(onboarded = true, lang = Lang.EN, theme = ThemeMode.DARK)
        val s = settings.strings
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) {
                NeonTheme(settings) {
                    InCallScreen(listOf(call()), AudioUi(), null, NoopInCallActions, nowProvider = { 4_000L })
                }
            }
        }
        compose.waitForIdle()
        assertTrue("default grid should show a More disc", has(s.more))
        assertTrue("add call belongs to the More sheet by default", !has(s.addCall))
        assertTrue("merge belongs to the More sheet by default", !has(s.merge))
        compose.onNodeWithText(s.more).performClick()
        compose.waitForIdle()
        assertTrue("More should reveal add call", has(s.addCall))
        assertTrue("More should reveal merge", has(s.merge))
    }

    private companion object { const val WallpaperIos27Index = WALLPAPER_IOS27 }
}
