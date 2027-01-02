package com.neondialer.app.ui.incall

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.ui.components.GlassSheet
import com.neondialer.app.ui.theme.ios27GlassEdge
import com.neondialer.app.ui.theme.premiumGlassButton
import com.neondialer.app.ui.theme.GlassCircleButton
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.ui.theme.dotMatrix
import com.neondialer.app.ui.theme.liquidRim
import com.neondialer.app.ui.theme.softShadow

/**
 * One in-call control. [icon] is the filled (iOS) glyph, [thinIcon] the outlined one used by the
 * HarmonyOS / Nothing looks.
 */
data class CallBtnSpec(
    val key: String,
    val icon: ImageVector,
    val thinIcon: ImageVector,
    val label: String,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** Brand-free display names of the in-call button looks (platform names are descriptive only). */
fun inCallStyleName(s: InCallButtonStyle, strings: com.neondialer.app.i18n.Strings) = when (s) {
    InCallButtonStyle.IOS27 -> "iOS 27"
    InCallButtonStyle.CLASSIC -> strings.inCallStyleClassic
    InCallButtonStyle.HARMONY -> "HarmonyOS"
    InCallButtonStyle.NOTHING -> "Nothing"
    InCallButtonStyle.PREMIUM_GLASS -> strings.lbPremiumGlass
    InCallButtonStyle.COLOROS -> "ColorOS 17"
}

/** Foreground, its inverse (icon on a selected button) and darkness of the current call palette. */
@Composable
private fun callColors(): Triple<Color, Color, Boolean> {
    val dark = LocalGlass.current.dark
    return if (dark) Triple(Color.White, Color(0xFF111114), true) else Triple(Color(0xFF111114), Color.White, false)
}

private val IosRed = Color(0xFFFF3B30)

/** iOS 27 End: flat matte red sampled from the reference disc (#CB1D20), no gradient, no glow. */
private val Ios27Red = Color(0xFFCB1D20)
private val Milk = Color(0xFFF7F0E8)
private val HarmonyRed = Color(0xFFF2423A)
private val NothingRed = Color(0xFFD71921)
private val ColorosRed = ColorosEndRed

/**
 * The in-call control grid, drawn directly on the call background (no container panel) in one of
 * three original looks inspired by iOS 27, HarmonyOS NEXT and Nothing OS. Three per row.
 */
@Composable
fun CallButtonGrid(style: InCallButtonStyle, buttons: List<CallBtnSpec>, small: Boolean, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    if (style == InCallButtonStyle.CLASSIC) {
        ClassicPanel(buttons, small, modifier)
        return
    }
    val rowGap = when (style) {
        InCallButtonStyle.CLASSIC, InCallButtonStyle.IOS27, InCallButtonStyle.PREMIUM_GLASS -> if (small) 14.dp else 22.dp
        InCallButtonStyle.HARMONY -> if (small) 16.dp else 26.dp
        InCallButtonStyle.NOTHING -> if (small) 14.dp else 22.dp
        InCallButtonStyle.COLOROS -> if (small) 16.dp else 24.dp
    }
    Column(modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(rowGap)) {
        buttons.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { b ->
                    when (style) {
                        InCallButtonStyle.IOS27, InCallButtonStyle.CLASSIC -> IosButton(b, small, shape, ios27 = style == InCallButtonStyle.IOS27)
                        InCallButtonStyle.HARMONY -> HarmonyButton(b, small)
                        InCallButtonStyle.NOTHING -> NothingButton(b, small)
                        InCallButtonStyle.PREMIUM_GLASS -> PremiumGlassButton(b, small, shape)
                        InCallButtonStyle.COLOROS -> ColorosButton(b, small)
                    }
                }
                // keep a short last row aligned to the same columns
                repeat(3 - row.size) { Box(Modifier.width(if (small) 84.dp else 96.dp)) }
            }
        }
    }
}

