package com.neondialer.app.data

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.neondialer.app.CrashLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The wallpaper import/load path must never throw and must sample big photos down. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class WallpaperStoreTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun sampleSize() {
        assertEquals(1, WallpaperStore.sampleSizeFor(1080, 2400, 2400))
        assertEquals(2, WallpaperStore.sampleSizeFor(4000, 6000, 2400))
        assertEquals(4, WallpaperStore.sampleSizeFor(8160, 6144, 2000))
        assertEquals(1, WallpaperStore.sampleSizeFor(0, 0, 2000))
    }

    @Test fun rejectsForeignOrMissing() {
        assertNull(WallpaperStore.load(ctx, null))
        assertNull(WallpaperStore.load(ctx, "content://media/picker/0/com.android.providers.media.photopicker/media/1"))
        assertNull(WallpaperStore.load(ctx, File(ctx.filesDir, "wallpapers/none.jpg").path))
        assertNull(WallpaperStore.load(ctx, "/sdcard/DCIM/a.jpg"))
        // a corrupt file in our own folder: null, not an exception
        val bad = File(WallpaperStore.dir(ctx).apply { mkdirs() }, "bad.jpg").apply { writeText("not a jpeg") }
        assertNull(WallpaperStore.load(ctx, bad.path))
    }

    @Test fun importsAndDownscales() {
        val src = File(ctx.cacheDir, "big.png")
        val big = Bitmap.createBitmap(3000, 5000, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(40, 90, 200)) }
        src.outputStream().use { big.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val path = WallpaperStore.import(ctx, Uri.fromFile(src))
        assertNotNull(path)
        assertTrue(WallpaperStore.isOwnFile(ctx, path))
        val loaded = WallpaperStore.load(ctx, path, 1000)
        assertNotNull(loaded)
        assertTrue("long side ${maxOf(loaded!!.width, loaded.height)}", maxOf(loaded.width, loaded.height) <= 2560)
        WallpaperStore.deleteOthers(ctx, path)
        assertTrue(File(path!!).isFile)
    }

    @Test fun importOfUnreadableUriReturnsNull() {
        assertNull(WallpaperStore.import(ctx, Uri.parse("content://nope.invalid/1")))
        assertFalse(WallpaperStore.isOwnFile(ctx, "content://x"))
    }

    @Test fun crashLogFormat() {
        val text = CrashLog.format(ctx, Thread.currentThread(), IllegalStateException("boom"))
        assertTrue(text.contains("IllegalStateException: boom"))
        assertTrue(text.contains("Neon Dialer crash report"))
    }
}
