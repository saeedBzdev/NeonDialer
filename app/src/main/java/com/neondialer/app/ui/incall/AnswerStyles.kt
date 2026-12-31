package com.neondialer.app.ui.incall

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.data.AnswerStyle
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.ui.main.NothingRed
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val Green = Color(0xFF34C759)

/** Foreground for hints / labels around the gesture (white on photos and wallpapers). */
val LocalAnswerFg = androidx.compose.runtime.staticCompositionLocalOf<Color?> { null }

@Composable
private fun fg(): Color = LocalAnswerFg.current ?: LocalGlass.current.text
private val Red = Color(0xFFFF3B30)

/**
 * Incoming-call answer gesture in the selected style. Each is an original, recognisable take on
 * the platform's gesture: iOS slide bar, Pixel swipe-up handle, Huawei two-button swipe,
 * ASUS left/right drag track, Honor radial drag ring and Nothing dot-matrix slider.
 * Accessibility: every control also exposes plain "answer" / "decline" click actions.
 */
@Composable
fun AnswerControl(style: AnswerStyle, onAnswer: () -> Unit, onDecline: () -> Unit, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Box(
        modifier.semantics {
            contentDescription = s.answer
            onClick(s.answer) { onAnswer(); true }
            onClick(s.decline) { onDecline(); true }
        },
        contentAlignment = Alignment.Center,
    ) {
        // Like every phone, the gesture geometry is physical (answer to the right / up).
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (style) {
                AnswerStyle.IOS -> IosSlide(onAnswer, onDecline)
                AnswerStyle.PIXEL -> PixelHandle(onAnswer, onDecline)
                AnswerStyle.HUAWEI -> HuaweiTwin(onAnswer, onDecline)
                AnswerStyle.ASUS -> AsusTrack(onAnswer, onDecline)
                AnswerStyle.HONOR -> HonorRing(onAnswer, onDecline)
                AnswerStyle.NOTHING -> NothingSlide(onAnswer, onDecline)
                AnswerStyle.COLOROS -> ColorosSlide(onAnswer, onDecline)
            }
        }
    }
}

@Composable
private fun RtlText(content: @Composable () -> Unit) {
    val s = LocalStrings.current
    CompositionLocalProvider(LocalLayoutDirection provides if (s.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) { content() }
}

@Composable
private fun pulse(periodMs: Int = 1400): Float =
    if (LocalAnimate.current) {
        rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "p").value
    } else 0.35f

// ------------------------------------------------------------------ iOS: slide to answer

@Composable
private fun IosSlide(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val x = remember { Animatable(0f) }
    var trackW by remember { mutableFloatStateOf(1f) }
    val knob = 64.dp
    val knobPx = with(density) { knob.toPx() }
    val padPx = with(density) { 6.dp.toPx() }
    val max = (trackW - knobPx - padPx * 2).coerceAtLeast(1f)
    val shimmer = pulse(2200)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().height(knob + 12.dp)
                .onSizeChanged { trackW = it.width.toFloat() }
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.28f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50)),
            contentAlignment = Alignment.CenterStart,
        ) {
            RtlText {
                Text(
                    s.slideToAnswer, fontSize = 17.sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().absolutePadding(left = knob + 10.dp, right = 14.dp).alpha((1f - (x.value / max) * 1.4f).coerceIn(0f, 1f)),
                    style = MaterialTheme.typography.titleMedium.copy(
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.45f), Color.White, Color.White.copy(alpha = 0.45f)),
                            start = Offset(trackW * (shimmer * 1.6f - 0.5f), 0f), end = Offset(trackW * (shimmer * 1.6f - 0.2f), 0f),
                        ),
                    ),
                )
            }
            Box(
                Modifier.padding(6.dp).offset { IntOffset(x.value.roundToInt(), 0) }.size(knob).clip(CircleShape).background(Color.White)
                    .pointerInput(max) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (x.value > max * 0.85f) { haptics.performHapticFeedback(HapticFeedbackType.Confirm); x.animateTo(max); onAnswer(); x.snapTo(0f) }
                                    else x.animateTo(0f, spring(dampingRatio = 0.6f))
                                }
                            },
                        ) { ch, dx -> ch.consume(); scope.launch { x.snapTo((x.value + dx).coerceIn(0f, max)) } }
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Call, s.answer, tint = Green, modifier = Modifier.size(32.dp)) }
        }
        Spacer(Modifier.height(18.dp))
        RoundAction(Icons.Rounded.CallEnd, s.decline, Red, 58.dp, onDecline)
    }
}

