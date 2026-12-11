package com.neondialer.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import com.neondialer.app.ui.theme.GlassCircleButton
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.ui.theme.liquidRim
import com.neondialer.app.ui.theme.softShadow
import com.neondialer.app.ui.theme.onTint

@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val g = LocalGlass.current
    Row(
        modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title, style = MaterialTheme.typography.headlineMedium, color = g.text,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
fun GlassIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Int = 44, tint: Color? = null) {
    val g = LocalGlass.current
    GlassCircleButton(onClick = onClick, size = size.dp, modifier = modifier, contentDescription = contentDescription) {
        Icon(icon, contentDescription, tint = tint ?: g.text, modifier = Modifier.size((size * 0.48f).dp))
    }
}

/** In-window bottom sheet so the backdrop blur can see the content behind it. */
@Composable
fun GlassSheet(visible: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val g = LocalGlass.current
    if (visible) BackHandler(onBack = onDismiss)
    AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = if (g.dark) 0.45f else 0.25f))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
        )
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible,
            enter = slideInVertically(tween(320)) { it } + fadeIn(),
            exit = slideOutVertically(tween(240)) { it } + fadeOut(),
        ) {
            Column(
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp)
                    .glass(RoundedCornerShape(32.dp), strong = true)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(5.dp)
                        .background(g.textDim.copy(alpha = 0.5f), CircleShape),
                )
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

@Composable
fun SheetRow(icon: ImageVector, text: String, onClick: () -> Unit, color: Color? = null) {
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color ?: g.text, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = color ?: g.text)
    }
}

/** Glass dialog (separate window: uses the translucent fallback, no backdrop blur). */
@Composable
fun GlassDialog(onDismiss: () -> Unit, title: String, content: @Composable ColumnScope.() -> Unit) {
    val g = LocalGlass.current
    // a dialog is its own window: never the in-content flat glass (1.2.2)
    Dialog(onDismissRequest = onDismiss) { androidx.compose.runtime.CompositionLocalProvider(com.neondialer.app.ui.theme.LocalFlatGlass provides false) {
        Column(
            Modifier.fillMaxWidth()
                .glass(RoundedCornerShape(28.dp), strong = true, tint = if (g.dark) Color(0xEE1A1F3D) else Color(0xF2FFFFFF))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = g.text)
            content()
        }
    } }
}

@Composable
fun DialogButtons(confirm: String, onConfirm: () -> Unit, dismiss: String?, onDismiss: () -> Unit, destructive: Boolean = false) {
    val g = LocalGlass.current
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
        if (dismiss != null) {
            Text(
                dismiss, color = g.textDim, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable(role = Role.Button, onClick = onDismiss).padding(12.dp),
            )
        }
        Text(
            confirm, color = if (destructive) g.red else g.accent, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clickable(role = Role.Button, onClick = onConfirm).padding(12.dp),
        )
    }
}

