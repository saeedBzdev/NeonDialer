package com.neondialer.app.ui.main

import android.text.format.DateUtils
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.neondialer.app.ui.theme.listCell
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.i18n.Strings
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.CallGrouping
import com.neondialer.app.logic.CallType
import com.neondialer.app.logic.DayBucket
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.ui.components.EmptyState
import com.neondialer.app.ui.components.SwipeRow
import com.neondialer.app.logic.GestureMapping
import com.neondialer.app.logic.RowKind
import com.neondialer.app.logic.SwipeAction
import com.neondialer.app.logic.TapAction
import com.neondialer.app.ui.components.GlassPillButton
import com.neondialer.app.ui.components.SectionHeader
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One lazy row of the Recents list (stable key = group key; header rows have their own key). */
/** 1.3.5: the last Recents list and its inputs (compared by identity), kept in [DialerState.recentsMemo]. */
private class RecentsMemo(
    val calls: List<com.neondialer.app.logic.CallEntry>, val contacts: List<com.neondialer.app.data.Contact>,
    val missedOnly: Boolean, val unknownOnly: Boolean, val hideUnknown: Boolean, val nowMs: Long, val query: String,
    val index: ContactIndex, val items: List<RecentItem>,
)

private sealed interface RecentItem {
    val key: String
    data class Header(val bucket: DayBucket, override val key: String) : RecentItem
    data class Row(val group: CallGroup, val first: Boolean, val last: Boolean) : RecentItem {
        override val key get() = "g_" + group.key
    }
}

