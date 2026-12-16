package com.neondialer.app.ui.main

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.neondialer.app.ui.theme.LocalHazeState
import dev.chrisbanes.haze.HazeState
import com.neondialer.app.compat.glassSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Screens of the main activity. HOME hosts the tabs; the rest are settings sub-pages. */
enum class Route { HOME, SETTINGS, DISPLAY, KEYPAD, CALLS, GESTURES, NAV, LANGUAGE, APP_ICON, BLOCKED, ABOUT }

private val IosEase = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)

/**
 * iOS-style navigation stack: pushed pages slide in from the trailing edge while the previous
 * page moves a third of the way out (parallax) under a soft dim; swipe from the leading edge
 * (or Android's predictive back gesture) drags the page back. Mirrors itself in RTL.
 *
 * 1.2.2 flicker fix (ported from the withdrawn 1.2.1). The 1.1.0 host composed the top page and the page under it at two different
 * call sites (`key(top)` / `key(under)`), and the under page only while a transition ran. So on
 * every push / pop the page that changed role was thrown away and rebuilt: its LazyColumn came back
 * at a restored (often wrong) scroll position for a frame, its glass re-initialised, and the first
 * frame of each slide had to compose a whole page. The progress Animatable and the page list were
 * also two separate state writes (a frame could show the new page fully in, or the old one
 * snapped back, before the slide started). Pages now live in ONE keyed loop (a page keeps its
 * composition when it moves between "top" and "under"), the page under the top one stays composed
 * but is not drawn while hidden, and a new page list gets its progress only once it is composed
 * (see [NavSync]). Every page
 * has its own backdrop (HazeState), so its floating glass only blurs its own content (and its own background, drawn as the bottom layer) — never the
 * page sliding next to it.
 */
