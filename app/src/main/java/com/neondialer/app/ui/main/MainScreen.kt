package com.neondialer.app.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.neondialer.app.ui.theme.NeonTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.neondialer.app.R
import com.neondialer.app.data.SettingsState
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.ui.components.DialogButtons
import com.neondialer.app.ui.components.GlassDialog
import com.neondialer.app.ui.components.GlassIconButton
import com.neondialer.app.ui.components.GlassPillButton
import com.neondialer.app.ui.components.ScreenTitle
import com.neondialer.app.ui.theme.AppBackground
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.data.Tab
import androidx.compose.material.icons.rounded.Search
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.ui.theme.glassTopBar
import androidx.compose.ui.layout.onSizeChanged
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay

/** Root of the main activity: background, iOS-style page stack (tabs + settings), sheets. */
@Composable
fun MainScreen(state: DialerState, settings: SettingsState, actions: DialerActions, dockPreview: DockPreview? = null) {
    val haze = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides haze) {
        Box(Modifier.fillMaxSize()) {
            AppBackground(Modifier.hazeSource(haze, zIndex = 0f))
            if (!settings.onboarded && !state.isDefault) {
                OnboardingScreen(actions)
                return@Box
            }
            IosNavHost(state.stack, onPop = { state.pop() }, animate = settings.pageAnimations && LocalAnimate.current) { route ->
                if (route == Route.HOME) TabsScaffold(state, settings, actions, dockPreview)
                else SettingsRoute(route, state, settings, actions)
            }
            CallDetailsSheet(state, actions)
            ContactDetailsSheet(state, actions)
            SimPickerDialog(state, actions)
            Toast(state)
        }
    }
}

@Composable
private fun TabsScaffold(state: DialerState, settings: SettingsState, actions: DialerActions, dockPreview: DockPreview?) {
    val tabs = settings.navTabs
    val tab = if (state.tab in tabs) state.tab else (tabs.firstOrNull() ?: Tab.RECENTS)
    val listTab = tab != Tab.KEYPAD
    // 2.0.3: Recents / Contacts / Favorites background. Graphite / AMOLED are dark backgrounds, so
    // those tabs switch to the dark palette (legible text, dark dock) while they are shown.
    val bg = settings.listBg
    val look = if (listTab) com.neondialer.app.ui.theme.listLookOf(bg) else com.neondialer.app.ui.theme.ListLook.PLAIN
    val body = @Composable {
        CompositionLocalProvider(com.neondialer.app.ui.theme.LocalListLook provides look) {
            TabsScaffoldBody(state, settings, actions, dockPreview, if (listTab) bg else com.neondialer.app.data.ListBg.DEFAULT)
        }
    }
    if (listTab && bg.forceDark && !LocalGlass.current.dark) NeonTheme(settings, forceDark = true) { body() } else body()
}