@Composable
fun RecentsScreen(
    state: DialerState, actions: DialerActions, bottomPadding: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier,
    topInset: androidx.compose.ui.unit.Dp = 0.dp, showFilter: Boolean = true,
) {
    val s = LocalStrings.current
    val settings = com.neondialer.app.ui.theme.LocalSettings.current
    val missedOnly = state.missedOnly
    val unknownOnly = state.unknownOnly
    val query = state.recentsQuery
    // number -> contact, built once instead of a linear scan per row on every recomposition.
    // 1.3.5: the index and the flattened list are also memoized in the state (identity of their
    // inputs), so switching back to the Recents tab (AnimatedContent drops `remember`) does not
    // regroup the whole call log on the main thread.
    val calls = state.calls
    val contacts = state.contacts
    val nowMs = state.nowMs
    val memo = state.recentsMemo as? RecentsMemo
    val (contactIndex, items) = memo?.takeIf {
        it.calls === calls && it.contacts === contacts && it.missedOnly == missedOnly && it.unknownOnly == unknownOnly &&
            it.hideUnknown == settings.hideUnknown && it.nowMs == nowMs && it.query == query
    }?.let { it.index to it.items } ?: run {
        val index = memo?.index?.takeIf { memo.contacts === contacts } ?: ContactIndex(contacts)
        val typed = if (missedOnly) calls.filter { it.type == CallType.MISSED } else calls
        // 1.1.0 search: contact / cached name or number, Persian & English digits alike
        val src = com.neondialer.app.logic.CallSearch.filter(typed, query) { n -> index.find(n)?.name }
        // 1.5.0: unknown / private numbers (display-only filtering; never blocks a call)
        val unknownOf: (com.neondialer.app.logic.CallEntry) -> Boolean = { c ->
            com.neondialer.app.logic.SpamFilter.isUnknown(c.number, index.find(c.number), c.name)
        }
        val filtered = when {
            unknownOnly -> src.filter { unknownOf(it) }
            settings.hideUnknown -> src.filterNot { unknownOf(it) }
            else -> src
        }
        val list = buildList<RecentItem> {
            // 1.2.2: header key = its bucket (stable while new calls arrive); a bucket that repeats
            // (call log not in date order) gets a counter so keys stay unique
            val seen = HashMap<DayBucket, Int>()
            CallGrouping.sections(filtered, nowMs).forEach { sec ->
                val n = seen.merge(sec.bucket, 1, Int::plus) ?: 1
                add(RecentItem.Header(sec.bucket, if (n == 1) "h_${sec.bucket}" else "h_${sec.bucket}_$n"))
                sec.groups.forEachIndexed { i, g -> add(RecentItem.Row(g, i == 0, i == sec.groups.lastIndex)) }
            }
        }
        state.recentsMemo = RecentsMemo(calls, contacts, missedOnly, unknownOnly, settings.hideUnknown, nowMs, query, index, list)
        index to list
    }
    // 1.3.5: call id -> its recordings, matched off the main thread once per load (see HomeActivity).
    val recByCall = state.recordingsByCall
    val filterH = if (showFilter) 48.dp else 0.dp
    Box(modifier.fillMaxSize()) {
        when {
            !state.hasCallLogPermission -> EmptyState(Icons.Rounded.History, s.permissionsNeeded, Modifier.padding(top = topInset + filterH + 8.dp)) {
                GlassPillButton(s.grant, { actions.requestPermissions() })
            }
            items.isEmpty() -> EmptyState(
                if (query.isBlank()) Icons.Rounded.History else Icons.Rounded.Search,
                if (query.isBlank()) s.noRecents else s.noSearchResults,
                Modifier.padding(top = topInset + filterH + 40.dp),
            )
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = topInset + filterH + 6.dp, bottom = bottomPadding),
            ) {
                items(items, key = { it.key }, contentType = { if (it is RecentItem.Header) 0 else 1 }) { item ->
                    when (item) {
                        is RecentItem.Header -> SectionHeader(bucketLabel(item.bucket, s))
                        is RecentItem.Row -> {
                            val g = item.group
                            val hasNumber = g.number.isNotBlank()
                            val contact = remember(g.number, contactIndex) { if (hasNumber) contactIndex.find(g.number) else null }
                            val corner = 24.dp
                            val top = if (item.first) corner else 0.dp
                            val bottom = if (item.last) corner else 0.dp
                            SwipeRow(
                                left = GestureMapping.resolve(settings.swipeLeft, RowKind.RECENT, hasNumber),
                                right = GestureMapping.resolve(settings.swipeRight, RowKind.RECENT, hasNumber),
                                onAction = { a -> performSwipe(a, g.number, g.calls.map { it.id }, state, actions) },
                                shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom),
                            ) {
                                val rec = remember(g, recByCall) { com.neondialer.app.recording.RecordingMatch.latestFor(g.calls.map { it.id }, recByCall) }
                                val playerKey = "r:" + g.key
                                RecentRow(
                                    group = g, contact = contact,
                                    unknown = com.neondialer.app.logic.SpamFilter.isUnknown(g.number, contact, g.name) && settings.filterUnknown,
                                    spam = remember(g.number, calls, state.nowMs) { com.neondialer.app.logic.SpamFilter.isSpam(calls, g.number, state.nowMs) },
                                    recording = rec, playerOpen = rec != null && state.openPlayer == playerKey,
                                    onRecording = { state.openPlayer = if (state.openPlayer == playerKey) null else playerKey },
                                    onRecordingMissing = { u -> state.openPlayer = null; actions.recordingMissing(u) },
                                    onRecordingDelete = { r -> state.confirmDeleteRecording = r },
                                    nowMs = state.nowMs, blocked = state.isBlocked(g.number), first = item.first, last = item.last,
                                    onTap = {
                                        when (GestureMapping.tap(settings.tapAction, hasNumber)) {
                                            TapAction.CALL -> actions.call(g.number)
                                            TapAction.PROFILE -> state.detailsGroup = g
                                        }
                                    },
                                    onDetails = { state.detailsGroup = g },
                                )
                            }
                        }
                    }
                }
            }
        }
        // Floating, centred "All / Missed / Unknown" pill with the same glass lens as the bottom dock.
        if (showFilter) RecentsFilter(
            missedOnly, unknownOnly,
            { which -> state.missedOnly = which == 1; state.unknownOnly = which == 2 },
            Modifier.align(Alignment.TopCenter).padding(top = topInset + 2.dp),
        )
    }
}

