package com.neondialer.app.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import com.neondialer.app.ui.components.GlassDialog
import com.neondialer.app.ui.components.DialogButtons
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.neondialer.app.BuildConfig
import com.neondialer.app.R
import com.neondialer.app.data.AnswerStyle
import com.neondialer.app.data.AppIcon
import com.neondialer.app.data.ButtonShape
import com.neondialer.app.data.CallBg
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.data.CallButton
import com.neondialer.app.data.FontSize
import com.neondialer.app.data.GlassBlur
import com.neondialer.app.data.IncomingStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.neondialer.app.compat.IncomingPermissions
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.data.KeypadFont
import com.neondialer.app.data.ListBg
import com.neondialer.app.compat.glassSource
import androidx.compose.ui.layout.onSizeChanged
import com.neondialer.app.ui.theme.glassTopBar
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.graphics.SolidColor
import kotlin.math.roundToInt
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Surface
import com.neondialer.app.data.Tab
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.UiStyle
import com.neondialer.app.data.WALLPAPER_CUSTOM
import com.neondialer.app.i18n.Lang
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.i18n.Strings
import com.neondialer.app.logic.SwipeAction
import com.neondialer.app.logic.TapAction
import com.neondialer.app.ui.components.GlassIconButton
import com.neondialer.app.ui.components.GlassPillButton
import com.neondialer.app.ui.components.swipeColor
import com.neondialer.app.ui.components.swipeIcon
import com.neondialer.app.ui.components.swipeLabel
import com.neondialer.app.ui.incall.AnswerPreviewCard
import com.neondialer.app.ui.incall.GlassRefract
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.Palettes
import com.neondialer.app.ui.theme.SquircleShape
import com.neondialer.app.ui.theme.WallpaperCanvas
import com.neondialer.app.ui.theme.Wallpapers
import com.neondialer.app.ui.theme.badgeShape
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.ui.theme.onTint
import java.util.Calendar
import java.util.TimeZone

const val GITHUB_URL = "https://github.com/saeedBzdev"
const val TELEGRAM_URL = "https://t.me/saeedbzdev"

/** Brand names of the gesture / keypad looks (not translated). */
fun skinName(k: KeypadSkin, s: Strings) = when (k) {
    KeypadSkin.IOS -> "iOS"
    KeypadSkin.PIXEL -> "Pixel"
    KeypadSkin.HUAWEI -> "Huawei"
    KeypadSkin.NOTHING -> "Nothing"
    KeypadSkin.CLASSIC -> s.skinClassic
    KeypadSkin.PREMIUM_GLASS -> s.lbPremiumGlass
}

fun answerName(a: AnswerStyle) = when (a) {
    AnswerStyle.IOS -> "iOS"
    AnswerStyle.PIXEL -> "Pixel"
    AnswerStyle.HUAWEI -> "Huawei"
    AnswerStyle.ASUS -> "ASUS"
    AnswerStyle.HONOR -> "Honor"
    AnswerStyle.NOTHING -> "Nothing"
    AnswerStyle.COLOROS -> "ColorOS"
}

fun iconPreview(i: AppIcon): Int = when (i) {
    AppIcon.GLASS_WHITE -> R.mipmap.icon_bg_1
    AppIcon.NEON -> R.mipmap.icon_bg_2
    AppIcon.BUBBLE -> R.mipmap.icon_bg_3
    AppIcon.MATERIAL -> R.mipmap.icon_bg_4
    AppIcon.GLASS_BLACK -> R.mipmap.icon_bg_5
    AppIcon.SUNSET -> R.mipmap.icon_bg_6
    AppIcon.DOT_MATRIX -> R.mipmap.icon_bg_7
}

fun iconName(i: AppIcon, s: Strings) = when (i) {
    AppIcon.GLASS_WHITE -> s.iconGlassWhite
    AppIcon.NEON -> s.iconNeon
    AppIcon.BUBBLE -> s.iconBubble
    AppIcon.MATERIAL -> s.iconMaterial
    AppIcon.GLASS_BLACK -> s.iconGlassBlack
    AppIcon.SUNSET -> s.iconSunset
    AppIcon.DOT_MATRIX -> s.iconDotMatrix
}

fun tabName(t: Tab, s: Strings) = when (t) {
    Tab.FAVORITES -> s.tabFavorites
    Tab.RECENTS -> s.tabRecents
    Tab.CONTACTS -> s.tabContacts
    Tab.KEYPAD -> s.tabKeypad
}

fun callButtonName(b: CallButton, s: Strings) = when (b) {
    CallButton.MUTE -> s.mute
    CallButton.KEYPAD -> s.keypad
    CallButton.AUDIO -> s.speaker
    CallButton.HOLD -> s.hold
    CallButton.ADD_CALL -> s.addCall
    CallButton.MERGE -> s.merge
    CallButton.MESSAGE -> s.message
}

/** Dispatches a settings route to its page. */
@Composable
fun SettingsRoute(route: Route, state: DialerState, settings: SettingsState, actions: DialerActions) {
    val s = LocalStrings.current
    val back = { state.pop() }
    when (route) {
        Route.SETTINGS -> SettingsPage(s.settings, back) { settingsHub(state, settings, actions) }
        Route.DISPLAY -> SettingsPage(s.settingsDisplay, back) { displayPage(settings, actions) }
        Route.KEYPAD -> SettingsPage(s.keypad, back) { keypadPage(settings, actions) }
        Route.CALLS -> SettingsPage(s.settingsCalls, back) { callsPage(settings, actions) }
        Route.GESTURES -> SettingsPage(s.settingsGestures, back) { gesturesPage(settings, actions) }
        Route.NAV -> SettingsPage(s.settingsNav, back) { navPage(settings, actions) }
        Route.LANGUAGE -> SettingsPage(s.language, back) { languagePage(settings, actions) }
        Route.APP_ICON -> SettingsPage(s.appIcon, back) { appIconPage(settings, actions) }
        Route.BLOCKED -> SettingsPage(s.blockedNumbers, back) { blockedPage(state, actions) }
        Route.ABOUT -> SettingsPage(s.about, back) { item { AboutCard(actions) } }
        Route.HOME -> {}
    }
}

