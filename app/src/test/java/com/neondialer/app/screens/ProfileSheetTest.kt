package com.neondialer.app.screens

import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.neondialer.app.data.Contact
import com.neondialer.app.data.PhoneItem
import com.neondialer.app.data.SettingsState
import com.neondialer.app.i18n.Lang
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.CallType
import com.neondialer.app.ui.main.CallProfileSheet
import com.neondialer.app.ui.main.ContactProfileSheet
import com.neondialer.app.ui.main.DeleteContactDialog
import com.neondialer.app.ui.main.DialerState
import com.neondialer.app.ui.main.NoopActions
import com.neondialer.app.ui.main.ProfileSheet
import com.neondialer.app.ui.theme.LocalAnimate
import com.neondialer.app.ui.theme.LocalHazeState
import com.neondialer.app.ui.theme.NeonTheme
import dev.chrisbanes.haze.rememberHazeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.6.0 Personalized Profiles sheet: the new capsule layout, the actions kept from the old sheets,
 * the delete-contact confirmation, and the no-Haze-inside-the-sheet rule that fixes the profile
 * crash on phones with live blur (Haze 2.2 throws when an effect node draws inside its own source).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-port-xhdpi")
class ProfileSheetTest {

    @get:Rule val compose = createComposeRule()

    private val settings = SettingsState(onboarded = true, lang = Lang.EN)
    private val s get() = settings.strings
    private val now = 1_770_000_000_000L

    private val arash = Contact(
        id = 1, lookupKey = "lk1", name = "Arash Rezaei", starred = true, photoUri = null,
        phones = listOf(PhoneItem("09121234567", Phone.TYPE_MOBILE, null)),
    )

    private fun state() = DialerState().apply {
        contacts = listOf(arash)
        nowMs = now
        isDefault = true
        hasCallLogPermission = true
        hasContactsPermission = true
    }

