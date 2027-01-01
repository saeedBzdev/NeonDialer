package com.neondialer.app.ui.incall

import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.ui.semantics.semantics
import com.neondialer.app.recording.RecordingUi
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Headset
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.SwapCalls
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.i18n.Strings
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.logic.T9
import com.neondialer.app.telecom.AudioUi
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.components.GlassSheet
import com.neondialer.app.ui.theme.Avatar
import com.neondialer.app.ui.theme.GlassCircleButton
import com.neondialer.app.ui.theme.CallBackdrop
import com.neondialer.app.ui.theme.LocalSettings
import com.neondialer.app.ui.theme.NeonTheme
import com.neondialer.app.ui.theme.SquircleShape
import com.neondialer.app.data.ButtonShape
import com.neondialer.app.data.CallBg
import com.neondialer.app.data.CallButton
import com.neondialer.app.data.InCallButtonStyle
import com.neondialer.app.data.SettingsState
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.LocalGlass
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.glass
import com.neondialer.app.compat.glassSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

interface InCallActions {
    fun answer(key: Int) {}
    fun decline(key: Int, sms: String? = null) {}
    fun hangup(key: Int) {}
    fun endAndAnswer(key: Int) {}
    fun toggleHold(key: Int) {}
    fun setMuted(m: Boolean) {}
    fun setRoute(route: Int) {}
    fun toggleSpeaker() {}
    fun merge() {}
    fun swap() {}
    fun dtmf(key: Int, c: Char) {}
    fun addCall() {}
    fun selectAccount(key: Int, handle: PhoneAccountHandle) {}
    fun accountLabel(handle: PhoneAccountHandle): String = handle.id
    fun message(number: String) {}
    /** 1.3.4: start / stop call recording. */
    fun toggleRecording(call: CallUi) {}
}

object NoopInCallActions : InCallActions

@Composable
fun InCallScreen(
    calls: List<CallUi>, audio: AudioUi, ended: CallUi?, actions: InCallActions,
    nowProvider: () -> Long = System::currentTimeMillis, recording: RecordingUi = RecordingUi(),
) {
    val settings = LocalSettings.current
    if (settings.callBg != CallBg.MATTE && !LocalGlass.current.dark) {
        // Photos and wallpapers are dark-scrimmed: use the dark palette for legible text.
        NeonTheme(settings, forceDark = true) { InCallBody(calls, audio, ended, actions, nowProvider, recording) }
    } else InCallBody(calls, audio, ended, actions, nowProvider, recording)
}

