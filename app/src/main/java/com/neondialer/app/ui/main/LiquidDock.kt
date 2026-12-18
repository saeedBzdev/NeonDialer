package com.neondialer.app.ui.main

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.neondialer.app.data.Tab
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Fixed lens state for screenshot previews: [slot] in tab units from the start edge, [velocity] px/s. */
data class DockPreview(val slot: Float, val pressed: Boolean = false, val velocity: Float = 0f)

/**
 * Turned off in tests that should not depend on the AGSL shader. 1.3.5: the default no longer
 * captures BlurPolicy once; the bar also checks [com.neondialer.app.compat.BlurPolicy.enabled] on
 * every composition, so the Glass blur setting (Off) and the phone policy turn the lens shader off.
 */
val LocalLensShader = staticCompositionLocalOf { true }

fun tabIcon(t: Tab): ImageVector = when (t) {
    Tab.FAVORITES -> Icons.Rounded.Star
    Tab.RECENTS -> Icons.Rounded.WatchLater
    Tab.CONTACTS -> Icons.Rounded.AccountCircle
    Tab.KEYPAD -> Icons.Rounded.Dialpad
}

/**
 * iOS 26 "Liquid Glass" tab bar: a white translucent pill floating above the content; the selected
 * tab sits inside a glass lens capsule that springs (and stretches with its speed) between tabs.
 * The lens magnifies and refracts what is under it (AGSL shader on Android 13+, a scaled
 * copy below), has a faint chromatic rim while moving, and tints the icon + label under it.
 * Press and drag across the bar: the lens follows the finger and snaps to the nearest tab.
 */
@Composable
fun LiquidDock(
    tabs: List<Tab>,
    selected: Tab,
    missedBadge: Int,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
    preview: DockPreview? = null,
) {
    val s = LocalStrings.current
    val labels = mapOf(Tab.KEYPAD to s.tabKeypad, Tab.RECENTS to s.tabRecents, Tab.CONTACTS to s.tabContacts, Tab.FAVORITES to s.tabFavorites)
    LiquidLensBar(
        count = tabs.size,
        selectedIndex = tabs.indexOf(selected).coerceAtLeast(0),
        onSelect = { i -> tabs.getOrNull(i)?.let(onSelect) },
        labels = tabs.map { labels[it].orEmpty() },
        modifier = modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 14.dp),
        pillH = 62.dp,
        preview = preview,
    ) { i, tint, bold -> tabs.getOrNull(i)?.let { t -> DockItem(t, labels[t].orEmpty(), missedBadge, tint, bold) } }
}

/**
 * The iOS 26 Liquid Glass lens bar shared by the bottom dock and the Recents "All / Missed" filter:
 * a floating glass pill whose selected slot sits in a glass lens that springs (and stretches with
 * its speed) between slots, magnifies/refracts what is under it (AGSL on 13+, scaled copy below),
 * gets a faint chromatic rim while moving and tints the item under it. Drag across to move it.
 * [slot] draws one item; it is drawn twice (normal colour, and accent colour inside the lens).
 */