/** Common page scaffold: back button, large title, scrolling list of cards. */
@Composable
fun SettingsPage(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val bg = com.neondialer.app.ui.theme.LocalSettings.current.listBg
    val titleRow = @Composable { m: Modifier ->
        Row(m.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, s.back, onBack)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (bg != ListBg.PREMIUM_GLASS) {
        // every other background: plain title row above the list (no extra backdrop blur);
        // everything here sits on the page background only -> flat glass (1.2.2)
        CompositionLocalProvider(com.neondialer.app.ui.theme.LocalFlatGlass provides true) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                titleRow(Modifier.fillMaxWidth())
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    content()
                    item { Spacer(Modifier.navigationBarsPadding()) }
                }
            }
        }
        return
    }
    // Premium Glass: its background also shows behind Settings, and the cards scroll UNDER a
    // frosted-glass top bar (back button + title) that blurs them live.
    val haze = com.neondialer.app.ui.theme.LocalHazeState.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var headerH by remember { mutableStateOf(0.dp) }
    CompositionLocalProvider(com.neondialer.app.ui.theme.LocalPremiumGlass provides true) {
        Box(Modifier.fillMaxSize()) {
            com.neondialer.app.ui.theme.ListBackground(bg, if (haze != null) Modifier.glassSource(haze, zIndex = 0.5f) else Modifier)
            CompositionLocalProvider(com.neondialer.app.ui.theme.LocalFlatGlass provides true) {
                LazyColumn(
                    Modifier.fillMaxSize().then(if (haze != null) Modifier.glassSource(haze, zIndex = 1f) else Modifier),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = headerH + 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    content()
                    item { Spacer(Modifier.navigationBarsPadding()) }
                }
            }
            titleRow(
                Modifier.fillMaxWidth().align(Alignment.TopCenter)
                    .onSizeChanged { headerH = with(density) { it.height.toDp() } }
                    .glassTopBar()
                    .statusBarsPadding(),
            )
        }
    }
}

// ================================================================= hub

private fun LazyListScope.settingsHub(state: DialerState, settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RowIcon(Icons.Rounded.PhoneAndroid)
                Column(Modifier.weight(1f)) {
                    Text(s.defaultPhoneApp, style = MaterialTheme.typography.titleMedium, color = g.text)
                    if (state.isDefault) Text(s.isDefault, style = MaterialTheme.typography.bodySmall, color = g.green)
                }
                if (state.isDefault) Icon(Icons.Rounded.CheckCircle, null, tint = g.green)
                else GlassPillButton(s.makeDefault, { actions.requestDefault() }, tint = g.accent.copy(alpha = 0.9f))
            }
        }
    }
    item {
        val s = LocalStrings.current
        Card {
            NavRow(Icons.Rounded.Palette, s.settingsDisplay, s.displaySub) { state.push(Route.DISPLAY) }
            NavRow(Icons.Rounded.Dialpad, s.keypad, s.keypadSub) { state.push(Route.KEYPAD) }
            NavRow(Icons.Rounded.Call, s.settingsCalls, s.callsSub) { state.push(Route.CALLS) }
            NavRow(Icons.Rounded.TouchApp, s.settingsGestures, s.gesturesSub) { state.push(Route.GESTURES) }
            NavRow(Icons.Rounded.ViewDay, s.settingsNav, s.navSub) { state.push(Route.NAV) }
        }
    }
    item {
        val s = LocalStrings.current
        Card {
            NavRow(Icons.Rounded.Language, s.language, settings.lang.nativeName) { state.push(Route.LANGUAGE) }
            NavRow(Icons.Rounded.Apps, s.appIcon, iconName(settings.appIcon, s)) { state.push(Route.APP_ICON) }
            NavRow(Icons.Rounded.Block, s.blockedNumbers, if (state.blocked.isEmpty()) s.noBlocked else s.digits(state.blocked.size.toString())) { state.push(Route.BLOCKED) }
            LinkRow(Icons.Rounded.Settings, s.callSettings) { actions.openCallSettings() }
            // 1.3.0: only on phones that stop background apps (Huawei, Realme, ...); reopens the tip.
            if (state.showBackgroundRow) LinkRow(Icons.Rounded.BatteryChargingFull, s.bgTipTitle) { state.backgroundTip = true }
            NavRow(Icons.Rounded.Info, s.about, "${s.version} ${s.digits(BuildConfig.VERSION_NAME)}") { state.push(Route.ABOUT) }
        }
    }
}

// ================================================================= display

