package com.neondialer.app.ui.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.neondialer.app.data.AppIcon
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.Contact
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Tab
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.PhoneFormat

/** One selectable SIM / calling account. [handle] is an android.telecom.PhoneAccountHandle. */
data class SimOption(val label: String, val detail: String?, val color: Int, val handle: Any?)

data class SimPick(val number: String, val options: List<SimOption>)

/** All state of the main (tabs) screen. Pure Compose state so previews can build it directly. */
class DialerState {
    var tab by mutableStateOf(Tab.KEYPAD)
    var number by mutableStateOf("")
    var contacts by mutableStateOf<List<Contact>>(emptyList())
    var calls by mutableStateOf<List<CallEntry>>(emptyList())
    var blocked by mutableStateOf<List<String>>(emptyList())
    var isDefault by mutableStateOf(false)
    var hasContactsPermission by mutableStateOf(false)
    var hasCallLogPermission by mutableStateOf(false)
    /** Navigation stack of the main activity (HOME = tabs). */
    var stack by mutableStateOf(listOf(Route.HOME))
    var searchOpen by mutableStateOf(false)
    var detailsGroup by mutableStateOf<CallGroup?>(null)
    /** 1.3.0 "View full history": the entry it was opened from, every call of its number, SIM labels (dual-SIM only). */
    var historyGroup by mutableStateOf<CallGroup?>(null)
    var historyCalls by mutableStateOf<List<com.neondialer.app.logic.CallEntry>>(emptyList())
    var historySims by mutableStateOf<Map<String, String>>(emptyMap())
    var detailsContact by mutableStateOf<Contact?>(null)
    /** Contact waiting for the "Delete contact?" confirmation. */
    var confirmDeleteContact by mutableStateOf<Contact?>(null)
    var simPick by mutableStateOf<SimPick?>(null)
    var message by mutableStateOf<String?>(null)
    var nowMs by mutableLongStateOf(System.currentTimeMillis())
    var missedOnly by mutableStateOf(false)
    /** 1.5.0: the Recents "Unknown" filter chip (only unknown / private numbers). */
    var unknownOnly by mutableStateOf(false)
    /** 1.5.0: the keypad digit ('2'..'9') waiting for its speed-dial contact, null = closed. */
    var speedDialPick by mutableStateOf<Char?>(null)
    var contactQuery by mutableStateOf("")
    /** 1.1.0: Recents search (name / number). */
    var recentsQuery by mutableStateOf("")
    var recentsSearchOpen by mutableStateOf(false)
    var addCallMode by mutableStateOf(false)
    /** 1.3.0: the system default-phone-app request did not appear (EMUI / ColorOS): manual steps dialog. */
    var defaultHint by mutableStateOf(false)
    /** 1.3.0: one-time battery / auto-launch tip (phones that stop background apps). */
    var backgroundTip by mutableStateOf(false)
    /** 1.3.0: Settings shows the "Background & auto-launch" row (Huawei, Realme and similar phones only). */
    var showBackgroundRow by mutableStateOf(false)
    /** 1.3.5: saved call recordings (index + 1.3.4 files found by name), linked to calls with RecordingMatch. */
    var recordings by mutableStateOf<List<com.neondialer.app.recording.RecordingRef>>(emptyList())
    /** 1.3.5: the row whose inline recording player is open ("r:<group key>" in Recents, "h:<call id>" in the history). */
    var openPlayer by mutableStateOf<String?>(null)
    /** 1.4.0: the recording whose file is waiting for the "Delete recording?" confirmation. */
    var confirmDeleteRecording by mutableStateOf<com.neondialer.app.recording.RecordingRef?>(null)
    /** 1.3.5: call id -> its recordings, matched once per call-log / recordings load (off the main thread). */
    var recordingsByCall by mutableStateOf<Map<Long, List<com.neondialer.app.recording.RecordingRef>>>(emptyMap())
    /**
     * 1.3.5: profile actions (video-call choices, WhatsApp) per [com.neondialer.app.logic.AppCalls.targetKey],
     * read lazily when a profile opens and kept until [appTargetsGen] changes (resume / contacts reload).
     */
    var appTargets by mutableStateOf<Map<String, com.neondialer.app.logic.AppTargets>>(emptyMap())
    var appTargetsGen by mutableIntStateOf(0)
    /** 1.3.5: the "Video call" sheet: the target key it lists, null = closed. Always opens (one option too). */
    var videoSheetKey by mutableStateOf<String?>(null)

    /** Non-snapshot memo for the Recents list (kept across tab switches, which drop `remember`). */
    internal var recentsMemo: Any? = null

