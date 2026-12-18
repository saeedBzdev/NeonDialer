package com.neondialer.app.data

import android.content.Intent
import android.provider.ContactsContract
import com.neondialer.app.logic.AppCalls
import com.neondialer.app.logic.VideoCallOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.3.5: the intents the profile's Video call / WhatsApp actions start (as AOSP / Google Contacts build them). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ContactAppsIntentTest {
    private fun assertRowIntent(i: Intent, id: Long, mime: String, pkg: String?) {
        assertEquals(Intent.ACTION_VIEW, i.action)
        assertEquals("content://com.android.contacts/data/$id", i.data.toString())
        assertEquals(ContactsContract.AUTHORITY, i.data?.authority)
        assertEquals(mime, i.type) // setDataAndType: both kept (setData alone would clear the type)
        assertEquals(pkg, i.`package`)
        assertTrue(i.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test fun dataRowUri() {
        assertEquals("content://com.android.contacts/data/42", ContactApps.dataUri(42).toString())
    }

    @Test fun appVideoCallOpensTheDataRowWithItsMimeType() {
        val o = VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "WhatsApp", "com.whatsapp", AppCalls.MIME_WHATSAPP_VIDEO, 42)
        val c = ContactApps.candidates(o)
        assertEquals(2, c.size)
        assertRowIntent(c[0], 42, AppCalls.MIME_WHATSAPP_VIDEO, null) // like AOSP Contacts: the system picks the app
        assertRowIntent(c[1], 42, AppCalls.MIME_WHATSAPP_VIDEO, "com.whatsapp")
    }

    @Test fun unknownPackageStillStartsTheRow() {
        val mime = "vnd.android.cursor.item/vnd.com.example.chat.video.call"
        val c = ContactApps.candidates(VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "Chat", null, mime, 7))
        assertEquals(1, c.size)
        assertRowIntent(c[0], 7, mime, null)
    }

    @Test fun meetFallsBackToItsTelAction() {
        val o = VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "Meet", "com.google.android.apps.tachyon", AppCalls.MIME_MEET, 9, number = "+15550101")
        val c = ContactApps.candidates(o)
        assertEquals(3, c.size)
        assertEquals(AppCalls.ACTION_MEET_CALL, c[2].action)
        assertEquals("tel:%2B15550101", c[2].data.toString())
        assertEquals("com.google.android.apps.tachyon", c[2].`package`)
    }

    @Test fun whatsAppOpensTheProfileRowThenWaMe() {
        val o = VideoCallOption(VideoCallOption.Kind.WHATSAPP, "WhatsApp", "com.whatsapp", AppCalls.MIME_WHATSAPP_PROFILE, 11, number = "989121234567")
        val c = ContactApps.candidates(o, listOf("com.whatsapp", "com.whatsapp.w4b"))
        assertRowIntent(c[0], 11, AppCalls.MIME_WHATSAPP_PROFILE, null)
        assertRowIntent(c[1], 11, AppCalls.MIME_WHATSAPP_PROFILE, "com.whatsapp")
        assertEquals(listOf("com.whatsapp", "com.whatsapp.w4b"), c.drop(2).map { it.`package` })
        c.drop(2).forEach { i ->
            assertEquals(Intent.ACTION_VIEW, i.action)
            assertEquals("https://wa.me/989121234567", i.data.toString())
            assertNull(i.type)
            assertTrue(i.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        }
    }

    @Test fun whatsAppWithoutContactRowUsesWaMeOnly() {
        val o = VideoCallOption(VideoCallOption.Kind.WHATSAPP, "WhatsApp", "com.whatsapp.w4b", null, 0, number = "15550101234")
        val c = ContactApps.candidates(o, listOf("com.whatsapp.w4b"))
        assertEquals(1, c.size)
        assertEquals("https://wa.me/15550101234", c[0].data.toString())
        assertEquals("com.whatsapp.w4b", c[0].`package`)
    }

    @Test fun carrierVideoHasNoIntent() {
        val o = VideoCallOption(VideoCallOption.Kind.CARRIER_VIDEO, "Carrier", null, null, 0, number = "+15550101")
        assertTrue(ContactApps.candidates(o).isEmpty())
    }
}