private fun LazyListScope.displayPage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        Card {
            CardTitle(Icons.Rounded.Palette, s.background)
            Segmented(
                listOf(
                    s.bgWhite to (settings.theme == ThemeMode.LIGHT),
                    s.bgBlack to (settings.theme == ThemeMode.DARK),
                    s.themeSystem to (settings.theme == ThemeMode.SYSTEM),
                ),
            ) { i -> actions.setTheme(listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)[i]) }
            Spacer(Modifier.height(12.dp))
            Label(s.surface)
            Segmented(listOf(s.matte to (settings.surface == Surface.MATTE), s.frosted to (settings.surface == Surface.FROSTED))) { i ->
                actions.updateSettings { setSurface(if (i == 0) Surface.MATTE else Surface.FROSTED) }
            }
            Spacer(Modifier.height(12.dp))
            SliderRow(s.frostAmount, settings.frost) { v -> actions.updateSettings { setFrost(v) } }
            // 1.3.5: Glass blur Auto / Off (Off = the tint-only glass everywhere; applies at once).
            Spacer(Modifier.height(12.dp))
            Label(s.glassBlur)
            Segmented(
                listOf(s.glassBlurAuto to (settings.glassBlur == GlassBlur.AUTO), s.glassBlurOff to (settings.glassBlur == GlassBlur.OFF)),
            ) { i -> actions.updateSettings { setGlassBlur(if (i == 0) GlassBlur.AUTO else GlassBlur.OFF) } }
            val gl = LocalGlass.current
            val hint = if (settings.glassBlur == GlassBlur.AUTO && !com.neondialer.app.compat.BlurPolicy.deviceAllows) {
                s.glassBlurHint + " " + s.glassBlurDeviceOff
            } else s.glassBlurHint
            Text(hint, style = MaterialTheme.typography.bodySmall, color = gl.textDim, modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.FormatPaint, s.listBackground)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ListBg.entries.forEach { b ->
                    ListBgSwatch(b, listBgName(b, s), settings.listBg == b, g.dark) { actions.updateSettings { setListBg(b) } }
                }
            }
            Text(s.listBackgroundHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Apps, s.style)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(UiStyle.GLASS to s.styleGlass, UiStyle.NEON to s.styleNeon, UiStyle.EXPRESSIVE to s.styleExpressive).forEach { (st, name) ->
                    StyleTile(st, name, settings.style == st, Modifier.weight(1f)) { actions.updateSettings { setStyle(st) } }
                }
            }
            Spacer(Modifier.height(14.dp))
            Label(s.accentColor)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Palettes.of(settings.style).forEachIndexed { i, a ->
                    val c = if (g.dark) a.dark else a.light
                    val sel = settings.accent == i
                    val dynamic = settings.style == UiStyle.EXPRESSIVE && i == 0
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(
                                if (dynamic) Brush.sweepGradient(listOf(Color(0xFFE57373), Color(0xFFFFD54F), Color(0xFF81C784), Color(0xFF64B5F6), Color(0xFFBA68C8), Color(0xFFE57373)))
                                else Brush.linearGradient(listOf(c, a.second)),
                            )
                            .border(if (sel) 3.dp else 1.dp, if (sel) g.text else g.text.copy(alpha = 0.15f), CircleShape)
                            .clickable(role = Role.RadioButton) { actions.updateSettings { setAccent(i) } },
                        contentAlignment = Alignment.Center,
                    ) { if (sel) Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }
            if (settings.style == UiStyle.EXPRESSIVE && settings.accent == 0) {
                Text(s.dynamicColor, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Call, s.inCallButtonStyle)
            // 6 looks, two per row (iOS 27 default, the restored 2.0.1 classic glass panel, HarmonyOS, Nothing, Premium Glass, ColorOS 17)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InCallButtonStyle.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { st ->
                            InCallStyleTile(st, settings.inCallStyle == st, Modifier.weight(1f)) { actions.updateSettings { setInCallStyle(st) } }
                        }
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Text(s.inCallButtonStyleHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.FontDownload, s.fontSize)
            Segmented(
                listOf(s.small to (settings.fontSize == FontSize.SMALL), s.medium to (settings.fontSize == FontSize.MEDIUM), s.large to (settings.fontSize == FontSize.LARGE)),
            ) { i -> actions.updateSettings { setFontSize(FontSize.entries[i]) } }
            Spacer(Modifier.height(12.dp))
            Label(s.customFont)
            Text(
                settings.customFont?.substringAfterLast('/')?.substringAfter('_') ?: "${s.defaultFont} (Vazirmatn)",
                style = MaterialTheme.typography.bodyMedium, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPillButton(s.importFont, { actions.importFont() }, Modifier.weight(1f), tint = g.accent.copy(alpha = 0.9f))
                if (settings.customFont != null) GlassPillButton(s.resetFont, { actions.resetFont() })
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.CalendarMonth, s.calendar)
            Segmented(listOf(s.jalali to settings.jalali, s.gregorian to !settings.jalali)) { i -> actions.updateSettings { setJalali(i == 0) } }
            val sample = remember { Calendar.getInstance(TimeZone.getDefault()).timeInMillis }
            Text(
                DateText.full(sample, s, settings.jalali), style = MaterialTheme.typography.bodyMedium, color = g.textDim,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
            Spacer(Modifier.height(6.dp))
            ToggleRow(Icons.Rounded.Animation, s.pageAnimations, settings.pageAnimations) { v -> actions.updateSettings { setPageAnimations(v) } }
        }
    }
    item {
        val s = LocalStrings.current
        Card {
            CardTitle(Icons.Rounded.ViewDay, s.lists)
            ToggleRow(Icons.Rounded.Person, s.showCallerInfo, settings.showCallerInfo, sub = s.showCallerInfoSub) { v -> actions.updateSettings { setShowCallerInfo(v) } }
            ToggleRow(Icons.Rounded.Search, s.showSearchBar, settings.showSearchBar) { v -> actions.updateSettings { setShowSearchBar(v) } }
            ToggleRow(Icons.Rounded.Dialpad, s.showNumbers, settings.showNumbers) { v -> actions.updateSettings { setShowNumbers(v) } }
        }
    }
}

@Composable
private fun StyleTile(style: UiStyle, name: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val g = LocalGlass.current
    val bg = when (style) {
        UiStyle.GLASS -> Brush.linearGradient(listOf(Color(0xFFF4F7FF), Color(0xFFDDE6FF)))
        UiStyle.NEON -> Brush.linearGradient(listOf(Color(0xFF0B1030), Color(0xFF3A0F55)))
        UiStyle.EXPRESSIVE -> Brush.linearGradient(listOf(Color(0xFFE3F0D6), Color(0xFFB8D8A0)))
    }
    Column(
        modifier.clip(RoundedCornerShape(20.dp))
            .border(if (selected) 2.5.dp else 1.dp, if (selected) g.accent else g.text.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .clickable(role = Role.RadioButton, onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
            when (style) {
                UiStyle.GLASS -> Box(Modifier.size(48.dp, 22.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.85f)).border(1.dp, Color.White, RoundedCornerShape(50)))
                UiStyle.NEON -> Box(Modifier.size(34.dp).clip(CircleShape).border(2.dp, Brush.linearGradient(listOf(Color(0xFF52E5FF), Color(0xFFFF4FD8))), CircleShape))
                UiStyle.EXPRESSIVE -> Box(Modifier.size(36.dp).clip(SquircleShape).background(Color(0xFF3D6A2E)))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(name, style = MaterialTheme.typography.labelMedium, color = g.text, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
    }
}

// ================================================================= keypad

private fun LazyListScope.keypadPage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Dialpad, s.keypadSkin)
            ChipRow(KeypadSkin.entries.map { skinName(it, s) to (settings.keypadSkin == it) }) { i -> actions.updateSettings { setKeypadSkin(KeypadSkin.entries[i]) } }
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(g.bgTop).padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                SkinnedKeypad(
                    settings.keypadSkin, persian = s.lang.arabicScript, turkish = s.lang == com.neondialer.app.i18n.Lang.TR, compact = true,
                    keySize = (58f * settings.keypadScale.coerceIn(0.8f, 1.12f)).dp, showBackspace = true,
                    labels = s.call to s.backspace, cb = PadCallbacks({}, {}, {}, {}, {}),
                )
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.ZoomIn, s.keypadSize)
            val presets = listOf(0.85f, 1f, 1.2f)
            val sc = settings.keypadScale
            Segmented(
                listOf(s.small to (kotlin.math.abs(sc - 0.85f) < 0.01f), s.medium to (kotlin.math.abs(sc - 1f) < 0.01f), s.large to (kotlin.math.abs(sc - 1.2f) < 0.01f)),
            ) { i -> actions.updateSettings { setKeypadScale(presets[i]) } }
            Spacer(Modifier.height(10.dp))
            var v by remember(sc) { mutableFloatStateOf(sc) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(
                    value = v, onValueChange = { v = it }, valueRange = SettingsState.KEYPAD_SCALE_MIN..SettingsState.KEYPAD_SCALE_MAX, steps = 9,
                    onValueChangeFinished = { actions.updateSettings { setKeypadScale(v) } },
                    colors = SliderDefaults.colors(thumbColor = g.accent, activeTrackColor = g.accent, inactiveTrackColor = g.text.copy(alpha = 0.12f)),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    s.digits("${(v * 100).roundToInt()}") + "٪".takeIf { s.lang.arabicScript }.orEmpty().ifEmpty { "%" },
                    style = MaterialTheme.typography.labelLarge, color = g.text, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center,
                )
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.FontDownload, s.keypadFont)
            val fonts = KeypadFont.entries.filter { it != KeypadFont.CUSTOM || settings.customFont != null }
            val current = if (settings.keypadFont == KeypadFont.CUSTOM && settings.customFont == null) KeypadFont.AUTO else settings.keypadFont
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fonts.forEach { f -> KeypadFontChip(f, keypadFontName(f, s), f == current) { actions.updateSettings { setKeypadFont(f) } } }
            }
            if (settings.customFont == null) {
                Text(s.kfCustomHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
            }
        }
    }
    item {
        val s = LocalStrings.current
        Card {
            ToggleRow(Icons.Rounded.Vibration, s.keypadVibration, settings.keypadVibration) { actions.setVibration(it) }
            ToggleRow(Icons.AutoMirrored.Rounded.VolumeUp, s.keypadTone, settings.keypadTone) { actions.setTone(it) }
        }
    }
    item { SpeedDialCard(settings, actions) }
}

