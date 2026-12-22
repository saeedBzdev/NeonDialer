package com.neondialer.app.ui.main

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.neondialer.app.i18n.LocalStrings
import com.neondialer.app.recording.RecordingMatch
import com.neondialer.app.recording.RecordingRef
import com.neondialer.app.ui.theme.LocalGlass
import kotlinx.coroutines.delay

/**
 * 1.3.5: small recording mark for a call row (Recents, call history). Tapping it opens the inline
 * player under the row; tapping again closes it.
 */
@Composable
fun RecordingBadge(open: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    Box(
        modifier.size(34.dp).clip(CircleShape)
            .background(if (open) g.accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(role = Role.Button, onClickLabel = s.playRecording, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.GraphicEq, s.callRecording, tint = g.accent, modifier = Modifier.size(19.dp))
    }
}

/**
 * 1.3.5: inline player for one call recording (like the history player of Samsung's dialer):
 * play / pause, a seek bar, elapsed and total time. The MediaPlayer is created on the first Play
 * (prepared asynchronously), paused when the screen goes to the background and released when the
 * player leaves the screen (row collapsed, sheet closed, list scrolled away). A missing or
 * unreadable file shows a short message instead of crashing; [onMissing] lets the host refresh.
 * 1.4.0: [onDelete] adds a small delete button that asks its host to confirm and drop this one file
 * (the call's other recordings stay).
 */
@Composable
fun RecordingPlayer(
    rec: RecordingRef, onMissing: (String) -> Unit, modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val g = LocalGlass.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val holder = remember(rec.uri) { PlayerHolder() }
    var playing by remember(rec.uri) { mutableStateOf(false) }
    var position by remember(rec.uri) { mutableLongStateOf(0L) }
    var duration by remember(rec.uri) { mutableLongStateOf(rec.durationMs) }
    var error by remember(rec.uri) { mutableStateOf<String?>(null) }
    var dragging by remember(rec.uri) { mutableStateOf(false) }
    var dragValue by remember(rec.uri) { mutableFloatStateOf(0f) }

    DisposableEffect(rec.uri) {
        onDispose { holder.release() }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, rec.uri) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) { holder.pause(); playing = false }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(playing, rec.uri) {
        while (playing) {
            if (!dragging) position = holder.position()
            delay(200)
        }
    }

    fun fail(missing: Boolean) {
        playing = false
        holder.release()
        error = if (missing) s.recordingMissing else s.recordingPlayFailed
        if (missing) onMissing(rec.uri)
    }

    fun toggle() {
        if (error != null) return
        if (playing) { holder.pause(); playing = false; return }
        holder.play(
            context, rec.uri,
            onReady = { d -> if (d > 0) duration = d; playing = true },
            onDone = { playing = false; position = 0L },
            onError = { missing -> fail(missing) },
        )
    }

    Column(
        modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (g.dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.04f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        val err = error
        if (err != null) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, tint = g.red, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(err, style = MaterialTheme.typography.bodySmall, color = g.textDim)
            }
            return@Column
        }
        // Media controls keep their left-to-right order in RTL languages too.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) s.pauseRecording else s.playRecording) { toggle() }
                Spacer(Modifier.width(6.dp))
                val total = duration.coerceAtLeast(1L)
                Slider(
                    value = if (dragging) dragValue else (position.toFloat() / total).coerceIn(0f, 1f),
                    onValueChange = { v -> dragging = true; dragValue = v },
                    onValueChangeFinished = {
                        val target = (dragValue * total).toLong()
                        // Not prepared yet (never played): remembered and applied when playback starts.
                        if (!holder.seekTo(target)) holder.pendingSeek = target
                        position = target.coerceAtMost(total)
                        dragging = false
                    },
                    modifier = Modifier.weight(1f).height(32.dp),
                    colors = SliderDefaults.colors(thumbColor = g.accent, activeTrackColor = g.accent, inactiveTrackColor = g.text.copy(alpha = 0.14f)),
                )
            }
            Row(Modifier.fillMaxWidth().padding(start = 46.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val shown = if (dragging) (dragValue * duration).toLong() else position
                Text(s.digits(RecordingMatch.clock(shown)), style = MaterialTheme.typography.labelSmall, color = g.textDim, modifier = Modifier.weight(1f))
                Text(if (duration > 0) s.digits(RecordingMatch.clock(duration)) else "--:--", style = MaterialTheme.typography.labelSmall, color = g.textDim)
                if (onDelete != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(30.dp).clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = s.deleteRecording, onClick = onDelete),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.DeleteOutline, s.deleteRecording, tint = g.red, modifier = Modifier.size(17.dp)) }
                }
            }
        }
    }
}

@Composable
private fun PlayButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val g = LocalGlass.current
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(g.accent).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = com.neondialer.app.ui.theme.onTint(g.accent), modifier = Modifier.size(22.dp))
    }
}

/** Owns at most one MediaPlayer; every call is guarded (a broken file must never crash the list). */
private class PlayerHolder {
    private var mp: MediaPlayer? = null
    private var prepared = false
    var pendingSeek: Long = -1L

    fun position(): Long = runCatching { if (prepared) mp?.currentPosition?.toLong() ?: 0L else 0L }.getOrDefault(0L)

    fun seekTo(ms: Long): Boolean {
        val p = mp ?: return false
        if (!prepared) return false
        return runCatching { p.seekTo(ms.toInt()); pendingSeek = -1L; true }.getOrDefault(false)
    }

    fun pause() {
        runCatching { if (prepared && mp?.isPlaying == true) mp?.pause() }
    }

    fun play(context: Context, uri: String, onReady: (Long) -> Unit, onDone: () -> Unit, onError: (missing: Boolean) -> Unit) {
        val existing = mp
        if (existing != null && prepared) {
            val ok = runCatching { existing.start(); true }.getOrDefault(false)
            if (ok) onReady(runCatching { existing.duration.toLong() }.getOrDefault(0L)) else onError(false)
            return
        }
        if (existing != null) return // still preparing
        val missing = !com.neondialer.app.recording.RecordingLibrary.exists(context, uri)
        if (missing) { onError(true); return }
        val p = MediaPlayer()
        mp = p
        prepared = false
        val ok = runCatching {
            p.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build(),
            )
            if (uri.startsWith("content://")) p.setDataSource(context.applicationContext, uri.toUri()) else p.setDataSource(uri)
            p.setOnPreparedListener { pl ->
                prepared = true
                if (pendingSeek > 0) runCatching { pl.seekTo(pendingSeek.toInt()) }
                pendingSeek = -1L
                val started = runCatching { pl.start(); true }.getOrDefault(false)
                if (started) onReady(runCatching { pl.duration.toLong() }.getOrDefault(0L)) else onError(false)
            }
            p.setOnCompletionListener { pl -> runCatching { pl.seekTo(0) }; onDone() }
            p.setOnErrorListener { _, _, _ -> release(); onError(false); true }
            p.prepareAsync()
            true
        }.getOrDefault(false)
        if (!ok) { release(); onError(false) }
    }

    fun release() {
        val p = mp ?: return
        val wasPrepared = prepared
        mp = null
        prepared = false
        runCatching { p.setOnPreparedListener(null); p.setOnCompletionListener(null); p.setOnErrorListener(null) }
        if (wasPrepared) runCatching { p.stop() }
        runCatching { p.reset() }
        runCatching { p.release() }
    }
}
