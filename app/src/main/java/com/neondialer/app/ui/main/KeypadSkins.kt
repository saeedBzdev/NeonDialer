package com.neondialer.app.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.KeypadFont
import com.neondialer.app.data.KeypadSkin
import com.neondialer.app.R
import com.neondialer.app.ui.theme.LocalSettings
import com.neondialer.app.ui.theme.Vazirmatn
import com.neondialer.app.ui.theme.liquidRim
import com.neondialer.app.ui.theme.softShadow
import com.neondialer.app.ui.theme.premiumGlassButton
import androidx.compose.ui.text.font.Font
import java.io.File
import com.neondialer.app.logic.T9
import com.neondialer.app.ui.theme.GlassCircleButton
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass

private val KEYS = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#')

/** Accent red used by the Nothing-inspired skin. */
val NothingRed = Color(0xFFD71921)

/** Callbacks of the dial pad. */
class PadCallbacks(
    val onKey: (Char) -> Unit,
    val onLongKey: (Char) -> Unit,
    val onCall: () -> Unit,
    val onBackspace: () -> Unit,
    val onClear: () -> Unit,
)

/**
 * The dial pad in one of the selectable skins. All skins are original drawings inspired by the
 * look of each platform's dialer (no copied assets or trademarked artwork):
 * iOS (round grey keys, letters under the digit), Pixel (Material pill keys, pill call button),
 * Huawei (flat grid with hairlines, letters beside the digit), Nothing (monochrome outlines,
 * dot-matrix digits, red accent) and Neon glass (v1 glass bubbles).
 */
@Composable
fun SkinnedKeypad(
    skin: KeypadSkin,
    persian: Boolean,
    turkish: Boolean = false,
    compact: Boolean,
    keySize: Dp,
    showBackspace: Boolean,
    labels: Pair<String, String>, // call, backspace
    cb: PadCallbacks,
    speedNames: Map<Char, String> = emptyMap(), // 1.5.0: digit -> speed-dial contact name
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        when (skin) {
            KeypadSkin.IOS -> IosPad(persian, turkish, compact, keySize, showBackspace, labels, cb, speedNames = speedNames)
            KeypadSkin.PIXEL -> PixelPad(persian, turkish, compact, keySize, showBackspace, labels, cb, speedNames = speedNames)
            KeypadSkin.HUAWEI -> HuaweiPad(persian, turkish, compact, keySize, showBackspace, labels, cb, speedNames = speedNames)
            KeypadSkin.NOTHING -> NothingPad(persian, turkish, compact, keySize, showBackspace, labels, cb, speedNames = speedNames)
            KeypadSkin.CLASSIC -> ClassicPad(persian, turkish, compact, keySize, showBackspace, labels, cb, speedNames = speedNames)
            // 1.1.0: iOS layout with Premium Glass keys (translucent 30 dp blur + bright rim)
            KeypadSkin.PREMIUM_GLASS -> IosPad(persian, turkish, compact, keySize, showBackspace, labels, cb, premium = true, speedNames = speedNames)
        }
    }
}

private fun longFor(k: Char, cb: PadCallbacks): (() -> Unit)? = when (k) {
    '0', '1' -> ({ cb.onLongKey(k) })
    // 1.5.0: long-press 2-9 opens the speed-dial contact picker
    in '2'..'9' -> ({ cb.onLongKey(k) })
    else -> null
}

/** The small speed-dial contact name drawn on an assigned key (in place of the letters). */
@Composable
private fun SpeedName(name: String, width: Dp, color: Color) {
    Text(
        name, color = color, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        fontSize = (width.value * 0.11f).sp, lineHeight = (width.value * 0.14f).sp,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.width(width),
    )
}

