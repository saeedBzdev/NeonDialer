package com.neondialer.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.database.ContentObserver
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.core.graphics.drawable.toDrawable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.BlockedRepository
import com.neondialer.app.data.CallLogRepository
import com.neondialer.app.data.Contact
import com.neondialer.app.data.ContactsRepository
import com.neondialer.app.data.SettingsState
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.data.hasPerm
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.telecom.AppVisibility
import com.neondialer.app.telecom.CallNotifier
import com.neondialer.app.ui.main.DialerActions
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.MainScreen
import com.neondialer.app.ui.main.SimOption
import com.neondialer.app.ui.main.SimPick
import com.neondialer.app.data.Tab
import com.neondialer.app.data.AppIcon
import com.neondialer.app.data.WallpaperStore
import androidx.compose.ui.graphics.toArgb
import com.neondialer.app.i18n.I18n
import com.neondialer.app.telecom.FlashAlert
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.provider.OpenableColumns
import androidx.activity.result.PickVisualMediaRequest
import java.io.File
import com.neondialer.app.ui.theme.NeonTheme
import com.neondialer.app.compat.DefaultDialer
import com.neondialer.app.compat.IncomingPermissions
import com.neondialer.app.compat.OemCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The main (dialer) activity. Its launcher entries are activity-aliases (".MainActivity" = the
 * default glass-white icon, plus one alias per alternative icon) so the icon can be switched.
 */
class HomeActivity : ComponentActivity(), DialerActions {

    companion object {
        const val EXTRA_ADD_CALL = "com.neondialer.app.ADD_CALL"
        private val RUNTIME_PERMS = buildList {
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.WRITE_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            // READ_PHONE_NUMBERS exists from Android 8.0; on 7.x asking for it is always "denied".
            if (Build.VERSION.SDK_INT >= 26) add(Manifest.permission.READ_PHONE_NUMBERS)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private val state = DialerState()
    private lateinit var settings: AppSettings
    /** True when onCreate handed off to the safe crash screen; the rest of the lifecycle does nothing. */
    private var redirected = false
    private val handler = Handler(Looper.getMainLooper())
    private var toneGen: ToneGenerator? = null
    private var pendingCall: String? = null

    /** When the default-dialer request was launched (to tell "dialog never shown" from "user said no"). */
    private var roleRequestAt = 0L

    private val roleLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshDefault()
        settings.setOnboarded()
        // EMUI / ColorOS sometimes drop the system request without showing it (returns at once):
        // then explain how to do it by hand and offer the Default apps page.
        if (!state.isDefault && android.os.SystemClock.elapsedRealtime() - roleRequestAt < 1_200) {
            state.defaultHint = true
        }
        requestPermissions()
    }

    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        reload()
        pendingCall?.let { n -> pendingCall = null; if (hasPerm(Manifest.permission.CALL_PHONE)) call(n) }
    }

