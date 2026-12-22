package com.neondialer.app.recording

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 1.4.0: deleting one recording removes that file only (the other recordings, the index and the call
 * log stay), reports a file that is already gone as gone, and never throws on a stale URI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecordingLibraryDeleteTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun ref(path: String, number: String, start: Long) =
        RecordingRef(path, number, start, start + 30_000L)

    private fun recording(name: String, number: String, start: Long): File {
        val dir = File(ctx.filesDir, "rec").apply { mkdirs() }
        val f = File(dir, name).apply { writeText("audio") }
        RecordingLibrary.add(ctx, ref(f.path, number, start))
        return f
    }

    @Test fun deletesOnlyTheChosenFile() {
        val keep = recording("keep.m4a", "+989120000001", 1_700_000_000_000L)
        val drop = recording("drop.m4a", "+989120000002", 1_700_000_100_000L)

        assertTrue(RecordingLibrary.delete(ctx, drop.path))

        assertFalse(drop.exists())
        assertTrue(keep.exists())
    }

    @Test fun aFileThatIsAlreadyGoneCountsAsGone() {
        val missing = File(File(ctx.filesDir, "rec").apply { mkdirs() }, "never.m4a")

        assertTrue(RecordingLibrary.delete(ctx, missing.path))
        assertTrue(RecordingLibrary.delete(ctx, missing.path))
    }

    @Test fun aStaleUriNeverThrows() {
        // an unknown provider URI: the delete fails, but nothing is thrown to the caller
        RecordingLibrary.delete(ctx, "content://media/external/audio/media/999999999")
        RecordingLibrary.delete(ctx, "not a path at all")
    }
}
