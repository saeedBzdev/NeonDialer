package com.neondialer.app.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.items
import com.neondialer.app.ui.theme.listCell
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.Contact
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.logic.T9
import com.neondialer.app.ui.components.EmptyState
import com.neondialer.app.ui.components.SwipeRow
import com.neondialer.app.logic.GestureMapping
import com.neondialer.app.logic.RowKind
import com.neondialer.app.logic.TapAction
import com.neondialer.app.ui.components.GlassPillButton
import com.neondialer.app.ui.components.SectionHeader
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.ui.theme.softShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface ContactItem {
    data class Header(val title: String, val letter: String) : ContactItem
    data class Row(val contact: Contact, val section: String, val first: Boolean = false, val last: Boolean = false) : ContactItem
}

fun filterContacts(contacts: List<Contact>, query: String): List<Contact> {
    val q = query.trim()
    if (q.isEmpty()) return contacts
    val qd = PhoneFormat.digitsOnly(q)
    val onlyDigits = q.all { it.isDigit() || it == '+' || it == ' ' }
    return contacts.filter { c ->
        c.name.contains(q, ignoreCase = true) ||
            (qd.isNotEmpty() && c.phones.any { PhoneFormat.digitsOnly(it.number).contains(qd) }) ||
            (onlyDigits && T9.nameMatchScore(c.name, qd) != null)
    }
}

@Composable
fun ContactsScreen(state: DialerState, actions: DialerActions, bottomPadding: Dp, modifier: Modifier = Modifier, topInset: Dp = 0.dp) {
    val s = LocalStrings.current
    val settings = com.neondialer.app.ui.theme.LocalSettings.current
    val filtered = remember(state.contacts, state.contactQuery) { filterContacts(state.contacts, state.contactQuery) }
    val items = remember(filtered, state.contactQuery, s) {
        buildList<ContactItem> {
            val starred = if (state.contactQuery.isBlank()) filtered.filter { it.starred } else emptyList()
            if (starred.isNotEmpty()) {
                add(ContactItem.Header(s.favoritesHeader, "★"))
                starred.forEach { add(ContactItem.Row(it, "★")) }
            }
            val cmp = PhoneFormat.nameComparator()
            filtered.sortedWith { a, b -> cmp.compare(a.name, b.name) }
                .groupBy { PhoneFormat.indexLetter(it.name) }
                .toSortedMap { a, b -> if (a == "#" || b == "#") (a == "#").compareTo(b == "#") else cmp.compare(a, b) }
                .forEach { (letter, list) ->
                    add(ContactItem.Header(letter, letter))
                    list.forEach { add(ContactItem.Row(it, letter)) }
                }
        }.let { raw ->
            // first / last of each group precomputed once (rounded group corners), not per recomposition
            raw.mapIndexed { i, it ->
                if (it is ContactItem.Row) it.copy(first = raw.getOrNull(i - 1) !is ContactItem.Row, last = raw.getOrNull(i + 1) !is ContactItem.Row) else it
            }
        }
    }
    val letters = remember(items) { items.filterIsInstance<ContactItem.Header>().map { it.letter } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // The search field lives in the tab header (1.1.0) so it stays in the Premium Glass top bar
    // while the list scrolls under it ([topInset] = that bar's height; 0 on other backgrounds).
    Column(modifier.fillMaxSize()) {
        when {
            !state.hasContactsPermission -> EmptyState(Icons.Rounded.Contacts, s.permissionsNeeded, Modifier.padding(top = topInset)) {
                GlassPillButton(s.grant, { actions.requestPermissions() })
            }
            filtered.isEmpty() -> EmptyState(Icons.Rounded.Contacts, if (state.contactQuery.isBlank()) s.noContacts else s.noSearchResults, Modifier.padding(top = topInset + 32.dp))
            else -> Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 34.dp, top = topInset + 4.dp, bottom = bottomPadding),
                ) {
                    items(
                        items,
                        key = { if (it is ContactItem.Header) "h_${it.letter}" else (it as ContactItem.Row).let { r -> "r_${r.section}_${r.contact.id}" } },
                        contentType = { if (it is ContactItem.Header) 0 else 1 },
                    ) {
                        when (it) {
                            is ContactItem.Header -> SectionHeader(it.title)
                            is ContactItem.Row -> {
                                val number = it.contact.primaryNumber
                                val top = if (it.first) 24.dp else 0.dp
                                val bottom = if (it.last) 24.dp else 0.dp
                                SwipeRow(
                                    left = GestureMapping.resolve(settings.swipeLeft, RowKind.CONTACT, number != null),
                                    right = GestureMapping.resolve(settings.swipeRight, RowKind.CONTACT, number != null),
                                    onAction = { a -> if (number != null) performSwipe(a, number, emptyList(), state, actions) },
                                    shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
                                ) {
                                    ContactRow(
                                        contact = it.contact, first = it.first, last = it.last, showNumber = settings.showNumbers,
                                        onClick = {
                                            val tap = GestureMapping.tap(settings.tapAction, number != null)
                                            if (tap == TapAction.CALL && it.contact.phones.size == 1) actions.call(it.contact.phones.firstOrNull()?.number.orEmpty())
                                            else state.detailsContact = it.contact
                                        },
                                        onLongClick = { state.detailsContact = it.contact },
                                        onStar = { actions.toggleStar(it.contact) },
                                    )
                                }
                            }
                        }
                    }
                }
                if (letters.size > 1) {
                    AlphabetIndex(
                        letters = letters,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp, top = topInset, bottom = bottomPadding / 2),
                    ) { letter ->
                        val i = items.indexOfFirst { h -> h is ContactItem.Header && h.letter == letter }
                        if (i >= 0) scope.launch { listState.scrollToItem(i) }
                    }
                }
            }
        }
    }
}

