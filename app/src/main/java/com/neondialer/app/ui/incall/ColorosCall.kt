package com.neondialer.app.ui.incall

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.i18n.Lang
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.logic.T9
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.recording.RecordingUi
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.LocalSettings
import com.neondialer.app.ui.theme.softShadow
import androidx.compose.foundation.clickable

/**
 * ColorOS 17 in-call screen (active call), ported from the one-dialer reference implementation:
 * big left/right-aligned caller block + round photo, a row of large circular frosted-glass
 * controls with icons and labels, a fixed bottom row (round Speaker, red stadium End pill,
 * round Dial pad) and a DTMF keypad that takes over the header area.
 */

/** ColorOS 17 End pill red (one-dialer `endRed`). */
internal val ColorosEndRed = Color(0xFFDB382C)

@Composable
private fun colorosInk(): Color = if (LocalGlass.current.dark) Color.White else Color(0xFF111114)

@Composable
private fun colorosInverse(): Color = if (LocalGlass.current.dark) Color(0xFF111114) else Color.White

/**
 * The frosted "milky" body of a ColorOS control: translucent wash, diagonal sheen, soft bottom
 * glow and a bright top rim (no live blur — the call backdrop behind is already soft, so this is
 * crisp and cheap, exactly like one-dialer's cached CallBodyArtwork).
 */
@Composable
private fun Modifier.colorosGlass(shape: Shape, enabled: Boolean = true, strong: Boolean = false): Modifier {
    val ink = colorosInk()
    val light = !LocalGlass.current.dark
    val wash = if (light) 0.34f else 1f
    val rimScale = if (light) 0.55f else 1f
    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val path = Path().apply { addOutline(outline) }
        val k = (if (strong) 1.3f else 1f) * (if (enabled) 1f else 0.22f)
        val body = Brush.verticalGradient(
            0f to ink.copy(alpha = 0.25f * k * wash),
            0.38f to ink.copy(alpha = 0.11f * k * wash),
            0.68f to ink.copy(alpha = 0.08f * k * wash),
            1f to ink.copy(alpha = 0.21f * k * wash),
        )
        val sheen = Brush.linearGradient(
            0f to ink.copy(alpha = 0.26f * k * wash),
            0.55f to Color.Transparent,
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.95f, size.height * 0.62f),
        )
        val bloom = Brush.verticalGradient(
            0.42f to Color.Transparent,
            0.80f to ink.copy(alpha = 0.07f * k * wash),
            1f to ink.copy(alpha = 0.26f * k * wash),
        )
        val rim = Brush.verticalGradient(
            0f to ink.copy(alpha = 0.62f * rimScale * (if (enabled) 1f else 0.6f)),
            0.35f to ink.copy(alpha = 0.16f * rimScale),
            0.72f to ink.copy(alpha = 0.08f * rimScale),
            1f to ink.copy(alpha = 0.40f * rimScale * (if (enabled) 1f else 0.6f)),
        )
        val rimW = 1.4.dp.toPx()
        val bloomW = minOf(size.width, size.height) * 0.16f
        onDrawBehind {
            clipPath(path) {
                drawRect(body)
                drawRect(sheen)
                drawRect(bloom)
            }
            drawPath(path, rim, style = Stroke(rimW))
            clipPath(path) {
                drawPath(path, bloom, style = Stroke(bloomW))
            }
            if (!enabled) drawPath(path, ink.copy(alpha = 0.38f), style = Stroke(1.2.dp.toPx()))
        }
    }
}

/**
 * Red End pill body (one-dialer `_RaisedBody`): raised body gradient, warm under-glow along the
 * bottom edge and a light top lip, clipped to the stadium shape.
 */
@Composable
internal fun Modifier.colorosEndPill(shape: Shape): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val h = size.height
    val body = Brush.verticalGradient(
        0f to Color(0xFFD03327),
        0.26f to Color(0xFFD63529),
        0.62f to ColorosEndRed,
        1f to ColorosEndRed,
        startY = 0f,
        endY = h,
    )
    val under = Color(0xFFFF5A48)
    val top = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.34f),
        0.45f to Color.Transparent,
        startY = 0f,
        endY = h * 0.5f,
    )
    val steps = 6
    val stepW = h * 0.055f
    onDrawBehind {
        drawPath(path, body)
        clipPath(path) {
            for (i in 1..steps) {
                val t = i / steps.toFloat()
                drawPath(
                    path,
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        0.75f to under.copy(alpha = 0.05f + 0.06f * t),
                        1f to under.copy(alpha = 0.16f + 0.20f * t),
                        startY = 0f,
                        endY = h,
                    ),
                    style = Stroke(stepW * i),
                )
            }
            drawPath(path, top, style = Stroke(2.4.dp.toPx()))
        }
    }
}

