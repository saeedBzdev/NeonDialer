package com.neondialer.app.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.Contact
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.logic.CallType
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.GlassColors
import com.neondialer.app.ui.theme.LocalFlatGlass
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.ui.theme.liquidRim
import com.neondialer.app.ui.theme.softShadow

/**
 * 1.6.0 "Personalized Profiles": the contact / number profile from the new design — a themed,
 * softly blurred glass sheet with a floating glass top bar (back, share, edit), the avatar with
 * its presence dot, the name and "Last seen recently", four capsule glass actions
 * (Message, Call, Video call, Private) and a translucent bio card. The call details card and
 * the history / delete rows continue below the bio, so nothing the old sheets offered is lost.
 *
 * The theme-matched backdrop is painted by the sheet itself (soft radial colour clouds built from
 * the active theme's background and blob/accent palette, plus dot grain), so it
 * is already "out of focus" and the glass pieces on top are translucent tint + sheen + rim over it.
 * No Haze source/effect lives inside the sheet: Haze 2.2 refuses a blur node that draws inside its
 * own source ("Modifier.hazeEffect nodes cannot draw an ancestor Modifier.hazeSource"), which
 * crashed the profile on phones with live blur. Keeping the sheet self-contained also means its
 * scroll never re-blurs a screen-sized layer.
 */