@Composable
fun LiquidLensBar(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    labels: List<String>,
    modifier: Modifier = Modifier,
    pillH: Dp = 62.dp,
    margin: Dp = 10.dp,
    preview: DockPreview? = null,
    tabRole: Boolean = true,
    slot: @Composable (index: Int, tint: Color, bold: Boolean) -> Unit,
) {
    val g = LocalGlass.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val n = count.coerceAtLeast(1)
    val pad = 4.dp
    val useShader = LocalLensShader.current && com.neondialer.app.compat.BlurPolicy.enabled && Build.VERSION.SDK_INT >= 33 && !g.solid

    BoxWithConstraints(modifier.height(pillH + margin * 2)) {
        val wPx = with(density) { maxWidth.toPx() }
        val padPx = with(density) { pad.toPx() }
        val slotW = (wPx - padPx * 2) / n
        val marginPx = with(density) { margin.toPx() }
        val pillHPx = with(density) { pillH.toPx() }
        fun physSlot(i: Int) = if (rtl) n - 1 - i else i
        fun centerOf(phys: Float) = padPx + slotW * (phys + 0.5f)
        fun slotAt(x: Float): Int {
            val p = ((x - padPx) / slotW).toInt().coerceIn(0, n - 1)
            return if (rtl) n - 1 - p else p
        }
        val selIdx = selectedIndex.coerceIn(0, n - 1)
        val lensX = remember { Animatable(centerOf(physSlot(selIdx).toFloat())) }
        var pressed by remember { mutableStateOf(false) }
        var dragging by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val currentSel by rememberUpdatedState(selIdx)
        val currentOnSelect by rememberUpdatedState(onSelect)
        val animate = LocalAnimate.current

        LaunchedEffect(selIdx, n, wPx, rtl) {
            if (dragging) return@LaunchedEffect
            val target = centerOf(physSlot(selIdx).toFloat())
            if (animate) lensX.animateTo(target, spring(dampingRatio = 0.62f, stiffness = 320f)) else lensX.snapTo(target)
        }
        val press by animateFloatAsState(if (pressed || preview?.pressed == true) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), label = "press")

        val cx = preview?.let { centerOf(it.slot) } ?: lensX.value
        val velocity = preview?.velocity ?: lensX.velocity
        val stretch = (abs(velocity) / 3200f).coerceIn(0f, 0.38f)
        val activity = maxOf(press, (stretch * 3f).coerceAtMost(1f))
        val baseW = slotW - padPx * 0.5f
        val baseH = pillHPx - padPx * 2
        val lensW = baseW * (1f + stretch) + press * slotW * 0.16f
        val lensH = baseH * (1f - stretch * 0.28f) + press * marginPx * 1.5f
        val cy = marginPx + pillHPx / 2
        val lens = RoundRect(cx - lensW / 2, cy - lensH / 2, cx + lensW / 2, cy + lensH / 2, CornerRadius(lensH / 2))
        val lensPath = remember { Path() }.apply { reset(); addRoundRect(lens) }

        // Held as Any?: a typed shader local makes ART resolve the class (check-cast) even
        // when it is null, which crashes on Android 12 and older (NoClassDefFoundError, 1.3.1 Huawei).
        val shader: Any? = remember(useShader) { if (useShader) LensShader.createOrNull() else null }
        val zoom = 1.04f + activity * 0.12f

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (shader != null && Build.VERSION.SDK_INT >= 33) {
                        renderEffect = LensShader.effectOrNull(shader, lens, zoom, chroma = 0.8f + 4.5f * activity, bend = 0.08f + 0.16f * activity)
                    }
                }
                .pointerInput(n, rtl, wPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pressed = true
                        dragging = true
                        var last = slotAt(down.position.x)
                        scope.launch { lensX.animateTo(down.position.x.coerceIn(padPx + baseW / 2, wPx - padPx - baseW / 2), spring(0.7f, 900f)) }
                        var up = false
                        while (!up) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) { up = true; break }
                            val x = ch.position.x.coerceIn(padPx + baseW / 2, wPx - padPx - baseW / 2)
                            scope.launch { lensX.animateTo(x, spring(0.8f, 1400f)) }
                            val now = slotAt(x)
                            if (now != last) {
                                last = now
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            }
                            ch.consume()
                        }
                        pressed = false
                        dragging = false
                        val idx = last
                        scope.launch { lensX.animateTo(centerOf(physSlot(idx).toFloat()), spring(0.62f, 320f)) }
                        if (idx != currentSel) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        currentOnSelect(idx)
                    }
                },
        ) {
            // 1. the floating pill (soft shadow + glossy glass)
            Box(
                Modifier.fillMaxWidth().height(pillH).align(Alignment.Center)
                    .shadow(18.dp, RoundedCornerShape(50), ambientColor = g.shadow, spotColor = g.shadow)
                    .glass(
                        RoundedCornerShape(50), strong = true,
                        // Premium Glass: clearer frosted tint so the blurred content reads through the dock
                        tint = if (com.neondialer.app.ui.theme.LocalPremiumGlass.current) com.neondialer.app.ui.theme.premiumChromeTint(g.dark) else null,
                    ),
            )
            // 2. items in the normal colour, hidden under the lens
            LensRow(n, pillH, pad, Modifier.drawWithContent { clipPath(lensPath, ClipOp.Difference) { this@drawWithContent.drawContent() } }) { i ->
                slot(i, g.text, false)
            }
            // 3. the same items in the accent colour, only inside the lens (magnified when no shader)
            LensRow(
                n, pillH, pad,
                Modifier.drawWithContent {
                    clipPath(lensPath) {
                        if (shader == null) scale(zoom, Offset(cx, cy)) { this@drawWithContent.drawContent() }
                        else this@drawWithContent.drawContent()
                    }
                },
            ) { i -> slot(i, g.accent, true) }
            // 4. lens glass: faint body, specular rim and a chromatic edge while it moves
            Canvas(Modifier.fillMaxSize()) {
                val tl = Offset(lens.left, lens.top)
                val sz = Size(lens.width, lens.height)
                val cr = CornerRadius(lens.height / 2)
                val body = if (g.dark) Color.White.copy(alpha = 0.10f + 0.06f * press) else Color.Black.copy(alpha = 0.055f * (1f - press))
                drawRoundRect(body, tl, sz, cr)
                if (!g.dark) drawRoundRect(Color.White.copy(alpha = 0.28f * press), tl, sz, cr)
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f * (0.4f + activity * 0.6f)), Color.Transparent), lens.top, lens.top + lens.height * 0.55f),
                    tl, sz, cr,
                )
                drawRoundRect(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFFFF5A5A), Color(0xFFFFD84A), Color(0xFF5CFF8D), Color(0xFF4AD6FF),
                            Color(0xFF6B6BFF), Color(0xFFFF5AE0), Color(0xFFFF5A5A),
                        ).map { it.copy(alpha = 0.10f + 0.45f * activity) },
                        center = Offset(cx, cy),
                    ),
                    tl, sz, cr, style = Stroke(width = 1.2.dp.toPx() + 1.2.dp.toPx() * activity),
                )
                drawRoundRect(
                    Color.White.copy(alpha = if (g.dark) 0.35f else 0.9f),
                    tl + Offset(1f, 1f), Size(sz.width - 2f, sz.height - 2f), CornerRadius(lens.height / 2 - 1f),
                    style = Stroke(width = 0.8.dp.toPx()),
                )
            }
            // accessibility / keyboard: real tab semantics per slot
            Row(Modifier.fillMaxWidth().height(pillH).align(Alignment.Center).padding(horizontal = pad)) {
                for (i in 0 until n) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().semantics {
                            role = if (tabRole) Role.Tab else Role.RadioButton
                            this.selected = i == selIdx
                            contentDescription = labels.getOrNull(i).orEmpty()
                            onClick { currentOnSelect(i); true }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LensRow(n: Int, pillH: Dp, pad: Dp, modifier: Modifier, item: @Composable (Int) -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth().height(pillH).padding(horizontal = pad)) {
            for (i in 0 until n) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { item(i) }
            }
        }
    }
}

