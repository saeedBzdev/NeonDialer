package com.neondialer.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.neondialer.app.i18n.Lang
import com.neondialer.app.i18n.LangDefaults
import com.neondialer.app.i18n.Strings
import com.neondialer.app.logic.GestureMapping
import com.neondialer.app.logic.SwipeAction
import com.neondialer.app.logic.TapAction
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import android.util.Log

/** Background brightness: white (light) is the default, black (dark), or follow the system. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Visual language of the whole app. */
enum class UiStyle { GLASS, NEON, EXPRESSIVE }

/** App background surface: plain matte, or frosted colour blobs behind a frost veil. */
enum class Surface { MATTE, FROSTED }

enum class FontSize(val scale: Float) { SMALL(0.88f), MEDIUM(1f), LARGE(1.14f) }

enum class KeypadSkin { IOS, PIXEL, HUAWEI, NOTHING, CLASSIC, PREMIUM_GLASS }

enum class CallBg { MATTE, PHOTO, WALLPAPER }

enum class IncomingStyle { FULL_SCREEN, BANNER }

enum class AnswerStyle { IOS, PIXEL, HUAWEI, ASUS, HONOR, NOTHING, COLOROS }

enum class ButtonShape { ROUND, SQUIRCLE }

enum class ButtonFill { GLASS, SOLID }

/**
 * Look of the in-call control buttons. [IOS27] is the clear dark liquid-glass look (formerly IOS26; a stored
 * "IOS26" value falls back to the default, which is now IOS27, so old installs keep the same look).
 */
enum class InCallButtonStyle { IOS27, CLASSIC, HARMONY, NOTHING, PREMIUM_GLASS, COLOROS }

/**
 * Background of the Recents / Contacts / Favorites screens (2.0.3). [light]/[dark] are the colours
 * in the light / dark theme; [forceDark] options are dark in both (graphite, AMOLED black).
 * DEFAULT = the theme's own matte white / black, GLASS = frosted gradient + glass list rows.
 */
enum class ListBg(val light: Long, val dark: Long, val forceDark: Boolean = false) {
    DEFAULT(0xFFFFFFFF, 0xFF000000),
    LIGHT_GREY(0xFFEDEDF2, 0xFF1C1C1E),
    BEIGE(0xFFF3E8D6, 0xFF221D17),
    MINT(0xFFD9F1E4, 0xFF0F211B),
    SKY(0xFFD9EAFA, 0xFF0E1A27),
    LAVENDER(0xFFE6DEF8, 0xFF1A1727),
    PINK(0xFFF9DEE8, 0xFF27151B),
    GRAPHITE(0xFF2C2E33, 0xFF2C2E33, forceDark = true),
    AMOLED(0xFF000000, 0xFF000000, forceDark = true),
    GLASS(0xFFEAF0FF, 0xFF0D1226),
    /** 1.1.0 Premium Glass: colourful soft blobs, heavily blurred, under a frosted veil; frosted-glass top bar + dock. */
    PREMIUM_GLASS(0xFFF3F0FF, 0xFF0A0D1F),
}

/** Typeface of the dial-pad digits (2.0.3). AUTO = the skin's own (system / dot matrix for Nothing). */
enum class KeypadFont { AUTO, VAZIRMATN, SYSTEM, ROUNDED, THIN, MONO, DOT, CUSTOM }

/** Buttons that can be placed in the in-call control grid. */
enum class CallButton { MUTE, KEYPAD, AUDIO, HOLD, ADD_CALL, MERGE, MESSAGE }

/**
 * 1.3.5: Settings › Display › Glass blur. AUTO = the phone's own policy (live blur on Android 12+,
 * except phones whose GPU driver streaks it, see BlurPolicy); OFF = never draw the live blur.
 */
enum class GlassBlur { AUTO, OFF }

/** One speed-dial assignment: the contact it dials (kept by value so the key works even before contacts load). */
data class SpeedDialEntry(val contactId: Long, val name: String, val number: String)

/** Speed dial persisted as a tiny JSON object {"2": {...}, ...} (org.json, no new dependency). */
object SpeedDialJson {
    private const val DIGITS = "23456789"

    fun digits(): List<Char> = DIGITS.toList()