@Composable
fun ProfileSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onShare: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val g = LocalGlass.current
    if (visible) BackHandler(onBack = onDismiss)
    AnimatedVisibility(visible, enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = if (g.dark) 0.5f else 0.28f))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
        )
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible,
            enter = slideInVertically(tween(360)) { it / 3 } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(240)) { it / 3 } + fadeOut(tween(180)),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.BottomCenter) {
                val maxH = (maxHeight - 8.dp).coerceAtLeast(240.dp)
                val shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 34.dp, bottomEnd = 34.dp)
                Box(
                    Modifier.widthIn(max = 560.dp).fillMaxWidth()
                        .navigationBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp)
                        .heightIn(max = maxH)
                        .softShadow(shape, g.shadow, blur = 28.dp, dy = 12.dp)
                        .clip(shape),
                ) {
                    // Theme-matched backdrop: pre-softened colour clouds drawn by the sheet itself.
                    Box(
                        Modifier.matchParentSize()
                            .drawWithCache {
                                val dots = dotTile()
                                val base = Brush.verticalGradient(profileBase(g))
                                val blobs = profileBlobs(g)
                                onDrawBehind {
                                    drawRect(base)
                                    val r = maxOf(size.width, size.height)
                                    blobs.forEach { b ->
                                        val c = androidx.compose.ui.geometry.Offset(size.width * b.x, size.height * b.y)
                                        val rad = r * b.r
                                        drawCircle(
                                            Brush.radialGradient(listOf(b.color, b.color.copy(alpha = 0f)), center = c, radius = rad),
                                            radius = rad,
                                            center = c,
                                        )
                                    }
                                    drawRect(androidx.compose.ui.graphics.ShaderBrush(ImageShader(dots, TileMode.Repeated, TileMode.Repeated)), size = size, alpha = if (g.dark) 0.07f else 0.10f)
                                }
                            },
                    )
                    // Self-contained glass: no Haze state flows into the sheet (see the class comment),
                    // and anything glass nested in the content stays flat/translucent.
                    CompositionLocalProvider(LocalHazeState provides null, LocalFlatGlass provides true) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp).padding(top = 64.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            content = content,
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProfileRoundButton(Icons.AutoMirrored.Rounded.ArrowBack, LocalStrings.current.back, onClick = onDismiss)
                            Spacer(Modifier.weight(1f))
                            if (onShare != null) ProfileRoundButton(Icons.Rounded.Share, LocalStrings.current.shareContact, onClick = onShare)
                            if (onEdit != null) {
                                Spacer(Modifier.width(8.dp))
                                ProfileRoundButton(Icons.Rounded.Edit, LocalStrings.current.editContact, onClick = onEdit)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun dotTile(): androidx.compose.ui.graphics.ImageBitmap {
    val cell = 16
    val bmp = androidx.compose.ui.graphics.ImageBitmap(cell, cell)
    val canvas = androidx.compose.ui.graphics.Canvas(bmp)
    val paint = androidx.compose.ui.graphics.Paint().apply {
        color = Color.White
        isAntiAlias = true
    }
    canvas.drawCircle(androidx.compose.ui.geometry.Offset(3f, 3f), 1.4f, paint)
    return bmp
}

private class Blob(val color: Color, val x: Float, val y: Float, val r: Float)

private fun profileBase(g: GlassColors): List<Color> {
    // Theme-derived backdrop: the profile sheet sits on the app's own surface colours (light/dark,
    // NEON, Glass and the Material You Expressive palette) instead of a fixed warm palette.
    val top = g.bgTop
    val bottom = g.bgBottom
    val mid = androidx.compose.ui.graphics.lerp(top, bottom, 0.45f)
    val mid2 = androidx.compose.ui.graphics.lerp(mid, bottom, 0.55f)
    return listOf(top, mid, mid2, bottom)
}

/**
 * Theme-coloured colour clouds (the app's own blob palette: accent pair, or the Material You
 * containers) over the backdrop. X/Y fractions and radii are unchanged from the original layout.
 */
private fun profileBlobs(g: GlassColors): List<Blob> {
    val c = when {
        g.solid -> if (g.dark) 0.30f else 0.55f
        g.dark -> 0.32f
        else -> 0.78f
    }
    val b = g.blobs.ifEmpty { listOf(g.accent, g.accent2, g.accent, g.accent2) }
    fun col(i: Int): Color = b[i % b.size]
    return listOf(
        Blob(col(0).copy(alpha = c), 0.02f, 0.04f, 0.55f),
        Blob(col(1).copy(alpha = c * 0.9f), 0.98f, 0.12f, 0.52f),
        Blob(col(2).copy(alpha = c * 0.75f), 0.12f, 0.52f, 0.46f),
        Blob(col(3).copy(alpha = c), 0.02f, 0.98f, 0.62f),
        Blob(col(0).copy(alpha = c * 0.65f), 0.95f, 0.95f, 0.60f),
        Blob(col(1).copy(alpha = c * 0.55f), 0.80f, 0.55f, 0.42f),
    )
}

/** Ink used on the profile backdrop: the theme's own text colour (readable on light, dark and tonal). */
@Composable
private fun profileInk(): Color = LocalGlass.current.text

/** Glass tint of the capsule buttons and the floating chrome, taken from the theme's strong glass tint. */
@Composable
private fun capsuleTint(): Color {
    val g = LocalGlass.current
    if (g.solid) return g.glassFillStrong
    return g.glassFillStrong.copy(alpha = (g.glassFillStrong.alpha * 1.3f).coerceIn(0.24f, 0.94f))
}

/** Soft card tint from the theme's glass fill; solid (Material You) styles use the tonal surface. */
@Composable
private fun cardTint(): Color {
    val g = LocalGlass.current
    if (g.solid) return g.glassFill
    return g.glassFill.copy(alpha = (g.glassFill.alpha * 1.55f).coerceIn(0.12f, 0.94f))
}

/** Tint of a capsule while pressed: a touch brighter (and more opaque) so the touch reads on flat glass. */
@Composable
private fun capsuleTintPressed(): Color {
    val g = LocalGlass.current
    if (g.solid) return g.glassFill
    val base = capsuleTint()
    return base.copy(alpha = (base.alpha + 0.16f).coerceAtMost(1f))
}

@Composable
private fun ProfileRoundButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    val ink = profileInk()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.55f, stiffness = 520f), label = "round")
    Box(
        Modifier.size(44.dp).scale(scale)
            .softShadow(CircleShape, g.shadow, blur = 10.dp, dy = 4.dp)
            // blur = false: the backdrop is already soft, so the bubble is translucent tint (no Haze layer)
            .glass(CircleShape, strong = pressed, tint = if (pressed) capsuleTintPressed() else capsuleTint(), blur = false)
            .liquidRim(CircleShape, g.dark, 0.9f)
            .clickable(src, null, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = ink, modifier = Modifier.size(21.dp))
    }
}