@Composable
private fun TabsScaffoldBody(state: DialerState, settings: SettingsState, actions: DialerActions, dockPreview: DockPreview?, listBg: com.neondialer.app.data.ListBg) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val haze = LocalHazeState.current
    var confirmClear by remember { mutableStateOf(false) }
    val tabs = settings.navTabs
    val tab = if (state.tab in tabs) state.tab else (tabs.firstOrNull() ?: Tab.RECENTS)
    val dockHeight = 82.dp
    LaunchedEffect(tab) { if (tab == Tab.RECENTS) actions.markMissedRead() }
    // 1.1.0 Premium Glass: the tab content fills the screen and scrolls UNDER a frosted-glass top bar
    // (Haze blur 30 dp) and the floating glass dock. Every other background keeps the plain layout
    // (title above the content), so no extra backdrop blur runs there.
    val premium = listBg == com.neondialer.app.data.ListBg.PREMIUM_GLASS
    val density = androidx.compose.ui.platform.LocalDensity.current
    var headerH by remember { mutableStateOf(0.dp) }
    val bottomPad = dockHeight + 28.dp
    // only recomposes the dock when the count itself changes
    val missedBadge by remember(state) {
        derivedStateOf { state.calls.count { it.isNew && it.type == com.neondialer.app.logic.CallType.MISSED } }
    }
    val content = @Composable { topInset: androidx.compose.ui.unit.Dp ->
        AnimatedContent(
            tab,
            transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 18 }) togetherWith fadeOut(tween(150)) },
            label = "tab",
            modifier = Modifier.fillMaxSize(),
        ) { t ->
            when (t) {
                Tab.KEYPAD -> KeypadScreen(state, actions, Modifier.padding(top = topInset).navigationBarsPadding().padding(bottom = dockHeight + 4.dp))
                Tab.RECENTS -> RecentsScreen(state, actions, bottomPad + 24.dp, topInset = topInset, showFilter = !premium)
                Tab.CONTACTS -> ContactsScreen(state, actions, bottomPad + 24.dp, topInset = topInset)
                Tab.FAVORITES -> FavoritesScreen(state, actions, bottomPad + 24.dp, topInset = topInset)
            }
        }
    }
    CompositionLocalProvider(com.neondialer.app.ui.theme.LocalPremiumGlass provides premium) {
        Box(Modifier.fillMaxSize()) {
            if (listBg != com.neondialer.app.data.ListBg.DEFAULT) {
                // over the app background, under the tab content; the dock / top bar blur it too
                com.neondialer.app.ui.theme.ListBackground(listBg, if (haze != null) Modifier.hazeSource(haze, zIndex = 0.5f) else Modifier)
            }
            if (premium) {
                Box(Modifier.fillMaxSize().then(if (haze != null) Modifier.hazeSource(haze, zIndex = 1f) else Modifier)) {
                    content(headerH)
                }
                TabsHeader(
                    tab, state, settings, actions, onClear = { confirmClear = true }, showFilter = true,
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                        .onSizeChanged { headerH = with(density) { it.height.toDp() } }
                        .glassTopBar()
                        .statusBarsPadding()
                        .padding(bottom = 6.dp),
                )
            } else {
                Column(
                    Modifier.fillMaxSize()
                        .then(if (haze != null) Modifier.hazeSource(haze, zIndex = 1f) else Modifier)
                        .statusBarsPadding(),
                ) {
                    TabsHeader(tab, state, settings, actions, onClear = { confirmClear = true }, showFilter = false, modifier = Modifier.fillMaxWidth())
                    Box(Modifier.weight(1f)) { content(0.dp) }
                }
            }
            LiquidDock(
                tabs = tabs,
                selected = tab,
                missedBadge = missedBadge,
                onSelect = { state.tab = it },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 2.dp),
                preview = dockPreview,
            )
        }
    }
    if (confirmClear) {
        GlassDialog(onDismiss = { confirmClear = false }, title = s.clearCallLog) {
            Text(s.clearCallLogConfirm, style = MaterialTheme.typography.bodyLarge, color = g.textDim)
            DialogButtons(s.delete, { confirmClear = false; actions.clearLog() }, s.cancel, { confirmClear = false }, destructive = true)
        }
    }
}

/**
 * Title row (+ actions), default-app banner, the search field of Contacts / Recents and, under the
 * Premium Glass bar, the Recents All / Missed pill. Plain on every background except Premium Glass,
 * where [modifier] makes it the frosted top bar.
 */