@Composable
private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, size: Dp, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(size).clip(CircleShape).background(color).clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(size * 0.45f)) }
        RtlText { Text(label, color = fg(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp)) }
    }
}

// ------------------------------------------------------------------ Pixel: swipe-up handle

@Composable
private fun PixelHandle(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val y = remember { Animatable(0f) }
    val maxPx = with(density) { 120.dp.toPx() }
    val bob = pulse(1300)
    val up = (-y.value / maxPx).coerceIn(0f, 1f)
    val down = (y.value / maxPx).coerceIn(0f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RtlText { Text(s.swipeToAnswer, color = fg(), style = MaterialTheme.typography.titleSmall) }
        Spacer(Modifier.height(10.dp))
        listOf(0f, 0.33f, 0.66f).forEach { d ->
            val a = ((bob + d) % 1f)
            Icon(Icons.Rounded.KeyboardArrowUp, null, tint = fg().copy(alpha = 0.25f + 0.6f * (1f - a)), modifier = Modifier.size(26.dp).offset(y = (-4 * a).dp))
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.offset { IntOffset(0, y.value.roundToInt()) }.size(76.dp).clip(CircleShape).border(1.dp, fg().copy(alpha = 0.18f), CircleShape)
                .background(lerp(lerp(Color.White, Green, up), Red, down))
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    y.value < -maxPx * 0.8f -> { onAnswer(); y.snapTo(0f) }
                                    y.value > maxPx * 0.8f -> { onDecline(); y.snapTo(0f) }
                                    else -> y.animateTo(0f, spring(dampingRatio = 0.5f))
                                }
                            }
                        },
                    ) { ch, dy -> ch.consume(); scope.launch { y.snapTo((y.value + dy).coerceIn(-maxPx, maxPx)) } }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (down > 0.3f) Icons.Rounded.CallEnd else Icons.Rounded.Call, s.answer, tint = if (up > 0.3f || down > 0.3f) Color.White else Color(0xFF1E8E3E), modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(8.dp))
        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = fg().copy(alpha = 0.4f), modifier = Modifier.size(22.dp))
        RtlText { Text(s.swipeDownDecline, color = fg().copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium) }
    }
}

// ------------------------------------------------------------------ Huawei: two buttons, swipe each up

@Composable
private fun HuaweiTwin(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    Row(Modifier.widthIn(max = 380.dp).fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        SwipeUpButton(Icons.Rounded.CallEnd, s.decline, Red, onDecline)
        SwipeUpButton(Icons.Rounded.Call, s.answer, Green, onAnswer)
    }
}

@Composable
private fun SwipeUpButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onDone: () -> Unit) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val y = remember { Animatable(0f) }
    val maxPx = with(density) { 110.dp.toPx() }
    val bob = pulse(1200)
    val k = (-y.value / maxPx).coerceIn(0f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.alpha(1f - k), horizontalAlignment = Alignment.CenterHorizontally) {
            listOf(0f, 0.5f).forEach { d ->
                val a = (bob + d) % 1f
                Icon(Icons.Rounded.KeyboardArrowUp, null, tint = fg().copy(alpha = 0.2f + 0.6f * (1f - a)), modifier = Modifier.size(22.dp).offset(y = (-3 * a).dp))
            }
        }
        Box(
            Modifier.offset { IntOffset(0, y.value.roundToInt()) }.size(72.dp).scale(1f + 0.12f * k).clip(CircleShape).background(color)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (y.value < -maxPx * 0.75f) { onDone(); y.snapTo(0f) } else y.animateTo(0f, spring(dampingRatio = 0.5f))
                            }
                        },
                    ) { ch, dy -> ch.consume(); scope.launch { y.snapTo((y.value + dy).coerceIn(-maxPx, 0f)) } }
                },
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(32.dp)) }
        RtlText { Text(label, color = fg(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp)) }
    }
}

