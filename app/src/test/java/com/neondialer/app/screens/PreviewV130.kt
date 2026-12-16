package com.neondialer.app.screens

import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telecom.Call
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.neondialer.app.data.CallBg
import com.neondialer.app.data.Contact
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.data.KeypadFont
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.data.ListBg
import com.neondialer.app.data.PhoneItem
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Tab
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallType
import com.neondialer.app.telecom.AudioUi
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.incall.InCallScreen
import com.neondialer.app.ui.incall.NoopInCallActions
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.MainScreen
import com.neondialer.app.ui.main.NoopActions
import com.neondialer.app.ui.main.Route
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.NeonTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

import com.neondialer.app.logic.CallGroup

/**
 * README screenshots for 1.3.0 (English UI, fictional data) -> /previews-v1.3.0.
 * Run: ./gradlew testDebugUnitTest --tests '*PreviewV130*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class PreviewV130 {

    @get:Rule val compose = createComposeRule()

    private val out = File(System.getProperty("user.dir"), "../previews-v1.3.0").canonicalFile.also { it.mkdirs() }
    private val now = 1_764_870_000_000L
    private val h = 3_600_000L

    private fun contact(id: Long, name: String, number: String, starred: Boolean = false) = Contact(
        id = id, lookupKey = "lk$id", name = name, starred = starred, photoUri = null,
        phones = listOf(PhoneItem(number, Phone.TYPE_MOBILE, null)),
    )

    private val contacts = listOf(
        contact(1, "Alex Morgan", "+1 555 0101", starred = true),
        contact(2, "Bella Chen", "+1 555 0102", starred = true),
        contact(3, "Chris Walker", "+1 555 0103"),
        contact(4, "Dana Brooks", "+1 555 0104"),
        contact(5, "Evan Price", "+1 555 0105"),
        contact(6, "Fiona Lane", "+1 555 0106"),
    )

    private fun calls(): List<CallEntry> = listOf(
        CallEntry(1, "+1 555 0101", "Alex Morgan", CallType.OUTGOING, now - 1 * h, 312),
        CallEntry(2, "+1 555 0102", "Bella Chen", CallType.MISSED, now - 2 * h, 0, isNew = true),
        CallEntry(3, "+1 555 0102", "Bella Chen", CallType.MISSED, now - 3 * h, 0, isNew = true),
        CallEntry(4, "+1 555 0199", null, CallType.INCOMING, now - 4 * h, 95),
        CallEntry(5, "+1 555 0103", "Chris Walker", CallType.INCOMING, now - 26 * h, 1260),
        CallEntry(6, "+1 555 0104", "Dana Brooks", CallType.OUTGOING, now - 27 * h, 45),
        CallEntry(7, "", null, CallType.MISSED, now - 30 * h, 0),
        CallEntry(8, "+1 555 0105", "Evan Price", CallType.REJECTED, now - 70 * h, 0),
        CallEntry(9, "+1 555 0101", "Alex Morgan", CallType.INCOMING, now - 75 * h, 640),
        CallEntry(10, "+1 555 0106", "Fiona Lane", CallType.INCOMING, now - 400 * h, 75),
        CallEntry(11, "+1 555 0101", "Alex Morgan", CallType.MISSED, now - 200 * h, 0),
        CallEntry(12, "+1 555 0101", "Alex Morgan", CallType.OUTGOING, now - 420 * h, 128),
    )

    private fun state(tab: Tab, block: DialerState.() -> Unit = {}) = DialerState().apply {
        this.tab = tab
        this.contacts = this@PreviewV130.contacts
        this.calls = calls()
        this.isDefault = true
        this.hasCallLogPermission = true
        this.hasContactsPermission = true
        this.nowMs = now
        block()
    }

    private val base = SettingsState(onboarded = true, lang = Lang.EN, langExplicit = true, jalaliPref = false)

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent { CompositionLocalProvider(LocalAnimate provides false) { content() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(File(out, "$name.png").path)
    }

    @Composable
    private fun Main(st: DialerState, settings: SettingsState = base) {
        NeonTheme(settings) { MainScreen(st, settings, NoopActions) }
    }

    @Test fun recents() = shot("recents") { Main(state(Tab.RECENTS)) }
    @Test fun keypad() = shot("keypad") { Main(state(Tab.KEYPAD) { number = "555 0101" }) }
    @Test fun history() = shot("history") {
        val all = calls()
        val group = CallGroup(all.filter { it.number == "+1 555 0101" })
        Main(state(Tab.RECENTS) {
            historyGroup = group
            historyCalls = com.neondialer.app.logic.NumberHistory.historyFor(group, all)
        })
    }
    @Test fun inCall() = shot("in_call") {
        NeonTheme(base.copy(wallpaper = 1)) {
            InCallScreen(listOf(CallUi(
                key = 1, state = Call.STATE_ACTIVE, number = "+1 555 0103", name = "Chris Walker", photoUri = null,
                connectTimeMs = now - 125_000, isConference = false, participants = 0, canHold = true, canMute = true,
                canMergeConference = false, canSwapConference = false, hasConferenceable = false,
                isIncoming = false, accountLabel = "SIM 1", suggestedAccounts = emptyList(), disconnectLabel = null,
            )), AudioUi(muted = true), null, NoopInCallActions, nowProvider = { now })
        }
    }
    private fun page(name: String, vararg routes: Route) = shot(name) {
        Main(state(Tab.RECENTS) { stack = listOf(Route.HOME) + routes })
    }
    @Test fun settingsCalls() = page("settings_calls", Route.SETTINGS, Route.CALLS)
    @Test fun settingsDisplay() = page("settings_display", Route.SETTINGS, Route.DISPLAY)
}