/** 1.5.0: Speed dial — the 2-9 assignments made by long-pressing a keypad key; remove here. */
@Composable
private fun SpeedDialCard(settings: SettingsState, actions: DialerActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Card {
        CardTitle(Icons.Rounded.Dialpad, s.speedDial)
        Text(s.speedDialSub, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp))
        com.neondialer.app.data.SpeedDialJson.digits().forEach { d ->
            val entry = settings.speedDial[d]
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(g.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) { Text(s.digits(d.toString()), style = MaterialTheme.typography.titleMedium, color = g.accent) }
                Spacer(Modifier.width(12.dp))
                Text(
                    entry?.name ?: s.speedDialNone,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (entry != null) g.text else g.textDim,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (entry != null) {
                    Text(
                        s.delete, color = g.accent, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button, onClickLabel = s.delete) {
                                actions.updateSettings { setSpeedDial(settings.speedDial - d) }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

// ================================================================= calls

private fun LazyListScope.callsPage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Block, s.filterUnknown)
            ToggleRow(Icons.Rounded.Info, s.filterUnknown, settings.filterUnknown, sub = s.filterUnknownSub) { v ->
                actions.updateSettings { setFilterUnknown(v) }
            }
            ToggleRow(Icons.Rounded.Block, s.hideUnknown, settings.hideUnknown, sub = s.hideUnknownSub) { v ->
                actions.updateSettings { setHideUnknown(v) }
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.PhoneAndroid, s.incomingStyle)
            Segmented(listOf(s.fullScreen to (settings.incomingStyle == IncomingStyle.FULL_SCREEN), s.banner to (settings.incomingStyle == IncomingStyle.BANNER))) { i ->
                actions.updateSettings { setIncomingStyle(if (i == 0) IncomingStyle.FULL_SCREEN else IncomingStyle.BANNER) }
            }
            Text(s.bannerHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp))
            // 1.3.0: "Full screen" needs the full-screen-intent permission (Android 14+ can revoke it)
            // and, on ColorOS / MIUI / EMUI, the pop-up / overlay permission. Re-checked on resume.
            val fullScreen = settings.incomingStyle == IncomingStyle.FULL_SCREEN
            var missing by remember { mutableStateOf(actions.incomingPermissionMissing(fullScreen)) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { missing = actions.incomingPermissionMissing(fullScreen) }
            LaunchedEffect(fullScreen) { missing = actions.incomingPermissionMissing(fullScreen) }
            if (missing != IncomingPermissions.Missing.NONE) {
                FullScreenPermissionHint(
                    if (missing == IncomingPermissions.Missing.FULL_SCREEN_INTENT) s.fsHintFsi else s.fsHintOverlay,
                    s.openSettings,
                ) { actions.openIncomingPermission(missing) }
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        var status by remember { mutableStateOf<String?>(null) }
        Card {
            CardTitle(Icons.Rounded.SwipeLeft, s.answerStyle)
            ChipRow(AnswerStyle.entries.map { answerName(it) to (settings.answerStyle == it) }) { i ->
                status = null
                actions.updateSettings { setAnswerStyle(AnswerStyle.entries[i]) }
            }
            Spacer(Modifier.height(10.dp))
            Text(s.livePreview, style = MaterialTheme.typography.bodySmall, color = g.textDim)
            Spacer(Modifier.height(8.dp))
            AnswerPreviewCard(settings.answerStyle, status, onAnswer = { status = s.answered }, onDecline = { status = s.declined })
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Wallpaper, s.callBackground)
            Segmented(
                listOf(s.matte to (settings.callBg == CallBg.MATTE), s.bgPhoto to (settings.callBg == CallBg.PHOTO), s.bgWallpaper to (settings.callBg == CallBg.WALLPAPER)),
            ) { i -> actions.updateSettings { setCallBg(CallBg.entries[i]) } }
            if (settings.callBg != CallBg.MATTE) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 0 until Wallpapers.COUNT) {
                        WallpaperThumb(Wallpapers.name(i, s), settings.wallpaper == i, onClick = { actions.updateSettings { setWallpaper(i); if (settings.callBg == CallBg.MATTE) setCallBg(CallBg.WALLPAPER) } }) {
                            WallpaperCanvas(i, Modifier.fillMaxSize())
                        }
                    }
                    WallpaperThumb(s.pickFromGallery, settings.wallpaper == WALLPAPER_CUSTOM, onClick = { actions.pickWallpaper() }) {
                        val own = if (settings.customWallpaper != null) com.neondialer.app.ui.theme.rememberWallpaperFile(settings.customWallpaper, 360) else null
                        Box(Modifier.fillMaxSize().background(g.text.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                            if (own is com.neondialer.app.ui.theme.WallpaperLoad.Ready) {
                                Image(own.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Box(Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            } else {
                                Icon(Icons.Rounded.PhotoLibrary, null, tint = g.accent, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SliderRow(s.blur, settings.callBlur) { v -> actions.updateSettings { setCallBlur(v) } }
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Apps, s.callButtons)
            Text(s.callButtonsHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            Label(s.buttonShape)
            Segmented(listOf(s.round to (settings.buttonShape == ButtonShape.ROUND), s.squircle to (settings.buttonShape == ButtonShape.SQUIRCLE))) { i ->
                actions.updateSettings { setButtonShape(ButtonShape.entries[i]) }
            }
            Spacer(Modifier.height(10.dp))
            val enabled = settings.callButtons
            val all = enabled + CallButton.entries.filter { it !in enabled }
            all.forEach { b ->
                val on = b in enabled
                val idx = enabled.indexOf(b)
                OrderRow(
                    label = callButtonName(b, s), checked = on,
                    canCheck = on || enabled.size < SettingsState.MAX_CALL_BUTTONS,
                    canUp = on && idx > 0, canDown = on && idx < enabled.size - 1,
                    onCheck = { c -> actions.updateSettings { setCallButtons(if (c) enabled + b else enabled - b) } },
                    onUp = { actions.updateSettings { setCallButtons(enabled.toMutableList().apply { add(idx - 1, removeAt(idx)) }) } },
                    onDown = { actions.updateSettings { setCallButtons(enabled.toMutableList().apply { add(idx + 1, removeAt(idx)) }) } },
                    preview = {
                        Box(
                            Modifier.size(30.dp).clip(if (settings.buttonShape == ButtonShape.SQUIRCLE) SquircleShape else CircleShape)
                                .background(g.text.copy(alpha = 0.12f)),
                        )
                    },
                )
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        val hasFlash = remember { actions.hasFlash() }
        Card {
            ToggleRow(Icons.Rounded.FlashOn, s.flashAlert, settings.flashAlert && hasFlash, sub = if (hasFlash) s.flashAlertSub else s.noFlash, enabled = hasFlash) { v ->
                actions.updateSettings { setFlashAlert(v) }
            }
        }
    }
    item { RecordingCard(settings, actions) }
}

/** 1.3.4: Call recording toggle, auto-record, folder and the optional accessibility helper. */
@Composable
private fun RecordingCard(settings: SettingsState, actions: DialerActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    var notice by remember { mutableStateOf(false) }
    Card {
        ToggleRow(Icons.Rounded.FiberManualRecord, s.callRecording, settings.recordCalls, sub = s.callRecordingSub) { v ->
            if (v && !settings.recordingNoticeShown) notice = true else actions.setCallRecording(v)
        }
        if (settings.recordCalls) {
            ToggleRow(Icons.Rounded.Autorenew, s.autoRecord, settings.autoRecord, sub = s.autoRecordSub) { v ->
                actions.updateSettings { setAutoRecord(v) }
            }
            Spacer(Modifier.height(6.dp))
            // Folder: current location, choose another (any folder via the system picker) or reset.
            val folder = remember(settings.recordingTreeUri) { actions.recordingFolderLabel(settings.recordingTreeUri) }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { actions.pickRecordingFolder() }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIcon(Icons.Rounded.Folder)
                Column(Modifier.weight(1f)) {
                    Text(s.recordingFolder, style = MaterialTheme.typography.titleMedium, color = g.text)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(folder, style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (settings.recordingTreeUri == null) Text(s.defaultFolderTag, style = MaterialTheme.typography.labelSmall, color = g.accent)
                }
                Text(s.chooseFolder, style = MaterialTheme.typography.labelLarge, color = g.accent, modifier = Modifier.padding(start = 8.dp))
            }
            if (settings.recordingTreeUri != null) {
                Text(
                    s.resetFolder, style = MaterialTheme.typography.labelLarge, color = g.accent,
                    modifier = Modifier.padding(start = 44.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button) { actions.resetRecordingFolder() }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
            // Optional accessibility helper (Android 10+ concurrent-capture rules); status re-read on resume.
            var helperOn by remember { mutableStateOf(actions.recordingHelperEnabled()) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { helperOn = actions.recordingHelperEnabled() }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { actions.openAccessibilitySettings() }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RowIcon(Icons.Rounded.GraphicEq)
                Column(Modifier.weight(1f)) {
                    Text(s.improveRecording, style = MaterialTheme.typography.titleMedium, color = g.text)
                    Text(
                        if (helperOn) s.statusEnabled else s.statusDisabled,
                        style = MaterialTheme.typography.labelLarge, color = if (helperOn) g.green else g.textDim,
                    )
                    Text(s.improveRecordingSub, style = MaterialTheme.typography.bodySmall, color = g.textDim)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = g.textDim)
            }
        }
    }
    if (notice) {
        GlassDialog(onDismiss = { notice = false }, title = s.recordingNoticeTitle) {
            Text(s.recordingNoticeBody, style = MaterialTheme.typography.bodyLarge, color = g.textDim)
            DialogButtons(s.iUnderstand, {
                notice = false
                actions.updateSettings { setRecordingNoticeShown() }
                actions.setCallRecording(true)
            }, s.cancel, { notice = false })
        }
    }
}

@Composable
private fun WallpaperThumb(name: String, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val g = LocalGlass.current
    Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.width(80.dp).height(124.dp).clip(RoundedCornerShape(18.dp))
                .border(if (selected) 3.dp else 1.dp, if (selected) g.accent else g.text.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .clickable(role = Role.RadioButton, onClick = onClick),
        ) { content() }
        Text(name, style = MaterialTheme.typography.labelSmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

// ================================================================= gestures

private fun LazyListScope.gesturesPage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        Card {
            CardTitle(Icons.Rounded.TouchApp, s.tapAction)
            Segmented(listOf(s.call to (settings.tapAction == TapAction.CALL), s.openProfile to (settings.tapAction == TapAction.PROFILE))) { i ->
                actions.updateSettings { setTapAction(if (i == 0) TapAction.CALL else TapAction.PROFILE) }
            }
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.SwipeLeft, s.swipeRight)
            SwipeChoice(settings.swipeRight) { a -> actions.updateSettings { setSwipeRight(a) } }
            Spacer(Modifier.height(14.dp))
            CardTitle(Icons.Rounded.SwipeLeft, s.swipeLeft, mirrored = true)
            SwipeChoice(settings.swipeLeft) { a -> actions.updateSettings { setSwipeLeft(a) } }
            Text(s.gesturesHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp))
        }
    }
}

@Composable
private fun SwipeChoice(selected: SwipeAction, onSelect: (SwipeAction) -> Unit) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwipeAction.entries.forEach { a ->
            val sel = a == selected
            val c = if (a == SwipeAction.NONE) g.textDim else swipeColor(a, g)
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(if (sel) c else c.copy(alpha = 0.12f))
                    .clickable(role = Role.RadioButton) { onSelect(a) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(swipeIcon(a), null, tint = if (sel) Color.White else c, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (a == SwipeAction.NONE) s.actNone else swipeLabel(a, s), style = MaterialTheme.typography.labelLarge, color = if (sel) Color.White else g.text)
            }
        }
    }
}

// ================================================================= bottom bar

private fun LazyListScope.navPage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.ViewDay, s.navTabs)
            val enabled = settings.navTabs
            val all = enabled + Tab.entries.filter { it !in enabled }
            all.forEach { t ->
                val on = t in enabled
                val idx = enabled.indexOf(t)
                OrderRow(
                    label = tabName(t, s), checked = on, canCheck = !on || enabled.size > 2,
                    canUp = on && idx > 0, canDown = on && idx < enabled.size - 1,
                    onCheck = { c -> actions.updateSettings { setNavTabs(if (c) enabled + t else enabled - t) } },
                    onUp = { actions.updateSettings { setNavTabs(enabled.toMutableList().apply { add(idx - 1, removeAt(idx)) }) } },
                    onDown = { actions.updateSettings { setNavTabs(enabled.toMutableList().apply { add(idx + 1, removeAt(idx)) }) } },
                    preview = { Icon(tabIcon(t), null, tint = g.accent, modifier = Modifier.size(24.dp)) },
                )
            }
            Text(s.navMin, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
        }
    }
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            CardTitle(Icons.Rounded.Home, s.defaultTab)
            val tabs = settings.navTabs
            val current = settings.defaultTab.takeIf { it in tabs } ?: tabs.firstOrNull() ?: Tab.RECENTS
            ChipRow(tabs.map { tabName(it, s) to (it == current) }) { i -> actions.updateSettings { tabs.getOrNull(i)?.let { t -> setDefaultTab(t) } } }
            Text(s.defaultTabHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        }
    }
    item {
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            LiquidDock(settings.navTabs, settings.navTabs.firstOrNull() ?: Tab.RECENTS, 0, {})
        }
    }
}

// ================================================================= language

private fun LazyListScope.languagePage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            Lang.entries.forEach { l ->
                val sel = l == settings.lang
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.RadioButton) { actions.setLang(l) }
                        .padding(horizontal = 8.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides if (l.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Text(l.nativeName, style = MaterialTheme.typography.titleMedium, color = if (sel) g.accent else g.text)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(l.tag, style = MaterialTheme.typography.labelMedium, color = g.textDim)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        if (sel) Icon(Icons.Rounded.CheckCircle, null, tint = g.accent)
                    }
                }
            }
            Text(s.languageHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp))
        }
    }
}