    private fun has(text: String): Boolean =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun hasDesc(text: String): Boolean =
        compose.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides false) {
                NeonTheme(settings) { content() }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun callProfile_newCapsulesAndOldActionsAllPresent() {
        val st = state().apply {
            detailsGroup = CallGroup(
                listOf(
                    CallEntry(1, "09121234567", "Arash Rezaei", CallType.OUTGOING, now - 60_000, 125),
                    CallEntry(2, "09121234567", "Arash Rezaei", CallType.INCOMING, now - 3_600_000, 60),
                ),
            )
        }
        show { CallProfileSheet(st, NoopActions) }

        // the four capsule actions of the design
        assertTrue("message", has(s.message))
        assertTrue("call", has(s.call))
        assertTrue("video call", has(s.videoCall))
        assertTrue("private", has(s.profilePrivate))
        // opening the sheet must not fire any row action (trailing-lambda regression guard)
        assertTrue("details state kept", st.detailsGroup != null)
        // header bits
        assertTrue("name", has("Arash Rezaei"))
        assertTrue("last seen", has(s.lastSeenRecently))
        assertTrue("bio label", has(s.profileBio))
        // kept from the old sheet: call details, per-number actions, history and deletes
        assertTrue("call details", has(s.callDetails))
        assertTrue("view full history", has(s.viewFullHistory))
        assertTrue("open contact", has(s.openContact))
        assertTrue("copy number", has(s.copyNumber))
        assertTrue("delete entry", has(s.deleteThisEntry))
        assertTrue("delete number history", has(s.deleteNumberHistory))
        // share / edit live in the floating top bar as icon buttons
        assertTrue("share", hasDesc(s.shareContact))
        assertTrue("edit", hasDesc(s.editContact))
        assertTrue("back", hasDesc(s.back))
    }

    @Test
    fun unknownNumberProfile_offersAddContactAndKeepsDetails() {
        val st = state().apply {
            detailsGroup = CallGroup(
                listOf(CallEntry(5, "02144556677", null, CallType.MISSED, now - 120_000, 0)),
            )
        }
        show { CallProfileSheet(st, NoopActions) }
        assertTrue(has(s.message))
        assertTrue(has(s.call))
        assertTrue(has(s.profilePrivate))
        assertTrue("add to contacts", has(s.addToContacts))
        assertTrue("copy number", has(s.copyNumber))
        assertTrue("call details", has(s.callDetails))
        assertTrue("share", hasDesc(s.shareContact))
        assertTrue("edit -> add contact", hasDesc(s.editContact))
    }

    @Test
    fun contactProfile_sheetsRender() {
        val st = state().apply { detailsContact = arash }
        show { ContactProfileSheet(st, NoopActions) }
        assertTrue(has("Arash Rezaei"))
        assertTrue(has(s.message))
        assertTrue(has(s.call))
        assertTrue(has(s.videoCall))
        assertTrue(has(s.profilePrivate))
        assertTrue(has(s.removeFavorite))
        assertTrue("copy number icon", hasDesc(s.copyNumber))
        assertTrue("message icon", hasDesc(s.message))
        assertTrue(has(s.deleteContact))
        assertTrue("profile stays open: delete did not run by itself", st.detailsContact != null)
        assertFalse("delete dialog closed until the row is tapped", has(s.deleteContactTitle))
    }

    /** The regression: the old sheet put Haze blur nodes inside a Haze source -> crash on device. */
    @Test
    fun profileSheet_cutsHazeStateForItsContent() {
        var seen: Boolean? = null
        compose.setContent {
            NeonTheme(settings) {
                val outer = rememberHazeState()
                CompositionLocalProvider(LocalHazeState provides outer) {
                    ProfileSheet(visible = true, onDismiss = {}) {
                        seen = LocalHazeState.current != null
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(false, seen)
    }

    @Test
    fun contactProfile_deleteAsksForConfirmationFirst() {
        val st = state().apply { detailsContact = arash }
        show {
            ContactProfileSheet(st, NoopActions)
            DeleteContactDialog(st, NoopActions)
        }
        assertNull(st.confirmDeleteContact)
        assertFalse("dialog hidden before the tap", has(s.deleteContactTitle))

        compose.onNodeWithText(s.deleteContact).performClick()
        compose.waitForIdle()
        assertNotNull("confirm dialog asks first", st.confirmDeleteContact)
        assertNotNull("profile stays open behind the dialog", st.detailsContact)
        assertTrue("dialog title", has(s.deleteContactTitle))

        compose.onNodeWithText(s.delete).performClick()
        compose.waitForIdle()
        assertNull("dialog dismissed", st.confirmDeleteContact)
        assertNull("contact profile closed after delete", st.detailsContact)
    }

    @Test
    fun contactProfile_cancelKeepsContact() {
        val st = state().apply { detailsContact = arash }
        show {
            ContactProfileSheet(st, NoopActions)
            DeleteContactDialog(st, NoopActions)
        }
        compose.onNodeWithText(s.deleteContact).performClick()
        compose.waitForIdle()
        assertNotNull(st.confirmDeleteContact)

        compose.onNodeWithText(s.cancel).performClick()
        compose.waitForIdle()
        assertNull(st.confirmDeleteContact)
        assertNotNull("cancel keeps the contact profile", st.detailsContact)
    }

    /** The sheet must keep showing the same profile on the frame its state is cleared (exit slide). */
    @Test
    fun callProfile_exitFrameStillHasContent() {
        val st = state().apply {
            detailsGroup = CallGroup(listOf(CallEntry(1, "09121234567", "Arash Rezaei", CallType.OUTGOING, now - 60_000, 125)))
        }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalAnimate provides true) {
                NeonTheme(settings) { CallProfileSheet(st, NoopActions) }
            }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.runOnIdle { st.detailsGroup = null }
        compose.mainClock.advanceTimeBy(48)
        // mid-exit: the header and capsules are still there (no empty sheet flashing)
        assertTrue(has("Arash Rezaei"))
        assertTrue(has(s.message))
        compose.mainClock.advanceTimeBy(800)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertFalse("gone after the exit animation", has("Arash Rezaei"))
    }
}
