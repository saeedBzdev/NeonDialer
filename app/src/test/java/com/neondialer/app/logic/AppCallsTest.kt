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
    }

    @Test fun whatsAppProfileRowPrefersTheNumberAndInstalledApp() {
        val rows = listOf(
            row(1, AppCalls.MIME_WHATSAPP_VIDEO, "989121111111@s.whatsapp.net"),
            row(2, AppCalls.MIME_WHATSAPP_PROFILE, "989121111111@s.whatsapp.net", "Message +98 912 111 1111"),
            row(3, AppCalls.MIME_WHATSAPP_PROFILE, "989122222222@s.whatsapp.net", "Message +98 912 222 2222"),
            row(4, AppCalls.MIME_WHATSAPP_BUSINESS_PROFILE, "989123333333@s.whatsapp.net"),
        )
        val both = listOf(AppCalls.PKG_WHATSAPP, AppCalls.PKG_WHATSAPP_BUSINESS)
        assertEquals(AppCalls.PKG_WHATSAPP to rows[1], AppCalls.whatsAppProfileRow(rows, both))
        assertEquals(AppCalls.PKG_WHATSAPP to rows[2], AppCalls.whatsAppProfileRow(rows, both, "09122222222"))
        assertEquals(AppCalls.PKG_WHATSAPP_BUSINESS to rows[3], AppCalls.whatsAppProfileRow(rows, listOf(AppCalls.PKG_WHATSAPP_BUSINESS)))
        assertNull(AppCalls.whatsAppProfileRow(rows, emptyList()))
        assertNull(AppCalls.whatsAppProfileRow(rows.take(1), both))
    }

    @Test fun waDigitsInternational() {
        assertEquals("989121234567", AppCalls.waDigits("0912 123 4567", "ir"))
        assertEquals("989121234567", AppCalls.waDigits("+98 912 123 4567", null))
        assertEquals("989121234567", AppCalls.waDigits("0098 912 123 4567", "US"))
        assertEquals("989121234567", AppCalls.waDigits("۰۹۱۲۱۲۳۴۵۶۷", "IR"))
        assertEquals("989121234567", AppCalls.waDigits("989121234567", "IR"))
        assertEquals("15550101234", AppCalls.waDigits("(555) 010-1234", "US"))
        assertEquals("15550101234", AppCalls.waDigits("1 555 010 1234", "CA"))
        assertEquals("4915112345678", AppCalls.waDigits("0151 12345678", "DE"))
        assertEquals("390612345678", AppCalls.waDigits("06 1234 5678", "IT"))
        assertEquals("79161234567", AppCalls.waDigits("8 916 123-45-67", "RU"))
    }

    @Test fun waDigitsInvalid() {
        assertNull(AppCalls.waDigits(null, "IR"))
        assertNull(AppCalls.waDigits("", "IR"))
        assertNull(AppCalls.waDigits("*123#", "IR"))
        assertNull(AppCalls.waDigits("110", "IR"))
        assertNull(AppCalls.waDigits("09121234567", null)) // national number, country unknown
        assertNull(AppCalls.waDigits("555 0101", "US"))
    }

    @Test fun targetKeys() {
        assertEquals(AppCalls.targetKey(3, "+98 912 123 4567"), AppCalls.targetKey(3, "09121234567"))
        assertFalse(AppCalls.targetKey(3, null) == AppCalls.targetKey(null, null))
        assertFalse(AppCalls.targetKey(3, "09121234567") == AppCalls.targetKey(null, "09121234567"))
    }

    @Test fun packagesOfKnownMimeTypes() {
        assertEquals("com.whatsapp", AppCalls.packageForMime(AppCalls.MIME_WHATSAPP_VIDEO))
        assertEquals("com.whatsapp.w4b", AppCalls.packageForMime(AppCalls.MIME_WHATSAPP_BUSINESS_PROFILE))
        assertEquals("org.telegram.messenger", AppCalls.packageForMime(AppCalls.MIME_TELEGRAM_VIDEO))
        assertNull(AppCalls.packageForMime("vnd.android.cursor.item/vnd.com.example.video.call"))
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