@Composable
fun EndCallButton(style: InCallButtonStyle, small: Boolean, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, shortLabel: String = label) {
    when (style) {
        // 2.0.1 look: round red glass button under the panel.
        InCallButtonStyle.CLASSIC -> GlassCircleButton(
            onClick = onClick, modifier = modifier, size = if (small) 70.dp else 78.dp,
            tint = LocalGlass.current.red.copy(alpha = 0.95f), contentDescription = label,
        ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
        // iOS 27: vivid flat red disc with the white handset (no gradient, no rim, no glow) and the
        // label underneath, like the other round controls.
        InCallButtonStyle.IOS27 -> {
            val fg = LocalGlass.current.text
            val w = if (small) 84.dp else 96.dp
            Column(modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
                PressableCircle(onClick, label, if (small) 70.dp else 78.dp) { pressed ->
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape)
                            .background(if (pressed) Color(0xFFBE1E24) else Ios27Red),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
                }
                ButtonLabel(shortLabel, true, w, fg.copy(alpha = 0.95f))
            }
        }
        InCallButtonStyle.PREMIUM_GLASS -> PressableCircle(onClick, label, if (small) 70.dp else 78.dp, modifier) { pressed ->
            Box(
                Modifier.fillMaxSize()
                    .softShadow(CircleShape, IosRed.copy(alpha = 0.38f), blur = 16.dp, dy = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.matchParentSize()
                        .glassRefract(GlassRefract.STRONG, pressed)
                        .premiumGlassButton(CircleShape, pressed = pressed, tint = IosRed.copy(alpha = 0.80f)),
                )
                Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        InCallButtonStyle.HARMONY -> PressableCircle(onClick, label, if (small) 66.dp else 72.dp, modifier) { pressed ->
            Box(
                Modifier.fillMaxSize().clip(CircleShape)
                    .background(if (pressed) HarmonyRed.copy(alpha = 0.85f) else HarmonyRed),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        }
        InCallButtonStyle.NOTHING -> PressableCircle(onClick, label, if (small) 74.dp else 84.dp, modifier) { pressed ->
            val ring = callColors().first.copy(alpha = 0.55f)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // dotted outer ring + solid red core
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 2.2.dp.toPx()
                    drawCircle(
                        ring, radius = size.minDimension / 2 - stroke,
                        style = Stroke(stroke, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 5.2.dp.toPx()))),
                    )
                }
                Box(
                    Modifier.padding(9.dp).fillMaxSize().clip(CircleShape).background(if (pressed) NothingRed.copy(alpha = 0.8f) else NothingRed),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            }
        }
        // ColorOS 17: the red stadium End pill (one-dialer raised pill), white handset, soft shadow.
        InCallButtonStyle.COLOROS -> {
            val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val pressed by src.collectIsPressedAsState()
            val sc by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "endPress")
            val pill = RoundedCornerShape(50)
            Box(
                modifier.width(if (small) 150.dp else 176.dp).height(if (small) 54.dp else 64.dp).scale(sc)
                    .softShadow(pill, ColorosRed.copy(alpha = 0.30f), blur = 18.dp, dy = 6.dp)
                    .colorosEndPill(pill)
                    .clip(pill)
                    .combinedClickable(
                        interactionSource = src, indication = null, role = Role.Button,
                        onClickLabel = label, onClick = onClick,
                    ),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(if (small) 26.dp else 30.dp)) }
        }
    }
}

@Composable
private fun PressableCircle(onClick: () -> Unit, label: String, size: Dp, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable (pressed: Boolean) -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "press")
    Box(
        modifier.size(size).scale(sc).combinedClickable(
            interactionSource = src, indication = null, enabled = enabled, role = Role.Button,
            onClickLabel = label, onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) { content(pressed) }
}

@Composable
private fun ButtonLabel(text: String, enabled: Boolean, width: Dp, color: Color, modifier: Modifier = Modifier, size: Int = 13, weight: FontWeight = FontWeight.Medium, padTop: Dp = 8.dp) {
    Text(
        text, color = if (enabled) color else color.copy(alpha = 0.4f),
        style = MaterialTheme.typography.labelMedium.copy(fontSize = size.sp, lineHeight = (size + 4).sp, fontWeight = weight),
        maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        modifier = modifier.width(width).padding(top = padTop),
    )
}

// ---------------------------------------------------------------- iOS 27: clear (dark) liquid glass

/**
 * iOS 27 control column: disc + label. [ios27] true draws the dark translucent iOS 27 disc
 * ([Ios27Disc]) with the thin outlined glyph; false keeps the older Classic glass button look.
 */
