package com.neondialer.app.recording

import com.neondialer.app.recording.RecordingLogic.Decision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class RecordingLogicTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test fun defaultOrderIsCallThenRecognitionThenCommunicationThenMic() {
        assertEquals(listOf(4, 6, 7, 1), RecordingLogic.sourceOrder(null))
        assertEquals(RecordingLogic.DEFAULT_ORDER, RecordingLogic.sourceOrder(-1))
        assertEquals(RecordingLogic.DEFAULT_ORDER, RecordingLogic.sourceOrder(99)) // unknown remembered value
    }

    @Test fun rememberedSourceComesFirstWithoutDuplicates() {
        assertEquals(listOf(7, 4, 6, 1), RecordingLogic.sourceOrder(RecordingLogic.SRC_VOICE_COMMUNICATION))
        assertEquals(listOf(1, 4, 6, 7), RecordingLogic.sourceOrder(RecordingLogic.SRC_MIC))
        assertEquals(RecordingLogic.DEFAULT_ORDER, RecordingLogic.sourceOrder(RecordingLogic.SRC_VOICE_CALL))
    }

    @Test fun silenceIgnoresTheFirstResetSample() {
        assertTrue(RecordingLogic.isSilent(emptyList()))
        assertTrue(RecordingLogic.isSilent(listOf(0, 0, 0, 1, 2, 0)))
        assertTrue(RecordingLogic.isSilent(listOf(0, 12, 35, 8, 38))) // HyperOS call-stream noise floor
        assertFalse(RecordingLogic.isSilent(listOf(0, 0, 350, 0)))
        assertTrue(RecordingLogic.isSilent(listOf(5000, 0, 0))) // first value is only the reset
        assertFalse(RecordingLogic.isSilent(listOf(0, 3), threshold = 2))
    }

    @Test fun fileNameUsesNameOrNumberAndLatinTimestamp() {
        val t = 1_765_870_200_000L // 2025-12-16 07:30:00 UTC
        assertEquals("NeonDialer_+989121234567_20251216_073000.m4a", RecordingLogic.fileName("+98 912 123 4567".replace(" ", ""), t, utc))
        assertEquals("NeonDialer_Ali_Rezaei_20251216_073000.m4a", RecordingLogic.fileName("Ali  Rezaei", t, utc))
        assertEquals("NeonDialer_Unknown_20251216_073000.m4a", RecordingLogic.fileName(null, t, utc))
        assertEquals("NeonDialer_علی_رضایی_20251216_073000.m4a", RecordingLogic.fileName("علی رضایی", t, utc))
    }

    @Test fun sanitizeRemovesPathAndReservedCharacters() {
        assertEquals("a_b_c", RecordingLogic.sanitize("a/b\\c"))
        assertEquals("Mom_Work", RecordingLogic.sanitize("  Mom: <Work>?  "))
        assertEquals("Unknown", RecordingLogic.sanitize("///"))
        assertEquals("x", RecordingLogic.sanitize("\u200Fx\u200E")) // bidi marks dropped
        assertEquals(40, RecordingLogic.sanitize("a".repeat(100)).length)
        assertEquals("+1-555-0100", RecordingLogic.sanitize("+1-555-0100"))
    }

    @Test fun defaultFolderPerAndroidVersion() {
        assertEquals("Music/Neon Dialer", RecordingLogic.defaultRelativeDir(24))
        assertEquals("Music/Neon Dialer", RecordingLogic.defaultRelativeDir(30))
        assertEquals("Recordings/Neon Dialer", RecordingLogic.defaultRelativeDir(31))
    }

    @Test fun treeLabels() {
        val ext = "com.android.externalstorage.documents"
        assertEquals("Music/Calls", RecordingLogic.treeLabel(ext, "primary:Music/Calls"))
        assertEquals("/", RecordingLogic.treeLabel(ext, "primary:"))
        assertEquals("1A2B-3C4D/Calls", RecordingLogic.treeLabel(ext, "1A2B-3C4D:Calls"))
        assertEquals("1A2B-3C4D", RecordingLogic.treeLabel(ext, "1A2B-3C4D:"))
        assertNull(RecordingLogic.treeLabel("com.google.android.apps.docs.storage", "acc=1;doc=xyz"))
        assertNull(RecordingLogic.treeLabel(ext, null))
    }

    @Test fun callChangesPauseResumeAndStop() {
        assertEquals(Decision.STOP, RecordingLogic.decide(0, false))
        assertEquals(Decision.PAUSE, RecordingLogic.decide(1, false))
        assertEquals(Decision.CONTINUE, RecordingLogic.decide(2, true))
    }

    @Test fun elapsedExcludesPauses() {
        assertEquals(7_000L, RecordingLogic.elapsedMs(1_000, 2_000, null, 10_000))
        assertEquals(3_000L, RecordingLogic.elapsedMs(1_000, 0, 4_000, 10_000))
        assertEquals(0L, RecordingLogic.elapsedMs(5_000, 0, null, 1_000))
    }

    @Test fun accessibilitySettingParsing() {
        val pkg = "com.neondialer.app"
        val cls = "com.neondialer.app.recording.RecordingHelperService"
        assertTrue(RecordingLogic.accessibilityEnabled("other/x.Y:$pkg/.recording.RecordingHelperService", pkg, cls))
        assertTrue(RecordingLogic.accessibilityEnabled("$pkg/$cls", pkg, cls))
        assertFalse(RecordingLogic.accessibilityEnabled("$pkg/.Other", pkg, cls))
        assertFalse(RecordingLogic.accessibilityEnabled(null, pkg, cls))
        assertFalse(RecordingLogic.accessibilityEnabled("", pkg, cls))
    }

    @Test fun sourcePrefKeyIsStableAndSafe() {
        assertEquals("src_xiaomi_redmi_note_12_33", RecordingLogic.sourcePrefKey("Xiaomi", "Redmi Note 12", 33, false))
        assertEquals("src_xiaomi_redmi_note_12_33_a11y", RecordingLogic.sourcePrefKey("Xiaomi", "Redmi Note 12", 33, true))
    }

    @Test fun xiaomiSkipsCallStreamUnlessProven() {
        assertEquals(listOf(6, 7, 1), RecordingLogic.sourceOrder(null, "Xiaomi"))
        assertEquals(listOf(1, 6, 7), RecordingLogic.sourceOrder(RecordingLogic.SRC_MIC, "POCO"))
        assertEquals(listOf(4, 6, 7, 1), RecordingLogic.sourceOrder(RecordingLogic.SRC_VOICE_CALL, "xiaomi"))
        assertEquals(listOf(4, 6, 7, 1), RecordingLogic.sourceOrder(null, "samsung"))
    }
}
