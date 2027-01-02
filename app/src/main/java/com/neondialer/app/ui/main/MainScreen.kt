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
import com.neondialer.app.ui.theme.liquidRim
import com.neondialer.app.ui.theme.softShadow
import androidx.compose.ui.layout.onSizeChanged
import com.neondialer.app.compat.glassSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay

/** Root of the main activity: background, iOS-style page stack (tabs + settings), sheets. */
@Composable
fun MainScreen(state: DialerState, settings: SettingsState, actions: DialerActions, dockPreview: DockPreview? = null) {
    val haze = rememberHazeState()
    // 1.2.2: every page paints its own background and is its own blur backdrop (see IosNavHost);
    // the sheets, dialogs and toast blur whatever page is on top.
    var topHaze by remember { mutableStateOf<dev.chrisbanes.haze.HazeState?>(null) }
    CompositionLocalProvider(LocalHazeState provides haze) {
        Box(Modifier.fillMaxSize()) {
            if (!settings.onboarded && !state.isDefault) {
                AppBackground(Modifier.glassSource(haze, zIndex = 0f))
                OnboardingScreen(actions)
                DefaultHintDialog(state, actions)
                return@Box
            }
            IosNavHost(
                state.stack, onPop = { state.pop() }, animate = settings.pageAnimations && LocalAnimate.current,
                onTopHaze = { if (topHaze !== it) topHaze = it },
            ) { route ->
                if (route == Route.HOME) TabsScaffold(state, settings, actions, dockPreview)
                else SettingsRoute(route, state, settings, actions)
            }
            CompositionLocalProvider(LocalHazeState provides (topHaze ?: haze)) {
                CallDetailsSheet(state, actions)
                NumberHistorySheet(state, actions)
                ContactDetailsSheet(state, actions)
                DeleteContactDialog(state, actions)
                VideoCallSheet(state, actions)
                SimPickerDialog(state, actions)
                DefaultHintDialog(state, actions)
                BackgroundTipDialog(state, actions)
                Toast(state)
            }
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
    // 1.2.2: Recents has no top bar: ONE floating row of liquid-glass controls (search, All / Missed,
    // clear-log + settings) over the list, which scrolls under it (every background).
    // 1.4.0: Contacts draws the very same row (round search button at the start, one liquid-glass pill
    // with New contact + Settings at the end), so both tabs share one floating header shape.
    val floatingTop = tab == Tab.RECENTS || tab == Tab.CONTACTS
    val floating = premium || floatingTop
    val topInset = if (floating) headerH else 0.dp
    CompositionLocalProvider(com.neondialer.app.ui.theme.LocalPremiumGlass provides premium) {
        Box(Modifier.fillMaxSize()) {
            if (listBg != com.neondialer.app.data.ListBg.DEFAULT) {
                // over the app background, under the tab content; the dock / top bar blur it too
                com.neondialer.app.ui.theme.ListBackground(listBg, if (haze != null) Modifier.glassSource(haze, zIndex = 0.5f) else Modifier)
            }
            // One layout for every mode, so the tab content keeps its place in the composition (its
            // tab animation) when the header switches between stacked (1.1.0 plain title) and floating.
            androidx.compose.ui.layout.Layout(
                content = {
                    Box(Modifier.fillMaxSize().then(if (haze != null) Modifier.glassSource(haze, zIndex = 1f) else Modifier)) {
                        CompositionLocalProvider(com.neondialer.app.ui.theme.LocalFlatGlass provides true) {
                            AnimatedContent(
                                tab,
                                transitionSpec = { (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 18 }) togetherWith fadeOut(tween(150)) },
                                label = "tab",
                                modifier = Modifier.fillMaxSize(),
                            ) { t ->
                                when (t) {
                                    Tab.KEYPAD -> KeypadScreen(state, actions, Modifier.padding(top = topInset).navigationBarsPadding().padding(bottom = dockHeight + 4.dp))
                                    Tab.RECENTS -> RecentsScreen(state, actions, bottomPad + 24.dp, topInset = topInset, showFilter = false)
                                    Tab.CONTACTS -> ContactsScreen(state, actions, bottomPad + 24.dp, topInset = topInset)
                                    Tab.FAVORITES -> FavoritesScreen(state, actions, bottomPad + 24.dp, topInset = topInset)
                                }
                            }
                        }
                    }
                    val measureHeader = Modifier.fillMaxWidth().onSizeChanged { headerH = with(density) { it.height.toDp() } }
                    when {
                        floatingTop -> TabTopRow(
                            tab, state, settings, actions, onClear = { confirmClear = true },
                            modifier = measureHeader.statusBarsPadding(),
                        )
                        premium -> TabsHeader(
                            tab, state, actions,
                            modifier = measureHeader.glassTopBar().statusBarsPadding().padding(bottom = 6.dp),
                        )
                        else -> CompositionLocalProvider(com.neondialer.app.ui.theme.LocalFlatGlass provides true) {
                            TabsHeader(
                                tab, state, actions,
                                modifier = measureHeader
                                    .then(if (haze != null) Modifier.glassSource(haze, zIndex = 1f) else Modifier)
                                    .statusBarsPadding(),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            ) { measurables, constraints ->
                val header = measurables[1].measure(constraints.copy(minHeight = 0))
                val w = constraints.maxWidth
                val h = constraints.maxHeight
                // floating: content under the header; stacked: content below it (1.1.0 Column)
                val y = if (floating) 0 else header.height
                val body = measurables[0].measure(
                    androidx.compose.ui.unit.Constraints.fixed(w, (h - y).coerceAtLeast(0)),
                )
                layout(w, h) {
                    body.place(0, y)
                    header.place(0, 0)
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
    // 1.4.0: only this one recording file is deleted (the call's other recordings stay).
    val pendingRecording = state.confirmDeleteRecording
    if (pendingRecording != null) {
        GlassDialog(onDismiss = { state.confirmDeleteRecording = null }, title = s.deleteRecording) {
            Text(s.deleteRecordingConfirm, style = MaterialTheme.typography.bodyLarge, color = g.textDim)
            DialogButtons(
                s.delete,
                { state.confirmDeleteRecording = null; actions.deleteRecording(pendingRecording.uri) },
                s.cancel, { state.confirmDeleteRecording = null }, destructive = true,
            )
        }
    }
}

/**
 * Title row for the tabs that keep a plain header (Keypad, Favorites) + the default-app banner.
 * 1.4.0: Recents and Contacts no longer use this header, they draw the floating [TabTopRow] instead;
 * on the Premium Glass background [modifier] still makes it the frosted top bar.
 */
@Composable
private fun TabsHeader(tab: Tab, state: DialerState, actions: DialerActions, modifier: Modifier) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val title = when (tab) {
        Tab.KEYPAD -> s.appName
        Tab.RECENTS -> s.tabRecents
        Tab.CONTACTS -> s.tabContacts
        Tab.FAVORITES -> s.tabFavorites
    }
    Column(modifier) {
        ScreenTitle(title)
        if (!state.isDefault) DefaultBanner(actions)
        if (state.addCallMode && tab == Tab.KEYPAD) {
            Text(
                s.addCall, color = g.accent, style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

/**
 * 1.2.2 Recents top, 1.4.0 also the Contacts top: one floating row, no bar (the list scrolls under it):
 * a round liquid-glass Search button at the start (opens the search field), the All / Missed
 * liquid-glass segmented pill in the middle of Recents (Contacts has no filter, the middle stays
 * free) and one liquid-glass pill at the end with clear-log / New contact and Settings. Row order
 * follows the layout direction, so it mirrors in RTL. The default-app banner and the search field
 * float below. *Settings › Display › Show search bar* (off by default) keeps the search field open.
 */
@Composable
private fun TabTopRow(
    tab: Tab, state: DialerState, settings: SettingsState, actions: DialerActions,
    onClear: () -> Unit, modifier: Modifier,
) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val recents = tab == Tab.RECENTS
    val hasCalls = state.calls.isNotEmpty()
    val perm = state.hasCallLogPermission
    val canSearchCalls = perm && (hasCalls || state.recentsQuery.isNotEmpty())
    val canSearchContacts = state.hasContactsPermission && (state.contacts.isNotEmpty() || state.contactQuery.isNotEmpty())
    val callsSearchShown = canSearchCalls && (settings.showSearchBar || state.recentsSearchOpen || state.recentsQuery.isNotEmpty())
    val contactsSearchShown = state.hasContactsPermission && (settings.showSearchBar || state.searchOpen || state.contactQuery.isNotEmpty())
    var focusTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (recents) {
                    if (canSearchCalls) GlassIconButton(Icons.Rounded.Search, s.search, {
                        val open = !callsSearchShown
                        state.recentsSearchOpen = open
                        if (open) focusTick++ else state.recentsQuery = ""
                    }, size = 48)
                } else if (canSearchContacts) {
                    GlassIconButton(Icons.Rounded.Search, s.search, {
                        val open = !state.searchOpen
                        state.searchOpen = open
                        if (open) focusTick++ else state.contactQuery = ""
                    }, size = 48)
                }
            }
            Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                if (recents && perm && hasCalls) RecentsFilter(state.missedOnly, state.unknownOnly, { which -> state.missedOnly = which == 1; state.unknownOnly = which == 2 }, pillH = 44.dp)
            }
            val pill = RoundedCornerShape(50)
            Row(
                Modifier.height(48.dp)
                    .then(if (g.solid) Modifier else Modifier.softShadow(pill, g.shadow, blur = 10.dp, dy = 3.dp))
                    .glass(pill)
                    .then(if (g.solid) Modifier else Modifier.liquidRim(pill, g.dark, 0.8f))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (recents) {
                    if (hasCalls) PillIconButton(Icons.Rounded.DeleteSweep, s.clearCallLog, onClear)
                } else {
                    PillIconButton(Icons.Rounded.PersonAdd, s.newContact) { actions.newContact() }
                }
                PillIconButton(Icons.Rounded.Settings, s.settings) { state.push(Route.SETTINGS) }
            }
        }
        if (!state.isDefault) DefaultBanner(actions)
        if (recents) {
            if (callsSearchShown) SearchField(state.recentsQuery, { state.recentsQuery = it }, s.searchRecents, focusTick)
        } else {
            if (contactsSearchShown) SearchField(state.contactQuery, { state.contactQuery = it }, s.searchContactsT9, focusTick)
        }
    }
}

/** Icon button inside a shared glass pill (no glass of its own). */
@Composable
private fun PillIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = g.text, modifier = Modifier.size(22.dp))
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
