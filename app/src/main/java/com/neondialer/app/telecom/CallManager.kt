package com.neondialer.app.telecom

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.ContactsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** UI-facing snapshot of one top-level call (a conference counts as one). */
data class CallUi(
    val key: Int,
    val state: Int,
    val number: String,
    val name: String?,
    val photoUri: String?,
    val connectTimeMs: Long,
    val isConference: Boolean,
    val participants: Int,
    val canHold: Boolean,
    val canMute: Boolean,
    val canMergeConference: Boolean,
    val canSwapConference: Boolean,
    val hasConferenceable: Boolean,
    val isIncoming: Boolean,
    val accountLabel: String?,
    val suggestedAccounts: List<PhoneAccountHandle>,
    val disconnectLabel: String?,
) {
    val isRinging get() = state == Call.STATE_RINGING || state == STATE_SIMULATED_RINGING
    val isActive get() = state == Call.STATE_ACTIVE
    val isHeld get() = state == Call.STATE_HOLDING
    val isDialing get() = state == Call.STATE_DIALING || state == Call.STATE_CONNECTING || state == Call.STATE_NEW || state == STATE_PULLING
    val isEnded get() = state == Call.STATE_DISCONNECTED || state == Call.STATE_DISCONNECTING
    val needsAccount get() = state == Call.STATE_SELECT_PHONE_ACCOUNT

    companion object {
        const val STATE_PULLING = 11
        const val STATE_SIMULATED_RINGING = 13
    }
}

data class AudioUi(
    val muted: Boolean = false,
    val route: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedRoutes: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
    val bluetoothName: String? = null,
) {
    val speakerOn get() = route == CallAudioState.ROUTE_SPEAKER
    val hasBluetooth get() = supportedRoutes and CallAudioState.ROUTE_BLUETOOTH != 0
    val hasWired get() = supportedRoutes and CallAudioState.ROUTE_WIRED_HEADSET != 0
}

/**
 * Process-wide holder of the Telecom calls handed to [NeonInCallService]. All mutation of
 * [Call] objects goes through here so the UI and notification actions stay consistent.
 */
@SuppressLint("StaticFieldLeak")
object CallManager {

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val rawCalls = ArrayList<Call>()
    private val lookups = ConcurrentHashMap<String, ContactsRepository.Lookup>()
    private val lookupMisses = ConcurrentHashMap.newKeySet<String>()

    private val _calls = MutableStateFlow<List<CallUi>>(emptyList())
    val calls: StateFlow<List<CallUi>> = _calls.asStateFlow()

    private val _audio = MutableStateFlow(AudioUi())
    val audio: StateFlow<AudioUi> = _audio.asStateFlow()

    /** Last ended call shown briefly as "call ended" on the in-call screen. */
    private val _lastEnded = MutableStateFlow<CallUi?>(null)
    val lastEnded: StateFlow<CallUi?> = _lastEnded.asStateFlow()

