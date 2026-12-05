package com.neondialer.app.ui.main

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Screens of the main activity. HOME hosts the tabs; the rest are settings sub-pages. */
enum class Route { HOME, SETTINGS, DISPLAY, KEYPAD, CALLS, GESTURES, NAV, LANGUAGE, APP_ICON, BLOCKED, ABOUT }

private val IosEase = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)

/**
 * iOS-style navigation stack: pushed pages slide in from the trailing edge while the previous
 * page moves a third of the way out (parallax) under a soft dim; swipe from the leading edge
 * (or Android's predictive back gesture) drags the page back. Mirrors itself in RTL.
 */
@Composable
fun IosNavHost(
    stack: List<Route>,
    onPop: () -> Unit,
    animate: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Route) -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dir = if (rtl) -1f else 1f
    val scope = rememberCoroutineScope()
    // progress of the top page: 0 = fully shown, 1 = moved out to the trailing edge
    val progress = remember { Animatable(0f) }
    var rendered by remember { mutableStateOf(stack) }
    var gesturePopped by remember { mutableStateOf(false) }
    val currentOnPop by rememberUpdatedState(onPop)

    LaunchedEffect(stack) {
        val old = rendered
        when {
            stack.size > old.size -> {
                rendered = stack
                if (animate) {
                    progress.snapTo(1f)
                    progress.animateTo(0f, tween(420, easing = IosEase))
                } else progress.snapTo(0f)
            }
            stack.size < old.size -> {
                if (!gesturePopped && animate) {
                    progress.animateTo(1f, tween(360, easing = IosEase))
                }
                gesturePopped = false
                rendered = stack
                progress.snapTo(0f)
            }
            else -> rendered = stack
        }
    }

    PredictiveBackHandler(enabled = stack.size > 1) { events ->
        try {
            events.collect { e -> if (animate) progress.snapTo(e.progress * 0.9f) }
            if (animate) progress.animateTo(1f, tween(220, easing = IosEase))
            gesturePopped = true
            currentOnPop()
        } catch (e: CancellationException) {
            progress.animateTo(0f, tween(200))
            throw e
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = with(LocalDensity.current) { maxWidth.toPx() }
        val p = progress.value
        val top = rendered.lastOrNull() ?: Route.HOME
        val under = rendered.getOrNull(rendered.size - 2)
        if (under != null && p > 0f) {
            key(under) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer { translationX = -dir * w * 0.3f * (1f - p) },
                ) {
                    if (rendered.size > 2) com.neondialer.app.ui.theme.AppBackground()
                    holder.SaveableStateProvider(under) { content(under) }
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.14f * (1f - p))))
                }
            }
        }
        key(top) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { translationX = dir * w * p }
                    .drawBehind {
                        if (p > 0f && rendered.size > 1) {
                            // soft shadow along the page's leading edge
                            val sw = 18.dp.toPx()
                            val x = if (rtl) size.width else -sw
                            drawRect(
                                Brush.horizontalGradient(
                                    if (rtl) listOf(Color.Black.copy(alpha = 0.18f * (1f - p)), Color.Transparent) else listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f * (1f - p))),
                                    startX = x, endX = x + sw,
                                ),
                                topLeft = Offset(x, 0f), size = Size(sw, size.height),
                            )
                        }
                    },
            ) {
                if (rendered.size > 1) com.neondialer.app.ui.theme.AppBackground()
                holder.SaveableStateProvider(top) { content(top) }
                if (rendered.size > 1 && stack.size > 1) {
                    // swipe-back zone at the leading edge
                    Box(
                        Modifier.align(Alignment.CenterStart).width(14.dp).fillMaxHeight()
                            .pointerInput(rtl, w) {
                                var startP = 0f
                                var dragged = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { startP = progress.value; dragged = 0f },
                                    onDragEnd = {
                                        scope.launch {
                                            if (progress.value > 0.33f) {
                                                progress.animateTo(1f, tween(220, easing = IosEase))
                                                gesturePopped = true
                                                currentOnPop()
                                            } else progress.animateTo(0f, tween(240, easing = IosEase))
                                        }
                                    },
                                    onDragCancel = { scope.launch { progress.animateTo(0f) } },
                                ) { ch, dx ->
                                    ch.consume()
                                    dragged += dx * dir
                                    scope.launch { progress.snapTo((startP + dragged / w).coerceIn(0f, 1f)) }
                                }
                            },
                    )
                }
            }
        }
    }
}