@Composable
private fun IosButton(b: CallBtnSpec, small: Boolean, shape: Shape, ios27: Boolean = false) {
    val (fg, inv, dark) = callColors()
    if (ios27) {
        val w27 = if (small) 80.dp else 92.dp
        Column(Modifier.width(w27), horizontalAlignment = Alignment.CenterHorizontally) {
            Ios27Disc(b.thinIcon, b.onClick, b.label, small, enabled = b.enabled, selected = b.selected)
            ButtonLabel(b.label, b.enabled, w27, fg.copy(alpha = 0.92f), size = 13, weight = FontWeight.Medium, padTop = 10.dp)
        }
        return
    }
    val size = if (small) 66.dp else 76.dp
    val w = if (small) 84.dp else 96.dp
    Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
        PressableCircle(b.onClick, b.label, size, enabled = b.enabled) { pressed ->
            val tint = when {
                b.selected -> fg.copy(alpha = 0.94f)
                pressed -> fg.copy(alpha = if (dark) 0.30f else 0.12f)
                else -> fg.copy(alpha = if (dark) 0.16f else 0.06f)
            }
            Box(
                Modifier.fillMaxSize()
                    .softShadow(shape, Color.Black.copy(alpha = if (dark) 0.28f else 0.12f), blur = 14.dp, dy = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.matchParentSize()
                        .glassRefract(GlassRefract.SUBTLE, pressed, enabled = b.enabled)
                        .glass(shape, tint = tint)
                        .liquidRim(shape, dark = dark, strength = if (b.selected || pressed) 1f else 0.85f),
                )
                Icon(
                    b.icon, null, modifier = Modifier.size(size * 0.40f),
                    tint = when {
                        !b.enabled -> fg.copy(alpha = 0.35f)
                        b.selected -> inv
                        else -> fg
                    },
                )
            }
        }
        ButtonLabel(b.label, b.enabled, w, fg.copy(alpha = 0.92f), size = 13, weight = FontWeight.Medium)
    }
}

/**
 * iOS 27 disc: a dark, see-through glass lens.
 *
 * Measured off the reference call screen: a resting disc is only ~+30 luma above the backdrop it
 * sits on and keeps the backdrop's hue, so the fill is a thin warm-white veil of alpha 0.16 over
 * the blurred, AGSL-refracted backdrop ([GlassRefract.IOS27]) - not an opaque milky fill. The
 * finish is [ios27GlassEdge]: a hairline rim + faint top gloss + a soft dark bottom, with no
 * specular bloom and no wide caustic band. The glyph is the thin outlined icon at 0.40 of the disc
 * diameter. Selected (e.g. mute on, speaker on) becomes the iOS white disc with a dark glyph.
 */
@Composable
private fun Ios27Disc(icon: ImageVector, onClick: () -> Unit, label: String, small: Boolean, enabled: Boolean = true, selected: Boolean = false) {
    val (fg, inv, dark) = callColors()
    val g = LocalGlass.current
    val size = if (small) 64.dp else 76.dp
    val shape: Shape = CircleShape
    PressableCircle(onClick, label, size, enabled = enabled) { pressed ->
        val veil = when {
            selected -> if (dark) Color.White.copy(alpha = 0.94f) else fg.copy(alpha = 0.92f)
            g.solid -> Milk.copy(alpha = if (dark) 0.24f else 0.60f)
            dark -> when {
                !enabled -> Milk.copy(alpha = 0.10f)
                pressed -> Milk.copy(alpha = 0.26f)
                else -> Milk.copy(alpha = 0.16f)
            }
            else -> if (pressed) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.52f)
        }
        val shine = when {
            !enabled -> 0.55f
            selected -> 0.75f
            pressed -> 1.25f
            else -> 1f
        }
        Box(
            Modifier.fillMaxSize()
                .softShadow(shape, Color.Black.copy(alpha = if (dark) 0.24f else 0.12f), blur = 7.dp, dy = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            val surface = Modifier.matchParentSize()
                .glassRefract(GlassRefract.IOS27, pressed, enabled = enabled)
                .glass(shape, tint = veil, rim = false, sheen = false)
            Box(
                if (g.solid || selected) surface
                else surface.ios27GlassEdge(shape, strength = shine, rimAlpha = if (dark) 1f else 0.55f),
            )
            Icon(
                icon, null, modifier = Modifier.size(size * 0.40f),
                tint = when {
                    !enabled -> fg.copy(alpha = 0.35f)
                    selected -> inv
                    else -> fg
                },
            )
        }
    }
}