/**
 * One of the four large capsule glass buttons of the design: a 64×46 dp pill with a black
 * (ink) glyph and a small label right under it. Pressing squashes it slightly and raises the
 * glass strength — the same spring language as the app's premium glass buttons.
 */
@Composable
private fun CapsuleAction(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val g = LocalGlass.current
    val ink = profileInk()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "capsule")
    val shape = RoundedCornerShape(50)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(80.dp)) {
        Box(
            Modifier.width(64.dp).height(46.dp).scale(scale)
                .softShadow(shape, g.shadow, blur = 12.dp, dy = 5.dp)
                // translucent tint over the soft backdrop (flat glass, no Haze layer inside the sheet)
                .glass(shape, strong = pressed, tint = if (pressed) capsuleTintPressed() else capsuleTint(), blur = false)
                .liquidRim(shape, g.dark, 0.95f)
                .clickable(src, null, enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = ink.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label, color = ink.copy(alpha = if (enabled) 0.92f else 0.4f),
            fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

/** Translucent rounded card on the profile (bio, phones, call details, actions). */
@Composable
private fun ProfileCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp), tint = cardTint(), blur = false).padding(vertical = 4.dp),
        content = content,
    )
}

/** One tappable/detail row inside a [ProfileCard]; minimum 48 dp tall for accessibility. */
@Composable
private fun InfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = LocalGlass.current.text,
    // NOTE: onClick must stay the LAST parameter: most call sites pass it as a trailing lambda.
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val g = LocalGlass.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(interaction, null, role = Role.Button, onClickLabel = title, onClick = onClick) else Modifier)
            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint.copy(alpha = 0.8f), modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(
                subtitle, style = MaterialTheme.typography.bodySmall, color = g.textDim,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) trailing()
    }
}

/** Small 48 dp round icon button used for per-number actions (message, copy, call). */
@Composable
private fun RowIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = g.accent, modifier = Modifier.size(21.dp))
    }
}

/**
 * Full profile for a call-log group: header, four capsule actions, bio card, call details,
 * history and delete rows, plus the contact actions that were on the old call sheet.
 */
@Composable
fun CallProfileSheet(state: DialerState, actions: DialerActions) {
    val s = LocalStrings.current
    val group = state.detailsGroup
    // The sheet content must stay on screen while it slides out (group is already null then), so the
    // last opened group is kept and used for that exit frame; otherwise the sheet empties for a frame.
    val lastGroup = remember { mutableStateOf<com.neondialer.app.logic.CallGroup?>(null) }
    SideEffect { if (group != null) lastGroup.value = group }
    val shown = group ?: lastGroup.value
    val number = shown?.number.orEmpty()
    val privateNumber = number.isBlank()
    val live = remember(shown?.number, state.contacts) { if (privateNumber) null else state.contactFor(number) }
    val blocked = remember(number, state.blocked) { !privateNumber && state.isBlocked(number) }
    val title = live?.name ?: shown?.name?.takeIf { it.isNotBlank() } ?: if (privateNumber) s.privateNumber else PhoneFormat.format(number)
    val photo = live?.photoUri

    ProfileSheet(
        visible = group != null,
        onDismiss = { state.detailsGroup = null },
        onShare = if (privateNumber) null else {
            { if (live != null) actions.shareContact(live) else actions.shareText(PhoneFormat.format(number)) }
        },
        onEdit = if (privateNumber) null else {
            { if (live != null) actions.editContact(live) else actions.addContact(number) }
        },
    ) {
        if (shown == null) return@ProfileSheet
        val latest = remember(shown) { shown.calls.firstOrNull() }
        ProfileHeader(title, photo, blocked)
        if (!privateNumber) {
            Spacer(Modifier.height(22.dp))
            val videoEnabled = live != null
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                CapsuleAction(Icons.Rounded.Sms, s.message) { actions.sms(number) }
                CapsuleAction(Icons.Rounded.Call, s.call) {
                    state.detailsGroup = null
                    actions.call(number)
                }
                CapsuleAction(Icons.Rounded.Videocam, s.videoCall, enabled = videoEnabled) {
                    if (live != null) actions.openVideoCall(live, number) else actions.toast(s.noVideoApps)
                }
                CapsuleAction(
                    if (blocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    if (blocked) s.unblockNumber else s.profilePrivate,
                ) { if (blocked) actions.unblock(number) else actions.block(number) }
            }
        }
        Spacer(Modifier.height(18.dp))
        ProfileBioCard(live, shown, latest)
        Spacer(Modifier.height(14.dp))
        CallDetailsCard(shown)
        Spacer(Modifier.height(10.dp))
        ProfileCard {
            InfoRow(Icons.Rounded.History, s.viewFullHistory) {
                state.detailsGroup = null
                state.historyGroup = shown
                actions.loadNumberHistory(shown)
            }
            if (live != null) {
                InfoRow(Icons.AutoMirrored.Rounded.OpenInNew, s.openContact) { actions.openContact(live) }
            }
            if (!privateNumber) {
                InfoRow(Icons.Rounded.ContentCopy, s.copyNumber) { actions.copy(number) }
                val key = remember(live?.id, number) { com.neondialer.app.logic.AppCalls.targetKey(live?.id, number) }
                val gen = state.appTargetsGen
                LaunchedEffect(key, gen) { actions.loadAppTargets(live, number) }
                state.appTargets[key]?.whatsApp?.let { wa ->
                    InfoRow(Icons.AutoMirrored.Rounded.Chat, s.whatsApp) { actions.startAppCall(wa) }
                }
                if (live == null) InfoRow(Icons.Rounded.PersonAdd, s.addToContacts) { actions.addContact(number) }
            }
            InfoRow(Icons.Rounded.Delete, s.deleteThisEntry, tint = LocalGlass.current.red) {
                state.detailsGroup = null
                actions.deleteCalls(shown.calls.map { it.id })
            }
            if (shown.calls.isNotEmpty()) {
                InfoRow(Icons.Rounded.DeleteForever, s.deleteNumberHistory, tint = LocalGlass.current.red) {
                    state.detailsGroup = null
                    actions.deleteNumberHistory(shown)
                }
            }
        }
    }
}

