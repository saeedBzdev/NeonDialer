package com.neondialer.app.screens

import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telecom.Call
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.neondialer.app.data.Contact
import com.neondialer.app.data.PhoneItem
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.Tab
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.AppCalls
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallType
import com.neondialer.app.logic.AppTargets
import com.neondialer.app.logic.VideoCallOption
import com.neondialer.app.recording.RecordingRef
import com.neondialer.app.telecom.AudioUi
import com.neondialer.app.telecom.CallUi
import com.neondialer.app.ui.incall.InCallScreen
import com.neondialer.app.ui.incall.NoopInCallActions
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.MainScreen
import com.neondialer.app.ui.main.NoopActions
import com.neondialer.app.ui.main.Route
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.NeonTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * README screenshots for 1.3.5 (English UI, fictional data) -> /previews-v1.3.5:
 * keypad, in-call, recents with a recording (inline player open), call and display settings,
 * the contact profile with Video call / WhatsApp call, and the video-call app sheet.
 * Run: ./gradlew testDebugUnitTest --tests '*PreviewV135*'
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class PreviewV135 {

    @get:Rule val compose = createComposeRule()

    private val out = File(System.getProperty("user.dir"), "../previews-v1.3.5").canonicalFile.also { it.mkdirs() }
    private val now = 1_764_870_000_000L
    private val h = 3_600_000L

    private fun contact(id: Long, name: String, number: String, starred: Boolean = false) = Contact(
        id = id, lookupKey = "lk$id", name = name, starred = starred, photoUri = null,
        phones = listOf(PhoneItem(number, Phone.TYPE_MOBILE, null)),
    )

    private val contacts = listOf(
        contact(1, "Alex Morgan", "+1 555 0101", starred = true),
        contact(2, "Bella Chen", "+1 555 0102", starred = true),
        contact(3, "Chris Walker", "+1 555 0103"),
        contact(4, "Dana Brooks", "+1 555 0104"),
        contact(5, "Evan Price", "+1 555 0105"),
        contact(6, "Fiona Lane", "+1 555 0106"),
    )

    private fun calls(): List<CallEntry> = listOf(
        CallEntry(1, "+1 555 0101", "Alex Morgan", CallType.OUTGOING, now - 1 * h, 312),
        CallEntry(2, "+1 555 0102", "Bella Chen", CallType.MISSED, now - 2 * h, 0, isNew = true),
        CallEntry(3, "+1 555 0103", "Chris Walker", CallType.INCOMING, now - 3 * h, 125),
        CallEntry(4, "+1 555 0199", null, CallType.INCOMING, now - 4 * h, 95),
        CallEntry(5, "+1 555 0104", "Dana Brooks", CallType.OUTGOING, now - 27 * h, 45),
        CallEntry(6, "", null, CallType.MISSED, now - 30 * h, 0),
        CallEntry(7, "+1 555 0105", "Evan Price", CallType.REJECTED, now - 70 * h, 0),
        CallEntry(8, "+1 555 0101", "Alex Morgan", CallType.INCOMING, now - 75 * h, 640),
        CallEntry(9, "+1 555 0106", "Fiona Lane", CallType.INCOMING, now - 400 * h, 75),
    )

    /** Fictional recordings: Chris Walker's call 3 h ago (player open) and Alex Morgan's call 75 h ago. */
    private val recordings = listOf(
        RecordingRef("content://media/external_primary/audio/media/41", "+1 555 0103", now - 3 * h + 6_000, now - 3 * h + 131_000,
            "Chris Walker", "NeonDialer_Chris_Walker_20251204_143006.m4a", 125_000),
        RecordingRef("content://media/external_primary/audio/media/42", "+1 555 0101", now - 75 * h + 9_000, now - 75 * h + 649_000,
            "Alex Morgan", "NeonDialer_Alex_Morgan_20251201_143009.m4a", 640_000),
    )

    private fun state(tab: Tab, block: DialerState.() -> Unit = {}) = DialerState().apply {
        this.tab = tab
        this.contacts = this@PreviewV135.contacts
        this.calls = calls()
        this.recordings = this@PreviewV135.recordings
        this.recordingsByCall = com.neondialer.app.recording.RecordingMatch.assign(this.calls, this.recordings)
        this.isDefault = true
        this.hasCallLogPermission = true
        this.hasContactsPermission = true
        this.nowMs = now
        block()
    }

    private val base = SettingsState(onboarded = true, lang = Lang.EN, langExplicit = true, jalaliPref = false)

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent { CompositionLocalProvider(LocalAnimate provides false) { content() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(File(out, "$name.png").path)
    }

    @Composable
    private fun Main(st: DialerState, settings: SettingsState = base) {
        NeonTheme(settings) { MainScreen(st, settings, NoopActions) }
    }

    private val videoOptions = listOf(
        VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "WhatsApp", "com.whatsapp", AppCalls.MIME_WHATSAPP_VIDEO, 101, "Video call +1 555 0103"),
        VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "Telegram", "org.telegram.messenger", AppCalls.MIME_TELEGRAM_VIDEO, 102, "Video call +1 555 0103"),
        VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "Signal", "org.thoughtcrime.securesms", AppCalls.MIME_SIGNAL_VIDEO, 103, "Signal video call"),
        VideoCallOption(VideoCallOption.Kind.CARRIER_VIDEO, "Carrier video call", null, null, 0, "+1 555 0103", "+1 555 0103"),
    )
    private val whatsApp = VideoCallOption(
        VideoCallOption.Kind.WHATSAPP, "WhatsApp", "com.whatsapp", AppCalls.MIME_WHATSAPP_PROFILE, 104, "Message +1 555 0103", "15550103",
    )

    @Test fun keypad() = shot("keypad") { Main(state(Tab.KEYPAD) { number = "555 0101" }) }

    @Test fun recents() = shot("recents") {
        val group = com.neondialer.app.logic.CallGrouping.group(calls()).first { it.number == "+1 555 0103" }
        Main(state(Tab.RECENTS) { openPlayer = "r:" + group.key })
    }

    @Test fun inCall() = shot("in_call") {
        NeonTheme(base.copy(wallpaper = 1)) {
            InCallScreen(listOf(CallUi(
                key = 1, state = Call.STATE_ACTIVE, number = "+1 555 0103", name = "Chris Walker", photoUri = null,
                connectTimeMs = now - 125_000, isConference = false, participants = 0, canHold = true, canMute = true,
                canMergeConference = false, canSwapConference = false, hasConferenceable = false,
                isIncoming = false, accountLabel = "SIM 1", suggestedAccounts = emptyList(), disconnectLabel = null,
            )), AudioUi(muted = true), null, NoopInCallActions, nowProvider = { now })
        }
    }

    private fun page(name: String, vararg routes: Route) = shot(name) {
        Main(state(Tab.RECENTS) { stack = listOf(Route.HOME) + routes })
    }
    @Test fun settingsCalls() = page("settings_calls", Route.SETTINGS, Route.CALLS)
    @Test fun settingsDisplay() = page("settings_display", Route.SETTINGS, Route.DISPLAY)

    @Test fun contactProfile() = shot("contact_profile") {
        Main(state(Tab.CONTACTS) {
            detailsContact = contacts[2]
            appTargets = mapOf(AppCalls.targetKey(3L, null) to AppTargets(videoOptions, whatsApp))
        })
    }

    /** 1.3.5: the profile opened from a Recents row (resolved to its contact) has Video call + WhatsApp too. */
    @Test fun recentsProfile() = shot("recents_profile") {
        val group = com.neondialer.app.logic.CallGrouping.group(calls()).first { it.number == "+1 555 0103" }
        Main(state(Tab.RECENTS) {
            detailsGroup = group
            appTargets = mapOf(AppCalls.targetKey(3L, group.number) to AppTargets(videoOptions, whatsApp))
        })
    }

    @Test fun videoCallSheet() = shot("video_call_sheet") {
        val key = AppCalls.targetKey(3L, null)
        Main(state(Tab.CONTACTS) { appTargets = mapOf(key to AppTargets(videoOptions, whatsApp)); videoSheetKey = key })
    }

    /** 1.3.5: one option or none: the sheet still opens (none -> the message inside it). */
    @Test fun videoCallSheetEmpty() = shot("video_call_sheet_empty") {
        val key = AppCalls.targetKey(3L, null)
        Main(state(Tab.CONTACTS) { appTargets = mapOf(key to AppTargets(emptyList(), whatsApp)); videoSheetKey = key })
    }
}