    /** 1.2.2: a route already lower in the stack is popped back to (no duplicate pages: each page is keyed by its route). */
    fun push(r: Route) {
        val i = stack.indexOf(r)
        stack = if (i >= 0) stack.take(i + 1) else stack + r
    }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun home() { stack = listOf(Route.HOME) }

    fun isBlocked(number: String) = blocked.any { PhoneFormat.sameNumber(it, number) }

    fun contactFor(number: String): Contact? =
        contacts.firstOrNull { c -> c.phones.any { PhoneFormat.sameNumber(it.number, number) } }
}

/** Everything the screens can ask the host (activity) to do. */
interface DialerActions {
    fun call(number: String) {}
    fun callWith(number: String, option: SimOption) {}
    fun sms(number: String) {}
    fun addContact(number: String) {}
    fun openContact(contact: Contact) {}
    fun editContact(contact: Contact) {}
    fun shareContact(contact: Contact) {}
    /** 1.6.0: shares plain text (the profile's Share button for a number that is not a contact). */
    fun shareText(text: String) {}
    fun deleteContact(contact: Contact) {}
    fun copyCrashLog() {}
    fun hasCrashLog(): Boolean = false
    fun copy(number: String) {}
    fun block(number: String) {}
    fun unblock(number: String) {}
    fun toggleStar(contact: Contact) {}
    fun deleteCalls(ids: List<Long>) {}
    /** 1.3.0: loads every call of the group's number into [DialerState.historyCalls]. */
    fun loadNumberHistory(group: com.neondialer.app.logic.CallGroup) {}
    /** 1.3.0: every call with this number (the group's rows only for a private number). */
    fun deleteNumberHistory(group: com.neondialer.app.logic.CallGroup) { deleteCalls(group.calls.map { it.id }) }
    fun clearLog() {}
    fun requestDefault() {}
    fun openDefaultAppsSettings() {}
    fun openBatterySettings() {}
    fun openAutostartSettings() {}
    /** 1.3.0: opens the system screen that grants what the "Full screen" incoming style is missing. */
    fun openIncomingPermission(what: com.neondialer.app.compat.IncomingPermissions.Missing) {}
    fun incomingPermissionMissing(fullScreen: Boolean): com.neondialer.app.compat.IncomingPermissions.Missing =
        com.neondialer.app.compat.IncomingPermissions.Missing.NONE
    fun requestPermissions() {}
    fun pasteText(): String? = null
    fun keyFeedback(c: Char) {}
    fun openUrl(url: String) {}
    fun openCallSettings() {}
    fun newContact() {}
    fun setLang(l: Lang) {}
    fun setTheme(t: ThemeMode) { updateSettings { setTheme(t) } }
    fun setVibration(v: Boolean) { updateSettings { setKeypadVibration(v) } }
    fun setTone(v: Boolean) { updateSettings { setKeypadTone(v) } }
    /** Changes plain settings (persisted with DataStore). */
    fun updateSettings(block: AppSettings.() -> Unit) {}
    fun setAppIcon(icon: AppIcon) {}
    fun importFont() {}
    fun resetFont() {}
    fun pickWallpaper() {}
    fun hasFlash(): Boolean = true
    fun toast(msg: String) {}
    fun finishOnboarding() {}
    fun markMissedRead() {}
    fun settings(): SettingsState = SettingsState()
    /** 1.3.4 call recording: turning it on asks for the microphone (and storage on Android 7-9). */
    fun setCallRecording(enabled: Boolean) { updateSettings { setRecordCalls(enabled) } }
    fun pickRecordingFolder() {}
    fun resetRecordingFolder() { updateSettings { setRecordingTreeUri(null) } }
    fun recordingFolderLabel(treeUri: String?): String = treeUri ?: "Recordings/Neon Dialer"
    fun recordingHelperEnabled(): Boolean = false
    fun openAccessibilitySettings() {}
    /** 1.3.5: a recording's file is gone: reload the list (drops it from the index). */
    fun recordingMissing(uri: String) {}
    /** 1.4.0: deletes one recording file (after the confirmation in the inline player) and reloads the list. */
    fun deleteRecording(uri: String) {}
    /** 1.3.5: reads a profile's app actions (video-call choices, WhatsApp) into [DialerState.appTargets] (IO thread). */
    fun loadAppTargets(contact: Contact?, number: String?) {}
    /** 1.3.5: "Video call": opens the glass sheet with every option (also one; none -> message in the sheet). */
    fun openVideoCall(contact: Contact, number: String?) {}
    /** 1.3.5: starts one video-call option or the WhatsApp chat. */
    fun startAppCall(option: com.neondialer.app.logic.VideoCallOption) {}
}

object NoopActions : DialerActions
