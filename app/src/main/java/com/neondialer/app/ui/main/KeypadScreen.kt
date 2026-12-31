package com.neondialer.app.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.Contact
import com.neondialer.app.i18n.Lang
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.logic.T9
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.GlassCircleButton
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass

private val KEYS = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#')

@Composable
fun KeypadScreen(state: DialerState, actions: DialerActions, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val settings = com.neondialer.app.ui.theme.LocalSettings.current
    val g = LocalGlass.current
    val number = state.number
    val suggestions = remember(number, state.contacts) {
        if (number.isEmpty()) emptyList()
        else T9.rank(state.contacts, number, 3, { it.name }, { c -> c.phones.map { it.number } })
    }

    // 1.2.2 (from 1.2.1): one callbacks object for the life of the screen (it reads the number when a
    // key fires), so typing a digit no longer recomposes all twelve keys — only the display and links.
    val callbacks = remember(state, actions) {
        PadCallbacks(
            onKey = { c ->
                actions.keyFeedback(c)
                // 1.5.0 speed dial: an assigned digit 2-9 dials its contact when the pad is empty.
                val sd = if (c in '2'..'9' && state.number.isEmpty()) actions.settings().speedDial[c] else null
                if (sd != null) actions.call(sd.number) else state.number = state.number + c
            },
            onLongKey = { k ->
                if (k == '0') { actions.keyFeedback('+'); state.number = state.number + '+' }
                else if (k == '1') actions.call("voicemail:")
                // 1.5.0: long-press 2-9 assigns a speed-dial contact (picker sheet).
                else if (k in '2'..'9') state.speedDialPick = k
            },
            onCall = { val n = state.number; if (n.isNotEmpty()) actions.call(n) },
            onBackspace = { actions.keyFeedback('<'); state.number = state.number.dropLast(1) },
            onClear = { state.number = "" },
        )
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val compact = maxHeight < 600.dp
        val baseKey: Dp = when {
            maxHeight < 560.dp -> 58.dp
            compact -> 64.dp
            else -> 74.dp
        }
        val wanted = baseKey * settings.keypadScale.coerceIn(0.8f, 1.3f)
        val roomy = keypadKeySize(baseKey, settings.keypadScale, maxWidth, maxHeight, compact)
        // a large keypad that hits the height limit switches to the tighter gaps to stay big
        val tight = !compact && roomy < wanted
        val keySize = if (tight) keypadKeySize(baseKey, settings.keypadScale, maxWidth, maxHeight, true) else roomy
        val padCompact = compact || tight
        Column(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ---- suggestions (take the free space above the number; scroll if it is tight) ----
            Column(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.Bottom) {
                AnimatedVisibility(suggestions.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Column(
                        Modifier.fillMaxWidth().widthIn(max = 520.dp).glass(RoundedCornerShape(24.dp))
                            .verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    ) {
                        suggestions.forEach { c ->
                            SuggestionRow(c, number) { actions.call(bestNumber(c, number)) }
                        }
                    }
                }
                }
                Spacer(Modifier.height(8.dp))
                // ---- number display ----
                NumberDisplay(number, dotMatrix = settings.keypadFont == com.neondialer.app.data.KeypadFont.DOT ||
                    (settings.keypadSkin == com.neondialer.app.data.KeypadSkin.NOTHING && settings.keypadFont == com.neondialer.app.data.KeypadFont.AUTO), onPaste = {
                    actions.pasteText()?.let { p -> PhoneFormat.normalize(p).takeIf { it.isNotEmpty() }?.let { state.number = it } }
                })
                Row(
                    Modifier.fillMaxWidth().height(40.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (number.isNotEmpty()) {
                        val known = suggestions.any { c -> c.phones.any { PhoneFormat.sameNumber(it.number, number) } }
                        if (!known) {
                            SmallLink(Icons.Rounded.PersonAdd, s.addToContacts) { actions.addContact(number) }
                            Spacer(Modifier.width(18.dp))
                        }
                        SmallLink(Icons.Rounded.Sms, s.sendSms) { actions.sms(number) }
                    } else {
                        SmallLink(Icons.Rounded.ContentPaste, s.paste) {
                            actions.pasteText()?.let { p -> PhoneFormat.normalize(p).takeIf { it.isNotEmpty() }?.let { state.number = it } }
                        }
                    }
                }
            }
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            // ---- keypad (always LTR, like every phone), in the selected skin ----
            SkinnedKeypad(
                skin = settings.keypadSkin,
                persian = s.lang.arabicScript,
                turkish = s.lang == com.neondialer.app.i18n.Lang.TR,
                compact = padCompact,
                keySize = keySize,
                showBackspace = number.isNotEmpty(),
                labels = s.call to s.backspace,
                cb = callbacks,
                speedNames = settings.speedDial.mapValues { it.value.name },
            )
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        }
    }
    SpeedDialPicker(state, settings, actions)
}