@Composable
private fun InCallBody(calls: List<CallUi>, audio: AudioUi, ended: CallUi?, actions: InCallActions, nowProvider: () -> Long, recording: RecordingUi) {
    val haze = rememberHazeState()
    val settings = LocalSettings.current
    val base = LocalGlass.current
    // On photos / wallpapers: brighter secondary text and a lighter accent for contrast.
    val g = if (settings.callBg != CallBg.MATTE && !base.solid) {
        base.copy(textDim = Color.White.copy(alpha = 0.86f), text = Color.White, accent = Color(0xFF7FD4FF), rimBottom = Color.White.copy(alpha = 0.18f))
    } else base
    CompositionLocalProvider(LocalHazeState provides haze, LocalGlass provides g) {
        Box(Modifier.fillMaxSize()) {
            val scene = callSceneOf(calls, ended)
            val main = scene.mainCall
            CallBackdrop(settings, main?.photoUri, Modifier.glassSource(haze))
            // The scene (with its own snapshot of the calls) IS the target state, keyed by its mode.
            // While a child animates out it keeps composing with the snapshot it last had, never with
            // the next scene's lists: ending the only call during the "active" exit used to hand the
            // exiting ActiveContent an empty list (NoSuchElementException in 2.0.2).
            AnimatedContent(
                scene,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                contentKey = { it.mode },
                label = "mode",
            ) { sc ->
                when (sc) {
                    is CallScene.Incoming -> IncomingContent(sc.call, actions)
                    is CallScene.Account -> AccountPicker(sc.call, actions)
                    is CallScene.Active -> ActiveContent(sc.calls, audio, actions, nowProvider, topInset = if (sc.waiting != null) 150.dp else 0.dp, recording = recording)
                    is CallScene.Ended -> EndedContent(sc.call)
                }
            }
            // Call waiting: second incoming call while another is in progress.
            val waiting = (scene as? CallScene.Active)?.waiting
            if (waiting != null) {
                WaitingCard(waiting, actions, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

/**
 * What the call screen shows. Each scene carries its own snapshot of the calls it needs, so an
 * AnimatedContent child that is still animating out never sees the next scene's (possibly empty)
 * lists. [Active.calls] is never empty.
 */
sealed interface CallScene {
    val mode: String
    val mainCall: CallUi?

    data class Incoming(val call: CallUi) : CallScene {
        override val mode get() = "incoming"
        override val mainCall get() = call
    }
    data class Account(val call: CallUi) : CallScene {
        override val mode get() = "account"
        override val mainCall get() = call
    }
    /** [calls]: the non-ringing live calls (never empty); [waiting]: a second call ringing meanwhile. */
    data class Active(val calls: List<CallUi>, val waiting: CallUi?) : CallScene {
        init { require(calls.isNotEmpty()) }
        override val mode get() = "active"
        override val mainCall get() = waiting ?: calls.firstOrNull()
    }
    data class Ended(val call: CallUi?) : CallScene {
        override val mode get() = "ended"
        override val mainCall get() = call
    }
}

/** Pure mapping of the Telecom call list to the scene to show (unit-tested). */
fun callSceneOf(calls: List<CallUi>, ended: CallUi?): CallScene {
    val live = calls.filter { !it.isEnded }
    val ringing = live.firstOrNull { it.isRinging }
    val others = live.filter { !it.isRinging }
    val picking = live.firstOrNull { it.needsAccount }
    return when {
        live.isEmpty() -> CallScene.Ended(ended ?: calls.lastOrNull { it.isEnded })
        picking != null -> CallScene.Account(picking)
        ringing != null && others.isEmpty() -> CallScene.Incoming(ringing)
        others.isNotEmpty() -> CallScene.Active(others, waiting = ringing)
        else -> CallScene.Active(live, waiting = null)
    }
}

@Composable
internal fun callerTitle(c: CallUi, s: Strings): String =
    c.name ?: if (c.isConference) s.conference else PhoneFormat.format(c.number).ifEmpty { s.privateNumber }

@Composable
private fun CallerHeader(c: CallUi, status: String, avatarSize: Int, statusColor: Color? = null) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            if (c.isRinging || c.isDialing) PulseRings(avatarSize)
            Avatar(if (c.isConference) null else (c.name ?: c.number.ifBlank { null }), c.photoUri, avatarSize.dp)
        }
        Spacer(Modifier.height(18.dp))
        val title = callerTitle(c, s)
        val isNumber = c.name == null && !c.isConference && c.number.isNotBlank()
        CompositionLocalProvider(LocalLayoutDirection provides if (isNumber) LayoutDirection.Ltr else LocalLayoutDirection.current) {
            Text(
                title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 40.sp), color = g.text,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        val info = LocalSettings.current.showCallerInfo
        if (info && c.name != null && c.number.isNotBlank()) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(PhoneFormat.format(c.number), style = MaterialTheme.typography.titleMedium, color = g.textDim, maxLines = 1)
            }
        }
        if (c.isConference && c.participants > 0) {
            Text(s.digits("${c.participants}") + " ×", style = MaterialTheme.typography.titleSmall, color = g.textDim)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.glass(RoundedCornerShape(50), blur = false).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (info && c.accountLabel != null) {
                Icon(Icons.Rounded.SimCard, null, tint = g.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(c.accountLabel, style = MaterialTheme.typography.labelLarge, color = g.textDim, maxLines = 1)
                Text("  ·  ", style = MaterialTheme.typography.labelLarge, color = g.textDim)
            }
            Text(status, style = MaterialTheme.typography.labelLarge, color = statusColor ?: g.text, maxLines = 1)
        }
    }
}

@Composable
private fun PulseRings(avatarSize: Int) {
    val g = LocalGlass.current
    if (!LocalAnimate.current) return
    val tr = rememberInfiniteTransition(label = "pulse")
    val p by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p")
    listOf(0f, 0.5f).forEach { off ->
        val f = (p + off) % 1f
        Box(
            Modifier.size(avatarSize.dp).scale(1f + f * 0.7f).alpha(1f - f)
                .border(2.dp, Brush.linearGradient(listOf(g.accent, g.accent2)), CircleShape),
        )
    }
}

@Composable
private fun rememberNow(nowProvider: () -> Long): Long {
    var now by remember { mutableLongStateOf(nowProvider()) }
    if (LocalAnimate.current) {
        LaunchedEffect(Unit) {
            while (true) { now = nowProvider(); delay(500) }
        }
    }
    return now
}

private fun statusOf(c: CallUi, s: Strings, now: Long): String = when {
    c.isHeld -> s.onHold
    c.isRinging -> s.incomingCall
    c.state == android.telecom.Call.STATE_DIALING -> s.dialing
    c.isDialing -> s.connecting
    c.isActive && c.connectTimeMs > 0 -> s.digits(PhoneFormat.formatDuration((now - c.connectTimeMs) / 1000))
    c.isActive -> s.active
    c.isEnded -> s.callEnded
    else -> s.connecting
}

// ------------------------------------------------------------------ active

@Composable
private fun ActiveContent(
    calls: List<CallUi>, audio: AudioUi, actions: InCallActions, nowProvider: () -> Long,
    topInset: androidx.compose.ui.unit.Dp = 0.dp, recording: RecordingUi = RecordingUi(),
) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    // Defensive: never .first() on a list that can be empty (an empty list shows "Call ended").
    val primary = calls.firstOrNull { it.isActive || it.isDialing } ?: calls.firstOrNull()
    if (primary == null) {
        EndedContent(null)
        return
    }
    val now = rememberNow(nowProvider)
    val held = calls.firstOrNull { it !== primary && it.isHeld }
    var showKeypad by remember { mutableStateOf(false) }
    var showRoutes by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var dtmf by remember(primary.key) { mutableStateOf("") }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val small = maxHeight < 640.dp
        val settings = LocalSettings.current
        // ---- control specs: shared by the ColorOS 17 layout and the classic button grids ----
        val audioIcon = when (audio.route) {
            CallAudioState.ROUTE_BLUETOOTH -> Icons.Rounded.Bluetooth
            CallAudioState.ROUTE_WIRED_HEADSET -> Icons.Rounded.Headset
            else -> Icons.AutoMirrored.Rounded.VolumeUp
        }
        val multiRoute = audio.hasBluetooth
        val shape = if (settings.buttonShape == ButtonShape.SQUIRCLE) SquircleShape else CircleShape
        val buttons = settings.callButtons.ifEmpty { SettingsState.DEFAULT_CALL_BUTTONS }
        val thinAudio = when (audio.route) {
            CallAudioState.ROUTE_BLUETOOTH -> Icons.Outlined.Bluetooth
            CallAudioState.ROUTE_WIRED_HEADSET -> Icons.Outlined.Headset
            else -> Icons.AutoMirrored.Outlined.VolumeUp
        }
        val mergeEnabled = canMergeEnabled(primary, calls)
        fun specFor(b: CallButton): CallBtnSpec = when (b) {
            CallButton.MUTE -> CallBtnSpec("mute", Icons.Rounded.MicOff, Icons.Outlined.MicOff, s.mute, selected = audio.muted) { actions.setMuted(!audio.muted) }
            CallButton.KEYPAD -> CallBtnSpec("keypad", Icons.Rounded.Dialpad, Icons.Outlined.Dialpad, if (showKeypad) s.hideKeypad else s.keypad, selected = showKeypad) { showKeypad = !showKeypad }
            CallButton.AUDIO -> CallBtnSpec(
                "audio", audioIcon, thinAudio, if (multiRoute) s.audio else s.speaker,
                selected = audio.route != CallAudioState.ROUTE_EARPIECE,
            ) { if (multiRoute) showRoutes = true else actions.toggleSpeaker() }
            CallButton.HOLD -> CallBtnSpec(
                "hold",
                if (primary.isHeld) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                if (primary.isHeld) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                if (primary.isHeld) s.resume else s.hold,
                selected = primary.isHeld, enabled = primary.canHold || primary.isHeld,
            ) { actions.toggleHold(primary.key) }
            CallButton.ADD_CALL -> CallBtnSpec("add", Icons.Rounded.Add, Icons.Outlined.Add, s.addCall) { actions.addCall() }
            CallButton.MESSAGE -> CallBtnSpec("msg", Icons.Rounded.Sms, Icons.Outlined.Sms, s.message, enabled = primary.number.isNotBlank()) { actions.message(primary.number) }
            CallButton.MERGE -> when {
                (held != null && !mergeEnabled) || primary.canSwapConference ->
                    CallBtnSpec("merge", Icons.Rounded.SwapCalls, Icons.Outlined.SwapCalls, s.swap) { actions.swap() }
                else -> CallBtnSpec(
                    "merge",
                    if (primary.isConference) Icons.Rounded.Groups else Icons.AutoMirrored.Rounded.CallMerge,
                    if (primary.isConference) Icons.Outlined.Groups else Icons.AutoMirrored.Outlined.CallMerge,
                    s.merge, enabled = mergeEnabled,
                ) { actions.merge() }
            }
        }
        val baseSpecs = buttons.map(::specFor)
        // 1.3.4: Record button (only with Settings > Calls > Call recording), same look as the others.
        val specs = if (settings.recordCalls || recording.active) {
            baseSpecs + CallBtnSpec(
                "rec", Icons.Rounded.FiberManualRecord, Icons.Outlined.FiberManualRecord,
                if (recording.active) s.stopRecording else s.record,
                selected = recording.active,
                enabled = recording.active || calls.any { it.isActive },
            ) { actions.toggleRecording(primary) }
        } else baseSpecs
        if (settings.inCallStyle == InCallButtonStyle.COLOROS) {
            // ColorOS 17: dedicated in-call layout (one-dialer reference): round glass controls with
            // labels, fixed bottom row with the red End pill, keypad over the header area.
            ColorosActiveLayout(
                primary = primary, status = statusOf(primary, s, now), held = held, topInset = topInset, small = small,
                audioSpec = specFor(CallButton.AUDIO), keypadSpec = specFor(CallButton.KEYPAD),
                actionSpecs = specs.filter { it.key != "audio" && it.key != "keypad" },
                keypadOpen = showKeypad, dtmf = dtmf,
                onDtmf = { c -> dtmf += c; actions.dtmf(primary.key, c) },
                endLabel = s.endCall, onEnd = { actions.hangup(primary.key) },
                recording = recording, onSwap = { actions.swap() },
            )
        } else {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(if (small) 8.dp else 24.dp))
                Spacer(Modifier.height(topInset))
                if (held != null) {
                    Row(
                        Modifier.widthIn(max = 480.dp).fillMaxWidth().glass(RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button) { actions.swap() }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(held.name ?: held.number, held.photoUri, 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(callerTitle(held, s), style = MaterialTheme.typography.titleSmall, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.onHold, style = MaterialTheme.typography.bodySmall, color = g.textDim)
                        }
                        Icon(Icons.Rounded.SwapCalls, s.swap, tint = g.accent)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedContent(showKeypad, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "kp") { kp ->
                        if (kp) {
                            DtmfPad(dtmf, small) { c -> dtmf += c; actions.dtmf(primary.key, c) }
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CallerHeader(primary, statusOf(primary, s, now), if (small || topInset > 0.dp) 96 else 128)
                            }
                        }
                    }
                }
                if (showKeypad) {
                    Text(callerTitle(primary, s) + " · " + statusOf(primary, s, now), style = MaterialTheme.typography.bodyMedium, color = g.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                }
                if (recording.active) {
                    RecordingPill(recording, Modifier.padding(bottom = if (small) 10.dp else 16.dp))
                }
                if (settings.inCallStyle == InCallButtonStyle.IOS27) {
                    // iOS 27: two rows of three discs like the reference - End sits in the middle of
                    // the second row, inside the grid, at the same diameter as the glass controls.
                    Ios27CallGrid(specs, small, s.endLabel, { actions.hangup(primary.key) }, onMore = { showMore = true })
                    Spacer(Modifier.height(if (small) 6.dp else 12.dp))
                } else {
                    // Buttons sit directly on the call background (no container panel) in the chosen look.
                    CallButtonGrid(settings.inCallStyle, specs, small, shape = shape)
                    Spacer(Modifier.height(if (small) 18.dp else 30.dp))
                    EndCallButton(settings.inCallStyle, small, s.endCall, { actions.hangup(primary.key) }, shortLabel = s.endLabel)
                    Spacer(Modifier.height(if (small) 12.dp else 24.dp))
                }
            }
        }
        // v4: the iOS 27 "More" overflow sheet is a sibling of the content column inside the
        // screen box (like the route sheet), NEVER a child of the button grid: a fillMaxSize
        // sheet inside the grid's Column became an unweighted full-height child of the screen
        // column, so the weight(1f) caller header collapsed and the grid jumped to the top.
        if (settings.inCallStyle == InCallButtonStyle.IOS27 && specs.size >= 6) {
            Ios27OverflowSheet(specs.drop(4), showMore, { showMore = false })
        }
    }
    GlassSheet(showRoutes, { showRoutes = false }) {
        Text(s.audioRoute, style = MaterialTheme.typography.titleLarge, color = g.text, modifier = Modifier.padding(8.dp))
        RouteRow(Icons.Rounded.PhoneInTalk, s.earpiece, audio.route == CallAudioState.ROUTE_EARPIECE, audio.supportedRoutes and CallAudioState.ROUTE_EARPIECE != 0) {
            actions.setRoute(CallAudioState.ROUTE_EARPIECE); showRoutes = false
        }
        RouteRow(Icons.Rounded.Headset, s.wiredHeadset, audio.route == CallAudioState.ROUTE_WIRED_HEADSET, audio.hasWired) {
            actions.setRoute(CallAudioState.ROUTE_WIRED_HEADSET); showRoutes = false
        }
        RouteRow(Icons.AutoMirrored.Rounded.VolumeUp, s.speaker, audio.speakerOn, true) {
            actions.setRoute(CallAudioState.ROUTE_SPEAKER); showRoutes = false
        }
        RouteRow(Icons.Rounded.Bluetooth, audio.bluetoothName ?: s.bluetooth, audio.route == CallAudioState.ROUTE_BLUETOOTH, audio.hasBluetooth) {
            actions.setRoute(CallAudioState.ROUTE_BLUETOOTH); showRoutes = false
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** 1.3.4: red dot + elapsed recording time (paused while the call is on hold). */
@Composable
internal fun RecordingPill(rec: RecordingUi, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(rec.startedAt, rec.paused) {
        while (true) { now = android.os.SystemClock.elapsedRealtime(); delay(500) }
    }
    val blink = if (LocalAnimate.current && !rec.paused) {
        val tr = rememberInfiniteTransition(label = "rec")
        tr.animateFloat(1f, 0.25f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse), label = "recDot").value
    } else 1f
    val time = s.digits(PhoneFormat.formatDuration(rec.elapsedMs(now) / 1000))
    Row(
        modifier.glass(RoundedCornerShape(50), blur = false).padding(horizontal = 14.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).alpha(if (rec.paused) 0.5f else blink).clip(CircleShape).background(RecRed))
        Spacer(Modifier.width(8.dp))
        Text(
            (if (rec.paused) s.recordingPaused else s.recordingNow) + "  " + time,
            style = MaterialTheme.typography.labelLarge, color = g.text, maxLines = 1,
        )
    }
}