/** iOS 27 End: flat matte red disc, same diameter as the glass controls, white thin handset. */
@Composable
private fun Ios27EndDisc(onClick: () -> Unit, contentDesc: String, label: String, small: Boolean, w: Dp) {
    val fg = LocalGlass.current.text
    val size = if (small) 64.dp else 76.dp
    Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
        PressableCircle(onClick, contentDesc, size) { pressed ->
            Box(
                Modifier.fillMaxSize().clip(CircleShape)
                    .background(if (pressed) Color(0xFFB5191D) else Ios27Red),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.CallEnd, null, tint = Color.White, modifier = Modifier.size(size * 0.42f)) }
        }
        ButtonLabel(label, true, w, fg.copy(alpha = 0.92f), size = 13, weight = FontWeight.Medium, padTop = 10.dp)
    }
}

/**
 * iOS 27 in-call controls laid out like the reference call screen: two rows of three round
 * controls with the flat red End disc in the middle of the second row - inside the grid and the
 * same diameter as the glass discs.
 *
 *  - 3 controls: row 1 x3, row 2 = End centred.
 *  - 4 controls: row 1 x3, row 2 = 4th, End.
 *  - 5 controls: row 1 x3, row 2 = 4th, End, 5th (the reference call layout, e.g. Hold next to End).
 *  - 6+ controls: row 1 x3, row 2 = More, End, 4th; the controls beyond the fourth open from the
 *    More disc in a [GlassSheet], so a configured button is never dropped.
 *
 * Rows spread edge to edge with [Arrangement.SpaceBetween] (the reference puts its outer discs
 * ~20 dp from the screen sides), unlike the centred 3-cell grid of the other looks.
 */
@Composable
fun Ios27CallGrid(
    specs: List<CallBtnSpec>, small: Boolean, endLabel: String, onEnd: () -> Unit,
    modifier: Modifier = Modifier, onMore: () -> Unit = {},
) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    val w = if (small) 80.dp else 92.dp
    val rowGap = if (small) 12.dp else 20.dp
    val overflow = specs.size >= 6
    val row2Left = if (!overflow && specs.size >= 4) specs[3] else null
    val row2Right = when {
        specs.size == 5 -> specs[4]
        overflow -> specs[3]
        else -> null
    }
    Column(modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(rowGap)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0..2) {
                val b = specs.getOrNull(i)
                if (b != null) IosButton(b, small, CircleShape, ios27 = true) else Box(Modifier.width(w))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
                if (overflow) {
                    Ios27Disc(Icons.Outlined.MoreHoriz, onMore, s.more, small, selected = false)
                    ButtonLabel(s.more, true, w, g.text.copy(alpha = 0.92f), size = 13, weight = FontWeight.Medium, padTop = 10.dp)
                } else if (row2Left != null) {
                    IosButton(row2Left, small, CircleShape, ios27 = true)
                }
            }
            Ios27EndDisc(onEnd, endLabel, endLabel, small, w)
            Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
                if (row2Right != null) IosButton(row2Right, small, CircleShape, ios27 = true)
            }
        }
    }
}

/**
 * The overflow controls of the iOS 27 grid (the ones after the fourth) in a glass sheet.
 *
 * v4: this sheet is NOT emitted by [Ios27CallGrid] any more. [GlassSheet] always lays down a
 * `fillMaxSize` overlay, so while it sat inside the grid's Column it became an unweighted
 * full-height child of the call screen's Column: the `weight(1f)` caller header collapsed to
 * zero and the whole button grid jumped to the top of the screen (the upside-down call screen of
 * v3). The screen now keeps the grid as a single node and draws this sheet as its own sibling of
 * the content column, next to the audio-route sheet.
 */
