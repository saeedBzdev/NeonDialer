package com.neondialer.app.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.neondialer.app.data.Contact
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.CallType
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.ui.components.DialogButtons
import com.neondialer.app.ui.components.GlassDialog
import com.neondialer.app.ui.components.GlassSheet
import com.neondialer.app.ui.components.SheetRow
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.GlassAction
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass

@Composable
fun NumberText(number: String, style: androidx.compose.ui.text.TextStyle, color: Color, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(PhoneFormat.format(number), style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
    }
}

/** Big avatar + name + number header used by both sheets. */
@Composable
private fun SheetHeader(name: String?, number: String?, photo: String?) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(name, photo, 76.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            name ?: (number?.takeIf { it.isNotBlank() }?.let(PhoneFormat::format) ?: s.privateNumber),
            style = MaterialTheme.typography.headlineSmall, color = g.text, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (name != null && !number.isNullOrBlank()) NumberText(number, MaterialTheme.typography.bodyLarge, g.textDim)
    }
}

@Composable
private fun ActionsRow(
    number: String, contact: Contact?, actions: DialerActions, state: DialerState,
    extra: @Composable () -> Unit = {}, onDone: () -> Unit,
) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        GlassAction(Icons.Rounded.Call, s.call, { actions.call(number); onDone() }, size = 56.dp, tint = g.green.copy(alpha = 0.92f), labelWidth = 74.dp)
        GlassAction(Icons.Rounded.Sms, s.message, { actions.sms(number) }, size = 56.dp, labelWidth = 74.dp)
        GlassAction(Icons.Rounded.ContentCopy, s.copyNumber, { actions.copy(number) }, size = 56.dp, labelWidth = 74.dp)
        if (contact == null) {
            GlassAction(Icons.Rounded.PersonAdd, s.addToContacts, { actions.addContact(number) }, size = 56.dp, labelWidth = 74.dp)
        } else {
            GlassAction(Icons.AutoMirrored.Rounded.OpenInNew, s.openContact, { actions.openContact(contact) }, size = 56.dp, labelWidth = 74.dp)
        }
    }
    extra()
    val blocked = state.isBlocked(number)
    SheetRow(
        Icons.Rounded.Block, if (blocked) s.unblockNumber else s.blockNumber,
        { if (blocked) actions.unblock(number) else actions.block(number) },
        color = if (blocked) null else g.red,
    )
}

/**
 * 1.3.5: "Video call" and "WhatsApp" of a profile (Contacts, or Recents resolved to its contact).
 * Video call is shown for contacts only and always opens the chooser sheet; WhatsApp is shown when
 * WhatsApp (or Business) is installed and there is a chat to open (the contact's WhatsApp row, or
 * a valid number for wa.me, also for numbers that are not contacts). The app rows are read off the
 * main thread when the profile opens and cached per profile.
 */
@Composable
private fun AppActionsRow(state: DialerState, actions: DialerActions, contact: Contact?, number: String?) {
    val s = LocalStrings.current
    val key = com.neondialer.app.logic.AppCalls.targetKey(contact?.id, number)
    val gen = state.appTargetsGen
    androidx.compose.runtime.LaunchedEffect(key, gen) { actions.loadAppTargets(contact, number) }
    val whatsApp = state.appTargets[key]?.whatsApp
    if (contact == null && whatsApp == null) return
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        if (contact != null) {
            GlassAction(Icons.Rounded.Videocam, s.videoCall, { actions.openVideoCall(contact, number) }, size = 56.dp, labelWidth = 84.dp)
        }
        if (whatsApp != null) {
            GlassAction(
                Icons.AutoMirrored.Rounded.Chat, s.whatsApp, { actions.startAppCall(whatsApp) },
                size = 56.dp, tint = Color(0xFF25D366).copy(alpha = 0.92f), labelWidth = 84.dp,
            )
        }
    }
}

