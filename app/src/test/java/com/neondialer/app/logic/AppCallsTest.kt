package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCallsTest {
    private fun row(id: Long, mime: String, data1: String? = null, data3: String? = null) = AppDataRow(id, mime, null, data1, data3)

    @Test fun knownVideoMimeTypes() {
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.whatsapp.video.call"))
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.whatsapp.w4b.video.call"))
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.org.telegram.messenger.android.call.video"))
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall"))
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/com.google.android.apps.tachyon.phone"))
    }

    @Test fun otherAppsVideoCallTypesAreRecognised() {
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.example.chat.video_call"))
        assertTrue(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.example.call-video"))
    }

    @Test fun voiceMessageAndStandardRowsAreNotVideo() {
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.whatsapp.voip.call"))
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.whatsapp.profile"))
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.org.telegram.messenger.android.call"))
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.viber.voip.viber_number_message"))
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/vnd.com.example.video_message"))
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/phone_v2"))
        assertFalse(AppCalls.isVideoMime("vnd.android.cursor.item/videos")) // standard-looking kind, no package
        assertFalse(AppCalls.isVideoMime("video/mp4"))
        assertFalse(AppCalls.isVideoMime(null))
    }

    @Test fun standardKinds() {
        assertTrue(AppCalls.isStandardKind("vnd.android.cursor.item/phone_v2"))
        assertTrue(AppCalls.isStandardKind("vnd.android.cursor.item/name"))
        assertFalse(AppCalls.isStandardKind("vnd.android.cursor.item/vnd.com.whatsapp.profile"))
    }

    @Test fun videoRowsKnownAppsFirst() {
        val rows = listOf(
            row(1, "vnd.android.cursor.item/vnd.com.whatsapp.profile"),
            row(2, "vnd.android.cursor.item/vnd.com.example.chat.video.call"),
            row(3, "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall"),
            row(4, "vnd.android.cursor.item/vnd.com.whatsapp.video.call"),
            row(5, "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"),
        )
        assertEquals(listOf(4L, 3L, 2L), AppCalls.videoRows(rows).map { it.id })
        assertEquals(5L, AppCalls.whatsAppVoiceRow(rows)?.id)
        assertNull(AppCalls.whatsAppVoiceRow(rows.filter { it.id != 5L }))
    }

    @Test fun outcomeNoneDirectOrChoose() {
        val a = VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "WhatsApp", "com.whatsapp", AppCalls.MIME_WHATSAPP_VIDEO, 4)
        val b = VideoCallOption(VideoCallOption.Kind.CARRIER_VIDEO, "Carrier video call", null, null, 0, "+1 555 0101", "+15550101")
        assertEquals(AppCalls.Outcome.None, AppCalls.outcome(emptyList()))
        assertEquals(AppCalls.Outcome.Direct(a), AppCalls.outcome(listOf(a)))
        assertEquals(AppCalls.Outcome.Choose(listOf(a, b)), AppCalls.outcome(listOf(a, b)))
    }

    @Test fun dedupeSameAppSameNumber() {
        val a1 = VideoCallOption(VideoCallOption.Kind.APP_VIDEO, "WhatsApp", "com.whatsapp", AppCalls.MIME_WHATSAPP_VIDEO, 4, "Video call +1 555 0101")
        val a2 = a1.copy(dataId = 9) // second raw contact, same number
        val a3 = a1.copy(dataId = 10, detail = "Video call +1 555 0199")
        assertEquals(listOf(a1, a3), AppCalls.dedupe(listOf(a1, a2, a3)))
    }

    @Test fun detailText() {
        assertEquals("Video call +1 555 0101", AppCalls.detailOf(row(1, AppCalls.MIME_WHATSAPP_VIDEO, "15550101@s.whatsapp.net", "Video call +1 555 0101")))
        assertEquals("+15550101", AppCalls.detailOf(row(2, AppCalls.MIME_MEET, "+15550101", null)))
        assertNull(AppCalls.detailOf(row(3, AppCalls.MIME_WHATSAPP_VIDEO, "15550101@s.whatsapp.net", null)))
    }
}