    fun encode(map: Map<Char, SpeedDialEntry>): String {
        val root = org.json.JSONObject()
        map.forEach { (k, e) ->
            root.put(
                k.toString(),
                org.json.JSONObject()
                    .put("id", e.contactId)
                    .put("name", e.name)
                    .put("number", e.number),
            )
        }
        return root.toString()
    }

    fun decode(raw: String?): Map<Char, SpeedDialEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = org.json.JSONObject(raw)
            val out = LinkedHashMap<Char, SpeedDialEntry>()
            DIGITS.forEach { d ->
                if (root.has(d.toString())) {
                    val o = root.getJSONObject(d.toString())
                    val number = o.optString("number")
                    if (number.isNotBlank()) out[d] = SpeedDialEntry(o.optLong("id"), o.optString("name"), number)
                }
            }
            out
        }.getOrDefault(emptyMap())
    }
}

/** Main-screen tabs, in the order of the default dock (like iOS: Favorites, Recents, Contacts, Keypad). */
enum class Tab { FAVORITES, RECENTS, CONTACTS, KEYPAD }

/** The 7 launcher icons (activity-alias per icon). */
enum class AppIcon(val alias: String) {
    GLASS_WHITE(".MainActivity"), NEON(".IconNeon"), BUBBLE(".IconBubble"), MATERIAL(".IconMaterial"),
    GLASS_BLACK(".IconGlassBlack"), SUNSET(".IconSunset"), DOT_MATRIX(".IconDotMatrix"),
}

/** Wallpaper selection: one of the bundled generated wallpapers or the user's own picture. */
const val WALLPAPER_CUSTOM = -1
/** Index of the bundled iOS 27 warm brown backdrop (see ui/theme/Wallpapers.kt): the default call background. */
const val WALLPAPER_IOS27 = 6

data class SettingsState(
    /** 1.0.1: English is the default UI language (Persian, RTL + Jalali, stays in the picker). */
    val lang: Lang = LangDefaults.DEFAULT_LANG,
    /** True when the user picked a language (stored `lang` key, from the in-app picker or Android's per-app language). */
    val langExplicit: Boolean = false,
    /** 1.0.1: the one-time "old forced fa per-app locale" clean-up has run (see [LangDefaults.bootstrap]). */
    val langDefaultMigrated: Boolean = false,
    val theme: ThemeMode = ThemeMode.LIGHT,
    val style: UiStyle = UiStyle.GLASS,
    val accent: Int = 0,
    val surface: Surface = Surface.MATTE,
    val frost: Float = 0.55f,
    val fontSize: FontSize = FontSize.MEDIUM,
    val customFont: String? = null,
    val pageAnimations: Boolean = true,
    /** The user's calendar choice; null = never chosen → follows the language (Jalali for Persian, Gregorian otherwise). */
    val jalaliPref: Boolean? = null,
    val showCallerInfo: Boolean = true,
    /** 1.4.0: off by default: Recents and Contacts open with the round search button of the floating
     * row; turning this on keeps the search field open under that row on both tabs. */
    val showSearchBar: Boolean = false,
    val showNumbers: Boolean = true,
    val keypadSkin: KeypadSkin = KeypadSkin.IOS,
    val keypadVibration: Boolean = true,
    val keypadTone: Boolean = true,
    val callBg: CallBg = CallBg.WALLPAPER,
    val wallpaper: Int = WALLPAPER_IOS27,
    val customWallpaper: String? = null,
    val callBlur: Float = 0.35f,
    val callButtons: List<CallButton> = DEFAULT_CALL_BUTTONS,
    val buttonShape: ButtonShape = ButtonShape.ROUND,
    val buttonFill: ButtonFill = ButtonFill.GLASS,
    val inCallStyle: InCallButtonStyle = InCallButtonStyle.IOS27,
    /** 2.0.3: Recents / Contacts / Favorites background. */
    val listBg: ListBg = ListBg.DEFAULT,
    /** 2.0.3: dial-pad key size, 0.8..1.3 (clamped to what fits the screen). */
    val keypadScale: Float = 1f,
    /** 2.0.3: dial-pad digit typeface. */
    val keypadFont: KeypadFont = KeypadFont.AUTO,
    val incomingStyle: IncomingStyle = IncomingStyle.FULL_SCREEN,
    val answerStyle: AnswerStyle = AnswerStyle.IOS,
    val flashAlert: Boolean = false,
    val navTabs: List<Tab> = Tab.entries.toList(),
    /** Tab the app opens on (Settings > Bottom bar > Default tab). */
    val defaultTab: Tab = Tab.RECENTS,
    val tapAction: TapAction = TapAction.CALL,
    val swipeLeft: SwipeAction = SwipeAction.SMS,
    val swipeRight: SwipeAction = SwipeAction.CALL,
    val appIcon: AppIcon = AppIcon.GLASS_WHITE,
    val onboarded: Boolean = false,
    /** 1.3.0: the one-time battery / autostart tip (Huawei, Realme and other OEM task killers) was shown. */
    val backgroundTipShown: Boolean = false,
    /** 1.3.4: call recording (off by default); shows the Record button on the call screen. */
    val recordCalls: Boolean = false,
    /** 1.3.4: start recording automatically when a call connects (only with [recordCalls]). */
    val autoRecord: Boolean = false,
    /** 1.3.4: folder picked with ACTION_OPEN_DOCUMENT_TREE (persisted permission); null = default "Neon Dialer". */
    val recordingTreeUri: String? = null,
    /** 1.3.4: the one-time "recording may need consent" notice was confirmed. */
    val recordingNoticeShown: Boolean = false,
    /** 1.3.5: live backdrop blur of the glass surfaces (Auto = phone policy, Off = tint only). */
    val glassBlur: GlassBlur = GlassBlur.AUTO,
    /** 1.5.0: label unknown / private numbers in Recents and allow filtering them out. */
    val filterUnknown: Boolean = false,
    /** 1.5.0: hide unknown / private numbers from the Recents list (display-only; never blocks). */
    val hideUnknown: Boolean = false,
    /** 1.5.0: speed dial, digit '2'..'9' -> the assigned contact (id, name, number). */
    val speedDial: Map<Char, SpeedDialEntry> = emptyMap(),
) {
    val strings: Strings get() = Strings.of(lang)

    /** Calendar actually used for dates. */
    val jalali: Boolean get() = LangDefaults.jalaliFor(lang, jalaliPref)

    companion object {
        val DEFAULT_CALL_BUTTONS = listOf(
            CallButton.MUTE, CallButton.KEYPAD, CallButton.AUDIO, CallButton.HOLD, CallButton.ADD_CALL, CallButton.MERGE,
        )
        const val MAX_CALL_BUTTONS = 6
        const val KEYPAD_SCALE_MIN = 0.8f
        const val KEYPAD_SCALE_MAX = 1.3f
    }
}