/** Press feedback shared by the skins: a quick squish. */
@Composable
private fun PressKey(
    modifier: Modifier,
    shape: Shape,
    fill: Color,
    pressedFill: Color,
    k: Char,
    cb: PadCallbacks,
    border: Color? = null,
    content: @Composable () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.93f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "k")
    Box(
        modifier.scale(sc).clip(shape).background(if (pressed) pressedFill else fill)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .combinedClickable(src, null, role = Role.Button, onClickLabel = k.toString(), onLongClick = longFor(k, cb), onClick = { cb.onKey(k) }),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Backspace(size: Dp, label: String, tint: Color, cb: PadCallbacks) {
    Box(
        Modifier.size(size).clip(CircleShape).combinedClickable(role = Role.Button, onClickLabel = label, onLongClick = cb.onClear, onClick = cb.onBackspace),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.AutoMirrored.Rounded.Backspace, label, tint = tint, modifier = Modifier.size(size * 0.36f)) }
}

// ----------------------------------------------------------------- iOS

@Composable
private fun IosPad(persian: Boolean, turkish: Boolean, compact: Boolean, keySize: Dp, showBack: Boolean, labels: Pair<String, String>, cb: PadCallbacks, premium: Boolean = false, speedNames: Map<Char, String> = emptyMap()) {
    val g = LocalGlass.current
    val size = keySize + 6.dp
    val hGap = if (compact) 22.dp else 28.dp
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 15.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(hGap)) {
                row.forEach { k ->
                    LiquidGlassKey(size, k.toString(), onClick = { cb.onKey(k) }, onLongClick = longFor(k, cb), premium = premium) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            KeyDigit(k, size, g.text, FontWeight.Normal, (size.value * 0.44f).sp, (size.value * 0.48f).sp, skinFamily = FontFamily.Default)
                            val sd = speedNames[k]
                            val l = T9.lettersFor(k, persian, turkish)
                            if (sd != null) SpeedName(sd, size * 0.8f, g.accent)
                            else if (k == '1') Icon(Icons.Rounded.Voicemail, null, tint = g.text, modifier = Modifier.size((size.value * 0.17f).dp))
                            else if (l.isNotEmpty()) Text(
                                l, color = g.text, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                                fontSize = (size.value * when { persian && k != '0' -> 0.12f; turkish -> 0.098f; else -> 0.125f }).sp, lineHeight = (size.value * 0.16f).sp,
                                letterSpacing = if (persian || turkish) 0.sp else 1.6.sp,
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(hGap), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(size))
            // glossy green liquid-glass call key
            LiquidGlassKey(size, labels.first, onClick = cb.onCall, colored = IosGreen, premium = premium) {
                Icon(Icons.Rounded.Call, labels.first, tint = Color.White, modifier = Modifier.size(size * 0.42f))
            }
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                if (showBack) {
                    LiquidGlassKey(size * 0.78f, labels.second, onClick = cb.onBackspace, onLongClick = cb.onClear, premium = premium) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, labels.second, tint = g.text.copy(alpha = 0.85f), modifier = Modifier.size(size * 0.30f))
                    }
                }
            }
        }
    }
}

private val IosGreen = Color(0xFF34C759)

/**
 * iOS 26 liquid-glass key: translucent frosted circle (backdrop blur where available) with a soft
 * shadow outside the shape only, a glossy light-catching rim, top gloss and bottom depth — the same
 * treatment as the glass buttons elsewhere. [colored] = a tinted glossy key (the green call key).
 */