private val RecRed = Color(0xFFFF3B30)

private fun canMergeEnabled(primary: CallUi, calls: List<CallUi>) =
    primary.canMergeConference || primary.hasConferenceable || (calls.size > 1 && calls.any { it.canMergeConference })

@Composable
private fun RouteRow(icon: ImageVector, label: String, selected: Boolean, available: Boolean, onClick: () -> Unit) {
    if (!available) return
    val g = LocalGlass.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) g.accent else g.text)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = if (selected) g.accent else g.text, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, null, tint = g.accent)
    }
}

@Composable
private fun DtmfPad(typed: String, small: Boolean, onKey: (Char) -> Unit) {
    val g = LocalGlass.current
    val size = if (small) 56.dp else 66.dp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                typed.takeLast(18), style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp), color = g.text,
                maxLines = 1, modifier = Modifier.height(48.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(if (small) 8.dp else 12.dp)) {
                listOf("123", "456", "789", "*0#").forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(if (small) 18.dp else 24.dp)) {
                        row.forEach { k ->
                            GlassCircleButton(onClick = { onKey(k) }, size = size, contentDescription = k.toString()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(k.toString(), color = g.text, style = MaterialTheme.typography.titleLarge.copy(fontSize = (size.value * 0.38f).sp, lineHeight = (size.value * 0.44f).sp))
                                    val l = T9.lettersFor(k, false)
                                    if (l.isNotEmpty() && k != '0') Text(l, color = g.textDim, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ incoming

@Composable
private fun IncomingContent(c: CallUi, actions: InCallActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    var showReplies by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val small = maxHeight < 640.dp
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(if (small) 24.dp else 56.dp))
            val avatar = when {
                small -> 104
                LocalSettings.current.answerStyle == com.neondialer.app.data.AnswerStyle.COLOROS -> 168
                else -> 136
            }
            CallerHeader(c, s.incomingCall, avatar, statusColor = g.accent)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.glass(RoundedCornerShape(50)).clickable(role = Role.Button) { showReplies = true }.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Sms, null, tint = g.text, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.replySms, style = MaterialTheme.typography.labelLarge, color = g.text)
            }
            Spacer(Modifier.height(if (small) 16.dp else 28.dp))
            AnswerControl(
                LocalSettings.current.answerStyle,
                onAnswer = { actions.answer(c.key) },
                onDecline = { actions.decline(c.key) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(if (small) 16.dp else 32.dp))
        }
    }
    QuickReplySheet(showReplies, onDismiss = { showReplies = false }) { text ->
        showReplies = false
        actions.decline(c.key, text)
    }
}