/** Profile for a contact (opened from Contacts / Favorites / search), with per-number rows. */
@Composable
fun ContactProfileSheet(state: DialerState, actions: DialerActions) {
    val s = LocalStrings.current
    val contact = state.detailsContact
    // Keep the last contact for the slide-out frame (detailsContact is already null while exiting).
    val lastContact = remember { mutableStateOf<Contact?>(null) }
    SideEffect { if (contact != null) lastContact.value = contact }
    val shown = contact ?: lastContact.value
    val live = remember(shown?.id, state.contacts) { shown?.let { c -> state.contacts.firstOrNull { it.id == c.id } ?: c } }
    val number = live?.primaryNumber
    val blocked = remember(number, state.blocked) { !number.isNullOrBlank() && state.isBlocked(PhoneFormat.normalize(number)) }
    val title = live?.name ?: ""

    ProfileSheet(
        visible = contact != null && live != null,
        onDismiss = { state.detailsContact = null },
        onShare = { live?.let { actions.shareContact(it) } },
        onEdit = { live?.let { actions.editContact(it) } },
    ) {
        if (live == null) return@ProfileSheet
        ProfileHeader(title, live.photoUri, blocked)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
            CapsuleAction(Icons.Rounded.Sms, s.message, enabled = number != null) { number?.let { actions.sms(it) } }
            CapsuleAction(Icons.Rounded.Call, s.call, enabled = number != null) {
                number?.let {
                    state.detailsContact = null
                    actions.call(it)
                }
            }
            CapsuleAction(Icons.Rounded.Videocam, s.videoCall, enabled = number != null) {
                number?.let { actions.openVideoCall(live, it) }
            }
            CapsuleAction(
                if (blocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                if (blocked) s.unblockNumber else s.profilePrivate, enabled = number != null,
            ) { number?.let { if (blocked) actions.unblock(it) else actions.block(it) } }
        }
        Spacer(Modifier.height(18.dp))
        ProfileBioCard(live, null, null)
        Spacer(Modifier.height(14.dp))
        ProfileCard {
            live.phones.forEachIndexed { i, ph ->
                val label = phoneTypeLabel(ph.type, ph.label, s)
                InfoRow(
                    Icons.Rounded.Call, PhoneFormat.format(ph.number), label,
                    onClick = {
                        state.detailsContact = null
                        actions.call(ph.number)
                    },
                    trailing = {
                        RowIconButton(Icons.Rounded.Sms, s.message) { actions.sms(ph.number) }
                        RowIconButton(Icons.Rounded.ContentCopy, s.copyNumber) { actions.copy(ph.number) }
                    },
                )
                if (i != live.phones.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 46.dp, end = 14.dp).height(1.dp).background(LocalGlass.current.text.copy(alpha = 0.10f)))
            }
            if (live.phones.isNotEmpty()) Box(Modifier.fillMaxWidth().height(1.dp).background(LocalGlass.current.text.copy(alpha = 0.10f)))
            val fav = live.starred
            InfoRow(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, if (fav) s.removeFavorite else s.addFavorite) {
                actions.toggleStar(live)
            }
            val key = remember(live.id) { com.neondialer.app.logic.AppCalls.targetKey(live.id, null) }
            val gen = state.appTargetsGen
            LaunchedEffect(key, gen) { actions.loadAppTargets(live, null) }
            state.appTargets[key]?.whatsApp?.let { wa ->
                InfoRow(Icons.AutoMirrored.Rounded.Chat, s.whatsApp) { actions.startAppCall(wa) }
            }
            // 1.6.0 regression fix: ask first, like the other destructive rows ("Delete contact?").
            // The dialog clears detailsContact itself once the contact is really deleted.
            InfoRow(Icons.Rounded.Delete, s.deleteContact, tint = LocalGlass.current.red) {
                state.confirmDeleteContact = live
            }
        }
    }
}

