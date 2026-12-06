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

/**
 * v2.0.2 previews (Robolectric native graphics + Roborazzi) -> /previews-v2.0.2.
 * Run: ./gradlew testDebugUnitTest --tests '*PreviewV202*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class PreviewV202 {

    @get:Rule val compose = createComposeRule()

    private val out = File(System.getProperty("user.dir"), "../previews-v2.0.2").canonicalFile.also { it.mkdirs() }
    private val now = 1_764_870_000_000L

    private fun contact(id: Long, name: String, number: String, starred: Boolean = false, extra: String? = null) = Contact(
        id = id, lookupKey = "lk$id", name = name, starred = starred, photoUri = null,
        phones = listOfNotNull(PhoneItem(number, Phone.TYPE_MOBILE, null), extra?.let { PhoneItem(it, Phone.TYPE_WORK, null) }),
    )

    private val contacts = listOf(
        contact(1, "آرش رضایی", "09121234567", starred = true),
        contact(2, "الهام کریمی", "09359876543", starred = true, extra = "02188776655"),
        contact(3, "بابک محمدی", "09131112233"),
        contact(4, "پریسا احمدی", "09124445566"),
        contact(5, "حمید سلطانی", "09187776655"),
        contact(6, "ژاله صدری", "09901234567"),
        contact(7, "سعید بهرامی", "09129998877"),
        contact(8, "کاوه مرادی", "09351239876"),
        contact(9, "گلاره نیک‌نام", "09122223344"),
    )

    private fun calls(): List<CallEntry> {
        val h = 3_600_000L
        return listOf(
            CallEntry(1, "09121234567", "آرش رضایی", CallType.OUTGOING, now - 1 * h, 312),
            CallEntry(2, "09359876543", "الهام کریمی", CallType.MISSED, now - 2 * h, 0, isNew = true),
            CallEntry(3, "09359876543", "الهام کریمی", CallType.MISSED, now - 3 * h, 0, isNew = true),
            CallEntry(4, "02144556677", null, CallType.INCOMING, now - 4 * h, 95),
            CallEntry(5, "09129998877", "سعید بهرامی", CallType.INCOMING, now - 26 * h, 1260),
            CallEntry(6, "09124445566", "پریسا احمدی", CallType.OUTGOING, now - 27 * h, 45),
            CallEntry(7, "", null, CallType.MISSED, now - 30 * h, 0),
            CallEntry(8, "09131112233", "بابک محمدی", CallType.REJECTED, now - 70 * h, 0),
            CallEntry(9, "09187776655", "حمید سلطانی", CallType.INCOMING, now - 400 * h, 75),
        )
    }

    private fun state(tab: Tab, block: DialerState.() -> Unit = {}) = DialerState().apply {
        this.tab = tab
        this.contacts = this@PreviewV202.contacts
        this.calls = calls()
        this.isDefault = true
        this.hasCallLogPermission = true
        this.hasContactsPermission = true
        this.nowMs = now
        block()
    }

    private val base = SettingsState(onboarded = true, lang = Lang.FA) // previews are the Persian (RTL/Jalali) set; default is EN since 1.0.1

    private fun shot(name: String, allWindows: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent { CompositionLocalProvider(LocalAnimate provides false) { content() } }
        compose.waitForIdle()
        val f = File(out, "$name.png").path
        if (allWindows) captureScreenRoboImage(f) else compose.onRoot().captureRoboImage(f)
    }

    @Composable
    private fun Main(st: DialerState, settings: SettingsState = base) {
        NeonTheme(settings) { MainScreen(st, settings, NoopActions) }
    }

    private fun callUi(state: Int, name: String?, number: String, connectAgoSec: Long = 0, key: Int = 1) = CallUi(
        key = key, state = state, number = number, name = name, photoUri = null,
        connectTimeMs = if (connectAgoSec > 0) now - connectAgoSec * 1000 else 0,
        isConference = false, participants = 0, canHold = true, canMute = true,
        canMergeConference = false, canSwapConference = false, hasConferenceable = false,
        isIncoming = false, accountLabel = "ایرانسل", suggestedAccounts = emptyList(), disconnectLabel = null,
    )

    private fun inCall(name: String, style: InCallButtonStyle, settings: SettingsState, audio: AudioUi = AudioUi(muted = true)) = shot(name) {
        NeonTheme(settings) {
            InCallScreen(listOf(callUi(Call.STATE_ACTIVE, "سعید بهرامی", "09129998877", connectAgoSec = 125)), audio, null, NoopInCallActions, nowProvider = { now })
        }
    }

    // ---- B4: in-call button styles (no container panel)
    @Test fun incallIos26() = inCall("01_incall_buttons_ios26", InCallButtonStyle.IOS26, base.copy(inCallStyle = InCallButtonStyle.IOS26, wallpaper = 1))
    @Test fun incallHarmony() = inCall("02_incall_buttons_harmonyos", InCallButtonStyle.HARMONY, base.copy(inCallStyle = InCallButtonStyle.HARMONY, wallpaper = 3))
    @Test fun incallNothing() = inCall("03_incall_buttons_nothing", InCallButtonStyle.NOTHING, base.copy(inCallStyle = InCallButtonStyle.NOTHING, wallpaper = 5))
    @Test fun incallNothingEn() = inCall("03b_incall_buttons_nothing_english", InCallButtonStyle.NOTHING, base.copy(inCallStyle = InCallButtonStyle.NOTHING, wallpaper = 0, lang = Lang.EN))
    @Test fun incallIosMatteLight() = inCall("03c_incall_buttons_ios26_matte_light", InCallButtonStyle.IOS26, base.copy(inCallStyle = InCallButtonStyle.IOS26, callBg = CallBg.MATTE))
    @Test fun incallHarmonyMatteDark() = inCall("03d_incall_buttons_harmonyos_matte_dark", InCallButtonStyle.HARMONY, base.copy(inCallStyle = InCallButtonStyle.HARMONY, callBg = CallBg.MATTE, theme = ThemeMode.DARK))
    /** User photo that cannot be opened -> matte fallback (no crash). */
    @Test fun incallBrokenPhoto() = inCall(
        "03e_incall_missing_photo_matte_fallback", InCallButtonStyle.IOS26,
        base.copy(callBg = CallBg.WALLPAPER, wallpaper = com.neondialer.app.data.WALLPAPER_CUSTOM, customWallpaper = "content://media/picker/0/missing"),
    )

    // ---- A1/A3: Recents floating filter + light lists
    @Test fun recents() = shot("04_recents_floating_filter") { Main(state(Tab.RECENTS)) }
    @Test fun recentsMissed() = shot("04b_recents_filter_missed_dark") { Main(state(Tab.RECENTS) { missedOnly = true }, base.copy(theme = ThemeMode.DARK)) }
    @Test fun recentsEn() = shot("04c_recents_filter_english") { Main(state(Tab.RECENTS), base.copy(lang = Lang.EN)) }

    // ---- B3: contacts long-press menu with Edit / Share / Delete, and the confirmation
    @Test fun contactMenu() = shot("05_contacts_longpress_menu") {
        Main(state(Tab.CONTACTS) { detailsContact = contacts[2] })
    }
    @Test fun contactDelete() = shot("05b_contacts_delete_confirm", allWindows = true) {
        Main(state(Tab.CONTACTS) { confirmDeleteContact = contacts[2] })
    }
    @Test fun contactsList() = shot("05c_contacts_list") { Main(state(Tab.CONTACTS)) }

    // ---- settings: in-call style picker, default tab, crash log
    private fun page(name: String, vararg routes: Route, settings: SettingsState = base) = shot(name) {
        Main(state(Tab.RECENTS) { stack = listOf(Route.HOME) + routes }, settings)
    }
    @Config(sdk = [35], qualifiers = "w393dp-h1500dp-port-xhdpi")
    @Test fun display() = page("06_display_incall_button_style", Route.SETTINGS, Route.DISPLAY)
    @Config(sdk = [35], qualifiers = "w393dp-h1100dp-port-xhdpi")
    @Test fun nav() = page("07_bottom_bar_default_tab", Route.SETTINGS, Route.NAV)
    @Test fun about() = page("08_about_copy_crash_log", Route.SETTINGS, Route.ABOUT)
}