@Composable
fun LiquidGlassKey(
    size: Dp,
    label: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    colored: Color? = null,
    premium: Boolean = false,
    content: @Composable () -> Unit,
) {
    val g = LocalGlass.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "gk")
    if (premium) {
        Box(
            Modifier.size(size).scale(sc)
                .softShadow(CircleShape, colored?.copy(alpha = 0.36f) ?: if (g.dark) Color.Black.copy(alpha = 0.42f) else Color(0xFF1C2340).copy(alpha = 0.14f), blur = 14.dp, dy = 4.dp)
                .premiumGlassButton(CircleShape, pressed = pressed, tint = colored?.copy(alpha = 0.82f))
                .combinedClickable(src, null, role = Role.Button, onClickLabel = label, onLongClick = onLongClick, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { content() }
        return
    }
    val shadow = when {
        colored != null -> colored.copy(alpha = 0.40f)
        g.dark -> Color.Black.copy(alpha = 0.45f)
        else -> Color(0xFF1C2340).copy(alpha = 0.16f)
    }
    val tint = when {
        colored != null -> null
        g.solid -> if (pressed) g.text.copy(alpha = 0.16f) else g.container
        pressed -> if (g.dark) Color.White.copy(alpha = 0.30f) else Color(0xFFD4D7E0).copy(alpha = 0.85f)
        g.dark -> Color.White.copy(alpha = 0.13f)
        else -> Color(0xFFF1F2F6).copy(alpha = 0.62f)
    }
    Box(
        Modifier.size(size).scale(sc)
            .softShadow(CircleShape, shadow, blur = if (colored != null) 14.dp else 12.dp, dy = 4.dp)
            .then(
                if (colored != null) Modifier.clip(CircleShape).background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(colored.lighten(0.18f), colored, colored.darken(if (pressed) 0.22f else 0.10f)),
                    ),
                )
                else Modifier.glass(CircleShape, tint = tint),
            )
            .then(if (g.solid && colored == null) Modifier else Modifier.liquidRim(CircleShape, dark = g.dark || colored != null, strength = if (pressed) 1f else 0.85f))
            .combinedClickable(src, null, role = Role.Button, onClickLabel = label, onLongClick = onLongClick, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private fun Color.lighten(f: Float) = Color(red + (1 - red) * f, green + (1 - green) * f, blue + (1 - blue) * f, alpha)
private fun Color.darken(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

// ----------------------------------------------------------------- keypad font (2.0.3)

private val RoundedKeyFont = FontFamily(Font(R.font.keypad_rounded))
private val ThinKeyFont = FontFamily(Font(R.font.keypad_thin))

/** Typeface for [f]; null = the skin's own (AUTO) or dot matrix (drawn, not a font). */
@Composable
fun keypadFamilyFor(f: KeypadFont, customFont: String?): FontFamily? = when (f) {
    KeypadFont.AUTO, KeypadFont.DOT -> null
    KeypadFont.VAZIRMATN -> Vazirmatn
    KeypadFont.SYSTEM -> FontFamily.SansSerif
    KeypadFont.ROUNDED -> RoundedKeyFont
    KeypadFont.THIN -> ThinKeyFont
    KeypadFont.MONO -> FontFamily.Monospace
    KeypadFont.CUSTOM -> remember(customFont) {
        customFont?.let { p -> runCatching { File(p).takeIf { it.isFile }?.let { FontFamily(Font(it)) } }.getOrNull() }
    }
}

/** Bundled single-weight fonts are drawn at their own weight (no synthetic bold). */
private fun singleWeight(f: KeypadFont) = f == KeypadFont.ROUNDED || f == KeypadFont.THIN || f == KeypadFont.CUSTOM

/**
 * One key digit in the chosen keypad font. [skinFamily]/[weight] are the skin's own look (AUTO);
 * [skinDot] = the skin draws dot-matrix digits by default (Nothing).
 */
@Composable
private fun KeyDigit(
    k: Char, keySize: Dp, color: Color, weight: FontWeight, fontSize: androidx.compose.ui.unit.TextUnit, lineHeight: androidx.compose.ui.unit.TextUnit,
    skinFamily: FontFamily? = null, skinDot: Boolean = false, accentIndex: Int = -1, style: androidx.compose.ui.text.TextStyle? = null,
) {
    val st = LocalSettings.current
    val font = if (st.keypadFont == KeypadFont.CUSTOM && st.customFont == null) KeypadFont.AUTO else st.keypadFont
    if (font == KeypadFont.DOT || (skinDot && font == KeypadFont.AUTO)) {
        DotMatrixText(k.toString(), dot = (keySize.value * 0.055f).dp, color = color, accentIndex = accentIndex)
        return
    }
    val fam = keypadFamilyFor(font, st.customFont) ?: skinFamily
    val w = if (singleWeight(font)) FontWeight.Normal else if (font == KeypadFont.AUTO) weight else FontWeight.Normal
    if (style != null && font == KeypadFont.AUTO) {
        Text(k.toString(), color = color, fontWeight = w, style = style.copy(fontSize = fontSize, lineHeight = lineHeight))
    } else {
        Text(k.toString(), color = color, fontWeight = w, fontFamily = fam, fontSize = fontSize, lineHeight = lineHeight)
    }
}

/** "123" drawn in keypad font [f] (settings chips). */
@Composable
fun KeypadSample(f: KeypadFont, color: Color) {
    val st = LocalSettings.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (f == KeypadFont.DOT) DotMatrixText("123", dot = 1.7.dp, color = color)
        else Text(
            "123", color = color, fontSize = 15.sp, lineHeight = 18.sp,
            fontWeight = if (singleWeight(f)) FontWeight.Normal else FontWeight.Medium,
            fontFamily = keypadFamilyFor(f, st.customFont) ?: if (f == KeypadFont.AUTO) FontFamily.Default else null,
        )
    }
}

@Composable
private fun CallKey(size: Dp, shape: Shape, fill: Color, tint: Color, label: String, cb: PadCallbacks, width: Dp = size, dot: Color? = null) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "c")
    Box(
        Modifier.width(width).height(size).scale(sc).clip(shape).background(fill)
            .combinedClickable(src, null, role = Role.Button, onClickLabel = label, onClick = cb.onCall),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Call, label, tint = tint, modifier = Modifier.size(size * 0.42f))
        if (dot != null) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = size * 0.2f, end = size * 0.2f).size(7.dp).clip(CircleShape).background(dot))
        }
    }
}