private val Context.store: DataStore<Preferences> by preferencesDataStore(
    name = "neon_settings_v2",
    // A torn write (process killed mid-save, common on aggressive OEM task killers) must never
    // brick the app: start again from defaults instead of throwing CorruptionException forever.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    // v1 kept its settings in SharedPreferences("neon_settings"): migrate them once.
    produceMigrations = { ctx -> listOf(SharedPreferencesMigration(ctx, "neon_settings")) },
)

/** DataStore-backed settings, mirrored into a StateFlow for synchronous reads (notifications, services). */
class AppSettings private constructor(context: Context) {
    private val ds = context.applicationContext.store
    // Settings I/O must never take the process down (an uncaught exception here used to crash
    // whatever screen was showing, e.g. the in-call screen): log and keep the in-memory state.
    private val errors = CoroutineExceptionHandler { _, e -> Log.w("NeonSettings", "settings I/O failed", e) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + errors)
    private val safeData = ds.data.catch { e -> Log.w("NeonSettings", "settings read failed", e); emit(emptyPreferences()) }

    /** True once the stored settings were read (not just the defaults after a timed-out first read). */
    @Volatile private var loaded = false
    @Volatile private var retried = false

    private fun readBlocking(timeoutMs: Long): SettingsState? =
        runCatching { runBlocking { withTimeoutOrNull(timeoutMs) { parse(safeData.first()) } } }.getOrNull()

    // The first read blocks once (tiny file) so the very first frame already has the right theme.
    private val _state = MutableStateFlow(readBlocking(2_000)?.also { loaded = true } ?: SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        syncBlur(_state.value)
        scope.launch { safeData.collect { publish(parse(it)); loaded = true } }
    }

    private fun publish(s: SettingsState) {
        _state.value = s
        syncBlur(s)
    }

    /** 1.3.5: BlurPolicy reads the Glass blur setting from here (snapshot state: open screens update at once). */
    private fun syncBlur(s: SettingsState) {
        runCatching { com.neondialer.app.compat.BlurPolicy.mode = s.glassBlur }
    }