@Composable
fun Ios27OverflowSheet(sheetSpecs: List<CallBtnSpec>, visible: Boolean, onDismiss: () -> Unit) {
    if (sheetSpecs.isEmpty()) return
    val s = LocalStrings.current
    val g = LocalGlass.current
    GlassSheet(visible, onDismiss) {
        Text(s.more, style = MaterialTheme.typography.titleLarge, color = g.text, modifier = Modifier.padding(8.dp))
        sheetSpecs.forEach { sp ->
            val ink = if (sp.selected) g.accent else g.text
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                        enabled = sp.enabled, role = Role.Button, onClickLabel = sp.label,
                        onClick = { onDismiss(); sp.onClick() },
                    ).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(sp.thinIcon, null, tint = ink, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(14.dp))
                Text(sp.label, style = MaterialTheme.typography.titleMedium, color = ink)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------- Premium Glass (1.1.0)

/** Translucent, strongly blurred glass button with a bright rim (same glass as the Premium Glass theme). */
@Composable
private fun PremiumGlassButton(b: CallBtnSpec, small: Boolean, shape: Shape) {
    val (fg, _, dark) = callColors()
    val size = if (small) 66.dp else 76.dp
    val w = if (small) 84.dp else 96.dp
    Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
        PressableCircle(b.onClick, b.label, size, enabled = b.enabled) { pressed ->
            Box(
                Modifier.fillMaxSize()
                    .softShadow(shape, Color.Black.copy(alpha = if (dark) 0.30f else 0.12f), blur = 16.dp, dy = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Premium Glass: the stronger refraction (deeper bend, wider colour split, brighter caustic)
                Box(
                    Modifier.matchParentSize()
                        .glassRefract(GlassRefract.STRONG, pressed, enabled = b.enabled)
                        .premiumGlassButton(shape, pressed = pressed, selected = b.selected),
                )
                Icon(
                    b.icon, null, modifier = Modifier.size(size * 0.40f),
                    tint = when {
                        !b.enabled -> fg.copy(alpha = 0.35f)
                        b.selected -> Color(0xFF111114)
                        else -> fg
                    },
                )
            }
        }
        ButtonLabel(b.label, b.enabled, w, fg.copy(alpha = 0.92f), size = 13, weight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- HarmonyOS NEXT: clean translucent

@Composable
private fun HarmonyButton(b: CallBtnSpec, small: Boolean) {
    val (fg, inv, dark) = callColors()
    val size = if (small) 58.dp else 64.dp
    val w = if (small) 84.dp else 96.dp
    Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
        PressableCircle(b.onClick, b.label, size, enabled = b.enabled) { pressed ->
            val fill = when {
                b.selected -> fg
                pressed -> fg.copy(alpha = if (dark) 0.26f else 0.14f)
                else -> fg.copy(alpha = if (dark) 0.14f else 0.07f)
            }
            Box(
                Modifier.fillMaxSize().clip(CircleShape).background(fill)
                    .border(0.6.dp, fg.copy(alpha = if (b.selected) 0f else 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    b.thinIcon, null, modifier = Modifier.size(size * 0.40f),
                    tint = when {
                        !b.enabled -> fg.copy(alpha = 0.35f)
                        b.selected -> inv
                        else -> fg.copy(alpha = 0.95f)
                    },
                )
            }
        }
        ButtonLabel(b.label, b.enabled, w, fg.copy(alpha = 0.78f), size = 12, weight = FontWeight.Normal)
    }
}

// ---------------------------------------------------------------- Nothing OS: monochrome dot matrix

@Composable
private fun NothingButton(b: CallBtnSpec, small: Boolean) {
    val (fg, inv, dark) = callColors()
    val size = if (small) 62.dp else 70.dp
    val w = if (small) 84.dp else 96.dp
    Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
        PressableCircle(b.onClick, b.label, size, enabled = b.enabled) { pressed ->
            Box(
                Modifier.fillMaxSize().clip(CircleShape)
                    .background(
                        when {
                            b.selected -> fg
                            pressed -> fg.copy(alpha = 0.18f)
                            else -> if (dark) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.5f)
                        },
                    )
                    .border(1.4.dp, fg.copy(alpha = if (!b.enabled) 0.3f else 0.9f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    b.thinIcon, null, modifier = Modifier.size(size * 0.38f),
                    tint = when {
                        !b.enabled -> fg.copy(alpha = 0.3f)
                        b.selected -> inv
                        else -> fg
                    },
                )
                if (b.selected) {
                    // the one red accent: a small indicator dot when a toggle is on
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(NothingRed, radius = 3.dp.toPx(), center = Offset(this.size.width * 0.5f, this.size.height * 0.16f))
                    }
                }
            }
        }
        // Dot-matrix type for Latin labels; joined scripts (Persian, Arabic, Urdu, Hindi...) would
        // fall apart into dots, so they keep a clean bold label in the same monochrome look.
        val latin = b.label.all { it.code < 0x250 }
        ButtonLabel(
            if (latin) b.label.uppercase() else b.label, b.enabled, w, fg, size = if (latin) 13 else 12, weight = if (latin) FontWeight.Bold else FontWeight.Medium,
            modifier = if (latin) Modifier.dotMatrix(dot = 1.6.dp, gap = 0.7.dp) else Modifier,
        )
    }
}

// ---------------------------------------------------------------- Classic glass panel (2.0.1 look, restored in 2.0.3)

/** Rounded-square key of the classic panel. */
private val ClassicKeyShape = RoundedCornerShape(percent = 30)

/**
 * The 2.0.1 control panel: one big rounded frosted-glass container holding the controls as
 * rounded-square glass buttons with labels; the round red end button sits below it.
 */
@Composable
private fun ClassicPanel(buttons: List<CallBtnSpec>, small: Boolean, modifier: Modifier) {
    val g = LocalGlass.current
    val btn = if (small) 60.dp else 68.dp
    val labelW = if (small) 84.dp else 92.dp
    Column(
        modifier.widthIn(max = 460.dp).fillMaxWidth()
            .then(if (g.solid) Modifier else Modifier.softShadow(RoundedCornerShape(36.dp), g.shadow, blur = 18.dp, dy = 6.dp))
            .glass(RoundedCornerShape(36.dp))
            .padding(vertical = if (small) 12.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(if (small) 10.dp else 16.dp),
    ) {
        buttons.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { b -> ClassicButton(b, btn, labelW) }
                repeat(3 - row.size) { Box(Modifier.width(labelW)) }
            }
        }
    }
}

@Composable
private fun ClassicButton(b: CallBtnSpec, size: Dp, labelW: Dp) {
    val g = LocalGlass.current
    Column(Modifier.width(labelW), horizontalAlignment = Alignment.CenterHorizontally) {
        // blur = false: the panel under the buttons is already frosted (one backdrop blur, not seven).
        GlassCircleButton(
            onClick = b.onClick, size = size, selected = b.selected, enabled = b.enabled,
            contentDescription = b.label, blur = false, shape = ClassicKeyShape,
        ) {
            Icon(
                b.icon, null, modifier = Modifier.size(size * 0.42f),
                tint = when {
                    b.selected -> if (g.dark) Color(0xFF0B1030) else Color.White
                    b.enabled -> g.text
                    else -> g.textDim.copy(alpha = 0.4f)
                },
            )
        }
        Text(
            b.label, style = MaterialTheme.typography.labelMedium,
            color = if (b.enabled) g.textDim else g.textDim.copy(alpha = 0.4f),
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// ---------------------------------------------------------------- ColorOS 17: round frosted glass

/**
 * ColorOS 17 in-call key: a circular frosted-glass button (the full ColorOS 17 in-call layout
 * lives in ColorosCall.kt; this keeps the grid path round for any other caller).
 */
@Composable
private fun ColorosButton(b: CallBtnSpec, small: Boolean) {
    val (fg, inv, dark) = callColors()
    val size = if (small) 64.dp else 74.dp
    val w = if (small) 84.dp else 96.dp
    Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
        PressableCircle(b.onClick, b.label, size, enabled = b.enabled) { pressed ->
            val fill = when {
                b.selected -> Brush.verticalGradient(listOf(fg.copy(alpha = 0.96f), fg.copy(alpha = 0.82f)))
                pressed -> Brush.verticalGradient(listOf(fg.copy(alpha = 0.22f), fg.copy(alpha = 0.10f)))
                else -> Brush.verticalGradient(listOf(fg.copy(alpha = if (dark) 0.16f else 0.10f), fg.copy(alpha = if (dark) 0.09f else 0.05f)))
            }
            Box(
                Modifier.fillMaxSize()
                    .softShadow(CircleShape, Color.Black.copy(alpha = if (dark) 0.30f else 0.10f), blur = 15.dp, dy = 5.dp)
                    .clip(CircleShape).background(fill)
                    .border(1.dp, fg.copy(alpha = if (b.selected || pressed) 0.45f else 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    b.icon, null, modifier = Modifier.size(size * 0.40f),
                    tint = when {
                        !b.enabled -> fg.copy(alpha = 0.35f)
                        b.selected -> inv
                        else -> fg
                    },
                )
            }
        }
        ButtonLabel(b.label, b.enabled, w, fg.copy(alpha = 0.92f), size = 13, weight = FontWeight.Medium)
    }
}