@Composable
fun QuickReplySheet(visible: Boolean, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    var custom by remember { mutableStateOf("") }
    GlassSheet(visible, onDismiss) {
        Text(s.replySms, style = MaterialTheme.typography.titleLarge, color = g.text, modifier = Modifier.padding(8.dp))
        s.quickReplies.forEach { r ->
            Text(
                r, style = MaterialTheme.typography.bodyLarge, color = g.text,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).glass(RoundedCornerShape(18.dp), blur = false)
                    .clickable { onSend(r) }.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).glass(RoundedCornerShape(18.dp), blur = false).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (custom.isEmpty()) Text(s.customReply, style = MaterialTheme.typography.bodyLarge, color = g.textDim)
                BasicTextField(
                    custom, { custom = it }, textStyle = MaterialTheme.typography.bodyLarge.copy(color = g.text),
                    cursorBrush = SolidColor(g.accent), modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                s.send, color = if (custom.isNotBlank()) g.accent else g.textDim, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(enabled = custom.isNotBlank()) { onSend(custom.trim()) }.padding(12.dp),
            )
        }
    }
}

@Composable
private fun WaitingCard(c: CallUi, actions: InCallActions, modifier: Modifier) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    AnimatedVisibility(true, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut(), modifier = modifier) {
        Column(
            Modifier.statusBarsPadding().padding(12.dp).widthIn(max = 520.dp).fillMaxWidth()
                .glass(RoundedCornerShape(28.dp), strong = true).padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(c.name ?: c.number, c.photoUri, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(callerTitle(c, s), style = MaterialTheme.typography.titleMedium, color = g.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.incomingCall, style = MaterialTheme.typography.bodySmall, color = g.accent)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WaitBtn(s.decline, g.red, Modifier.weight(1f)) { actions.decline(c.key) }
                WaitBtn(s.holdAndAnswer, g.green, Modifier.weight(1.3f)) { actions.answer(c.key) }
                WaitBtn(s.endAndAnswer, g.accent2, Modifier.weight(1.3f)) { actions.endAndAnswer(c.key) }
            }
        }
    }
}