@Composable
private fun DockItem(t: Tab, label: String, missedBadge: Int, tint: Color, bold: Boolean) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box {
            Icon(tabIcon(t), null, tint = tint, modifier = Modifier.size(25.dp))
            if (t == Tab.RECENTS && missedBadge > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-4).dp).size(16.dp).clip(CircleShape)
                        .glass(CircleShape, tint = g.red, blur = false),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.digits(missedBadge.coerceAtMost(99).toString()), color = Color.White, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text(
            label, style = MaterialTheme.typography.labelSmall, color = tint,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** AGSL lens: magnification, edge refraction and chromatic aberration inside a rounded rect. */
object LensShader {
    internal const val SRC = """
uniform shader content;
uniform float2 uCenter;
uniform float2 uHalf;
uniform float uRadius;
uniform float uZoom;
uniform float uChroma;
uniform float uBend;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r, r);
    return length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 xy) {
    float2 p = xy - uCenter;
    float d = sdRoundRect(p, uHalf, uRadius);
    if (d > 0.0) return content.eval(xy);
    float inner = min(uHalf.x, uHalf.y);
    float e = clamp(1.0 + d / inner, 0.0, 1.0);
    float bend = e * e * e;
    float2 n = p / max(uHalf, float2(1.0, 1.0));
    float len = length(n);
    n = len > 0.0001 ? n / len : float2(0.0, 0.0);
    float2 q = p / uZoom - n * bend * inner * uBend;
    float2 ca = n * uChroma * bend;
    half4 cg = content.eval(uCenter + q);
    half4 cr = content.eval(uCenter + q + ca);
    half4 cb = content.eval(uCenter + q - ca);
    half4 c = half4(cr.r, cg.g, cb.b, max(cg.a, max(cr.a, cb.a)));
    float edge = smoothstep(-1.5, 0.0, d);
    return mix(c, content.eval(xy), edge);
}
"""

    /** Untyped on purpose: callers never see the shader type, so no cast to it exists outside Api33. */
    fun createOrNull(): Any? =
        if (Build.VERSION.SDK_INT >= 33) runCatching { Api33.create() }.getOrNull() else null

    fun effectOrNull(shader: Any, lens: RoundRect, zoom: Float, chroma: Float, bend: Float): androidx.compose.ui.graphics.RenderEffect? =
        if (Build.VERSION.SDK_INT >= 33) runCatching { Api33.effect(shader, lens, zoom, chroma, bend) }.getOrNull() else null
}

@Suppress("unused")
private fun Float.px(): Int = roundToInt()