// ================================================================= app icon

private fun LazyListScope.appIconPage(settings: SettingsState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                AppIcon.entries.forEach { ic ->
                    val sel = settings.appIcon == ic
                    Column(
                        Modifier.width(96.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.RadioButton) { actions.setAppIcon(ic) }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(76.dp).border(if (sel) 3.dp else 0.dp, if (sel) g.accent else Color.Transparent, RoundedCornerShape(24.dp)).padding(5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painterResource(iconPreview(ic)), iconName(ic, s), contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(19.dp)).graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
                            )
                        }
                        Text(iconName(ic, s), style = MaterialTheme.typography.labelMedium, color = if (sel) g.accent else g.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Text(s.appIconHint, style = MaterialTheme.typography.bodySmall, color = g.textDim, modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp))
        }
    }
}

// ================================================================= blocked

private fun LazyListScope.blockedPage(state: DialerState, actions: DialerActions) {
    item {
        val s = LocalStrings.current
        val g = LocalGlass.current
        Card {
            if (state.blocked.isEmpty()) {
                Text(s.noBlocked, style = MaterialTheme.typography.bodyMedium, color = g.textDim, modifier = Modifier.padding(8.dp))
            }
            state.blocked.forEach { n ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    RowIcon(Icons.Rounded.Block)
                    NumberText(n, MaterialTheme.typography.bodyLarge, g.text, Modifier.weight(1f))
                    Text(
                        s.unblockNumber, color = g.accent, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(RoundedCornerShape(50)).clickable { actions.unblock(n) }.padding(8.dp),
                    )
                }
            }
        }
    }
}