    var service: NeonInCallService? = null
        internal set
    private var appContext: Context? = null
    private var proximityLock: PowerManager.WakeLock? = null

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish()
        override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
        override fun onChildrenChanged(call: Call, children: MutableList<Call>) = publish()
        override fun onParentChanged(call: Call, parent: Call?) = publish()
        override fun onConferenceableCallsChanged(call: Call, conferenceableCalls: MutableList<Call>) = publish()
        override fun onCallDestroyed(call: Call) = publish()
    }

    fun attach(context: Context) {
        appContext = context.applicationContext
    }

    internal fun onCallAdded(call: Call) {
        if (rawCalls.none { it === call }) rawCalls += call
        call.registerCallback(callback)
        publish()
    }

    internal fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        snapshot(call)?.let { if (call.parent == null) _lastEnded.value = it.copy(state = Call.STATE_DISCONNECTED) }
        rawCalls.removeAll { it === call }
        publish()
    }

    internal fun onAudioStateChanged(state: CallAudioState?) {
        if (state == null) return
        val bt = state.activeBluetoothDevice
        @SuppressLint("MissingPermission")
        val btName = runCatching { bt?.name }.getOrNull()
        _audio.value = AudioUi(state.isMuted, state.route, state.supportedRouteMask, btName)
        updateProximity()
    }

    private fun topLevel(): List<Call> = rawCalls.filter { it.parent == null }

    internal fun stateOf(call: Call): Int =
        if (Build.VERSION.SDK_INT >= 31) call.details.state else @Suppress("DEPRECATION") call.state

    private fun numberOf(call: Call): String =
        call.details?.handle?.schemeSpecificPart.orEmpty()

    private fun snapshot(call: Call): CallUi? {
        val d = call.details ?: return null
        val number = numberOf(call)
        val isConf = d.hasProperty(Call.Details.PROPERTY_CONFERENCE)
        val lookup = if (number.isNotEmpty()) lookups[number] else null
        if (number.isNotEmpty() && lookup == null && !lookupMisses.contains(number)) requestLookup(number)
        val ctx = appContext
        val label = runCatching {
            val h = d.accountHandle
            if (h != null && ctx != null) {
                val tm = ctx.getSystemService(TelecomManager::class.java)
                @SuppressLint("MissingPermission")
                val count = tm.callCapablePhoneAccounts.size
                if (count > 1) tm.getPhoneAccount(h)?.label?.toString() else null
            } else null
        }.getOrNull()
        val suggested: List<PhoneAccountHandle> = if (stateOf(call) == Call.STATE_SELECT_PHONE_ACCOUNT && ctx != null) {
            runCatching {
                @SuppressLint("MissingPermission")
                val l = ctx.getSystemService(TelecomManager::class.java).callCapablePhoneAccounts
                l
            }.getOrDefault(emptyList())
        } else emptyList()
        return CallUi(
            key = System.identityHashCode(call),
            state = stateOf(call),
            number = number,
            name = if (isConf) null else (lookup?.name ?: d.callerDisplayName?.takeIf { it.isNotBlank() }),
            photoUri = lookup?.photoUri,
            connectTimeMs = d.connectTimeMillis,
            isConference = isConf,
            participants = call.children.size,
            canHold = d.can(Call.Details.CAPABILITY_HOLD),
            canMute = d.can(Call.Details.CAPABILITY_MUTE),
            canMergeConference = d.can(Call.Details.CAPABILITY_MERGE_CONFERENCE),
            canSwapConference = d.can(Call.Details.CAPABILITY_SWAP_CONFERENCE),
            hasConferenceable = call.conferenceableCalls.isNotEmpty(),
            isIncoming = d.callDirection == Call.Details.DIRECTION_INCOMING,
            accountLabel = label,
            suggestedAccounts = suggested,
            disconnectLabel = d.disconnectCause?.label?.toString(),
        )
    }

    private fun requestLookup(number: String) {
        val ctx = appContext ?: return
        io.execute {
            val r = ContactsRepository.lookup(ctx, number)
            if (r != null) lookups[number] = r else lookupMisses += number
            main.post { publish() }
        }
    }

    /** Re-evaluates the call notification (e.g. the incoming screen became visible / hidden). */
    fun refreshNotification() {
        service?.let { CallNotifier.update(it, _calls.value) }
    }

    fun publish() {
        val list = topLevel().mapNotNull { snapshot(it) }
            .sortedWith(compareBy<CallUi>({ !it.isRinging }, { !(it.isActive || it.isDialing) }))
        _calls.value = list
        if (list.any { !it.isEnded }) _lastEnded.value = null
        service?.let { CallNotifier.update(it, list) }
        updateProximity()
        updateFlash(list)
    }

    private fun find(key: Int): Call? = rawCalls.firstOrNull { System.identityHashCode(it) == key }

    private fun firstRinging(): Call? = topLevel().firstOrNull {
        val s = stateOf(it); s == Call.STATE_RINGING || s == CallUi.STATE_SIMULATED_RINGING
    }

    // ---- actions ----

    private fun updateFlash(list: List<CallUi>) {
        val ctx = appContext ?: return
        val ringing = list.any { it.isRinging }
        if (ringing && AppSettings.get(ctx).state.value.flashAlert) FlashAlert.start(ctx) else FlashAlert.stop()
    }

    fun answer(key: Int? = null) {
        FlashAlert.stop()
        val c = key?.let(::find) ?: firstRinging() ?: return
        c.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    /** Call waiting: end the current active call, then answer the ringing one. */
    fun endAndAnswer(key: Int) {
        val ringing = find(key) ?: return
        topLevel().filter { it !== ringing && stateOf(it) == Call.STATE_ACTIVE }.forEach { it.disconnect() }
        main.postDelayed({ ringing.answer(VideoProfile.STATE_AUDIO_ONLY) }, 300)
    }

    fun decline(key: Int? = null, smsText: String? = null) {
        FlashAlert.stop()
        val c = key?.let(::find) ?: firstRinging() ?: return
        if (smsText != null && c.details.can(Call.Details.CAPABILITY_RESPOND_VIA_TEXT)) c.reject(true, smsText)
        else c.reject(false, null)
    }

    fun hangup(key: Int? = null) {
        val c = key?.let(::find) ?: topLevel().firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
            ?: topLevel().firstOrNull() ?: return
        if (stateOf(c) == Call.STATE_RINGING) c.reject(false, null) else c.disconnect()
    }

    fun toggleHold(key: Int) {
        val c = find(key) ?: return
        if (stateOf(c) == Call.STATE_HOLDING) c.unhold() else c.hold()
    }

    fun setMuted(m: Boolean) { service?.setMuted(m) }

    fun setRoute(route: Int) {
        val s = service ?: return
        if (route == CallAudioState.ROUTE_BLUETOOTH) {
            val dev = s.callAudioState?.supportedBluetoothDevices?.firstOrNull()
            if (dev != null) { s.requestBluetoothAudio(dev); return }
        }
        @Suppress("DEPRECATION") s.setAudioRoute(route)
    }

    fun toggleSpeaker() {
        val a = _audio.value
        setRoute(
            if (a.speakerOn) {
                when {
                    a.hasBluetooth -> CallAudioState.ROUTE_BLUETOOTH
                    a.hasWired -> CallAudioState.ROUTE_WIRED_HEADSET
                    else -> CallAudioState.ROUTE_EARPIECE
                }
            } else CallAudioState.ROUTE_SPEAKER,
        )
    }

    fun merge() {
        val active = topLevel().firstOrNull { stateOf(it) == Call.STATE_ACTIVE } ?: return
        when {
            active.details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) -> active.mergeConference()
            active.conferenceableCalls.isNotEmpty() -> active.conferenceableCalls.firstOrNull()?.let { active.conference(it) }
        }
    }

    fun swap() {
        val active = topLevel().firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
        if (active != null && active.details.can(Call.Details.CAPABILITY_SWAP_CONFERENCE)) {
            active.swapConference(); return
        }
        topLevel().firstOrNull { stateOf(it) == Call.STATE_HOLDING }?.unhold()
    }

    fun playDtmf(key: Int?, c: Char) {
        val call = key?.let(::find) ?: topLevel().firstOrNull { stateOf(it) == Call.STATE_ACTIVE } ?: return
        call.playDtmfTone(c)
        main.postDelayed({ call.stopDtmfTone() }, 150)
    }

    fun selectAccount(key: Int, handle: PhoneAccountHandle) {
        find(key)?.phoneAccountSelected(handle, false)
    }

    fun clearEnded() { _lastEnded.value = null }

    // ---- proximity ----

    private fun updateProximity() {
        val ctx = appContext ?: return
        val list = _calls.value
        val a = _audio.value
        val earpiece = a.route == CallAudioState.ROUTE_EARPIECE || a.route == CallAudioState.ROUTE_WIRED_HEADSET
        val want = earpiece && list.any { it.isActive || it.isDialing } && list.none { it.isRinging }
        val pm = ctx.getSystemService(PowerManager::class.java) ?: return
        if (want) {
            if (proximityLock == null && pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                proximityLock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "neondialer:proximity")
            }
            proximityLock?.let { if (!it.isHeld) it.acquire(3 * 60 * 60 * 1000L) }
        } else {
            proximityLock?.let { if (it.isHeld) it.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY) }
        }
    }
}