@Composable
fun CallDetailsSheet(state: DialerState, actions: DialerActions) {
    val group: CallGroup? = state.detailsGroup
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassSheet(visible = group != null, onDismiss = { state.detailsGroup = null }) {
        if (group != null) {
            val contact = if (group.number.isBlank()) null else state.contactFor(group.number)
            SheetHeader(contact?.name ?: group.name, group.number, contact?.photoUri ?: group.latest.photoUri)
            if (group.number.isNotBlank()) {
                ActionsRow(group.number, contact, actions, state, extra = {
                    // 1.3.5: Video call / WhatsApp here too (the number resolved to its contact).
                    if (!com.neondialer.app.logic.NumberHistory.isPrivate(group.number)) AppActionsRow(state, actions, contact, group.number)
                }) { state.detailsGroup = null }
            }
            Spacer(Modifier.height(6.dp))
            Text(s.callDetails, style = MaterialTheme.typography.titleSmall, color = g.textDim, modifier = Modifier.padding(horizontal = 8.dp))
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).glass(RoundedCornerShape(20.dp), blur = false).padding(vertical = 4.dp)) {
                group.calls.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val tint = when {
                            CallType.isMissedLike(c.type) -> g.red
                            c.type == CallType.OUTGOING -> g.accent
                            else -> g.green
                        }
                        Icon(typeIcon(c.type), null, tint = tint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(typeLabel(c.type, s), style = MaterialTheme.typography.bodyMedium, color = g.text, modifier = Modifier.weight(1f))
                        if (c.durationSec > 0) {
                            Text(s.digits(PhoneFormat.formatDuration(c.durationSec)), style = MaterialTheme.typography.bodySmall, color = g.textDim)
                            Spacer(Modifier.width(12.dp))
                        }
                        Text(DateText.full(c.date, s, com.neondialer.app.ui.theme.LocalSettings.current.jalali), style = MaterialTheme.typography.bodySmall, color = g.textDim)
                    }
                }
            }
            // 1.3.0: every call with this number on its own glass sheet.
            SheetRow(Icons.Rounded.History, s.viewFullHistory, {
                state.historyCalls = com.neondialer.app.logic.NumberHistory.historyFor(group, emptyList())
                state.historySims = emptyMap()
                state.historyGroup = group
                state.detailsGroup = null
                actions.loadNumberHistory(group)
            })
            // 1.4.0: only this entry (the calls of the row you opened), the same as a row swipe.
            SheetRow(Icons.Rounded.Delete, s.deleteThisEntry, {
                actions.deleteCalls(group.calls.map { it.id }); state.detailsGroup = null
            }, color = g.red)
            // 1.3.0: deletes the number's whole history (all its calls), not only this entry.
            val privateNumber = com.neondialer.app.logic.NumberHistory.isPrivate(group.number)
            SheetRow(Icons.Rounded.DeleteForever, if (privateNumber) s.deleteFromLog else s.deleteNumberHistory, {
                actions.deleteNumberHistory(group); state.detailsGroup = null
            }, color = g.red)
        }
    }
}

/**
 * 1.3.0 "View full history": every call-log entry of one number (private numbers: the grouped
 * entries only), newest first, with type, date and time, duration and the SIM on dual-SIM phones.
 * A call button on top, "Delete this number's history" at the bottom. Mirrors in RTL; the number
 * itself stays LTR.
 */
@Composable
fun NumberHistorySheet(state: DialerState, actions: DialerActions) {
    val group: CallGroup? = state.historyGroup
    val s = LocalStrings.current
    val g = LocalGlass.current
    val close = { state.historyGroup = null; state.historyCalls = emptyList(); state.openPlayer = null }
    GlassSheet(visible = group != null, onDismiss = close) {
        if (group != null) {
            val privateNumber = com.neondialer.app.logic.NumberHistory.isPrivate(group.number)
            val contact = if (privateNumber) null else state.contactFor(group.number)
            SheetHeader(contact?.name ?: group.name, group.number, contact?.photoUri ?: group.latest.photoUri)
            if (!privateNumber) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
                    GlassAction(Icons.Rounded.Call, s.call, { actions.call(group.number); close() }, size = 56.dp, tint = g.green.copy(alpha = 0.92f), labelWidth = 74.dp)
                }
                AppActionsRow(state, actions, contact, group.number)
            }
            Text(
                s.callHistoryTitle + "  ·  " + s.digits(state.historyCalls.size.toString()),
                style = MaterialTheme.typography.titleSmall, color = g.textDim, modifier = Modifier.padding(horizontal = 8.dp),
            )
            val jalali = com.neondialer.app.ui.theme.LocalSettings.current.jalali
            // 1.3.5: call id -> its recordings (same number + time window).
            val contactName = contact?.name
            val recByCall = androidx.compose.runtime.remember(state.historyCalls, state.recordings, contactName) {
                com.neondialer.app.recording.RecordingMatch.assign(state.historyCalls, state.recordings) { c -> listOf(c.name, contactName) }
            }
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).glass(RoundedCornerShape(20.dp), blur = false).padding(vertical = 4.dp)) {
                state.historyCalls.forEach { c ->
                    val recs = recByCall[c.id].orEmpty()
                    val playerKey = "h:" + c.id
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val tint = when {
                            CallType.isMissedLike(c.type) -> g.red
                            c.type == CallType.OUTGOING -> g.accent
                            else -> g.green
                        }
                        Icon(typeIcon(c.type), null, tint = tint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(typeLabel(c.type, s), style = MaterialTheme.typography.bodyMedium, color = g.text)
                            Text(
                                DateText.full(c.date, s, jalali),
                                style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val sim = c.accountId?.let { state.historySims[it] }
                        if (sim != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SimCard, null, tint = g.textDim, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(sim, style = MaterialTheme.typography.labelSmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 72.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        if (c.durationSec > 0) {
                            Text(s.digits(PhoneFormat.formatDuration(c.durationSec)), style = MaterialTheme.typography.bodySmall, color = g.textDim)
                        }
                        if (recs.isNotEmpty()) {
                            Spacer(Modifier.width(4.dp))
                            RecordingBadge(state.openPlayer == playerKey, { state.openPlayer = if (state.openPlayer == playerKey) null else playerKey })
                        }
                        // 1.4.0: delete only this one call-log entry (plus the recordings linked to it).
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .clickable(role = Role.Button, onClickLabel = s.deleteThisEntry) { actions.deleteCalls(listOf(c.id)) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Delete, s.deleteThisEntry, tint = g.red.copy(alpha = 0.85f), modifier = Modifier.size(18.dp)) }
                    }
                    if (recs.isNotEmpty() && state.openPlayer == playerKey) {
                        recs.forEach { r ->
                            // 1.4.0: the inline player can delete just this one file (confirm first).
                            RecordingPlayer(
                                r, { u -> state.openPlayer = null; actions.recordingMissing(u) }, Modifier.padding(horizontal = 10.dp),
                                onDelete = { state.confirmDeleteRecording = r },
                            )
                        }
                    }
                }
            }
            SheetRow(Icons.Rounded.Delete, if (privateNumber) s.deleteFromLog else s.deleteNumberHistory, {
                actions.deleteNumberHistory(group); close()
            }, color = g.red)
        }
    }
}