// ================================================================= building blocks

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    val g = LocalGlass.current
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(g.cardCorner)).padding(16.dp), content = content)
}

@Composable
private fun RowIcon(icon: ImageVector) {
    val g = LocalGlass.current
    Box(Modifier.size(32.dp).background(g.accent.copy(alpha = 0.16f), badgeShape()), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = g.accent, modifier = Modifier.size(18.dp))
    }
    Spacer(Modifier.width(12.dp))
}

@Composable
private fun CardTitle(icon: ImageVector, text: String, mirrored: Boolean = false) {
    val g = LocalGlass.current
    Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.graphicsLayer { if (mirrored) scaleX = -1f }) { RowIcon(icon) }
        Text(text, style = MaterialTheme.typography.titleMedium, color = g.text)
    }
}

@Composable
private fun Label(text: String) {
    val g = LocalGlass.current
    Text(text, style = MaterialTheme.typography.labelLarge, color = g.textDim, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
}

@Composable
private fun NavRow(icon: ImageVector, text: String, sub: String?, onClick: () -> Unit) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = g.textDim)
    }
}

@Composable
private fun ToggleRow(icon: ImageVector, text: String, checked: Boolean, sub: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = g.text)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = g.textDim)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = g.green, checkedThumbColor = Color.White, checkedBorderColor = Color.Transparent,
                uncheckedTrackColor = g.text.copy(alpha = 0.12f), uncheckedBorderColor = Color.Transparent, uncheckedThumbColor = Color.White,
            ),
        )
    }
}

@Composable
private fun LinkRow(icon: ImageVector, text: String, sub: String? = null, onClick: () -> Unit) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = g.text)
            sub?.let {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = g.textDim, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ActionRow(icon: ImageVector, text: String, sub: String?, onClick: () -> Unit) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = g.text)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ContentCopy, null, tint = g.textDim, modifier = Modifier.size(18.dp))
    }
}