    /**
     * The stored settings for decisions made outside the UI (incoming call: full screen or banner).
     * When the process was cold-started by Telecom and the first read timed out, [state] still holds
     * the defaults: read the file once more, synchronously, instead of acting on them.
     */
    fun current(): SettingsState {
        if (!loaded && !retried) {
            retried = true
            readBlocking(1_500)?.let { fresh -> loaded = true; publish(fresh) }
        }
        return _state.value
    }

    private fun update(block: MutablePreferences.() -> Unit) {
        scope.launch { ds.edit { it.block() } }
    }

    private inline fun <reified E : Enum<E>> Preferences.enum(key: String, default: E): E =
        this[stringPreferencesKey(key)]?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: default

    private inline fun <reified E : Enum<E>> Preferences.enumList(key: String, default: List<E>): List<E> {
        val raw = this[stringPreferencesKey(key)] ?: return default
        return raw.split(',').mapNotNull { v -> enumValues<E>().firstOrNull { it.name == v } }.distinct()
    }

    private fun parse(p: Preferences): SettingsState {
        val d = SettingsState()
        val nav = p.enumList(K_NAV, d.navTabs).takeIf { it.size >= 2 } ?: d.navTabs
        return SettingsState(
            lang = Lang.fromTag(p[stringPreferencesKey(K_LANG)]) ?: p.enum(K_LANG, d.lang),
            langExplicit = p[stringPreferencesKey(K_LANG)]?.let { Lang.fromTag(it) ?: enumValues<Lang>().firstOrNull { l -> l.name == it } } != null,
            langDefaultMigrated = p[booleanPreferencesKey(K_LANG_DEFAULT_V101)] ?: false,
            theme = p.enum(K_THEME, d.theme),
            style = p.enum(K_STYLE, d.style),
            accent = p[intPreferencesKey(K_ACCENT)] ?: d.accent,
            surface = p.enum(K_SURFACE, d.surface),
            frost = p[floatPreferencesKey(K_FROST)] ?: d.frost,
            fontSize = p.enum(K_FONT_SIZE, d.fontSize),
            customFont = p[stringPreferencesKey(K_FONT)],
            pageAnimations = p[booleanPreferencesKey(K_ANIM)] ?: d.pageAnimations,
            jalaliPref = p[booleanPreferencesKey(K_JALALI)],
            showCallerInfo = p[booleanPreferencesKey(K_CALLER_INFO)] ?: d.showCallerInfo,
            showSearchBar = p[booleanPreferencesKey(K_SEARCH)] ?: d.showSearchBar,
            showNumbers = p[booleanPreferencesKey(K_NUMBERS)] ?: d.showNumbers,
            keypadSkin = p.enum(K_SKIN, d.keypadSkin),
            keypadVibration = p[booleanPreferencesKey(K_VIB)] ?: d.keypadVibration,
            keypadTone = p[booleanPreferencesKey(K_TONE)] ?: d.keypadTone,
            callBg = p.enum(K_CALL_BG, d.callBg),
            wallpaper = p[intPreferencesKey(K_WALLPAPER)] ?: d.wallpaper,
            customWallpaper = p[stringPreferencesKey(K_CUSTOM_WALLPAPER)],
            callBlur = p[floatPreferencesKey(K_CALL_BLUR)] ?: d.callBlur,
            callButtons = p.enumList(K_BUTTONS, d.callButtons).take(SettingsState.MAX_CALL_BUTTONS),
            buttonShape = p.enum(K_BTN_SHAPE, d.buttonShape),
            buttonFill = p.enum(K_BTN_FILL, d.buttonFill),
            inCallStyle = p.enum(K_INCALL_STYLE, d.inCallStyle),
            listBg = p.enum(K_LIST_BG, d.listBg),
            keypadScale = (p[floatPreferencesKey(K_KEYPAD_SCALE)] ?: d.keypadScale)
                .takeIf { !it.isNaN() }?.coerceIn(SettingsState.KEYPAD_SCALE_MIN, SettingsState.KEYPAD_SCALE_MAX) ?: d.keypadScale,
            keypadFont = p.enum(K_KEYPAD_FONT, d.keypadFont),
            incomingStyle = p.enum(K_INCOMING, d.incomingStyle),
            answerStyle = p.enum(K_ANSWER, d.answerStyle),
            flashAlert = p[booleanPreferencesKey(K_FLASH)] ?: d.flashAlert,
            navTabs = nav,
            defaultTab = p.enum(K_DEFAULT_TAB, d.defaultTab),
            tapAction = p.enum(K_TAP, d.tapAction),
            swipeLeft = GestureMapping.parse(p[stringPreferencesKey(K_SWIPE_L)], d.swipeLeft),
            swipeRight = GestureMapping.parse(p[stringPreferencesKey(K_SWIPE_R)], d.swipeRight),
            appIcon = p.enum(K_ICON, d.appIcon),
            onboarded = p[booleanPreferencesKey(K_ONBOARDED)] ?: d.onboarded,
            backgroundTipShown = p[booleanPreferencesKey(K_BG_TIP)] ?: d.backgroundTipShown,
            recordCalls = p[booleanPreferencesKey(K_REC)] ?: d.recordCalls,
            autoRecord = p[booleanPreferencesKey(K_REC_AUTO)] ?: d.autoRecord,
            recordingTreeUri = p[stringPreferencesKey(K_REC_TREE)],
            recordingNoticeShown = p[booleanPreferencesKey(K_REC_NOTICE)] ?: d.recordingNoticeShown,
            glassBlur = p.enum(K_GLASS_BLUR, d.glassBlur),
            filterUnknown = p[booleanPreferencesKey(K_FILTER_UNKNOWN)] ?: d.filterUnknown,
            hideUnknown = p[booleanPreferencesKey(K_HIDE_UNKNOWN)] ?: d.hideUnknown,
            speedDial = SpeedDialJson.decode(p[stringPreferencesKey(K_SPEED_DIAL)]),
        )
    }