@Composable
fun EmptyState(icon: ImageVector, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val g = LocalGlass.current
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).glass(CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = g.textDim, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = g.textDim, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

@Composable
fun GlassPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, tint: Color? = null) {
    val g = LocalGlass.current
    Row(
        modifier
            .then(if (g.solid) Modifier else Modifier.softShadow(RoundedCornerShape(50), g.shadow, blur = 10.dp, dy = 3.dp))
            .glass(RoundedCornerShape(50), tint = tint)
            .then(if (g.solid) Modifier else Modifier.liquidRim(RoundedCornerShape(50), g.dark, 0.75f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (tint != null) onTint(tint) else g.text, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (tint != null) onTint(tint) else g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = g.textDim,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
fun TopInset() = Spacer(Modifier.statusBarsPadding())

/**
 * A list row with configurable swipe-left / swipe-right actions (physical directions, same in
 * RTL), a coloured reveal background with the action's icon and label, a haptic tick when the
 * commit threshold is crossed, and rubber-banding towards a side without an action.
 */
@Composable
fun SwipeRow(
    left: com.neondialer.app.logic.SwipeAction,
    right: com.neondialer.app.logic.SwipeAction,
    onAction: (com.neondialer.app.logic.SwipeAction) -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(0.dp),
    content: @Composable () -> Unit,
) {
    val g = LocalGlass.current
    val s = com.neondialer.app.i18n.LocalStrings.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val off = remember { androidx.compose.animation.core.Animatable(0f) }
    var width by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var armed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val none = com.neondialer.app.logic.SwipeAction.NONE
    if (left == none && right == none) {
        Box(modifier) { content() }
        return
    }
    val dx = off.value
    val shown = if (dx > 0f) right else if (dx < 0f) left else none
    Box(
        modifier
            .onSizeChanged { width = it.width.toFloat() }
            .pointerInputCompat(left, right) { start, delta, end ->
                if (start) armed = false
                if (delta != null) {
                    val dir = com.neondialer.app.logic.GestureMapping.direction(off.value + delta) ?: com.neondialer.app.logic.GestureMapping.direction(delta)
                    val act = dir?.let { com.neondialer.app.logic.GestureMapping.actionFor(it, left, right) } ?: none
                    val d = com.neondialer.app.logic.GestureMapping.resist(delta, act != none)
                    scope.launch { off.snapTo(off.value + d) }
                    val now = com.neondialer.app.logic.GestureMapping.committed(off.value + d, width) && act != none
                    if (now != armed) {
                        armed = now
                        haptics.performHapticFeedback(
                            if (now) androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate
                            else androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick,
                        )
                    }
                }
                if (end) {
                    val v = off.value
                    val dir = com.neondialer.app.logic.GestureMapping.direction(v)
                    val act = dir?.let { com.neondialer.app.logic.GestureMapping.actionFor(it, left, right) } ?: none
                    scope.launch {
                        if (armed && act != none) {
                            if (act == com.neondialer.app.logic.SwipeAction.DELETE) {
                                off.animateTo(if (v > 0) width else -width, androidx.compose.animation.core.tween(180))
                                onAction(act)
                                off.snapTo(0f)
                            } else {
                                onAction(act)
                                off.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.7f))
                            }
                        } else off.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.7f))
                        armed = false
                    }
                }
            },
    ) {
        if (shown != none) {
            val color = swipeColor(shown, g)
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                Row(
                    Modifier.matchParentSize().clip(shape).background(color.copy(alpha = if (armed) 1f else 0.75f)).padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (dx > 0f) Arrangement.Start else Arrangement.End,
                ) {
                    Icon(swipeIcon(shown), null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(swipeLabel(shown, s), color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
        Box(
            Modifier
                .absoluteOffset { androidx.compose.ui.unit.IntOffset(dx.toInt(), 0) }
                .then(if (dx != 0f) Modifier.clip(shape).background(if (g.solid) g.container else g.bgTop) else Modifier),
        ) { content() }
    }
}

fun swipeColor(a: com.neondialer.app.logic.SwipeAction, g: com.neondialer.app.ui.theme.GlassColors): Color = when (a) {
    com.neondialer.app.logic.SwipeAction.CALL -> g.green
    com.neondialer.app.logic.SwipeAction.SMS -> g.accent
    com.neondialer.app.logic.SwipeAction.DELETE -> g.red
    com.neondialer.app.logic.SwipeAction.BLOCK -> Color(0xFF8E8E93)
    com.neondialer.app.logic.SwipeAction.NONE -> Color.Transparent
}

fun swipeIcon(a: com.neondialer.app.logic.SwipeAction): ImageVector = when (a) {
    com.neondialer.app.logic.SwipeAction.CALL -> Icons.Rounded.Call
    com.neondialer.app.logic.SwipeAction.SMS -> Icons.Rounded.Sms
    com.neondialer.app.logic.SwipeAction.DELETE -> Icons.Rounded.Delete
    com.neondialer.app.logic.SwipeAction.BLOCK -> Icons.Rounded.Block
    com.neondialer.app.logic.SwipeAction.NONE -> Icons.Rounded.Close
}

fun swipeLabel(a: com.neondialer.app.logic.SwipeAction, s: com.neondialer.app.i18n.Strings): String = when (a) {
    com.neondialer.app.logic.SwipeAction.CALL -> s.call
    com.neondialer.app.logic.SwipeAction.SMS -> s.message
    com.neondialer.app.logic.SwipeAction.DELETE -> s.delete
    com.neondialer.app.logic.SwipeAction.BLOCK -> s.actBlock
    com.neondialer.app.logic.SwipeAction.NONE -> s.actNone
}

/** Horizontal drag detection that leaves vertical scrolling to the list. */
private fun Modifier.pointerInputCompat(k1: Any?, k2: Any?, on: (start: Boolean, delta: Float?, end: Boolean) -> Unit): Modifier =
    this.pointerInput(k1, k2) {
        detectHorizontalDragGestures(
            onDragStart = { on(true, null, false) },
            onDragEnd = { on(false, null, true) },
            onDragCancel = { on(false, null, true) },
        ) { ch, d ->
            ch.consume()
            on(false, d, false)
        }
    }