/**
 * 1.5.0: the contact picker for a long-pressed keypad digit (2-9); choosing one stores the
 * speed-dial assignment (Settings › Keypad › Speed dial manages / removes them).
 */
@Composable
private fun SpeedDialPicker(state: DialerState, settings: com.neondialer.app.data.SettingsState, actions: DialerActions) {
    val digit = state.speedDialPick ?: return
    val s = LocalStrings.current
    val g = LocalGlass.current
    val withNumbers = remember(state.contacts) { state.contacts.filter { it.primaryNumber != null } }
    com.neondialer.app.ui.components.GlassSheet(visible = true, onDismiss = { state.speedDialPick = null }) {
        Text(
            s.speedDialPick + " " + s.digits(digit.toString()),
            style = MaterialTheme.typography.titleLarge, color = g.text, modifier = Modifier.padding(8.dp),
        )
        if (withNumbers.isEmpty()) {
            Text(s.noContacts, style = MaterialTheme.typography.bodyMedium, color = g.textDim, modifier = Modifier.padding(16.dp))
        } else {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
            ) {
                withNumbers.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button, onClickLabel = c.name) {
                                actions.updateSettings {
                                    setSpeedDial(settings.speedDial + (digit to com.neondialer.app.data.SpeedDialEntry(c.id, c.name, c.primaryNumber ?: "")))
                                }
                                state.speedDialPick = null
                                actions.toast(s.speedDialAssigned)
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(c.name, c.photoUri, 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleSmall, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(PhoneFormat.format(c.primaryNumber ?: ""), style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * Key size for the user's keypad scale (0.8..1.3), clamped so the 4 x 3 grid + call row always
 * fits: by width (3 keys + 2 gaps, iOS keys are +6 dp) and by height (5 rows + gaps, leaving
 * ~184 dp for the number display, its links and one suggestion row).
 */
fun keypadKeySize(base: Dp, scale: Float, maxWidth: Dp, maxHeight: Dp, compact: Boolean): Dp {
    val wanted = base * scale.coerceIn(0.8f, 1.3f)
    val gapH = if (compact) 22.dp else 28.dp
    val gapV = if (compact) 10.dp else 15.dp
    val byWidth = (maxWidth - 32.dp - gapH * 2) / 3 - 6.dp
    // ~136 dp number display + links, plus ~48 dp so one contact suggestion still shows
    val byHeight = (maxHeight - 184.dp - gapV * 4) / 5 - 6.dp
    return minOf(wanted, byWidth, byHeight).coerceAtLeast(44.dp)
}

private fun bestNumber(c: Contact, typed: String): String {
    val d = PhoneFormat.digitsOnly(typed)
    return c.phones.firstOrNull { PhoneFormat.digitsOnly(it.number).contains(d) }?.number ?: c.primaryNumber ?: typed
}

@Composable
private fun NumberDisplay(number: String, dotMatrix: Boolean = false, onPaste: () -> Unit) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    val shown = if (number.isEmpty()) "" else PhoneFormat.format(number).let { if (it.length >= number.length) it else number }
    val size = when {
        shown.length > 18 -> 26.sp
        shown.length > 14 -> 32.sp
        else -> 38.sp
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier.fillMaxWidth().height(64.dp)
                .combinedClickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onLongClick = onPaste, onClick = {}),
            contentAlignment = Alignment.Center,
        ) {
            if (dotMatrix && number.isNotEmpty()) {
                val shownDm = number.takeLast(14)
                DotMatrixText(shownDm, dot = if (shownDm.length > 11) 3.dp else 4.dp, color = if (g.dark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black)
            } else if (number.isEmpty()) {
                Text(s.enterNumber, style = MaterialTheme.typography.titleLarge, color = g.textDim.copy(alpha = 0.6f), fontWeight = FontWeight.Normal)
            } else {
                Text(
                    shown, fontSize = size, fontWeight = FontWeight.Medium, color = g.text, maxLines = 1,
                    overflow = TextOverflow.StartEllipsis, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = size, letterSpacing = 1.sp),
                )
            }
        }
    }
}

@Composable
private fun SmallLink(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    Row(
        Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = g.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = g.accent, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun SuggestionRow(c: Contact, typed: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    val num = bestNumber(c, typed)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(c.name, c.photoUri, 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, style = MaterialTheme.typography.titleSmall, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(PhoneFormat.format(num), style = MaterialTheme.typography.bodySmall, color = g.textDim, maxLines = 1)
            }
        }
        Icon(Icons.Rounded.Call, null, tint = g.green, modifier = Modifier.size(20.dp))
    }
}