    private val fontPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) lifecycleScope.launch { importFontFrom(uri) }
    }

    // The picker grants a temporary read; the photo is copied into app storage right away and the
    // URI is never kept (picker URIs cannot be persisted - takePersistableUriPermission would throw).
    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) lifecycleScope.launch { importWallpaperFrom(uri) }
    }

    // 1.3.4 call recording: microphone (+ storage on Android 7-9) when the toggle is turned on.
    private val recordPermLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val mic = res[Manifest.permission.RECORD_AUDIO] == true || hasPerm(Manifest.permission.RECORD_AUDIO)
        if (!mic) {
            settings.setRecordCalls(false)
            toast(strings.recordingNoMic)
        }
    }

    // Any folder for recordings; the grant is persisted (and the previous one released).
    private val recordFolderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        if (com.neondialer.app.recording.RecordingStorage.persistTree(this, uri)) {
            val old = settings.state.value.recordingTreeUri
            settings.setRecordingTreeUri(uri.toString())
            com.neondialer.app.recording.CallRecorder.folderLostShown = false
            if (old != null && old != uri.toString()) com.neondialer.app.recording.RecordingStorage.releaseTree(this, old.toUri())
        } else toast(strings.recordingFolderLost)
    }

    private var pendingDelete: Contact? = null
    private val contactsWriteLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val c = pendingDelete
        pendingDelete = null
        if (granted && c != null) deleteContact(c) else if (c != null) toast(strings.noPermission)
    }

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            handler.removeCallbacks(reloadRunnable)
            handler.postDelayed(reloadRunnable, 400)
        }
    }
    private val reloadRunnable = Runnable { reload() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // 1.3.1: right after a crash, open the safe crash screen once instead of the full UI.
        if (savedInstanceState == null && CrashLog.takePending(this)) {
            redirected = true
            startActivity(Intent(this, CrashReportActivity::class.java))
            finish()
            return
        }
        settings = AppSettings.get(this)
        CallNotifier.createChannels(this)
        if (savedInstanceState == null) {
            // Settings > Bottom bar > Default tab (an intent below may still pick another tab).
            val st = settings.state.value
            state.tab = st.defaultTab.takeIf { it in st.navTabs } ?: (st.navTabs.firstOrNull() ?: Tab.RECENTS)
        }
        handleIntent(intent)
        setContent {
            val st by settings.state.collectAsStateWithLifecycle()
            NeonTheme(st) {
                // Window colour = first painted colour, so recreation / task switches never flash white.
                val bg = com.neondialer.app.ui.theme.LocalGlass.current.bgTop
                androidx.compose.runtime.LaunchedEffect(bg) {
                    window.setBackgroundDrawable(bg.toArgb().toDrawable())
                }
                // 2.0.3: Graphite / AMOLED list backgrounds are dark even in the light theme -> light bar icons there.
                val darkBars = com.neondialer.app.ui.theme.LocalGlass.current.dark ||
                    (st.listBg.forceDark && state.tab != Tab.KEYPAD && state.stack.lastOrNull() == com.neondialer.app.ui.main.Route.HOME)
                androidx.compose.runtime.LaunchedEffect(darkBars) {
                    runCatching {
                        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                            isAppearanceLightStatusBars = !darkBars
                            isAppearanceLightNavigationBars = !darkBars
                        }
                    }
                }
                MainScreen(state, st, this)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        state.addCallMode = intent.getBooleanExtra(EXTRA_ADD_CALL, false)
        if (state.addCallMode) {
            state.tab = Tab.KEYPAD
            state.number = ""
        }
        val data = intent.data
        when (intent.action) {
            Intent.ACTION_DIAL, Intent.ACTION_VIEW -> {
                if (data?.scheme == "tel") {
                    state.number = PhoneFormat.normalize(Uri.decode(data.schemeSpecificPart.orEmpty()))
                    state.tab = Tab.KEYPAD
                    state.home()
                } else if (intent.type == CallLog.Calls.CONTENT_TYPE || data?.toString()?.startsWith(CallLog.Calls.CONTENT_URI.toString()) == true) {
                    state.tab = Tab.RECENTS
                    state.home()
                }
            }
            Intent.ACTION_CALL -> {
                // Only reachable through the CALL_PHONE-protected alias.
                val n = data?.schemeSpecificPart?.let { PhoneFormat.normalize(Uri.decode(it)) }
                if (!n.isNullOrEmpty()) {
                    state.number = n
                    call(n)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (redirected) return
        reload()
        runCatching {
            contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
            contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer)
        }
    }

    override fun onStop() {
        runCatching { contentResolver.unregisterContentObserver(observer) }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        if (redirected) return
        AppVisibility.inForeground = true
        // The language may have been changed in Android's per-app language settings.
        runCatching { I18n.systemAppLang()?.let { if (it != settings.state.value.lang) settings.setLang(it) } }
        refreshDefault()
        state.nowMs = System.currentTimeMillis()
    }

    override fun onPause() {
        AppVisibility.inForeground = false
        super.onPause()
    }

    override fun onDestroy() {
        toneGen?.release()
        toneGen = null
        super.onDestroy()
    }

    private fun refreshDefault() {
        state.isDefault = DefaultDialer.isDefault(this)
        state.showBackgroundRow = OemCompat.killsBackgroundApps
        // 1.3.0: one-time optional tip on phones that stop background apps (Huawei, Realme, ...).
        if (state.isDefault && OemCompat.killsBackgroundApps && !settings.state.value.backgroundTipShown &&
            !OemCompat.isIgnoringBatteryOptimizations(this)
        ) {
            settings.setBackgroundTipShown()
            state.backgroundTip = true
        }
    }

    private fun reload() {
        state.hasContactsPermission = hasPerm(Manifest.permission.READ_CONTACTS)
        state.hasCallLogPermission = hasPerm(Manifest.permission.READ_CALL_LOG)
        lifecycleScope.launch {
            val ctx = applicationContext
            val isDefault = state.isDefault
            // 1.3.1: a failure reading the phone's call log / contacts must never close the app.
            val (contacts, calls, blocked) = withContext(Dispatchers.IO) {
                Triple(
                    runCatching { ContactsRepository.load(ctx) }.onFailure { Log.w("NeonDialer", "contacts", it) }.getOrDefault(emptyList()),
                    runCatching { CallLogRepository.load(ctx) }.onFailure { Log.w("NeonDialer", "call log", it) }.getOrDefault(emptyList()),
                    runCatching { if (BlockedRepository.canBlock(ctx) && isDefault) BlockedRepository.list(ctx) else emptyList() }.getOrDefault(emptyList()),
                )
            }
            state.contacts = contacts
            state.calls = calls
            state.blocked = blocked
            state.nowMs = System.currentTimeMillis()
            // 1.3.5: profile actions are re-read lazily for open profiles (contacts / apps may have changed).
            state.appTargetsGen++
            loadRecordings()
        }
    }

    /** 1.3.5: saved call recordings for the Recents / history indicators (index + 1.3.4 files). */
    private fun loadRecordings() {
        val tree = settings.state.value.recordingTreeUri
        lifecycleScope.launch {
            val ctx = applicationContext
            val list = withContext(Dispatchers.IO) {
                runCatching { com.neondialer.app.recording.RecordingLibrary.load(ctx, tree) }
                    .onFailure { Log.w("NeonDialer", "recordings", it) }.getOrDefault(emptyList())
            }
            state.recordings = list
            matchRecordings()
        }
    }

    /**
     * 1.3.5: links recordings to calls once per call-log / recordings load, on a background thread
     * (it used to run in the Recents composition, again on every tab switch).
     */
    private fun matchRecordings() {
        val calls = state.calls
        val recs = state.recordings
        val contacts = state.contacts
        lifecycleScope.launch {
            val byCall = withContext(Dispatchers.Default) {
                if (calls.isEmpty() || recs.isEmpty()) emptyMap()
                else runCatching {
                    val index = com.neondialer.app.ui.main.ContactIndex(contacts)
                    com.neondialer.app.recording.RecordingMatch.assign(calls, recs) { c ->
                        listOf(c.name, if (c.number.isNotBlank()) index.find(c.number)?.name else null)
                    }
                }.getOrDefault(emptyMap())
            }
            if (state.calls === calls && state.recordings === recs) state.recordingsByCall = byCall
        }
    }

    // ---------------------------------------------------------------- 1.3.5 app calls (contact profile)

    /** Target keys being read right now (one query per profile, not one per recomposition). */
    private val appTargetsLoading = HashSet<String>()

    override fun loadAppTargets(contact: Contact?, number: String?) {
        val key = com.neondialer.app.logic.AppCalls.targetKey(contact?.id, number)
        val gen = state.appTargetsGen
        if (!appTargetsLoading.add("$key#$gen")) return
        val ctx = applicationContext
        val carrier = strings.carrierVideoCall
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { com.neondialer.app.data.ContactApps.load(ctx, contact, number, carrier) }
                    .onFailure { Log.w("NeonDialer", "contact apps", it) }.getOrNull()
            } ?: com.neondialer.app.logic.AppTargets(emptyList(), null)
            appTargetsLoading.remove("$key#$gen")
            state.appTargets = state.appTargets + (key to res)
        }
    }

    override fun openVideoCall(contact: Contact, number: String?) {
        val key = com.neondialer.app.logic.AppCalls.targetKey(contact.id, number)
        state.videoSheetKey = key
        if (key !in state.appTargets) loadAppTargets(contact, number)
    }

    override fun startAppCall(option: com.neondialer.app.logic.VideoCallOption) {
        state.videoSheetKey = null
        if (option.kind == com.neondialer.app.logic.VideoCallOption.Kind.CARRIER_VIDEO && !hasPerm(Manifest.permission.CALL_PHONE)) {
            requestPermissions()
            return
        }
        when (com.neondialer.app.data.ContactApps.start(this, option)) {
            com.neondialer.app.data.ContactApps.Launch.STARTED -> Unit
            // WhatsApp's video-call activity is protected by CALL_PHONE: ask for it instead of failing silently.
            com.neondialer.app.data.ContactApps.Launch.DENIED ->
                if (!hasPerm(Manifest.permission.CALL_PHONE)) requestPermissions() else toast(strings.appCallFailed)
            com.neondialer.app.data.ContactApps.Launch.NO_APP -> toast(strings.appCallFailed)
        }
    }

    override fun recordingMissing(uri: String) {
        val ctx = applicationContext
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { com.neondialer.app.recording.RecordingLibrary.forget(ctx, listOf(uri)) }
            loadRecordings()
        }
    }

    override fun toast(msg: String) { state.message = msg }

    private val strings get() = settings.state.value.strings

    // ---------------------------------------------------------------- DialerActions

    override fun settings(): SettingsState = settings.state.value

    @SuppressLint("MissingPermission") // READ_PHONE_STATE / CALL_PHONE are checked just above each use
    override fun call(number: String) {
        if (number.isBlank()) return
        if (!hasPerm(Manifest.permission.CALL_PHONE)) {
            pendingCall = number
            permLauncher.launch(RUNTIME_PERMS.toTypedArray())
            return
        }
        val tm = getSystemService(TelecomManager::class.java)
        val accounts: List<PhoneAccountHandle> = if (hasPerm(Manifest.permission.READ_PHONE_STATE)) {
            runCatching { tm.callCapablePhoneAccounts }.getOrDefault(emptyList())
        } else emptyList()
        val default = if (hasPerm(Manifest.permission.READ_PHONE_STATE)) runCatching { tm.getDefaultOutgoingPhoneAccount("tel") }.getOrNull() else null
        if (number != "voicemail:" && accounts.size > 1 && default == null) {
            state.simPick = SimPick(
                number,
                accounts.mapIndexed { i, h ->
                    val acc = runCatching { tm.getPhoneAccount(h) }.getOrNull()
                    SimOption(
                        label = acc?.label?.toString() ?: "${strings.sim} ${i + 1}",
                        detail = acc?.address?.schemeSpecificPart?.takeIf { it.isNotBlank() }?.let { PhoneFormat.format(it) },
                        color = acc?.highlightColor ?: 0,
                        handle = h,
                    )
                },
            )
            return
        }
        place(number, null)
    }

    override fun callWith(number: String, option: SimOption) = place(number, option.handle as? PhoneAccountHandle)

    private fun place(number: String, handle: PhoneAccountHandle?) {
        val uri = if (number == "voicemail:") Uri.fromParts("voicemail", "", null) else Uri.fromParts("tel", number, null)
        val extras = Bundle()
        if (handle != null) extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
        try {
            getSystemService(TelecomManager::class.java).placeCall(uri, extras)
            if (state.addCallMode) { state.addCallMode = false; moveTaskToBack(true) }
            state.number = ""
        } catch (_: SecurityException) {
            toast(strings.noPermission)
        } catch (_: RuntimeException) {
            // e.g. a restricted / removed PhoneAccount on some dual-SIM firmwares
            toast(strings.noPermission)
        }
    }

    override fun sms(number: String) = safeStart(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)))

    override fun addContact(number: String) = safeStart(
        Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, number)
        },
    )

    override fun newContact() = safeStart(
        Intent(ContactsContract.Intents.Insert.ACTION).apply { type = ContactsContract.RawContacts.CONTENT_TYPE },
    )

    override fun openContact(contact: Contact) = safeStart(Intent(Intent.ACTION_VIEW, ContactsRepository.contactUri(contact)))

    override fun editContact(contact: Contact) = safeStart(
        Intent(Intent.ACTION_EDIT, ContactsRepository.contactUri(contact)).putExtra("finishActivityOnSaveCompleted", true),
    )

    override fun shareContact(contact: Contact) {
        val send = if (contact.lookupKey != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = ContactsContract.Contacts.CONTENT_VCARD_TYPE
                putExtra(Intent.EXTRA_STREAM, Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_VCARD_URI, contact.lookupKey))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, (listOf(contact.name) + contact.phones.map { it.number }).joinToString("\n"))
            }
        }
        safeStart(Intent.createChooser(send, contact.name))
    }

    override fun deleteContact(contact: Contact) {
        if (!hasPerm(Manifest.permission.WRITE_CONTACTS)) {
            pendingDelete = contact
            contactsWriteLauncher.launch(Manifest.permission.WRITE_CONTACTS)
            return
        }
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { ContactsRepository.delete(applicationContext, contact) }
            if (ok) {
                state.contacts = state.contacts.filter { it.id != contact.id }
                if (state.detailsContact?.id == contact.id) state.detailsContact = null
            }
            toast(if (ok) strings.contactDeleted else strings.contactDeleteFailed)
            reload()
        }
    }

    override fun hasCrashLog(): Boolean = CrashLog.readAll(this) != null

    override fun copyCrashLog() {
        val log = CrashLog.readAll(this)
        if (log == null) { toast(strings.noCrashLog); return }
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Neon Dialer crash log", log))
        toast(strings.crashLogCopied)
    }

    override fun setTheme(t: ThemeMode) {
        settings.setTheme(t)
        NeonApp.syncSystemNightMode(this, t)
    }

    override fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        safeStart(Intent.createChooser(send, null))
    }

    override fun copy(number: String) {
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("number", number))
        if (Build.VERSION.SDK_INT < 33) toast(strings.copied)
    }

    override fun block(number: String) {
        val ok = state.isDefault && BlockedRepository.block(this, number)
        toast(if (ok) strings.blocked else strings.blockFailed)
        reload()
    }

    override fun unblock(number: String) {
        if (BlockedRepository.unblock(this, number)) toast(strings.unblocked)
        reload()
    }

    override fun toggleStar(contact: Contact) {
        if (!hasPerm(Manifest.permission.WRITE_CONTACTS)) { requestPermissions(); return }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { ContactsRepository.setStarred(applicationContext, contact.id, !contact.starred) }
            reload()
        }
    }

    override fun deleteCalls(ids: List<Long>) {
        // 1.4.0: a single-entry delete can come from an open sheet: keep those lists in step.
        val details = state.detailsGroup
        val history = state.historyGroup
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { CallLogRepository.delete(applicationContext, ids) }
            if (details != null && details.calls.all { ids.contains(it.id) }) state.detailsGroup = null
            reload()
            if (history != null && ids.isNotEmpty()) loadNumberHistory(history)
        }
    }

    /** 1.4.0: deletes one recording file (confirmed in the inline player) and drops it from the list. */
    override fun deleteRecording(uri: String) {
        lifecycleScope.launch {
            val gone = withContext(Dispatchers.IO) {
                com.neondialer.app.recording.RecordingLibrary.delete(applicationContext, uri)
            }
            state.openPlayer = null
            if (!gone) toast(strings.recordingDeleteFailed)
            loadRecordings()
        }
    }

    override fun loadNumberHistory(group: CallGroup) {
        lifecycleScope.launch {
            val (calls, sims) = withContext(Dispatchers.IO) {
                CallLogRepository.numberHistory(applicationContext, group) to simLabels()
            }
            if (state.historyGroup?.key == group.key) {
                state.historyCalls = calls
                state.historySims = sims
            }
        }
    }

    /** PHONE_ACCOUNT_ID -> "SIM 1" / carrier label, only on dual-SIM phones (empty otherwise). */
    @SuppressLint("MissingPermission") // READ_PHONE_STATE checked first; failures are caught
    private fun simLabels(): Map<String, String> {
        if (!hasPerm(Manifest.permission.READ_PHONE_STATE)) return emptyMap()
        return runCatching {
            val tm = getSystemService(TelecomManager::class.java) ?: return@runCatching emptyMap()
            val accounts = tm.callCapablePhoneAccounts
            if (accounts.size < 2) return@runCatching emptyMap()
            accounts.mapIndexed { i, h ->
                val label = runCatching { tm.getPhoneAccount(h)?.label?.toString() }.getOrNull()?.takeIf { it.isNotBlank() }
                h.id to (label ?: "${strings.sim} ${i + 1}")
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    override fun deleteNumberHistory(group: CallGroup) {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { CallLogRepository.deleteNumberHistory(applicationContext, group) }
            if (state.historyGroup?.key == group.key) { state.historyGroup = null; state.historyCalls = emptyList() }
            reload()
        }
    }

    override fun clearLog() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { CallLogRepository.clearAll(applicationContext) }
            reload()
        }
    }

    override fun requestDefault() {
        if (DefaultDialer.isDefault(this)) { refreshDefault(); requestPermissions(); return }
        val intent = DefaultDialer.requestIntent(this)
        val launched = intent != null && try {
            roleRequestAt = android.os.SystemClock.elapsedRealtime()
            roleLauncher.launch(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
        // No system request on this firmware: show how to pick the phone app in Settings.
        if (!launched) state.defaultHint = true
    }

    override fun openDefaultAppsSettings() {
        state.defaultHint = false
        if (!DefaultDialer.openDefaultAppsSettings(this)) toast(strings.actionUnavailable)
    }

    override fun openBatterySettings() {
        if (!OemCompat.openBatterySettings(this)) toast(strings.actionUnavailable)
    }

    override fun openAutostartSettings() {
        if (!OemCompat.openAutostartSettings(this)) toast(strings.actionUnavailable)
    }

    override fun openIncomingPermission(what: IncomingPermissions.Missing) {
        if (!IncomingPermissions.open(this, what)) toast(strings.actionUnavailable)
    }

    override fun incomingPermissionMissing(fullScreen: Boolean): IncomingPermissions.Missing =
        IncomingPermissions.missing(this, fullScreen)

    override fun requestPermissions() {
        val missing = RUNTIME_PERMS.filter { !hasPerm(it) }
        if (missing.isNotEmpty()) permLauncher.launch(missing.toTypedArray()) else reload()
    }

    @SuppressLint("MissingPermission") // allowed for the default dialer (ROLE_DIALER); failures are caught
    override fun markMissedRead() {
        lifecycleScope.launch(Dispatchers.IO) {
            CallLogRepository.markMissedRead(applicationContext)
            runCatching { getSystemService(TelecomManager::class.java).cancelMissedCallsNotification() }
        }
    }

    override fun finishOnboarding() {
        settings.setOnboarded()
        requestPermissions()
    }

    override fun pasteText(): String? {
        val clip = getSystemService(ClipboardManager::class.java)?.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(this)?.toString()
    }

    override fun keyFeedback(c: Char) {
        val st = settings.state.value
        if (st.keypadVibration) {
            runCatching {
                val v = getSystemService(Vibrator::class.java)
                when {
                    Build.VERSION.SDK_INT >= 29 -> v?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    Build.VERSION.SDK_INT >= 26 -> v?.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
                    else -> @Suppress("DEPRECATION") v?.vibrate(12)
                }
            }
        }
        if (st.keypadTone) {
            val tone = when (c) {
                in '0'..'9' -> ToneGenerator.TONE_DTMF_0 + (c - '0')
                '*' -> ToneGenerator.TONE_DTMF_S
                '#' -> ToneGenerator.TONE_DTMF_P
                else -> return
            }
            val am = getSystemService(AudioManager::class.java)
            if (am?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            runCatching {
                if (toneGen == null) toneGen = ToneGenerator(AudioManager.STREAM_DTMF, 70)
                toneGen?.startTone(tone, 120)
            }
        }
    }

    override fun openUrl(url: String) {
        val uri = url.toUri()
        if (uri.scheme != "https") return // only https links are ever opened
        safeStart(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
    }

    override fun openCallSettings() = safeStart(Intent(TelecomManager.ACTION_SHOW_CALL_SETTINGS))

    override fun setLang(l: Lang) {
        settings.setLang(l)
        I18n.applyAppLocale(l)
        CallNotifier.createChannels(this)
    }

    override fun updateSettings(block: AppSettings.() -> Unit) = settings.block()

    override fun setCallRecording(enabled: Boolean) {
        settings.setRecordCalls(enabled)
        if (!enabled) return
        val need = buildList {
            if (!hasPerm(Manifest.permission.RECORD_AUDIO)) add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT < 29 && !hasPerm(Manifest.permission.WRITE_EXTERNAL_STORAGE)) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT >= 33 && !hasPerm(Manifest.permission.POST_NOTIFICATIONS)) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (need.isNotEmpty()) runCatching { recordPermLauncher.launch(need.toTypedArray()) }
            .onFailure { CrashLog.nonFatal(this, "recording: permission request failed", it); settings.setRecordCalls(false) }
    }

    override fun pickRecordingFolder() {
        runCatching { recordFolderPicker.launch(settings.state.value.recordingTreeUri?.toUri()) }
            .onFailure { CrashLog.nonFatal(this, "recording: folder picker unavailable", it); toast(strings.actionUnavailable) }
    }

    override fun resetRecordingFolder() {
        val old = settings.state.value.recordingTreeUri ?: return
        settings.setRecordingTreeUri(null)
        com.neondialer.app.recording.RecordingStorage.releaseTree(this, old.toUri())
    }

    override fun recordingFolderLabel(treeUri: String?): String =
        com.neondialer.app.recording.RecordingStorage.currentFolderLabel(this, treeUri)

    override fun recordingHelperEnabled(): Boolean = com.neondialer.app.recording.RecordingHelper.isEnabled(this)

    override fun openAccessibilitySettings() {
        runCatching { startActivity(com.neondialer.app.recording.RecordingHelper.settingsIntent()) }
            .onFailure { safeStart(Intent(android.provider.Settings.ACTION_SETTINGS)) }
    }

    override fun hasFlash(): Boolean = FlashAlert.hasFlash(this)

    /** Enables the chosen launcher alias first, then disables the others (never zero entries). */
    override fun setAppIcon(icon: AppIcon) {
        val pm = packageManager
        runCatching {
            pm.setComponentEnabledSetting(
                ComponentName(packageName, packageName + icon.alias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP,
            )
            AppIcon.entries.filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(
                    ComponentName(packageName, packageName + it.alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP,
                )
            }
            settings.setAppIcon(icon)
        }
    }

    override fun importFont() {
        runCatching {
            fontPicker.launch(
                arrayOf(
                    "font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf", "application/x-font-otf",
                    "application/font-sfnt", "application/vnd.ms-opentype", "application/octet-stream",
                ),
            )
        }
    }

    override fun resetFont() {
        settings.state.value.customFont?.let { File(it).delete() }
        settings.setCustomFont(null)
    }

    /** Copies the picked font into app storage and checks that Android can load it. */
    private suspend fun importFontFrom(uri: Uri) {
        val st = strings
        val name = withContext(Dispatchers.IO) {
            runCatching {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()
        } ?: "font.ttf"
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60)
        val ext = safe.substringAfterLast('.', "").lowercase()
        if (ext != "ttf" && ext != "otf") { toast(st.fontInvalid); return }
        val dir = File(filesDir, "fonts").apply { mkdirs() }
        val dest = File(dir, "custom_${System.currentTimeMillis() % 100000}_$safe")
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            total += n
                            if (total > 40L * 1024 * 1024) error("font too large")
                            out.write(buf, 0, n)
                        }
                    }
                } ?: error("no stream")
                if (Build.VERSION.SDK_INT >= 26) {
                    Typeface.Builder(dest).build() != null && Typeface.Builder(dest).build() != Typeface.DEFAULT
                } else {
                    Typeface.createFromFile(dest) != null // throws for a file Android cannot read
                }
            }.getOrDefault(false)
        }
        if (!ok) {
            dest.delete()
            toast(st.fontInvalid)
            return
        }
        settings.state.value.customFont?.let { if (it != dest.path) File(it).delete() }
        settings.setCustomFont(dest.path)
        toast(st.fontApplied)
    }

    override fun pickWallpaper() {
        runCatching {
            wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    /** Copies + downscales the picked photo into filesDir/wallpapers (off the main thread). */
    private suspend fun importWallpaperFrom(uri: Uri) {
        val path = withContext(Dispatchers.IO) { WallpaperStore.import(applicationContext, uri) }
        if (path == null) { toast(strings.wallpaperFailed); return }
        settings.useCustomWallpaper(path)
        // Old files are removed only after the new path is in place (nothing points at a deleted file).
        withContext(Dispatchers.IO) { WallpaperStore.deleteOthers(applicationContext, path) }
    }

    private fun safeStart(i: Intent) {
        try { startActivity(i) } catch (_: ActivityNotFoundException) { } catch (_: SecurityException) { }
    }
}