    private fun MutablePreferences.str(k: String, v: String?) {
        if (v == null) remove(stringPreferencesKey(k)) else this[stringPreferencesKey(k)] = v
    }

    // Optimistic local update so the UI reacts in the same frame, then persist.
    private fun set(local: (SettingsState) -> SettingsState, persist: MutablePreferences.() -> Unit) {
        publish(local(_state.value))
        update(persist)
    }

    fun setLang(l: Lang) = set({ it.copy(lang = l, langExplicit = true) }) { str(K_LANG, l.tag) }
    fun setLangDefaultMigrated() {
        if (_state.value.langDefaultMigrated) return
        set({ it.copy(langDefaultMigrated = true) }) { this[booleanPreferencesKey(K_LANG_DEFAULT_V101)] = true }
    }
    fun setTheme(t: ThemeMode) = set({ it.copy(theme = t) }) { str(K_THEME, t.name) }
    fun setStyle(s: UiStyle) = set({ it.copy(style = s, accent = 0) }) { str(K_STYLE, s.name); this[intPreferencesKey(K_ACCENT)] = 0 }
    fun setAccent(i: Int) = set({ it.copy(accent = i) }) { this[intPreferencesKey(K_ACCENT)] = i }
    fun setSurface(s: Surface) = set({ it.copy(surface = s) }) { str(K_SURFACE, s.name) }
    fun setFrost(f: Float) = set({ it.copy(frost = f) }) { this[floatPreferencesKey(K_FROST)] = f }
    fun setFontSize(f: FontSize) = set({ it.copy(fontSize = f) }) { str(K_FONT_SIZE, f.name) }
    fun setCustomFont(path: String?) = set({ it.copy(customFont = path) }) { str(K_FONT, path) }
    fun setPageAnimations(v: Boolean) = set({ it.copy(pageAnimations = v) }) { this[booleanPreferencesKey(K_ANIM)] = v }
    fun setJalali(v: Boolean) = set({ it.copy(jalaliPref = v) }) { this[booleanPreferencesKey(K_JALALI)] = v }
    fun setShowCallerInfo(v: Boolean) = set({ it.copy(showCallerInfo = v) }) { this[booleanPreferencesKey(K_CALLER_INFO)] = v }
    fun setShowSearchBar(v: Boolean) = set({ it.copy(showSearchBar = v) }) { this[booleanPreferencesKey(K_SEARCH)] = v }
    fun setShowNumbers(v: Boolean) = set({ it.copy(showNumbers = v) }) { this[booleanPreferencesKey(K_NUMBERS)] = v }
    fun setKeypadSkin(s: KeypadSkin) = set({ it.copy(keypadSkin = s) }) { str(K_SKIN, s.name) }
    fun setKeypadVibration(v: Boolean) = set({ it.copy(keypadVibration = v) }) { this[booleanPreferencesKey(K_VIB)] = v }
    fun setKeypadTone(v: Boolean) = set({ it.copy(keypadTone = v) }) { this[booleanPreferencesKey(K_TONE)] = v }
    fun setCallBg(b: CallBg) = set({ it.copy(callBg = b) }) { str(K_CALL_BG, b.name) }
    fun setWallpaper(i: Int) = set({ it.copy(wallpaper = i) }) { this[intPreferencesKey(K_WALLPAPER)] = i }
    fun setCustomWallpaper(path: String?) = set({ it.copy(customWallpaper = path, wallpaper = if (path != null) WALLPAPER_CUSTOM else 0) }) {
        str(K_CUSTOM_WALLPAPER, path); this[intPreferencesKey(K_WALLPAPER)] = if (path != null) WALLPAPER_CUSTOM else 0
    }
    /** Uses a freshly imported photo as the call background in ONE write (no half-applied state). */
    fun useCustomWallpaper(path: String) = set({ it.copy(customWallpaper = path, wallpaper = WALLPAPER_CUSTOM, callBg = CallBg.WALLPAPER) }) {
        str(K_CUSTOM_WALLPAPER, path); this[intPreferencesKey(K_WALLPAPER)] = WALLPAPER_CUSTOM; str(K_CALL_BG, CallBg.WALLPAPER.name)
    }
    fun setCallBlur(f: Float) = set({ it.copy(callBlur = f) }) { this[floatPreferencesKey(K_CALL_BLUR)] = f }
    fun setCallButtons(l: List<CallButton>) = set({ it.copy(callButtons = l) }) { str(K_BUTTONS, l.joinToString(",") { b -> b.name }) }
    fun setButtonShape(s: ButtonShape) = set({ it.copy(buttonShape = s) }) { str(K_BTN_SHAPE, s.name) }
    fun setButtonFill(f: ButtonFill) = set({ it.copy(buttonFill = f) }) { str(K_BTN_FILL, f.name) }
    fun setInCallStyle(s: InCallButtonStyle) = set({ it.copy(inCallStyle = s) }) { str(K_INCALL_STYLE, s.name) }
    fun setListBg(b: ListBg) = set({ it.copy(listBg = b) }) { str(K_LIST_BG, b.name) }
    fun setKeypadScale(f: Float) {
        val v = f.coerceIn(SettingsState.KEYPAD_SCALE_MIN, SettingsState.KEYPAD_SCALE_MAX)
        set({ it.copy(keypadScale = v) }) { this[floatPreferencesKey(K_KEYPAD_SCALE)] = v }
    }
    fun setKeypadFont(f: KeypadFont) = set({ it.copy(keypadFont = f) }) { str(K_KEYPAD_FONT, f.name) }
    fun setDefaultTab(t: Tab) = set({ it.copy(defaultTab = t) }) { str(K_DEFAULT_TAB, t.name) }
    fun setIncomingStyle(s: IncomingStyle) = set({ it.copy(incomingStyle = s) }) { str(K_INCOMING, s.name) }
    fun setAnswerStyle(s: AnswerStyle) = set({ it.copy(answerStyle = s) }) { str(K_ANSWER, s.name) }
    fun setFlashAlert(v: Boolean) = set({ it.copy(flashAlert = v) }) { this[booleanPreferencesKey(K_FLASH)] = v }
    fun setNavTabs(l: List<Tab>) {
        if (l.size < 2) return
        set({ it.copy(navTabs = l) }) { str(K_NAV, l.joinToString(",") { t -> t.name }) }
    }
    fun setTapAction(a: TapAction) = set({ it.copy(tapAction = a) }) { str(K_TAP, a.name) }
    fun setSwipeLeft(a: SwipeAction) = set({ it.copy(swipeLeft = a) }) { str(K_SWIPE_L, a.name) }
    fun setSwipeRight(a: SwipeAction) = set({ it.copy(swipeRight = a) }) { str(K_SWIPE_R, a.name) }
    fun setAppIcon(i: AppIcon) = set({ it.copy(appIcon = i) }) { str(K_ICON, i.name) }
    fun setOnboarded() = set({ it.copy(onboarded = true) }) { this[booleanPreferencesKey(K_ONBOARDED)] = true }
    fun setRecordCalls(v: Boolean) = set({ it.copy(recordCalls = v) }) { this[booleanPreferencesKey(K_REC)] = v }
    fun setAutoRecord(v: Boolean) = set({ it.copy(autoRecord = v) }) { this[booleanPreferencesKey(K_REC_AUTO)] = v }
    fun setRecordingTreeUri(uri: String?) = set({ it.copy(recordingTreeUri = uri) }) { str(K_REC_TREE, uri) }
    fun setRecordingNoticeShown() = set({ it.copy(recordingNoticeShown = true) }) { this[booleanPreferencesKey(K_REC_NOTICE)] = true }
    fun setGlassBlur(m: GlassBlur) = set({ it.copy(glassBlur = m) }) { str(K_GLASS_BLUR, m.name) }
    fun setBackgroundTipShown() = set({ it.copy(backgroundTipShown = true) }) { this[booleanPreferencesKey(K_BG_TIP)] = true }
    fun setFilterUnknown(v: Boolean) = set({ it.copy(filterUnknown = v) }) { this[booleanPreferencesKey(K_FILTER_UNKNOWN)] = v }
    fun setHideUnknown(v: Boolean) = set({ it.copy(hideUnknown = v) }) { this[booleanPreferencesKey(K_HIDE_UNKNOWN)] = v }
    fun setSpeedDial(map: Map<Char, SpeedDialEntry>) = set({ it.copy(speedDial = map) }) { str(K_SPEED_DIAL, SpeedDialJson.encode(map)) }