// ------------------------------------------------------------------ ASUS: drag the centre knob left / right

@Composable
private fun AsusTrack(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    var w by remember { mutableFloatStateOf(1f) }
    val knob = 66.dp
    val knobPx = with(density) { knob.toPx() }
    val max = ((w - knobPx) / 2f - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)
    val r = (x.value / max).coerceIn(-1f, 1f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().height(knob + 16.dp).onSizeChanged { w = it.width.toFloat() }
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Red.copy(alpha = 0.25f + 0.5f * (-r).coerceAtLeast(0f)), Color.White.copy(alpha = 0.08f), Green.copy(alpha = 0.25f + 0.5f * r.coerceAtLeast(0f)))))
                .border(1.5.dp, fg().copy(alpha = 0.35f), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(Icons.Rounded.CallEnd, s.decline, tint = fg(), modifier = Modifier.size(30.dp))
                Icon(Icons.Rounded.Call, s.answer, tint = fg(), modifier = Modifier.size(30.dp))
            }
            Box(
                Modifier.offset { IntOffset(x.value.roundToInt(), 0) }.size(knob).clip(CircleShape).border(1.dp, fg().copy(alpha = 0.18f), CircleShape)
                    .background(lerp(lerp(Color.White, Green, r.coerceAtLeast(0f)), Red, (-r).coerceAtLeast(0f)))
                    .pointerInput(max) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    when {
                                        x.value > max * 0.85f -> { onAnswer(); x.snapTo(0f) }
                                        x.value < -max * 0.85f -> { onDecline(); x.snapTo(0f) }
                                        else -> x.animateTo(0f, spring(dampingRatio = 0.55f))
                                    }
                                }
                            },
                        ) { ch, dx -> ch.consume(); scope.launch { x.snapTo((x.value + dx).coerceIn(-max, max)) } }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Call, null, tint = if (abs(r) > 0.3f) Color.White else Color(0xFF2B2B2B), modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        RtlText { Text(s.dragSidesHint, color = fg().copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center) }
    }
}

// ------------------------------------------------------------------ Honor: radial drag ring