// ----------------------------------------------------------------- Pixel

@Composable
private fun PixelPad(persian: Boolean, turkish: Boolean, compact: Boolean, keySize: Dp, showBack: Boolean, labels: Pair<String, String>, cb: PadCallbacks, speedNames: Map<Char, String> = emptyMap()) {
    val g = LocalGlass.current
    val keyH = keySize * 0.86f
    val fill = g.accent.copy(alpha = if (g.dark) 0.16f else 0.09f).compositeOn(if (g.dark) Color(0xFF1E1F23) else Color(0xFFF3F4F9))
    val pressedFill = g.accent.copy(alpha = if (g.dark) 0.34f else 0.22f).compositeOn(fill)
    Column(
        Modifier.widthIn(max = 420.dp).fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KEYS.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k ->
                    PressKey(Modifier.weight(1f).height(keyH), RoundedCornerShape(50), fill, pressedFill, k, cb) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            KeyDigit(k, keyH, g.text, FontWeight.Medium, (keyH.value * 0.4f).sp, (keyH.value * 0.44f).sp, skinFamily = FontFamily.Default)
                            val sd = speedNames[k]
                            val l = if (k == '1') "" else T9.lettersFor(k, persian, turkish)
                            if (sd != null) SpeedName(sd, keyH * 0.9f, g.accent)
                            else if (k == '1') Icon(Icons.Rounded.Voicemail, null, tint = g.textDim, modifier = Modifier.size((keyH.value * 0.18f).dp))
                            else Text(l.ifEmpty { " " }, color = g.textDim, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
                                fontSize = (keyH.value * if (turkish) 0.105f else 0.14f).sp, lineHeight = (keyH.value * 0.18f).sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                CallKey(keyH, RoundedCornerShape(50), if (g.dark) Color(0xFF6DD58C) else Color(0xFF1E8E3E), if (g.dark) Color(0xFF00391A) else Color.White, labels.first, cb, width = keySize * 1.35f)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (showBack) Backspace(keyH, labels.second, g.text, cb)
            }
        }
    }
}