@Composable
fun ContactDetailsSheet(state: DialerState, actions: DialerActions) {
    val c: Contact? = state.detailsContact
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassSheet(visible = c != null, onDismiss = { state.detailsContact = null }) {
        if (c != null) {
            // Re-read the live contact so the star reflects toggles.
            val live = state.contacts.firstOrNull { it.id == c.id } ?: c
            SheetHeader(live.name, null, live.photoUri)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Row(
                    Modifier.padding(top = 8.dp).clip(RoundedCornerShape(50)).clickable { actions.toggleStar(live) }.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (live.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, tint = Color(0xFFFFC94D), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (live.starred) s.removeFavorite else s.addFavorite, style = MaterialTheme.typography.labelLarge, color = g.text)
                }
            }
            // 1.3.5: Video call (always the chooser sheet) and WhatsApp (opens the chat).
            AppActionsRow(state, actions, live, null)
            live.phones.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).glass(RoundedCornerShape(20.dp), blur = false)
                        .clickable { actions.call(p.number); state.detailsContact = null }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        NumberText(p.number, MaterialTheme.typography.titleMedium, g.text)
                        Text(phoneTypeLabel(p.type, p.label, s), style = MaterialTheme.typography.bodySmall, color = g.textDim)
                    }
                    Icon(
                        Icons.Rounded.Sms, s.message, tint = g.text,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { actions.sms(p.number) }.padding(9.dp),
                    )
                    Icon(
                        Icons.Rounded.ContentCopy, s.copyNumber, tint = g.text,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { actions.copy(p.number) }.padding(10.dp),
                    )
                    Box(
                        Modifier.size(40.dp).glass(CircleShape, tint = g.green.copy(alpha = 0.92f), blur = false),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Call, s.call, tint = Color.White, modifier = Modifier.size(20.dp)) }
                }
            }
            SheetRow(Icons.AutoMirrored.Rounded.OpenInNew, s.openContact, { actions.openContact(live) })
            SheetRow(Icons.Rounded.Edit, s.editContact, { actions.editContact(live) })
            SheetRow(Icons.Rounded.Share, s.shareContact, { actions.shareContact(live) })
            live.primaryNumber?.let { n ->
                val blocked = state.isBlocked(n)
                SheetRow(Icons.Rounded.Block, if (blocked) s.unblockNumber else s.blockNumber, {
                    if (blocked) actions.unblock(n) else actions.block(n)
                }, color = if (blocked) null else g.red)
            }
            SheetRow(Icons.Rounded.DeleteForever, s.deleteContact, { state.confirmDeleteContact = live }, color = g.red)
        }
    }
    DeleteContactDialog(state, actions)
}