@Composable
fun IosNavHost(
    stack: List<Route>,
    onPop: () -> Unit,
    animate: Boolean,
    modifier: Modifier = Modifier,
    onTopHaze: (HazeState) -> Unit = {},
    content: @Composable (Route) -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dir = if (rtl) -1f else 1f
    val scope = rememberCoroutineScope()
    // progress of the top page: 0 = fully shown, 1 = moved out to the trailing edge.
    // Read only in layer / draw lambdas, so a running slide never recomposes the pages.
    val progress = remember { mutableFloatStateOf(0f) }
    var rendered by remember { mutableStateOf(stack) }
    var gesturePopped by remember { mutableStateOf(false) }
    val currentOnPop by rememberUpdatedState(onPop)

    suspend fun animateTo(target: Float, ms: Int) {
        val from = progress.floatValue
        if (from == target) return
        animate(from, target, animationSpec = tween(ms, easing = IosEase)) { v, _ -> progress.floatValue = v }
    }

    // A new page list is drawn only after it has been COMPOSED: the progress that goes with it is
    // applied from a SideEffect of that composition (before its first draw). Writing both from the
    // effect could land between a frame's recomposition and its draw, which drew the old page list
    // with the new progress for one frame (the popped page flashing back, or Home flashing on push).
    val sync = remember { NavSync() }
    LaunchedEffect(stack) {
        val old = rendered
        when {
            stack == old -> Unit
            stack.size > old.size -> {
                // new page enters at the trailing edge
                sync.switchTo(stack, if (animate) 1f else 0f) { rendered = it }
                if (animate) animateTo(0f, 420)
            }
            stack.size < old.size -> {
                // slide the top page out over the page that will remain on top (home() pops several)
                val reveal = stack + old.last()
                if (reveal != old) rendered = reveal
                if (!gesturePopped && animate) animateTo(1f, 360)
                gesturePopped = false
                sync.switchTo(stack, 0f) { rendered = it }
            }
            else -> sync.switchTo(stack, 0f) { rendered = it }
        }
    }

    PredictiveBackHandler(enabled = stack.size > 1) { events ->
        try {
            events.collect { e -> if (animate) progress.floatValue = e.progress * 0.9f }
            if (animate) animateTo(1f, 220)
            gesturePopped = true
            currentOnPop()
        } catch (e: CancellationException) {
            animateTo(0f, 200)
            throw e
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val pages = if (rendered.size > 2) rendered.takeLast(2) else rendered
        val top = pages.lastOrNull() ?: Route.HOME
        val canSwipe = pages.size > 1 && stack.size > 1
        val composedList = rendered
        SideEffect { sync.composed(composedList) { progress.floatValue = it } }
        for (route in pages) {
            key(route) {
                val isTop = route == top
                val pageHaze = rememberHazeState()
                if (isTop) SideEffect { onTopHaze(pageHaze) }
                Box(
                    Modifier.fillMaxSize()
                        .then(
                            if (isTop) Modifier
                                .drawBehind {
                                    val p = progress.floatValue
                                    if (p > 0f && pages.size > 1) {
                                        // soft shadow along the page's leading edge
                                        val sw = 18.dp.toPx()
                                        val x = if (rtl) size.width else -sw
                                        drawRect(
                                            Brush.horizontalGradient(
                                                if (rtl) listOf(Color.Black.copy(alpha = 0.18f * (1f - p)), Color.Transparent)
                                                else listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f * (1f - p))),
                                                startX = x, endX = x + sw,
                                            ),
                                            topLeft = Offset(x, 0f), size = Size(sw, size.height),
                                        )
                                    }
                                }
                                // the top page owns every touch inside it, so taps on its empty areas
                                // never fall through to the (hidden) page under it
                                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                            else Modifier
                                .clearAndSetSemantics {}
                                // hidden under page: kept composed (no rebuild on back) but not drawn at all
                                .drawWithContent { if (progress.floatValue > 0f) drawContent() }
                        )
                        .graphicsLayer {
                            val p = progress.floatValue
                            translationX = if (isTop) dir * w * p else -dir * w * 0.3f * (1f - p)
                        }
                        .then(
                            if (isTop) Modifier else Modifier.drawWithContent {
                                drawContent()
                                val p = progress.floatValue
                                if (p > 0f) drawRect(Color.Black.copy(alpha = 0.14f * (1f - p)))
                            },
                        ),
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(LocalHazeState provides pageHaze) {
                        // the page's own background = bottom layer of its own backdrop
                        com.neondialer.app.ui.theme.AppBackground(Modifier.glassSource(pageHaze, zIndex = 0f))
                        holder.SaveableStateProvider(route) { content(route) }
                    }
                    if (isTop && canSwipe) {
                        // swipe-back zone at the leading edge
                        Box(
                            Modifier.align(Alignment.CenterStart).width(14.dp).fillMaxHeight()
                                .pointerInput(rtl, w) {
                                    var startP = 0f
                                    var dragged = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { startP = progress.floatValue; dragged = 0f },
                                        onDragEnd = {
                                            scope.launch {
                                                if (progress.floatValue > 0.33f) {
                                                    animateTo(1f, 220)
                                                    gesturePopped = true
                                                    currentOnPop()
                                                } else animateTo(0f, 240)
                                            }
                                        },
                                        onDragCancel = { scope.launch { animateTo(0f, 240) } },
                                    ) { ch, dx ->
                                        ch.consume()
                                        dragged += dx * dir
                                        progress.floatValue = (startP + dragged / w).coerceIn(0f, 1f)
                                    }
                                },
                        )
                    }
                }
            }
        }
    }
}

/** Hands a page list to composition and applies its progress once that list has been composed. */
private class NavSync {
    private var target: List<Route>? = null
    private var progress = 0f
    private var ready: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    suspend fun switchTo(list: List<Route>, progressAfter: Float, set: (List<Route>) -> Unit) {
        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
        target = list
        progress = progressAfter
        ready = done
        set(list)
        done.await()
    }

    fun composed(list: List<Route>, apply: (Float) -> Unit) {
        val t = target ?: return
        if (t == list) {
            apply(progress)
            target = null
            ready?.complete(Unit)
            ready = null
        }
    }
}