@Composable
private fun HonorRing(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val ox = remember { Animatable(0f) }
    val oy = remember { Animatable(0f) }
    val ring = 210.dp
    val ringR = with(density) { ring.toPx() } / 2f
    val p = pulse(1800)
    val dist = sqrt(ox.value * ox.value + oy.value * oy.value)
    val k = (dist / (ringR * 0.8f)).coerceIn(0f, 1f)
    val toAnswer = oy.value <= 0f
    val ringFg = fg()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(ring), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                for (i in 0..2) {
                    val f = (p + i / 3f) % 1f
                    drawCircle(ringFg.copy(alpha = 0.32f * (1f - f)), radius = size.minDimension / 2f * (0.35f + 0.65f * f), center = c, style = Stroke(1.5.dp.toPx()))
                }
                val tint = if (k > 0.2f) (if (toAnswer) Green else Red) else ringFg
                drawCircle(tint.copy(alpha = 0.18f + 0.4f * k), radius = size.minDimension / 2f, center = c, style = Stroke(3.dp.toPx()))
            }
            Icon(Icons.Rounded.Call, s.answer, tint = Green, modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp).size(28.dp))
            Icon(Icons.Rounded.CallEnd, s.decline, tint = Red, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).size(28.dp))
            Box(
                Modifier.offset { IntOffset(ox.value.roundToInt(), oy.value.roundToInt()) }.size(78.dp).clip(CircleShape).border(1.dp, fg().copy(alpha = 0.18f), CircleShape)
                    .background(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0.85f))))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    val d = sqrt(ox.value * ox.value + oy.value * oy.value)
                                    if (d > ringR * 0.72f) {
                                        if (oy.value <= 0f) onAnswer() else onDecline()
                                        ox.snapTo(0f); oy.snapTo(0f)
                                    } else {
                                        launch { ox.animateTo(0f, spring(dampingRatio = 0.5f)) }
                                        oy.animateTo(0f, spring(dampingRatio = 0.5f))
                                    }
                                }
                            },
                        ) { ch, d ->
                            ch.consume()
                            scope.launch {
                                ox.snapTo((ox.value + d.x).coerceIn(-ringR, ringR))
                                oy.snapTo((oy.value + d.y).coerceIn(-ringR, ringR))
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (k > 0.2f && !toAnswer) Icons.Rounded.CallEnd else Icons.Rounded.Call, null, tint = if (k > 0.2f) (if (toAnswer) Green else Red) else Color(0xFF333333), modifier = Modifier.size(32.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        RtlText { Text(s.dragOutHint, color = fg().copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center) }
    }
}

// ------------------------------------------------------------------ Nothing: dot-matrix slider

@Composable
private fun NothingSlide(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    var w by remember { mutableFloatStateOf(1f) }
    val knob = 58.dp
    val knobPx = with(density) { knob.toPx() }
    val max = (w - knobPx - with(density) { 10.dp.toPx() }).coerceAtLeast(1f)
    val f = (x.value / max).coerceIn(0f, 1f)
    val blink = pulse(900)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().height(knob + 10.dp).onSizeChanged { w = it.width.toFloat() }
                .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(50)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(Modifier.fillMaxWidth().height(knob).padding(start = knob + 10.dp, end = 18.dp)) {
                val n = 16
                val step = size.width / n
                for (i in 0 until n) {
                    val lit = i.toFloat() / n < f
                    val head = i == n - 1
                    drawCircle(
                        when {
                            head -> NothingRed.copy(alpha = 0.5f + 0.5f * blink)
                            lit -> Color.White
                            else -> Color.White.copy(alpha = 0.28f)
                        },
                        radius = 2.6.dp.toPx(), center = Offset(step * i + step / 2, size.height / 2),
                    )
                }
            }
            Box(
                Modifier.padding(5.dp).offset { IntOffset(x.value.roundToInt(), 0) }.size(knob).clip(CircleShape).background(Color.White)
                    .pointerInput(max) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (x.value > max * 0.85f) { onAnswer(); x.snapTo(0f) } else x.animateTo(0f, tween(220))
                                }
                            },
                        ) { ch, dx -> ch.consume(); scope.launch { x.snapTo((x.value + dx).coerceIn(0f, max)) } }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Call, s.answer, tint = Color.Black, modifier = Modifier.size(26.dp))
                Box(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp).size(6.dp).clip(CircleShape).background(NothingRed))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            s.slideToAnswer.uppercase(s.lang.locale), color = fg().copy(alpha = 0.8f), fontFamily = if (s.lang.arabicScript) null else FontFamily.Monospace,
            fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.clip(RoundedCornerShape(50)).border(1.dp, fg().copy(alpha = 0.6f), RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onDecline).padding(horizontal = 22.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(NothingRed))
            Spacer(Modifier.width(10.dp))
            RtlText {
                Text(
                    s.decline.uppercase(s.lang.locale), color = fg(), fontFamily = if (s.lang.arabicScript) null else FontFamily.Monospace,
                    fontSize = 13.sp, letterSpacing = 1.5.sp,
                )
            }
        }
    }
}

// ------------------------------------------------------------------ ColorOS 17: wide pill, two drag circles

/**
 * ColorOS 17-style incoming gesture: one wide translucent pill with two drag circles. The green
 * answer circle sits on the left and must be dragged to the right; the red decline circle sits on
 * the right and must be dragged to the left (the same physical direction on every phone, also in
 * RTL layouts: [AnswerControl] locks the gesture geometry to LTR). A subtle shimmer runs over the
 * hint text. The whole pill also exposes plain answer / decline clicks for accessibility (they are
 * on the AnswerControl container semantics).
 */