/** "Delete contact?" confirmation; the delete itself asks for WRITE_CONTACTS when needed. */
@Composable
fun DeleteContactDialog(state: DialerState, actions: DialerActions) {
    val c = state.confirmDeleteContact ?: return
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassDialog(onDismiss = { state.confirmDeleteContact = null }, title = s.deleteContactTitle) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name, c.photoUri, 40.dp)
            Spacer(Modifier.width(12.dp))
            Text(c.name, style = MaterialTheme.typography.titleMedium, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(s.deleteContactConfirm, style = MaterialTheme.typography.bodyMedium, color = g.textDim)
        DialogButtons(
            s.delete, { state.confirmDeleteContact = null; state.detailsContact = null; actions.deleteContact(c) },
            s.cancel, { state.confirmDeleteContact = null }, destructive = true,
        )
    }
}

/** Dual-SIM chooser shown before placing a call when no default SIM is set. */
@Composable
fun SimPickerDialog(state: DialerState, actions: DialerActions) {
    val pick = state.simPick ?: return
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassDialog(onDismiss = { state.simPick = null }, title = s.chooseSim) {
        NumberText(pick.number, MaterialTheme.typography.bodyLarge, g.textDim)
        pick.options.forEach { o ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .clickable { state.simPick = null; actions.callWith(pick.number, o) }
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SimCard, null, tint = if (o.color != 0) Color(o.color) else g.accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(o.label, style = MaterialTheme.typography.titleMedium, color = g.text)
                    o.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = g.textDim) }
                }
            }
        }
    }
}

/** 1.3.0: the system "default phone app" request was not shown (EMUI / ColorOS): manual steps. */
@Composable
fun DefaultHintDialog(state: DialerState, actions: DialerActions) {
    if (!state.defaultHint) return
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassDialog(onDismiss = { state.defaultHint = false }, title = s.defaultHintTitle) {
        Text(s.defaultHintBody, style = MaterialTheme.typography.bodyMedium, color = g.textDim)
        DialogButtons(s.openSettings, { actions.openDefaultAppsSettings() }, s.cancel, { state.defaultHint = false })
    }
}

/** 1.3.0: one-time optional tip for phones that stop background apps (Huawei, Realme, ...). */
@Composable
fun BackgroundTipDialog(state: DialerState, actions: DialerActions) {
    if (!state.backgroundTip) return
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassDialog(onDismiss = { state.backgroundTip = false }, title = s.bgTipTitle) {
        Text(s.bgTipBody, style = MaterialTheme.typography.bodyMedium, color = g.textDim)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            Text(
                s.notNow, color = g.textDim, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(role = Role.Button) { state.backgroundTip = false }.padding(12.dp),
            )
            Text(
                s.bgTipAutostart, color = g.accent, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(role = Role.Button) { actions.openAutostartSettings() }.padding(12.dp),
            )
            Text(
                s.bgTipBattery, color = g.accent, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(role = Role.Button) { actions.openBatterySettings() }.padding(12.dp),
            )
        }
    }
}

/**
 * 1.3.5: "Video call" chooser, always opened by the button (also for one option): every app
 * video-call entry of this contact (app icon + name, the row's own text below), plus the carrier
 * video call when a SIM supports it; none -> the message inside the sheet.
 */
@Composable
fun VideoCallSheet(state: DialerState, actions: DialerActions) {
    val key = state.videoSheetKey
    // null while the contact's rows are still being read (a few ms; the sheet opens at once).
    val options = key?.let { state.appTargets[it]?.video }
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassSheet(visible = key != null, onDismiss = { state.videoSheetKey = null }) {
        if (key != null) {
            Text(
                s.chooseVideoApp, style = MaterialTheme.typography.titleMedium, color = g.text,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), textAlign = TextAlign.Center,
            )
            if (options != null && options.isEmpty()) {
                Text(
                    s.noVideoApps, style = MaterialTheme.typography.bodyMedium, color = g.textDim, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp),
                )
            }
            options.orEmpty().forEach { o ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).glass(RoundedCornerShape(20.dp), blur = false)
                        .clickable(role = Role.Button) { actions.startAppCall(o) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(o)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(o.label, style = MaterialTheme.typography.titleMedium, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        o.detail?.let { d ->
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(d, style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Icon(Icons.Rounded.Videocam, null, tint = g.accent, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** The app's launcher icon (from the package manager), or a glass video badge (carrier call / not readable). */
@Composable
private fun AppIcon(o: com.neondialer.app.logic.VideoCallOption) {
    val g = LocalGlass.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val bmp = androidx.compose.runtime.remember(o.packageName) {
        o.packageName?.let { pkg ->
            runCatching {
                context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
    }
    if (bmp != null) {
        androidx.compose.foundation.Image(bmp, null, Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)))
    } else {
        Box(Modifier.size(40.dp).glass(CircleShape, tint = g.accent.copy(alpha = 0.9f), blur = false), contentAlignment = Alignment.Center) {
            Icon(if (o.kind == com.neondialer.app.logic.VideoCallOption.Kind.CARRIER_VIDEO) Icons.Rounded.SimCard else Icons.Rounded.Videocam, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}
