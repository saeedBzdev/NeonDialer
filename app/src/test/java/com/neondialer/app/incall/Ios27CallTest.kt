package com.neondialer.app.incall

import android.telecom.Call
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithText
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
import kotlin.math.abs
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
        // --- End disc: flat matte red (#CB1D20), same diameter as the glass discs, centred in row 2.
        // Semantics first: the End label sits in the same row as the 4th/5th controls (row 2) and
        // below the first row's labels, and its column is the horizontal centre of the screen.
        fun boxOf(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().first().boundsInRoot
        val endBox = boxOf(s.endLabel)
        val row2Box = boxOf(s.hold)
        val row1Box = boxOf(s.mute)
        assertTrue("End label y=${endBox.top} should sit in row 2 like hold y=${row2Box.top}", abs(endBox.top - row2Box.top) < px.height * 0.05f)
        assertTrue("End label y=${endBox.top} should be well below row 1 (mute y=${row1Box.top})", endBox.top - row1Box.top > px.height * 0.06f)
        assertTrue("End column centre x=${endBox.center.x} should be the screen centre ${px.width / 2f}", abs(endBox.center.x - px.width / 2f) < px.width * 0.03f)
        // ...then the pixels: count the red disc just above the End label.
        fun isEndRed(c: Color) = c.red > 0.70f && c.green < 0.24f && c.blue < 0.24f
        var red = 0
        val yTop = endBox.top.toInt().coerceAtMost(px.height)
        val yFrom = (yTop - px.height * 0.22f).toInt().coerceAtLeast(0)
        for (x in (px.width * 0.34f).toInt()..(px.width * 0.66f).toInt()) {
            for (y in yFrom until yTop) { if (isEndRed(px[x, y])) red++ }
        }
        assertTrue("expected the red End disc above its label (centre column, row 2); found $red red px in the column", red > px.height * 0.8f)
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
        // the disc's click action carries the button label; the Text below it is not clickable
        compose.onNode(SemanticsMatcher("click label = ${s.more}") { node ->
            node.config.getOrNull(SemanticsActions.OnClick)?.label == s.more
        }).performClick()
        compose.waitForIdle()
        assertTrue("More should reveal add call", has(s.addCall))
        assertTrue("More should reveal merge", has(s.merge))
    }

    /**
     * v4 regression ("the call screen is upside down"): the overflow [GlassSheet] used to be
     * emitted inside the grid's Column, where its fillMaxSize overlay became an unweighted
     * full-height child of the screen column. The weight(1f) caller header then got 0 dp: the
     * name disappeared and the two button rows sat at the very top of the screen. The screen must
     * keep the caller name in the upper half and the grid anchored to the bottom.
     */
    @Test fun callerHeaderStaysAboveTheGridAtTheBottom() {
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
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        fun box(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().first().boundsInRoot
        val name = box("Arash Rezaei")
        val row1 = box(s.mute)
        val row2 = box(s.endLabel)
        val h = root.height
        assertTrue("caller name must be inside the upper half of the screen; top=${name.top} of $h", name.top >= root.top && name.top < root.top + h * 0.45f)
        assertTrue("the first disc row must sit in the lower part of the screen; mute label top=${row1.top} of $h", row1.top > root.top + h * 0.62f)
        assertTrue("the second row must hug the bottom; end label bottom=${row2.bottom} of ${root.bottom}", row2.bottom > root.top + h * 0.85f && row2.bottom <= root.bottom + 1f)
        assertTrue("the header keeps the space between name and grid; gap=${row1.top - name.bottom} of $h", row1.top - name.bottom > h * 0.25f)
    }

    private companion object { const val WallpaperIos27Index = WALLPAPER_IOS27 }
}