/** Glass search field shared by Contacts and Recents (shown in the tab header). */
@Composable
internal fun SearchField(value: String, onChange: (String) -> Unit, hint: String, focusTick: Int = 0) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    // 1.2.2: focused when opened from a search button (focusTick > 0)
    val focus = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(focusTick) { if (focusTick > 0) runCatching { focus.requestFocus() } }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            .glass(RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = g.textDim, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = g.textDim.copy(alpha = 0.7f), maxLines = 1)
            BasicTextField(
                value = value, onValueChange = onChange, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = g.text),
                cursorBrush = SolidColor(g.accent),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close, s.cancel, tint = g.textDim,
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(50))
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = s.cancel) { onChange("") }.padding(8.dp),
            )
        }
    }
}

@Composable
private fun ContactRow(contact: Contact, first: Boolean, last: Boolean, showNumber: Boolean, onClick: () -> Unit, onLongClick: () -> Unit, onStar: () -> Unit) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth()
            .listCell(g, first, last, dividerStart = 68.dp, look = com.neondialer.app.ui.theme.LocalListLook.current)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(contact.name, contact.photoUri, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.name, style = MaterialTheme.typography.titleMedium, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            contact.primaryNumber?.takeIf { showNumber }?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(PhoneFormat.format(it), style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1)
                    }
                    if (contact.phones.size > 1) {
                        Text(
                            " · " + s.digits(contact.phones.size.toString()) + " " + s.numbers,
                            style = MaterialTheme.typography.bodySmall, color = g.accent.copy(alpha = 0.9f), maxLines = 1,
                        )
                    }
                }
            }
        }
        Icon(
            if (contact.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            if (contact.starred) s.removeFavorite else s.addFavorite,
            tint = if (contact.starred) androidx.compose.ui.graphics.Color(0xFFFFC94D) else g.textDim,
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable(onClick = onStar).padding(9.dp),
        )
    }
}

/**
 * The A–Z line of the Contacts list. A tap or drag jumps to that letter and shows a floating bubble
 * with the current letter (1.4.0), like the Contacts app; the bubble hides shortly after you let go
 * and sits on the inner side of the line, so it mirrors in RTL.
 */
@Composable
private fun AlphabetIndex(letters: List<String>, modifier: Modifier, onLetter: (String) -> Unit) {
    val g = LocalGlass.current
    var height by remember { mutableFloatStateOf(1f) }
    var active by remember { mutableStateOf<String?>(null) }
    var dragging by remember { mutableStateOf(false) }
    // bumped on every change so the auto-hide restarts while the finger keeps picking letters
    var tick by remember { mutableIntStateOf(0) }
    fun show(l: String) { active = l; tick++ }
    LaunchedEffect(tick, dragging) {
        if (!dragging && active != null) { delay(700); active = null }
    }
    fun letterAt(y: Float): String? =
        if (letters.isEmpty()) null
        else letters.getOrNull(((y / height) * letters.size).toInt().coerceIn(0, letters.lastIndex))
    Box(modifier) {
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .glass(RoundedCornerShape(12.dp))
                .padding(vertical = 6.dp)
                .onSizeChanged { height = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragStart = { start ->
                            dragging = true
                            letterAt(start.y)?.let { l -> show(l); onLetter(l) }
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        letterAt(change.position.y)?.let { l -> if (l != active) { show(l); onLetter(l) } }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { l ->
                Text(
                    l, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold,
                    color = if (l == active) g.text else g.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clickable { show(l); onLetter(l) },
                )
            }
        }
        AnimatedVisibility(
            visible = active != null,
            enter = fadeIn(tween(90)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 34.dp),
        ) {
            Box(
                Modifier.size(46.dp)
                    .then(if (g.solid) Modifier else Modifier.softShadow(CircleShape, g.shadow, blur = 12.dp, dy = 4.dp))
                    .glass(CircleShape, strong = true),
                contentAlignment = Alignment.Center,
            ) {
                Text(active.orEmpty(), style = MaterialTheme.typography.titleLarge, color = g.accent, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FavoritesScreen(state: DialerState, actions: DialerActions, bottomPadding: Dp, modifier: Modifier = Modifier, topInset: Dp = 0.dp) {
    val s = LocalStrings.current
    val settings = com.neondialer.app.ui.theme.LocalSettings.current
    val g = LocalGlass.current
    val favs = remember(state.contacts) { state.contacts.filter { it.starred } }
    when {
        !state.hasContactsPermission -> EmptyState(Icons.Rounded.Star, s.permissionsNeeded, modifier.padding(top = topInset)) {
            GlassPillButton(s.grant, { actions.requestPermissions() })
        }
        favs.isEmpty() -> EmptyState(Icons.Rounded.StarBorder, s.noFavorites, modifier.padding(top = topInset + 40.dp))
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = topInset + 8.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(favs, key = { it.id }) { c ->
                Column(
                    Modifier.fillMaxWidth().aspectRatio(0.82f)
                        .glass(RoundedCornerShape(28.dp))
                        .combinedClickable(
                            onClick = {
                                if (GestureMapping.tap(settings.tapAction, c.primaryNumber != null) == TapAction.CALL) c.primaryNumber?.let(actions::call)
                                else state.detailsContact = c
                            },
                            onLongClick = { state.detailsContact = c },
                        )
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Avatar(c.name, c.photoUri, 64.dp)
                        Box(
                            Modifier.size(24.dp).glass(RoundedCornerShape(50), tint = g.green.copy(alpha = 0.95f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        c.name, style = MaterialTheme.typography.titleSmall, color = g.text, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                    )
                    c.phones.firstOrNull()?.let { p ->
                        Text(
                            phoneTypeLabel(p.type, p.label, s),
                            style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