private fun Color.compositeOn(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

// ----------------------------------------------------------------- Huawei

@Composable
private fun HuaweiPad(persian: Boolean, turkish: Boolean, compact: Boolean, keySize: Dp, showBack: Boolean, labels: Pair<String, String>, cb: PadCallbacks, speedNames: Map<Char, String> = emptyMap()) {
    val g = LocalGlass.current
    val line = g.text.copy(alpha = 0.10f)
    val cellH = keySize * 0.92f
    Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        KEYS.chunked(3).forEachIndexed { ri, row ->
            Row(
                Modifier.fillMaxWidth().height(cellH).drawBehind {
                    if (ri == 0) drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1f)
                    drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 1f)
                },
            ) {
                row.forEachIndexed { ci, k ->
                    PressKey(
                        Modifier.weight(1f).height(cellH).drawBehind {
                            if (ci > 0) drawLine(line, Offset(0f, size.height * 0.18f), Offset(0f, size.height * 0.82f), 1f)
                        },
                        RoundedCornerShape(0.dp), Color.Transparent, g.text.copy(alpha = 0.06f), k, cb,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KeyDigit(k, cellH, g.text, FontWeight.Light, (cellH.value * 0.42f).sp, (cellH.value * 0.46f).sp, skinFamily = FontFamily.Default)
                            val l = T9.lettersFor(k, persian, turkish)
                            if (speedNames[k] != null) {
                                Spacer(Modifier.width(6.dp))
                                SpeedName(speedNames[k]!!, keySize * 0.5f, g.accent)
                            } else if (k == '1') {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Voicemail, null, tint = g.textDim, modifier = Modifier.size(14.dp))
                            } else if (l.isNotEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                Text(l, color = g.textDim, maxLines = 1, softWrap = false, fontSize = (cellH.value * if (turkish) 0.115f else 0.15f).sp)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                CallKey(keySize * 0.86f, CircleShape, Color(0xFF00B94F), Color.White, labels.first, cb)
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (showBack) Backspace(keySize * 0.8f, labels.second, g.textDim, cb)
            }
        }
    }
}

// ----------------------------------------------------------------- Nothing

@Composable
private fun NothingPad(persian: Boolean, turkish: Boolean, compact: Boolean, keySize: Dp, showBack: Boolean, labels: Pair<String, String>, cb: PadCallbacks, speedNames: Map<Char, String> = emptyMap()) {
    val g = LocalGlass.current
    val ink = if (g.dark) Color.White else Color.Black
    val size = keySize
    val hGap = if (compact) 20.dp else 26.dp
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(hGap)) {
                row.forEach { k ->
                    PressKey(Modifier.size(size), CircleShape, Color.Transparent, ink.copy(alpha = 0.10f), k, cb, border = ink.copy(alpha = 0.28f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            KeyDigit(k, size, ink, FontWeight.Normal, (size.value * 0.42f).sp, (size.value * 0.46f).sp, skinFamily = FontFamily.Default, skinDot = true, accentIndex = if (k == '5') 17 else -1)
                            Spacer(Modifier.height(3.dp))
                            val sd = speedNames[k]
                            val l = if (k == '1') "VM" else T9.lettersFor(k, persian, turkish)
                            if (sd != null) SpeedName(sd, size * 0.8f, NothingRed)
                            else Text(
                                l.ifEmpty { " " }, color = ink.copy(alpha = 0.6f), fontFamily = if (persian) null else FontFamily.Monospace,
                                maxLines = 1, softWrap = false, fontSize = (size.value * if (turkish) 0.09f else 0.11f).sp, lineHeight = (size.value * 0.14f).sp,
                                letterSpacing = if (persian || turkish) 0.sp else 1.sp,
                            )
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(hGap), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(size))
            CallKey(size, CircleShape, ink, if (g.dark) Color.Black else Color.White, labels.first, cb, dot = NothingRed)
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                if (showBack) Backspace(size, labels.second, ink, cb)
            }
        }
    }
}