/** Round ColorOS control: circular glass body, icon about 42% of the circle, label below. */
@Composable
internal fun ColorosAction(
    spec: CallBtnSpec,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val ink = colorosInk()
    val inv = colorosInverse()
    val dark = LocalGlass.current.dark
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(
        if (pressed) 0.90f else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "colorosPress",
    )
    val fill by animateFloatAsState(if (spec.selected) 1f else 0f, tween(220), label = "colorosFill")
    val tint by animateColorAsState(
        if (spec.selected) inv else ink.copy(alpha = if (spec.enabled) 1f else 0.42f),
        tween(220), label = "colorosTint",
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(size).scale(sc)
                .then(if (spec.enabled) Modifier.softShadow(CircleShape, Color.Black.copy(alpha = if (dark) 0.30f else 0.12f), blur = 16.dp, dy = 6.dp) else Modifier)
                .colorosGlass(CircleShape, enabled = spec.enabled)
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = src, indication = null, enabled = spec.enabled,
                    role = Role.Button, onClickLabel = spec.label, onClick = spec.onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // selected: a white disc grows from the icon (one-dialer's "white fill grows" state)
            if (fill > 0f) {
                Box(
                    Modifier.matchParentSize().graphicsLayer {
                        val f = 0.35f + 0.65f * fill
                        scaleX = f; scaleY = f; alpha = fill
                    }.clip(CircleShape).background(ink),
                )
            }
            Icon(spec.icon, null, tint = tint, modifier = Modifier.size(size * 0.42f))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            spec.label, color = ink.copy(alpha = if (spec.enabled) 0.86f else 0.38f),
            fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Red stadium End pill with its label underneath. */
@Composable
private fun ColorosEndPill(label: String, height: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = colorosInk()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "endPress")
    val shape = RoundedCornerShape(50)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth(0.875f).height(height).scale(sc)
                .softShadow(shape, ColorosEndRed.copy(alpha = 0.30f), blur = 18.dp, dy = 6.dp)
                .colorosEndPill(shape)
                .clip(shape)
                .combinedClickable(
                    interactionSource = src, indication = null, role = Role.Button,
                    onClickLabel = label, onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(height * 0.52f))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label, color = ink.copy(alpha = 0.86f), fontSize = 12.sp, lineHeight = 15.sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

/** DTMF keypad shown above the fixed bottom row: display line + 3x4 stadium glass keys. */
@Composable
internal fun ColorosKeypad(typed: String, small: Boolean, onKey: (Char) -> Unit) {
    val ink = colorosInk()
    val s = LocalStrings.current
    val persian = s.lang.arabicScript
    val turkish = s.lang == Lang.TR
    val keyH = if (small) 46.dp else 56.dp
    val gap = if (small) 8.dp else 12.dp
    val keyShape = RoundedCornerShape(50)
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            typed.takeLast(18), color = ink, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Light,
            maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().height(44.dp),
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            listOf("123", "456", "789", "*0#").forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { k ->
                        val letters = T9.lettersFor(k, persian, turkish).takeIf { k != '0' && it.isNotEmpty() }
                        Box(
                            Modifier.weight(1f).height(keyH)
                                .softShadow(keyShape, Color.Black.copy(alpha = 0.18f), blur = 10.dp, dy = 4.dp)
                                .colorosGlass(keyShape)
                                .clip(keyShape)
                                .clickable(role = Role.Button) { onKey(k) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    k.toString(), color = ink, fontSize = 26.sp, lineHeight = 28.sp,
                                    fontWeight = FontWeight.Normal,
                                )
                                if (letters != null) {
                                    Text(
                                        letters, color = ink.copy(alpha = 0.58f), fontSize = 9.sp, lineHeight = 11.sp,
                                        fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Caller block of the ColorOS 17 screen: with a contact photo the name / number / status / timer
 * sit on the left and the round photo on the right; without one everything is centred.
 */
@Composable
private fun ColorosCallerHeader(c: CallUi, status: String, small: Boolean, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val ink = colorosInk()
    val title = callerTitle(c, s)
    val hasPhoto = c.photoUri != null
    val number = if (c.isConference) null else PhoneFormat.format(c.number).takeIf { it.isNotBlank() && c.name != null }
    val nameSize = if (small) 28.sp else 34.sp
    val align = if (hasPhoto) TextAlign.Start else TextAlign.Center

    val texts: @Composable (Modifier) -> Unit = { m ->
        Column(m, horizontalAlignment = if (hasPhoto) Alignment.Start else Alignment.CenterHorizontally) {
            Text(
                title, color = ink, fontSize = nameSize, lineHeight = (nameSize.value + 6).sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = align,
            )
            if (number != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(number, color = ink.copy(alpha = 0.72f), fontSize = 17.sp, lineHeight = 22.sp, maxLines = 1, textAlign = align)
                }
            }
            if (LocalSettings.current.showCallerInfo && c.accountLabel != null) {
                Text(c.accountLabel, color = ink.copy(alpha = 0.58f), fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1)
            }
            Spacer(Modifier.height(if (small) 6.dp else 10.dp))
            Text(
                status, color = ink.copy(alpha = 0.95f), fontSize = if (small) 18.sp else 20.sp, lineHeight = 24.sp,
                fontWeight = FontWeight.Medium, maxLines = 1, textAlign = align,
            )
        }
    }

    if (hasPhoto) {
        Row(modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Top) {
            texts(Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Avatar(title, c.photoUri, if (small) 60.dp else 76.dp)
        }
    } else {
        texts(modifier.fillMaxWidth())
    }
}

/**
 * The complete ColorOS 17 active-call layout. Everything is positioned like one-dialer's
 * CallControlPanel: header / keypad in the free area, the configured actions as rows of four
 * round buttons, then the fixed bottom row.
 */
@Composable
internal fun ColorosActiveLayout(
    primary: CallUi,
    status: String,
    held: CallUi?,
    topInset: Dp,
    small: Boolean,
    audioSpec: CallBtnSpec,
    keypadSpec: CallBtnSpec,
    actionSpecs: List<CallBtnSpec>,
    keypadOpen: Boolean,
    dtmf: String,
    onDtmf: (Char) -> Unit,
    endLabel: String,
    onEnd: () -> Unit,
    recording: RecordingUi,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalStrings.current
    val ink = colorosInk()
    val actionSize = if (small) 58.dp else 80.dp
    val sideW = if (small) 68.dp else 92.dp
    val endH = actionSize * 0.9f

    Column(modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Spacer(Modifier.height(topInset))
        if (held != null) {
            Row(
                Modifier.padding(horizontal = 14.dp).padding(bottom = 8.dp).fillMaxWidth()
                    .colorosGlass(RoundedCornerShape(24.dp)).clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onSwap).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(held.name ?: held.number, held.photoUri, 34.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(callerTitle(held, s), color = ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.onHold, color = ink.copy(alpha = 0.62f), fontSize = 12.sp)
                }
                Icon(Icons.Rounded.SwapCalls, s.swap, tint = ink)
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedContent(keypadOpen, transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(105)) }, label = "colorosKeypad") { kp ->
                if (kp) {
                    ColorosKeypad(dtmf, small) { onDtmf(it) }
                } else {
                    Box(Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = if (small) 10.dp else 30.dp)) {
                        ColorosCallerHeader(primary, status, small)
                    }
                }
            }
        }

        if (recording.active) RecordingPill(recording, Modifier.padding(bottom = 8.dp))

        if (actionSpecs.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (small) 12.dp else 18.dp),
            ) {
                actionSpecs.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { b -> ColorosAction(b, actionSize, Modifier.weight(1f)) }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Fixed bottom row: Speaker circle | red End pill | Dial pad circle
        Spacer(Modifier.height(if (small) 8.dp else 18.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Top) {
            ColorosAction(audioSpec, actionSize, Modifier.width(sideW))
            ColorosEndPill(endLabel, endH, onEnd, Modifier.weight(1f).padding(horizontal = 4.dp))
            ColorosAction(keypadSpec, actionSize, Modifier.width(sideW))
        }
        Spacer(Modifier.height(if (small) 8.dp else 20.dp))
    }
}