@Composable
fun RecentsFilter(
    missedOnly: Boolean, unknownOnly: Boolean = false, onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier, preview: com.neondialer.app.ui.main.DockPreview? = null, pillH: androidx.compose.ui.unit.Dp = 40.dp,
) {
    val s = LocalStrings.current
    val labels = listOf(s.all, s.missed, s.unknownCaller)
    LiquidLensBar(
        count = 3, selectedIndex = if (unknownOnly) 2 else if (missedOnly) 1 else 0, onSelect = onSelect, labels = labels,
        modifier = modifier.widthIn(max = 300.dp).fillMaxWidth(), pillH = pillH, margin = 4.dp, preview = preview, tabRole = false,
    ) { i, tint, bold ->
        Text(
            labels.getOrElse(i) { "" }, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** Fast number -> contact lookup (normalised last digits first, then the exact comparison). */
class ContactIndex(contacts: List<com.neondialer.app.data.Contact>) {
    private val byTail = HashMap<String, MutableList<com.neondialer.app.data.Contact>>()
    init {
        contacts.forEach { c -> c.phones.forEach { p -> byTail.getOrPut(tail(p.number)) { ArrayList(1) }.add(c) } }
    }
    private fun tail(n: String) = PhoneFormat.digitsOnly(n).takeLast(7)
    fun find(number: String): com.neondialer.app.data.Contact? =
        byTail[tail(number)]?.firstOrNull { c -> c.phones.any { PhoneFormat.sameNumber(it.number, number) } }
}

fun bucketLabel(b: DayBucket, s: Strings) = when (b) {
    DayBucket.TODAY -> s.today
    DayBucket.YESTERDAY -> s.yesterday
    DayBucket.THIS_WEEK -> s.thisWeek
    DayBucket.OLDER -> s.older
}

fun typeIcon(type: Int): ImageVector = when (type) {
    CallType.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
    CallType.MISSED -> Icons.AutoMirrored.Rounded.CallMissed
    CallType.REJECTED -> Icons.Rounded.CallEnd
    CallType.BLOCKED -> Icons.Rounded.Block
    CallType.VOICEMAIL -> Icons.Rounded.Voicemail
    else -> Icons.AutoMirrored.Rounded.CallReceived
}

fun typeLabel(type: Int, s: Strings) = when (type) {
    CallType.OUTGOING -> s.outgoing
    CallType.MISSED -> s.missedCall
    CallType.REJECTED -> s.rejected
    CallType.BLOCKED -> s.blockedCall
    CallType.VOICEMAIL -> s.voicemail
    else -> s.incoming
}

@Composable
fun timeLabel(epochMs: Long, nowMs: Long, s: Strings): String =
    DateText.short(epochMs, nowMs, s, com.neondialer.app.ui.theme.LocalSettings.current.jalali)

@Composable
private fun RecentRow(
    group: CallGroup, contact: com.neondialer.app.data.Contact?, nowMs: Long, blocked: Boolean, first: Boolean, last: Boolean,
    onTap: () -> Unit, onDetails: () -> Unit,
    recording: com.neondialer.app.recording.RecordingRef? = null, playerOpen: Boolean = false,
    onRecording: () -> Unit = {}, onRecordingMissing: (String) -> Unit = {},
    onRecordingDelete: (com.neondialer.app.recording.RecordingRef) -> Unit = {},
    unknown: Boolean = false, spam: Boolean = false,
) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val settings = com.neondialer.app.ui.theme.LocalSettings.current
    val name = contact?.name ?: group.name
    val missed = group.isMissed
    val title = name ?: PhoneFormat.format(group.number).ifEmpty { s.privateNumber }
    val titleColor = if (missed) g.red else g.text
    Column(Modifier.fillMaxWidth().listCell(g, first, last, look = com.neondialer.app.ui.theme.LocalListLook.current)) {
        Row(
            Modifier.fillMaxWidth()
                .combinedClickable(onClick = onTap, onLongClick = onDetails)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name, contact?.photoUri ?: group.latest.photoUri, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (name == null && group.number.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        }
                    } else {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    }
                    if (group.count > 1) {
                        Text(" " + s.digits("(${group.count})"), style = MaterialTheme.typography.titleSmall, color = titleColor.copy(alpha = 0.8f), maxLines = 1)
                    }
                    // 1.5.0: display-only Unknown label and missed-call "Spam?" badge (never blocks).
                    if (spam) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            s.spamHint, style = MaterialTheme.typography.labelSmall, color = g.red,
                            modifier = Modifier.glass(RoundedCornerShape(50), blur = false).padding(horizontal = 6.dp, vertical = 1.dp), maxLines = 1,
                        )
                    }
                    if (unknown) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            s.unknownCaller, style = MaterialTheme.typography.labelSmall, color = g.textDim,
                            modifier = Modifier.glass(RoundedCornerShape(50), blur = false).padding(horizontal = 6.dp, vertical = 1.dp), maxLines = 1,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val tint = when {
                        CallType.isMissedLike(group.latest.type) -> g.red
                        group.latest.type == CallType.OUTGOING -> g.accent
                        else -> g.green
                    }
                    Icon(typeIcon(group.latest.type), typeLabel(group.latest.type, s), tint = tint, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    val sub = buildString {
                        append(timeLabel(group.latest.date, nowMs, s))
                        if (settings.showCallerInfo && contact != null && group.number.isNotBlank()) append(" · ").append(phoneTypeOf(contact, group.number, s))
                    }
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (settings.showNumbers && name != null && group.number.isNotBlank()) {
                        Text(" · ", style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(PhoneFormat.format(group.number), style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            if (blocked) {
                Icon(Icons.Rounded.Block, s.blocked, tint = g.red.copy(alpha = 0.8f), modifier = Modifier.size(18.dp).padding(end = 2.dp))
            }
            // 1.3.5: this entry has a call recording: tap for the inline player.
            if (recording != null) RecordingBadge(playerOpen, onRecording)
            DetailsButton(onDetails, s.callDetails, g.accent)
        }
        if (recording != null && playerOpen) {
            // 1.4.0: the player can delete just this one recording (confirm dialog, then the file goes).
            RecordingPlayer(
                recording, onRecordingMissing, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 4.dp),
                onDelete = { onRecordingDelete(recording) },
            )
        }
    }
}

/** Small (i) button without a blurred glass bubble: cheap enough for every row. */
@Composable
private fun DetailsButton(onClick: () -> Unit, label: String, tint: Color) {
    Icon(
        Icons.Outlined.Info, label, tint = tint,
        modifier = Modifier.size(38.dp).clip(CircleShape).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(8.dp),
    )
}

fun phoneTypeOf(contact: com.neondialer.app.data.Contact, number: String, s: Strings): String {
    val p = contact.phones.firstOrNull { PhoneFormat.sameNumber(it.number, number) } ?: return s.mobile
    return phoneTypeLabel(p.type, p.label, s)
}

fun phoneTypeLabel(type: Int, label: String?, s: Strings): String = when (type) {
    android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE -> s.mobile
    android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_HOME -> s.home
    android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_WORK,
    android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_WORK_MOBILE -> s.work
    android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_CUSTOM -> label?.takeIf { it.isNotBlank() } ?: s.other
    else -> s.other
}

/** Runs a swipe action on a row. */
fun performSwipe(a: SwipeAction, number: String, callIds: List<Long>, state: DialerState, actions: DialerActions) {
    when (a) {
        SwipeAction.CALL -> actions.call(number)
        SwipeAction.SMS -> actions.sms(number)
        SwipeAction.DELETE -> if (callIds.isNotEmpty()) actions.deleteCalls(callIds)
        SwipeAction.BLOCK -> if (state.isBlocked(number)) actions.unblock(number) else actions.block(number)
        SwipeAction.NONE -> {}
    }
}
