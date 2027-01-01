package com.neondialer.app.screens

import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import com.neondialer.app.data.Contact
import com.neondialer.app.data.PhoneItem
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.CallType
import com.neondialer.app.ui.main.CallProfileSheet
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.NoopActions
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
 * Profile sheet backdrop follows the active theme (light, dark, NEON, Material You Expressive):
 * every combination must draw its backdrop clouds, capsules and cards without crashing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class ProfileThemeTest {

    @get:Rule val compose = createComposeRule()

    private val now = 1_770_000_000_000L
    private val arash = Contact(
        id = 1, lookupKey = "lk1", name = "Arash Rezaei", starred = true, photoUri = null,
        phones = listOf(PhoneItem("09121234567", Phone.TYPE_MOBILE, null)),
    )

    private fun state() = DialerState().apply {
        contacts = listOf(arash)
        nowMs = now
        isDefault = true
        hasCallLogPermission = true
        hasContactsPermission = true
        detailsGroup = CallGroup(
            listOf(CallEntry(1, "09121234567", "Arash Rezaei", CallType.OUTGOING, now - 60_000, 125)),
        )
    }

    private fun render(theme: ThemeMode, style: UiStyle) {
        val settings = SettingsState(onboarded = true, lang = Lang.EN, theme = theme, style = style)
        val st = state()
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) {
                NeonTheme(settings) { CallProfileSheet(st, NoopActions) }
            }
        }
        compose.waitForIdle()
        val s = settings.strings
        assertTrue(compose.onAllNodesWithText(arash.name).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(s.message).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithText(s.callDetails).fetchSemanticsNodes().isNotEmpty())
        val px = compose.onRoot().captureToImage().toPixelMap()
        assertTrue(px.width > 100 && px.height > 100)
    }

    @Test fun glassDark() = render(ThemeMode.DARK, UiStyle.GLASS)

    @Test fun glassLight() = render(ThemeMode.LIGHT, UiStyle.GLASS)

    @Test fun neonDark() = render(ThemeMode.DARK, UiStyle.NEON)

    @Test fun expressiveLight() = render(ThemeMode.LIGHT, UiStyle.EXPRESSIVE)

    @Test fun expressiveDark() = render(ThemeMode.DARK, UiStyle.EXPRESSIVE)
}