@Composable
private fun TabsHeader(
    tab: Tab, state: DialerState, settings: SettingsState, actions: DialerActions,
    onClear: () -> Unit, showFilter: Boolean, modifier: Modifier,
) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val title = when (tab) {
        Tab.KEYPAD -> s.appName
        Tab.RECENTS -> s.tabRecents
        Tab.CONTACTS -> s.tabContacts
        Tab.FAVORITES -> s.tabFavorites
    }
    val hasCalls = state.calls.isNotEmpty()
    Column(modifier) {
        ScreenTitle(title) {
            when (tab) {
                Tab.RECENTS -> if (hasCalls) {
                    if (!settings.showSearchBar && state.hasCallLogPermission) {
                        GlassIconButton(Icons.Rounded.Search, s.search, {
                            val open = !state.recentsSearchOpen
                            state.recentsSearchOpen = open
                            if (!open) state.recentsQuery = ""
                        })
                        Spacer(Modifier.width(8.dp))
                    }
                    GlassIconButton(Icons.Rounded.DeleteSweep, s.clearCallLog, onClear)
                    Spacer(Modifier.width(8.dp))
                }
                Tab.CONTACTS -> {
                    if (!settings.showSearchBar) {
                        GlassIconButton(Icons.Rounded.Search, s.search, { state.searchOpen = !state.searchOpen })
                        Spacer(Modifier.width(8.dp))
                    }
                    GlassIconButton(Icons.Rounded.PersonAdd, s.newContact, { actions.newContact() })
                    Spacer(Modifier.width(8.dp))
                }
                else -> {}
            }
            GlassIconButton(Icons.Rounded.Settings, s.settings, { state.push(Route.SETTINGS) })
        }
        if (!state.isDefault) DefaultBanner(actions)
        if (state.addCallMode && tab == Tab.KEYPAD) {
            Text(
                s.addCall, color = g.accent, style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        if (tab == Tab.CONTACTS && (settings.showSearchBar || state.searchOpen || state.contactQuery.isNotEmpty())) {
            SearchField(state.contactQuery, { state.contactQuery = it }, s.searchContacts)
        }
        if (tab == Tab.RECENTS && state.hasCallLogPermission && (hasCalls || state.recentsQuery.isNotEmpty()) &&
            (settings.showSearchBar || state.recentsSearchOpen || state.recentsQuery.isNotEmpty())
        ) {
            SearchField(state.recentsQuery, { state.recentsQuery = it }, s.searchRecents)
        }
        if (showFilter && tab == Tab.RECENTS && state.hasCallLogPermission && hasCalls) {
            RecentsFilter(state.missedOnly, { state.missedOnly = it }, Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp))
        }
    }
}

@Composable
private fun DefaultBanner(actions: DialerActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .glass(RoundedCornerShape(20.dp), tint = g.accent2.copy(alpha = 0.28f))
            .clickable(role = Role.Button) { actions.requestDefault() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Info, null, tint = g.text, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(s.notDefaultBanner, style = MaterialTheme.typography.bodyMedium, color = g.text, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        Text(s.makeDefault, style = MaterialTheme.typography.labelLarge, color = g.accent, maxLines = 1)
    }
}

@Composable
private fun Toast(state: DialerState) {
    val msg = state.message
    val g = LocalGlass.current
    LaunchedEffect(msg) {
        if (msg != null) { delay(2200); state.message = null }
    }
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 70.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(msg != null, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
            Text(
                msg.orEmpty(), color = g.text, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 24.dp).glass(RoundedCornerShape(50), strong = true).padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
fun OnboardingScreen(actions: DialerActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painterResource(R.mipmap.icon_bg_1), null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.size(112.dp).clip(RoundedCornerShape(34.dp)).graphicsLayer { scaleX = 1.5f; scaleY = 1.5f },
        )
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().glass(RoundedCornerShape(32.dp), strong = true).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(s.onboardTitle, style = MaterialTheme.typography.headlineSmall, color = g.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(s.onboardBody, style = MaterialTheme.typography.bodyMedium, color = g.textDim, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Point(Icons.Rounded.PhoneInTalk, s.onboardPoint1)
            Point(Icons.Rounded.Block, s.onboardPoint2)
            Point(Icons.Rounded.Lock, s.onboardPoint3)
            Spacer(Modifier.height(22.dp))
            GlassPillButton(s.onboardSetDefault, { actions.requestDefault() }, Modifier.fillMaxWidth(), tint = g.accent.copy(alpha = 0.92f))
            Spacer(Modifier.height(10.dp))
            Text(
                s.onboardLater, color = g.textDim, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button) { actions.finishOnboarding() }.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Point(icon: ImageVector, text: String) {
    val g = LocalGlass.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).glass(CircleShape, blur = false), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = g.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = g.text, modifier = Modifier.weight(1f))
    }
}
