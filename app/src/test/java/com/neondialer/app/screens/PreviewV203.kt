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
import com.neondialer.app.data.CallButton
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

/**
 * v2.0.3 previews (Robolectric native graphics + Roborazzi) -> /previews-v2.0.3.
 * Run: ./gradlew testDebugUnitTest --tests '*PreviewV203*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class PreviewV203 {

    @get:Rule val compose = createComposeRule()

    private val out = File(System.getProperty("user.dir"), "../previews-v2.0.3").canonicalFile.also { it.mkdirs() }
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
        this.contacts = this@PreviewV203.contacts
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

    private fun inCall(name: String, style: InCallButtonStyle, settings: SettingsState, audio: AudioUi = AudioUi(muted = true), caller: String = "سعید بهرامی") = shot(name) {
        NeonTheme(settings) {
            InCallScreen(listOf(callUi(Call.STATE_ACTIVE, caller, "09129998877", connectAgoSec = 125)), audio, null, NoopInCallActions, nowProvider = { now })
        }
    }

    // ---- 2: four in-call button styles (incl. the restored classic glass panel)
    // iOS 27 v3: the reference look - dark see-through glass discs, flat red End in the middle of
    // row 2, on the iOS 27 wallpaper (the default). Dark theme, audio not muted (reference shows the
    // plain speaker glyph).
    @Test fun incallIos27() = inCall("01_incall_ios27_default", InCallButtonStyle.IOS27, base.copy(inCallStyle = InCallButtonStyle.IOS27, theme = ThemeMode.DARK), audio = AudioUi())
    // Same look in English with the reference call's five controls so the grid can be compared
    // one-to-one with the reference screenshot: row 1 Audio / Mute / Keypad, row 2 Hold / End / Message.
    @Test fun incallIos27Reference() = inCall(
        "01b_incall_ios27_reference_en", InCallButtonStyle.IOS27,
        base.copy(
            inCallStyle = InCallButtonStyle.IOS27, lang = Lang.EN, theme = ThemeMode.DARK,
            callButtons = listOf(CallButton.AUDIO, CallButton.MUTE, CallButton.KEYPAD, CallButton.HOLD, CallButton.MESSAGE),
        ),
        audio = AudioUi(),
    )
    // v4: the user's own setup - English UI, default six controls (so the More disc and its
    // overflow sheet are in play) on the iOS 27 wallpaper. This is the shot that reproduces the
    // v3 "upside-down call screen" (header gone, grid at the top) and now guards its fix.
    @Test fun incallIos27DefaultEn() = inCall(
        "01c_incall_ios27_default_en", InCallButtonStyle.IOS27,
        base.copy(inCallStyle = InCallButtonStyle.IOS27, lang = Lang.EN, theme = ThemeMode.DARK),
        audio = AudioUi(), caller = "Arash Rezaei",
    )
    @Test fun incallClassic() = inCall("02_incall_classic_glass_panel", InCallButtonStyle.CLASSIC, base.copy(inCallStyle = InCallButtonStyle.CLASSIC, wallpaper = 1))
    @Test fun incallClassicMatte() = inCall("02b_incall_classic_glass_panel_matte_light", InCallButtonStyle.CLASSIC, base.copy(inCallStyle = InCallButtonStyle.CLASSIC, callBg = CallBg.MATTE))
    @Test fun incallClassicDark() = inCall("02c_incall_classic_glass_panel_matte_dark", InCallButtonStyle.CLASSIC, base.copy(inCallStyle = InCallButtonStyle.CLASSIC, callBg = CallBg.MATTE, theme = ThemeMode.DARK))
    @Test fun incallHarmony() = inCall("03_incall_harmonyos", InCallButtonStyle.HARMONY, base.copy(inCallStyle = InCallButtonStyle.HARMONY, wallpaper = 3))
    @Test fun incallNothing() = inCall("04_incall_nothing", InCallButtonStyle.NOTHING, base.copy(inCallStyle = InCallButtonStyle.NOTHING, wallpaper = 5))
    @Test fun incallDialingClassic() = shot("04b_incall_dialing_classic") {
        NeonTheme(base.copy(inCallStyle = InCallButtonStyle.CLASSIC, wallpaper = 2)) {
            InCallScreen(listOf(callUi(Call.STATE_DIALING, null, "5555")), AudioUi(), null, NoopInCallActions, nowProvider = { now })
        }
    }

    // ---- 3: iOS 26 liquid-glass keypad (+ the other skins still render)
    private fun keypad(name: String, settings: SettingsState, number: String = "09121234") = shot(name) {
        Main(state(Tab.KEYPAD) { this.number = number }, settings)
    }
    @Test fun keypadIos() = keypad("05_keypad_ios26_liquid_glass", base)
    @Test fun keypadIosDark() = keypad("05b_keypad_ios26_liquid_glass_dark", base.copy(theme = ThemeMode.DARK))
    @Test fun keypadIosFrosted() = keypad("05c_keypad_ios26_liquid_glass_frosted", base.copy(surface = com.neondialer.app.data.Surface.FROSTED))
    @Test fun keypadPixel() = keypad("05d_keypad_pixel", base.copy(keypadSkin = KeypadSkin.PIXEL))
    @Test fun keypadHuawei() = keypad("05e_keypad_huawei", base.copy(keypadSkin = KeypadSkin.HUAWEI))
    @Test fun keypadNothing() = keypad("05f_keypad_nothing_dark", base.copy(keypadSkin = KeypadSkin.NOTHING, theme = ThemeMode.DARK))
    @Test fun keypadClassic() = keypad("05g_keypad_neon_glass", base.copy(keypadSkin = KeypadSkin.CLASSIC))

    // ---- 5: keypad size + font
    @Test fun keypadSmall() = keypad("08_keypad_size_small_80", base.copy(keypadScale = 0.8f))
    @Test fun keypadLarge() = keypad("08b_keypad_size_large_130", base.copy(keypadScale = 1.3f))
    @Test fun keypadRounded() = keypad("08c_keypad_font_rounded", base.copy(keypadFont = KeypadFont.ROUNDED))
    @Test fun keypadThin() = keypad("08d_keypad_font_thin", base.copy(keypadFont = KeypadFont.THIN))
    @Test fun keypadDot() = keypad("08e_keypad_font_dot_matrix", base.copy(keypadFont = KeypadFont.DOT))
    @Test fun keypadMono() = keypad("08f_keypad_font_mono_pixel", base.copy(keypadFont = KeypadFont.MONO, keypadSkin = KeypadSkin.PIXEL))
    @Test fun keypadVazir() = keypad("08g_keypad_font_vazirmatn", base.copy(keypadFont = KeypadFont.VAZIRMATN))

    // ---- 4: Recents / Contacts backgrounds
    @Test fun recentsMint() = shot("06_recents_bg_mint") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.MINT)) }
    @Test fun recentsBeige() = shot("06b_recents_bg_warm_beige") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.BEIGE)) }
    @Test fun recentsGraphite() = shot("06c_recents_bg_dark_graphite") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.GRAPHITE)) }
    @Test fun recentsLavenderDark() = shot("06d_recents_bg_lavender_dark_theme") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.LAVENDER, theme = ThemeMode.DARK)) }
    @Test fun recentsGlass() = shot("06e_recents_bg_liquid_glass") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.GLASS)) }
    @Test fun recentsGlassDark() = shot("06f_recents_bg_liquid_glass_dark") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.GLASS, theme = ThemeMode.DARK)) }
    @Test fun recentsAmoled() = shot("06g_recents_bg_amoled") { Main(state(Tab.RECENTS), base.copy(listBg = ListBg.AMOLED)) }
    @Test fun contactsGlass() = shot("07_contacts_bg_liquid_glass") { Main(state(Tab.CONTACTS), base.copy(listBg = ListBg.GLASS)) }
    @Test fun contactsSky() = shot("07b_contacts_bg_sky_blue") { Main(state(Tab.CONTACTS), base.copy(listBg = ListBg.SKY)) }
    @Test fun favoritesGlass() = shot("07c_favorites_bg_liquid_glass") { Main(state(Tab.FAVORITES), base.copy(listBg = ListBg.GLASS)) }

    // ---- settings pages
    private fun page(name: String, vararg routes: Route, settings: SettingsState = base) = shot(name) {
        Main(state(Tab.RECENTS) { stack = listOf(Route.HOME) + routes }, settings)
    }
    @Config(sdk = [35], qualifiers = "w393dp-h2300dp-port-xhdpi")
    @Test fun display() = page("09_settings_display_incall_styles_list_bg", Route.SETTINGS, Route.DISPLAY, settings = base.copy(listBg = ListBg.GLASS))
    @Config(sdk = [35], qualifiers = "w393dp-h1500dp-port-xhdpi")
    @Test fun keypadSettings() = page("10_settings_keypad_size_font", Route.SETTINGS, Route.KEYPAD, settings = base.copy(keypadScale = 1.1f, keypadFont = KeypadFont.ROUNDED))
    @Config(sdk = [35], qualifiers = "w393dp-h2300dp-port-xhdpi")
    @Test fun displayEn() = page("09b_settings_display_english", Route.SETTINGS, Route.DISPLAY, settings = base.copy(lang = Lang.EN, inCallStyle = InCallButtonStyle.CLASSIC))
}