@Composable
private fun ColumnScope.ProfileHeader(title: String, photo: String?, blocked: Boolean) {
    val g = LocalGlass.current
    val ink = profileInk()
    val ring = g.container
    Box(contentAlignment = Alignment.Center) {
        Avatar(title, photo, 108.dp)
        // Presence dot, bottom-right like the design.
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 4.dp).size(24.dp)
                .clip(CircleShape).background(ring).padding(4.dp).clip(CircleShape)
                .background(if (blocked) g.red else Color(0xFF9C9A98)),
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        title, color = ink, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold,
        maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(3.dp))
    Text(LocalStrings.current.lastSeenRecently, color = ink.copy(alpha = 0.62f), fontSize = 14.sp, lineHeight = 19.sp, maxLines = 1)
}

@Composable
private fun ColumnScope.ProfileBioCard(contact: Contact?, group: com.neondialer.app.logic.CallGroup?, latest: com.neondialer.app.logic.CallEntry?) {
    val s = LocalStrings.current
    val ink = profileInk()
    val bio = remember(contact, group, latest, s) {
        val types = contact?.phones?.map { phoneTypeLabel(it.type, it.label, s) }?.distinct().orEmpty()
        when {
            types.isNotEmpty() -> types.joinToString(" · ")
            latest != null -> typeLabel(latest.type, s)
            else -> "—"
        }
    }
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp), tint = cardTint(), blur = false).padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(s.profileBio, color = ink.copy(alpha = 0.58f), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(bio, color = ink.copy(alpha = 0.9f), fontSize = 15.5.sp, lineHeight = 21.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** Call details card: time, type and duration of the latest call, same data as the old sheet. */
@Composable
private fun CallDetailsCard(group: com.neondialer.app.logic.CallGroup) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val latest = remember(group) { group.calls.firstOrNull() } ?: return
    val jalali = com.neondialer.app.ui.theme.LocalSettings.current.jalali
    val tint = when {
        CallType.isMissedLike(latest.type) -> g.red
        latest.type == CallType.OUTGOING -> g.accent
        else -> g.green
    }
    Column(Modifier.fillMaxWidth()) {
        Text(
            s.callDetails, color = g.textDim, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp),
        )
        ProfileCard {
            InfoRow(
                typeIcon(latest.type), typeLabel(latest.type, s), tint = tint,
                subtitle = if (latest.durationSec > 0) s.digits(PhoneFormat.formatDuration(latest.durationSec)) else null,
            )
            InfoRow(Icons.Rounded.History, DateText.full(latest.date, s, jalali))
        }
    }
}