/** Mini preview of an in-call button look (three buttons + end call on a dark backdrop). */
@Composable
private fun InCallStyleTile(style: InCallButtonStyle, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val g = LocalGlass.current
    Column(
        modifier.clip(RoundedCornerShape(20.dp))
            .border(if (selected) 2.5.dp else 1.dp, if (selected) g.accent else g.text.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .clickable(role = Role.RadioButton, onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.35f).clip(RoundedCornerShape(14.dp))
                .background(
                    // iOS 27 sits on its own warm brown-to-slate backdrop (the call wallpaper), the
                    // other looks keep the dark blue placeholder.
                    if (style == InCallButtonStyle.IOS27) Brush.verticalGradient(listOf(Color(0xFF634422), Color(0xFF564334), Color(0xFF3A313C)))
                    else Brush.linearGradient(listOf(Color(0xFF243B6B), Color(0xFF3B1F5E), Color(0xFF0E1222))),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val grid = @Composable {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(2) { r ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(3) { i -> MiniCallButton(style, selected = r == 0 && i == 0) }
                            }
                        }
                    }
                }
                if (style == InCallButtonStyle.IOS27) {
                    // iOS 27: two rows of three, the flat red End in the middle of the second row -
                    // no separate End disc underneath (like the real in-call grid).
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) { i -> MiniCallButton(style, selected = i == 0) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniCallButton(style, selected = false)
                            MiniEndButton(style)
                            MiniCallButton(style, selected = false)
                        }
                    }
                } else {
                    if (style == InCallButtonStyle.CLASSIC) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.16f))
                                .border(0.8.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.12f))), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) { grid() }
                    } else grid()
                    MiniEndButton(style)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            com.neondialer.app.ui.incall.inCallStyleName(style, LocalStrings.current), style = MaterialTheme.typography.labelMedium, color = g.text,
            textAlign = TextAlign.Center, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniCallButton(style: InCallButtonStyle, selected: Boolean) {
    // AGSL preview glass (Android 13+): the same lens ring / dispersion as the real Premium Glass
    // and iOS 27 liquid-glass in-call buttons. Below 13 (or if the GPU refuses) the gradient stays.
    val pgShade = remember(selected) { GlassRefract.previewBrushOrNull(GlassRefract.STRONG, selected) }
    val ios27Shade = remember(selected) { GlassRefract.previewBrushOrNull(GlassRefract.IOS27, selected) }
    val m = Modifier.size(20.dp).clip(CircleShape)
    when (style) {
        InCallButtonStyle.IOS27 -> Box(
            m.then(
                when {
                    ios27Shade != null -> Modifier.background(ios27Shade)
                    selected -> Modifier.background(LocalGlass.current.text.copy(alpha = 0.92f))
                    // resting: a thin warm-white veil (alpha 0.16), like the real dark see-through disc
                    else -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFFF7F0E8).copy(alpha = 0.24f), Color(0xFFF7F0E8).copy(alpha = 0.14f))))
                },
            ).border(
                0.9.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.28f))),
                CircleShape,
            ),
        )
        InCallButtonStyle.CLASSIC -> Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(30)).background(if (selected) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.22f))
                .border(0.8.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(30)),
        )
        InCallButtonStyle.HARMONY -> Box(m.background(if (selected) Color.White else Color.White.copy(alpha = 0.16f)))
        InCallButtonStyle.NOTHING -> Box(m.background(if (selected) Color.White else Color.Transparent).border(1.dp, Color.White, CircleShape))
        InCallButtonStyle.PREMIUM_GLASS -> Box(
            m.then(
                when {
                    pgShade != null -> Modifier.background(pgShade)
                    selected -> Modifier.background(Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.85f))))
                    else -> Modifier.background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.12f))))
                },
            ).border(1.2.dp, Brush.linearGradient(listOf(Color.White, Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.85f))), CircleShape),
        )
        InCallButtonStyle.COLOROS -> Box(
            Modifier.size(20.dp).clip(CircleShape).background(
                if (selected) Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.8f)))
                else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.12f)), startY = 0f, endY = 20f),
            ).border(1.2.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.18f))), CircleShape),
        )
    }
}

@Composable
private fun MiniEndButton(style: InCallButtonStyle) {
    val c = when (style) {
        InCallButtonStyle.IOS27 -> Color(0xFFCB1D20)
        InCallButtonStyle.CLASSIC, InCallButtonStyle.PREMIUM_GLASS -> Color(0xFFFF3B30)
        InCallButtonStyle.HARMONY -> Color(0xFFF2423A)
        InCallButtonStyle.NOTHING -> Color(0xFFD71921)
        InCallButtonStyle.COLOROS -> Color(0xFFDB382C)
    }
    if (style == InCallButtonStyle.COLOROS) {
        // ColorOS 17: red stadium End pill
        Box(
            Modifier.size(width = 40.dp, height = 20.dp).clip(RoundedCornerShape(50)).background(
                Brush.verticalGradient(listOf(Color(0xFFD03327), c)),
            ),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
    } else if (style == InCallButtonStyle.IOS27) {
        // iOS 27: same 20 dp diameter as the glass discs of the mini grid, smaller handset
        Box(Modifier.size(20.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.CallEnd, null, tint = Color.White, modifier = Modifier.size(11.dp))
        }
    } else {
        Box(Modifier.size(24.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onDone: (Float) -> Unit) {
    val g = LocalGlass.current
    var v by remember(value) { mutableFloatStateOf(value) }
    Label(label)
    Slider(
        value = v, onValueChange = { v = it }, onValueChangeFinished = { onDone(v) },
        colors = SliderDefaults.colors(thumbColor = g.accent, activeTrackColor = g.accent, inactiveTrackColor = g.text.copy(alpha = 0.12f)),
    )
}

@Composable
private fun OrderRow(
    label: String, checked: Boolean, canCheck: Boolean, canUp: Boolean, canDown: Boolean,
    onCheck: (Boolean) -> Unit, onUp: () -> Unit, onDown: () -> Unit, preview: @Composable () -> Unit,
) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = checked, onCheckedChange = onCheck, enabled = canCheck,
            colors = CheckboxDefaults.colors(checkedColor = g.accent, uncheckedColor = g.textDim),
        )
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { preview() }
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (checked) g.text else g.textDim, modifier = Modifier.weight(1f))
        Icon(
            Icons.Rounded.KeyboardArrowUp, s.moveUp, tint = if (canUp) g.text else g.textDim.copy(alpha = 0.3f),
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(enabled = canUp, onClick = onUp).padding(8.dp),
        )
        Icon(
            Icons.Rounded.KeyboardArrowDown, s.moveDown, tint = if (canDown) g.text else g.textDim.copy(alpha = 0.3f),
            modifier = Modifier.size(40.dp).clip(CircleShape).clickable(enabled = canDown, onClick = onDown).padding(8.dp),
        )
    }
}