// ----------------------------------------------------------------- Neon glass (v1)

@Composable
private fun ClassicPad(persian: Boolean, turkish: Boolean, compact: Boolean, keySize: Dp, showBack: Boolean, labels: Pair<String, String>, cb: PadCallbacks, speedNames: Map<Char, String> = emptyMap()) {
    val g = LocalGlass.current
    Column(
        Modifier.widthIn(max = 420.dp).glass(RoundedCornerShape(36.dp)).padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 24.dp)) {
                row.forEach { k ->
                    GlassCircleButton(onClick = { cb.onKey(k) }, onLongClick = longFor(k, cb), size = keySize, blur = false, contentDescription = k.toString()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            KeyDigit(
                                k, keySize, g.text, FontWeight.Medium, (keySize.value * 0.4f).sp, (keySize.value * 0.46f).sp,
                                style = MaterialTheme.typography.displayMedium,
                            )
                            val letters = T9.lettersFor(k, persian, turkish)
                            when {
                                speedNames[k] != null -> SpeedName(speedNames[k]!!, keySize * 0.8f, g.accent)
                                k == '1' -> Icon(Icons.Rounded.Voicemail, null, tint = g.textDim, modifier = Modifier.size((keySize.value * 0.2f).dp))
                                letters.isNotEmpty() -> Text(
                                    letters, color = g.textDim, maxLines = 1, softWrap = false,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (keySize.value * (if (persian) 0.115f else if (turkish) 0.10f else 0.13f)).sp,
                                        lineHeight = (keySize.value * 0.17f).sp,
                                    ),
                                )
                                else -> Spacer(Modifier.height((keySize.value * 0.17f).dp))
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(keySize))
            GlassCircleButton(onClick = cb.onCall, size = keySize, tint = g.green.copy(alpha = 0.92f), contentDescription = labels.first) {
                Icon(Icons.Rounded.Call, labels.first, tint = Color.White, modifier = Modifier.size(keySize * 0.42f))
            }
            Box(Modifier.size(keySize), contentAlignment = Alignment.Center) {
                if (showBack) Backspace(keySize * 0.8f, labels.second, g.textDim, cb)
            }
        }
    }
}

// ----------------------------------------------------------------- dot matrix

private val DOT_GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    '*' to listOf("00000", "00100", "10101", "01110", "10101", "00100", "00000"),
    '#' to listOf("01010", "01010", "11111", "01010", "11111", "01010", "01010"),
    '+' to listOf("00000", "00100", "00100", "11111", "00100", "00100", "00000"),
    ',' to listOf("00000", "00000", "00000", "00000", "01100", "00100", "01000"),
    ';' to listOf("00000", "01100", "01100", "00000", "01100", "00100", "01000"),
)

/**
 * Text drawn as a 5×7 dot matrix (our own glyphs; digits and dial symbols). [accentIndex] paints
 * one dot (counted over the lit dots of the first glyph) in the Nothing red.
 */
@Composable
fun DotMatrixText(text: String, dot: Dp, color: Color, modifier: Modifier = Modifier, accentIndex: Int = -1) {
    val pitch = dot * 1.45f
    val glyphW = pitch * 6
    val width = if (text.isEmpty()) 0.dp else glyphW * text.length - pitch
    Canvas(modifier.width(width).height(pitch * 7)) {
        val p = pitch.toPx()
        val r = dot.toPx() / 2
        var lit = 0
        text.forEachIndexed { gi, ch ->
            val rows = DOT_GLYPHS[ch] ?: return@forEachIndexed
            val ox = gi * p * 6
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, bit ->
                    if (bit == '1') {
                        val accent = gi == 0 && lit == accentIndex
                        drawCircle(if (accent) NothingRed else color, r, Offset(ox + x * p + p / 2, y * p + p / 2))
                        lit++
                    }
                }
            }
        }
    }
}