@Composable
private fun ColorosSlide(onAnswer: () -> Unit, onDecline: () -> Unit) {
    val s = LocalStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val ax = remember { Animatable(0f) }   // answer knob: 0 (left edge) -> +max (drag right)
    val dx = remember { Animatable(0f) }   // decline knob: 0 (right edge) -> -max (drag left)
    var trackW by remember { mutableFloatStateOf(1f) }
    val knob = 68.dp
    val knobPx = with(density) { knob.toPx() }
    val max = (trackW / 2f - knobPx).coerceAtLeast(1f)
    val shimmer = pulse(2600)
    val af = (ax.value / max).coerceIn(0f, 1f)
    val df = ((-dx.value) / max).coerceIn(0f, 1f)
    val drag = maxOf(af, df)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.widthIn(max = 380.dp).fillMaxWidth().height(knob + 16.dp)
                .onSizeChanged { trackW = it.width.toFloat() }
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.24f + 0.22f * drag))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            RtlText {
                Text(
                    s.slideToAnswer, fontSize = 17.sp, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = knob + 14.dp)
                        .alpha((1f - 1.6f * drag).coerceIn(0f, 1f)),
                    style = MaterialTheme.typography.titleMedium.copy(
                        brush = Brush.horizontalGradient(
                            listOf(fg().copy(alpha = 0.4f), fg(), fg().copy(alpha = 0.4f)),
                            startX = trackW * (shimmer * 1.8f - 0.6f), endX = trackW * (shimmer * 1.8f - 0.1f),
                        ),
                    ),
                )
            }
            // answer circle on the left: drag it to the right to answer
            Box(
                Modifier.align(Alignment.CenterStart).padding(8.dp).offset { IntOffset(ax.value.roundToInt(), 0) }
                    .size(knob).clip(CircleShape).background(Green)
                    .semantics { contentDescription = s.answer }
                    .pointerInput(max) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (ax.value > max * 0.8f) { haptics.performHapticFeedback(HapticFeedbackType.Confirm); onAnswer(); ax.snapTo(0f) }
                                    else ax.animateTo(0f, spring(dampingRatio = 0.6f))
                                }
                            },
                        ) { ch, d -> ch.consume(); scope.launch { ax.snapTo((ax.value + d).coerceIn(0f, max)) } }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Call, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            // decline circle on the right: drag it to the left to decline
            Box(
                Modifier.align(Alignment.CenterEnd).padding(8.dp).offset { IntOffset(dx.value.roundToInt(), 0) }
                    .size(knob).clip(CircleShape).background(Red)
                    .semantics { contentDescription = s.decline }
                    .pointerInput(max) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (dx.value < -max * 0.8f) { haptics.performHapticFeedback(HapticFeedbackType.Confirm); onDecline(); dx.snapTo(0f) }
                                    else dx.animateTo(0f, spring(dampingRatio = 0.6f))
                                }
                            },
                        ) { ch, d -> ch.consume(); scope.launch { dx.snapTo((dx.value + d).coerceIn(-max, 0f)) } }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.CallEnd, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        // labels sit under their circles: answer (left), decline (right) — same side as the knobs
        Row(
            Modifier.widthIn(max = 380.dp).fillMaxWidth().padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(s.answer, color = fg().copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
            Text(s.decline, color = fg().copy(alpha = 0.75f), style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Glass card that hosts a live preview of an answer style in Settings. */
@Composable
fun AnswerPreviewCard(style: AnswerStyle, status: String?, onAnswer: () -> Unit, onDecline: () -> Unit, modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    Box(
        modifier.fillMaxWidth().height(330.dp).clip(RoundedCornerShape(g.cardCorner))
            .background(Brush.verticalGradient(listOf(Color(0xFF1B2140), Color(0xFF3A1F4F), Color(0xFF12131A)))),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalAnswerFg provides Color.White) {
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            if (status != null) {
                Text(status, color = fg(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.glass(RoundedCornerShape(50), blur = false).padding(horizontal = 14.dp, vertical = 4.dp))
            } else Spacer(Modifier.height(30.dp))
            AnswerControl(style, onAnswer, onDecline, Modifier.fillMaxWidth())
        }
        }
    }
}