@Composable
private fun ChipRow(options: List<Pair<String, Boolean>>, onSelect: (Int) -> Unit) {
    val g = LocalGlass.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, (label, sel) ->
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(if (sel) g.accent else g.text.copy(alpha = 0.07f))
                    .clickable(role = Role.RadioButton) { onSelect(i) }.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) onTint(g.accent) else g.text, maxLines = 1)
            }
        }
    }
}

@Composable
fun Segmented(options: List<Pair<String, Boolean>>, onSelect: (Int) -> Unit) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(g.text.copy(alpha = 0.07f)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { i, (label, sel) ->
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(50))
                    .background(if (sel) (if (g.solid) g.accent else if (g.dark) Color(0xFF636366) else Color.White) else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, style = MaterialTheme.typography.labelLarge,
                    color = if (sel && g.solid) onTint(g.accent) else g.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AboutCard(actions: DialerActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Card {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(iconPreview(com.neondialer.app.ui.theme.LocalSettings.current.appIcon)), null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
            )
            Spacer(Modifier.height(8.dp))
            Text(s.appName, style = MaterialTheme.typography.titleLarge, color = g.text)
            Text(
                "${s.version} ${s.digits(BuildConfig.VERSION_NAME)}",
                style = MaterialTheme.typography.bodyMedium, color = g.textDim,
            )
            Spacer(Modifier.height(6.dp))
            Text(s.aboutBody, style = MaterialTheme.typography.bodyMedium, color = g.textDim, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("${s.maker}: saeedbzdev", style = MaterialTheme.typography.titleSmall, color = g.text)
        }
        Spacer(Modifier.height(8.dp))
        LinkRow(Icons.Rounded.Code, s.github, GITHUB_URL.removePrefix("https://")) { actions.openUrl(GITHUB_URL) }
        LinkRow(Icons.AutoMirrored.Rounded.Send, s.telegram, TELEGRAM_URL.removePrefix("https://")) { actions.openUrl(TELEGRAM_URL) }
        val hasCrash = remember { actions.hasCrashLog() }
        ActionRow(Icons.Rounded.BugReport, s.copyCrashLog, if (hasCrash) s.crashLogSub else s.noCrashLog) { actions.copyCrashLog() }
        Text(
            s.fontCredit, style = MaterialTheme.typography.bodySmall, color = g.textDim.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center,
        )
    }
}

@Suppress("unused")
private val unusedDp: Dp = 0.dp

// ================================================================= 2.0.3 personalization

fun listBgName(b: ListBg, s: Strings) = when (b) {
    ListBg.DEFAULT -> s.lbDefault
    ListBg.LIGHT_GREY -> s.lbLightGrey
    ListBg.BEIGE -> s.lbBeige
    ListBg.MINT -> s.lbMint
    ListBg.SKY -> s.lbSky
    ListBg.LAVENDER -> s.lbLavender
    ListBg.PINK -> s.lbPink
    ListBg.GRAPHITE -> s.lbGraphite
    ListBg.AMOLED -> s.lbAmoled
    ListBg.GLASS -> s.styleGlass
    ListBg.PREMIUM_GLASS -> s.lbPremiumGlass
}

fun keypadFontName(f: KeypadFont, s: Strings) = when (f) {
    KeypadFont.AUTO -> s.kfAuto
    KeypadFont.VAZIRMATN -> s.kfVazirmatn
    KeypadFont.SYSTEM -> s.kfSystem
    KeypadFont.ROUNDED -> s.kfRounded
    KeypadFont.THIN -> s.kfThin
    KeypadFont.MONO -> s.kfMono
    KeypadFont.DOT -> s.kfDot
    KeypadFont.CUSTOM -> s.kfCustom
}

@Composable
private fun ListBgSwatch(b: ListBg, name: String, selected: Boolean, dark: Boolean, onClick: () -> Unit) {
    val g = LocalGlass.current
    Column(
        Modifier.width(62.dp).clip(RoundedCornerShape(16.dp)).clickable(role = Role.RadioButton, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val fill: Brush = when {
            b == ListBg.PREMIUM_GLASS -> Brush.sweepGradient(
                if (dark) listOf(Color(0xFF7B5CFF), Color(0xFFFF4FA3), Color(0xFFFF9A3D), Color(0xFF13C6B3), Color(0xFF2B8CFF), Color(0xFF7B5CFF))
                else listOf(Color(0xFFB3A2FF), Color(0xFFFFA6D3), Color(0xFFFFD0A3), Color(0xFF9AEADC), Color(0xFFA6D6FF), Color(0xFFB3A2FF)),
            )
            b == ListBg.GLASS -> Brush.linearGradient(
                if (dark) listOf(Color(0xFF1A2550), Color(0xFF3A1F5E), Color(0xFF0D1226)) else listOf(Color(0xFFD6E4FF), Color(0xFFF1E2FF), Color(0xFFE3F6FF)),
            )
            else -> SolidColor(Color(if (dark && !b.forceDark) b.dark else b.light))
        }
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(fill)
                .border(if (selected) 3.dp else 1.dp, if (selected) g.accent else g.text.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (b == ListBg.GLASS || b == ListBg.PREMIUM_GLASS) {
                Box(Modifier.size(26.dp, 12.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = if (dark) 0.22f else 0.75f)).border(0.8.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(50)))
            }
            if (selected) {
                val onDark = b.forceDark || dark || b == ListBg.GLASS && dark
                Icon(Icons.Rounded.CheckCircle, null, tint = if (onDark) Color.White else g.accent, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(name, style = MaterialTheme.typography.labelSmall, color = g.text, textAlign = TextAlign.Center, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun KeypadFontChip(f: KeypadFont, name: String, selected: Boolean, onClick: () -> Unit) {
    val g = LocalGlass.current
    val fg = if (selected) onTint(g.accent) else g.text
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (selected) g.accent else g.text.copy(alpha = 0.07f))
            .clickable(role = Role.RadioButton, onClick = onClick).padding(start = 12.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // sample digits in the font itself
        KeypadSample(f, fg)
        Spacer(Modifier.width(8.dp))
        Text(name, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
    }
}

/** 1.3.0: short glass hint row with a button (Settings > Calls, "Full screen" needs a permission). */
@Composable
private fun FullScreenPermissionHint(text: String, button: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    Column(
        Modifier.padding(top = 10.dp).fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(g.accent.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Info, null, tint = g.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = g.text, modifier = Modifier.weight(1f))
        }
        Text(
            button, color = g.accent, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
