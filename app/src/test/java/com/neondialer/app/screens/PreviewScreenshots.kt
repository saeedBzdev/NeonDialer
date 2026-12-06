package com.neondialer.app.screens

import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.neondialer.app.data.AnswerStyle
import com.neondialer.app.data.AppIcon
import com.neondialer.app.data.ButtonShape
import com.neondialer.app.data.CallBg
import com.neondialer.app.data.Contact
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.data.PhoneItem
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Surface
import com.neondialer.app.data.Tab
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallType
import com.neondialer.app.telecom.AudioUi
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.incall.InCallScreen
import com.neondialer.app.ui.incall.NoopInCallActions
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.DockPreview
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
 * Renders the v2 screens with sample data into /previews-v2 (Robolectric native graphics +
 * Roborazzi). Run: ./gradlew testDebugUnitTest --tests '*PreviewScreenshots*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class PreviewScreenshots {

    @get:Rule val compose = createComposeRule()

    private val out = File(System.getProperty("user.dir"), "../previews-v2").canonicalFile.also { it.mkdirs() }

    private val now = 1_764_870_000_000L // fixed clock for stable images

    private fun contact(id: Long, name: String, number: String, starred: Boolean = false, extra: String? = null) = Contact(
        id = id, lookupKey = null, name = name, starred = starred, photoUri = null,
        phones = listOfNotNull(PhoneItem(number, Phone.TYPE_MOBILE, null), extra?.let { PhoneItem(it, Phone.TYPE_WORK, null) }),
    )

    private val contacts = listOf(
        contact(1, "آرش رضایی", "09121234567", starred = true),
        contact(2, "الهام کریمی", "09359876543", starred = true, extra = "02188776655"),
        contact(3, "بابک محمدی", "09131112233"),
        contact(4, "پریسا احمدی", "09124445566", starred = true),
        contact(5, "حمید سلطانی", "09187776655"),
        contact(6, "ژاله صدری", "09901234567"),
        contact(7, "سعید بهرامی", "09129998877", starred = true),
        contact(8, "كاوه مرادی", "09351239876"),
        contact(9, "گلاره نیک‌نام", "09122223344"),
        contact(10, "Alex Johnson", "+14155550100"),
        contact(11, "چکاوک امینی", "09191112222"),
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
            CallEntry(9, "+14155550100", "Alex Johnson", CallType.OUTGOING, now - 75 * h, 610),
            CallEntry(10, "09187776655", "حمید سلطانی", CallType.INCOMING, now - 400 * h, 75),
            CallEntry(11, "09191112222", "چکاوک امینی", CallType.OUTGOING, now - 900 * h, 30),
        )
    }

    private fun state(tab: Tab, block: DialerState.() -> Unit = {}) = DialerState().apply {
        this.tab = tab
        this.contacts = this@PreviewScreenshots.contacts
        this.calls = calls()
        this.isDefault = true
        this.hasCallLogPermission = true
        this.hasContactsPermission = true
        this.nowMs = now
        this.blocked = listOf("02144556677")
        block()
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) { content() }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(File(out, "$name.png").path)
    }

    private val base = SettingsState(onboarded = true, lang = Lang.FA) // previews are the Persian (RTL/Jalali) set; default is EN since 1.0.1

    @Composable
    private fun Main(st: DialerState, settings: SettingsState = base, dock: DockPreview? = null) {
        NeonTheme(settings) { MainScreen(st, settings, NoopActions, dock) }
    }

    // ---- home + liquid glass dock
    @Test fun home() = shot("01_home_recents_glass_light") { Main(state(Tab.RECENTS)) }
    @Test fun dockMid() = shot("02_dock_mid_transition") {
        Main(state(Tab.RECENTS), dock = DockPreview(slot = 1.55f, pressed = true, velocity = 1400f))
    }
    @Test fun dockStretch() = shot("02b_dock_moving_stretch") {
        Main(state(Tab.CONTACTS), dock = DockPreview(slot = 2.3f, pressed = false, velocity = 2600f))
    }

    // ---- keypad skins
    private fun keypad(name: String, skin: KeypadSkin, settings: SettingsState = base) = shot(name) {
        Main(state(Tab.KEYPAD) { number = "0912" }, settings.copy(keypadSkin = skin))
    }
    @Test fun keypadIos() = keypad("03_keypad_ios", KeypadSkin.IOS)
    @Test fun keypadPixel() = keypad("04_keypad_pixel", KeypadSkin.PIXEL)
    @Test fun keypadHuawei() = keypad("05_keypad_huawei", KeypadSkin.HUAWEI)
    @Test fun keypadNothing() = keypad("06_keypad_nothing", KeypadSkin.NOTHING)
    @Test fun keypadNothingDark() = keypad("06b_keypad_nothing_dark", KeypadSkin.NOTHING, base.copy(theme = ThemeMode.DARK))
    @Test fun keypadClassic() = keypad("07_keypad_neon_glass_dark", KeypadSkin.CLASSIC, base.copy(theme = ThemeMode.DARK, style = UiStyle.NEON))

    // ---- answer styles (incoming call)
    private fun callUi(state: Int, name: String?, number: String, connectAgoSec: Long = 0, key: Int = 1, incoming: Boolean = false) = CallUi(
        key = key, state = state, number = number, name = name, photoUri = null,
        connectTimeMs = if (connectAgoSec > 0) now - connectAgoSec * 1000 else 0,
        isConference = false, participants = 0, canHold = true, canMute = true,
        canMergeConference = false, canSwapConference = false, hasConferenceable = false,
        isIncoming = incoming, accountLabel = "ایرانسل", suggestedAccounts = emptyList(), disconnectLabel = null,
    )

    @Composable
    private fun InCall(calls: List<CallUi>, settings: SettingsState = base, audio: AudioUi = AudioUi()) {
        NeonTheme(settings) { InCallScreen(calls, audio, null, NoopInCallActions, nowProvider = { now }) }
    }

    private fun answer(name: String, style: AnswerStyle, wp: Int) = shot(name) {
        InCall(listOf(callUi(Call.STATE_RINGING, "الهام کریمی", "09359876543", incoming = true)), base.copy(answerStyle = style, wallpaper = wp))
    }
    @Test fun answerIos() = answer("08_answer_ios", AnswerStyle.IOS, 0)
    @Test fun answerPixel() = answer("09_answer_pixel", AnswerStyle.PIXEL, 1)
    @Test fun answerHuawei() = answer("10_answer_huawei", AnswerStyle.HUAWEI, 2)
    @Test fun answerAsus() = answer("11_answer_asus", AnswerStyle.ASUS, 3)
    @Test fun answerHonor() = answer("12_answer_honor", AnswerStyle.HONOR, 4)
    @Test fun answerNothing() = answer("13_answer_nothing", AnswerStyle.NOTHING, 5)
    @Test fun answerMatteLight() = shot("13b_answer_pixel_matte_light") {
        InCall(listOf(callUi(Call.STATE_RINGING, null, "+14155550100", incoming = true)), base.copy(answerStyle = AnswerStyle.PIXEL, callBg = CallBg.MATTE, lang = Lang.EN))
    }

    // ---- settings pages
    private fun page(name: String, vararg routes: Route, settings: SettingsState = base) = shot(name) {
        Main(state(Tab.RECENTS) { stack = listOf(Route.HOME) + routes }, settings)
    }
    @Test fun settingsHub() = page("14_settings_hub", Route.SETTINGS)
    @Test fun display() = page("15_display_settings", Route.SETTINGS, Route.DISPLAY)
    @Test fun displayExpressive() = page("15b_display_settings_expressive", Route.SETTINGS, Route.DISPLAY, settings = base.copy(style = UiStyle.EXPRESSIVE, accent = 1))
    @Test fun appIcon() = page("16_app_icon_picker", Route.SETTINGS, Route.APP_ICON, settings = base.copy(appIcon = AppIcon.GLASS_WHITE))
    @Test fun callsSettings() = page("17_calls_settings", Route.SETTINGS, Route.CALLS)
    @Test fun keypadSettings() = page("17b_keypad_settings", Route.SETTINGS, Route.KEYPAD, settings = base.copy(keypadSkin = KeypadSkin.PIXEL))
    @Test fun gestures() = page("17c_gestures_settings", Route.SETTINGS, Route.GESTURES)
    @Test fun nav() = page("17d_bottom_bar_settings", Route.SETTINGS, Route.NAV)
    @Test fun language() = page("17e_language_settings", Route.SETTINGS, Route.LANGUAGE)

    // ---- in-call with wallpaper
    @Test fun inCallWallpaper() = shot("18_incall_wallpaper") {
        InCall(listOf(callUi(Call.STATE_ACTIVE, "سعید بهرامی", "09129998877", connectAgoSec = 125)), base.copy(wallpaper = 1), AudioUi(muted = true))
    }
    @Test fun inCallSquircle() = shot("18b_incall_squircle_solid_custom_buttons") {
        InCall(
            listOf(callUi(Call.STATE_ACTIVE, null, "09121234567", connectAgoSec = 3725), callUi(Call.STATE_HOLDING, "پریسا احمدی", "09124445566", connectAgoSec = 400, key = 2)),
            base.copy(
                wallpaper = 2, buttonShape = ButtonShape.SQUIRCLE, buttonFill = com.neondialer.app.data.ButtonFill.SOLID,
                callButtons = listOf(com.neondialer.app.data.CallButton.MUTE, com.neondialer.app.data.CallButton.AUDIO, com.neondialer.app.data.CallButton.MESSAGE, com.neondialer.app.data.CallButton.KEYPAD),
            ),
            AudioUi(route = CallAudioState.ROUTE_SPEAKER),
        )
    }
    @Test fun inCallMatte() = shot("18c_incall_matte_light") {
        InCall(listOf(callUi(Call.STATE_ACTIVE, "آرش رضایی", "09121234567", connectAgoSec = 61)), base.copy(callBg = CallBg.MATTE))
    }
    @Test fun callWaiting() = shot("18d_call_waiting") {
        InCall(listOf(callUi(Call.STATE_RINGING, "نیما شریفی", "09122223344", key = 3, incoming = true), callUi(Call.STATE_ACTIVE, "آرش رضایی", "09121234567", connectAgoSec = 61)), base.copy(wallpaper = 5))
    }

    // ---- dark mode, styles, languages
    @Test fun dark() = shot("19_dark_recents") { Main(state(Tab.RECENTS), base.copy(theme = ThemeMode.DARK)) }
    @Test fun darkFrosted() = shot("19b_dark_contacts_frosted") { Main(state(Tab.CONTACTS), base.copy(theme = ThemeMode.DARK, surface = Surface.FROSTED, frost = 0.3f)) }
    @Test fun neon() = shot("19c_neon_dark_favorites") { Main(state(Tab.FAVORITES), base.copy(theme = ThemeMode.DARK, style = UiStyle.NEON)) }
    @Test fun expressive() = shot("19d_expressive_light_contacts") { Main(state(Tab.CONTACTS), base.copy(style = UiStyle.EXPRESSIVE, accent = 2)) }
    @Test fun arabic() = shot("20_arabic_recents") { Main(state(Tab.RECENTS), base.copy(lang = Lang.AR)) }
    @Test fun arabicSettings() = page("20b_arabic_display_settings", Route.SETTINGS, Route.DISPLAY, settings = base.copy(lang = Lang.AR))
    @Test fun english() = shot("21_english_contacts") { Main(state(Tab.CONTACTS), base.copy(lang = Lang.EN)) }
    @Test fun englishKeypad() = shot("21b_english_keypad_pixel_dark") { Main(state(Tab.KEYPAD) { number = "4155550" }, base.copy(lang = Lang.EN, theme = ThemeMode.DARK, keypadSkin = KeypadSkin.PIXEL)) }
    @Test fun englishGregorian() = shot("21c_english_recents_gregorian") { Main(state(Tab.RECENTS), base.copy(lang = Lang.EN, jalaliPref = false)) }
    @Test fun contactsFa() = shot("22_contacts_fa_sorted") { Main(state(Tab.CONTACTS)) }
    @Test fun urdu() = shot("23_urdu_settings_hub") { Main(state(Tab.RECENTS) { stack = listOf(Route.HOME, Route.SETTINGS) }, base.copy(lang = Lang.UR)) }
    @Test fun german() = page("23b_german_calls_settings", Route.SETTINGS, Route.CALLS, settings = base.copy(lang = Lang.DE))
    @Test fun details() = shot("24_call_details_jalali") {
        val st = state(Tab.RECENTS)
        st.detailsGroup = com.neondialer.app.logic.CallGrouping.group(st.calls)[1]
        Main(st)
    }
    @Test fun onboarding() = shot("25_onboarding") { Main(state(Tab.KEYPAD) { isDefault = false }, base.copy(onboarded = false)) }
}