    companion object {
        // v1 keys (migrated from SharedPreferences): lang, theme, keypad_vibration, keypad_tone, onboarded
        private const val K_LANG = "lang"
        private const val K_THEME = "theme"
        private const val K_VIB = "keypad_vibration"
        private const val K_TONE = "keypad_tone"
        private const val K_ONBOARDED = "onboarded"
        private const val K_BG_TIP = "background_tip_shown"
        private const val K_STYLE = "ui_style"
        private const val K_ACCENT = "accent"
        private const val K_SURFACE = "surface"
        private const val K_FROST = "frost"
        private const val K_FONT_SIZE = "font_size"
        private const val K_FONT = "custom_font"
        private const val K_ANIM = "page_animations"
        private const val K_JALALI = "jalali"
        private const val K_LANG_DEFAULT_V101 = "lang_default_en_v101"
        private const val K_CALLER_INFO = "show_caller_info"
        private const val K_SEARCH = "show_search"
        private const val K_NUMBERS = "show_numbers"
        private const val K_SKIN = "keypad_skin"
        private const val K_CALL_BG = "call_bg"
        private const val K_WALLPAPER = "wallpaper"
        private const val K_CUSTOM_WALLPAPER = "custom_wallpaper"
        private const val K_CALL_BLUR = "call_blur"
        private const val K_BUTTONS = "call_buttons"
        private const val K_BTN_SHAPE = "button_shape"
        private const val K_BTN_FILL = "button_fill"
        private const val K_INCOMING = "incoming_style"
        private const val K_ANSWER = "answer_style"
        private const val K_FLASH = "flash_alert"
        private const val K_NAV = "nav_tabs"
        private const val K_TAP = "tap_action"
        private const val K_SWIPE_L = "swipe_left"
        private const val K_SWIPE_R = "swipe_right"
        private const val K_ICON = "app_icon"
        private const val K_INCALL_STYLE = "incall_button_style"
        private const val K_DEFAULT_TAB = "default_tab"
        private const val K_LIST_BG = "list_background"
        private const val K_KEYPAD_SCALE = "keypad_scale"
        private const val K_KEYPAD_FONT = "keypad_font"
        private const val K_REC = "record_calls"
        private const val K_REC_AUTO = "record_auto"
        private const val K_REC_TREE = "record_tree_uri"
        private const val K_REC_NOTICE = "record_notice_shown"
        private const val K_GLASS_BLUR = "glass_blur"
        private const val K_FILTER_UNKNOWN = "filter_unknown"
        private const val K_HIDE_UNKNOWN = "hide_unknown"
        private const val K_SPEED_DIAL = "speed_dial"

        @Volatile private var instance: AppSettings? = null
        fun get(context: Context): AppSettings =
            instance ?: synchronized(this) { instance ?: AppSettings(context).also { instance = it } }
    }
}