@Composable
private fun WaitBtn(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.9f)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
    }
}

// ------------------------------------------------------------------ other states

@Composable
private fun AccountPicker(c: CallUi, actions: InCallActions) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        CallerHeader(c, s.chooseSim, 96)
        Spacer(Modifier.height(24.dp))
        if (c.suggestedAccounts.isNotEmpty()) Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().glass(RoundedCornerShape(28.dp)).padding(8.dp)) {
            c.suggestedAccounts.forEachIndexed { i, h ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { actions.selectAccount(c.key, h) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.SimCard, null, tint = if (i == 0) g.accent else g.accent2)
                    Spacer(Modifier.width(14.dp))
                    Text(actions.accountLabel(h), style = MaterialTheme.typography.titleMedium, color = g.text)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        EndCallButton(LocalSettings.current.inCallStyle, true, s.endCall, { actions.hangup(c.key) }, shortLabel = s.endLabel)
    }
}

@Composable
private fun EndedContent(c: CallUi?) {
    val s = LocalStrings.current
    val g = LocalGlass.current
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (c != null) {
            CallerHeader(c, c.disconnectLabel?.takeIf { it.isNotBlank() } ?: s.callEnded, 112, statusColor = g.red)
        } else {
            Text(s.callEnded, style = MaterialTheme.typography.headlineSmall, color = g.text)
        }
    }
}
