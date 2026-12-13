package com.neondialer.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.net.Uri
import android.util.Log
import java.io.File

/**
 * The user's own call-background photo.
 *
 * On pick, the photo is decoded ONCE (off the main thread, sampled down to about the screen size)
 * and re-encoded into app-private storage (`filesDir/wallpapers/`). Only that file path is stored in
 * the settings, so nothing ever needs the picker's content URI again: photo-picker URIs cannot be
 * persisted (takePersistableUriPermission throws SecurityException for them), their read grant ends
 * with the picking activity, and the in-call screen is opened by the InCallService in another task.
 * Every load is wrapped so a missing / unreadable / huge file falls back to the matte background.
 */
object WallpaperStore {
    private const val TAG = "NeonWallpaper"
    const val DIR = "wallpapers"
    /** v2.0.0 used this folder; files there are still accepted. */
    private const val OLD_DIR = "wallpaper"

    fun dir(context: Context) = File(context.filesDir, DIR)

    /** Target size: the longest screen side, capped (never more than ~2560 px). */
    fun targetLongSide(context: Context): Int {
        val m = context.resources.displayMetrics
        return maxOf(m.widthPixels, m.heightPixels).coerceIn(720, 2560)
    }

    /** Power-of-two sample size so the decoded image is not smaller than [target] on its long side. */
    fun sampleSizeFor(width: Int, height: Int, target: Int): Int {
        var sample = 1
        val long = maxOf(width, height)
        if (long <= 0 || target <= 0) return 1
        while (long / (sample * 2) >= target) sample *= 2
        return sample
    }

    /**
     * Copies + downscales the picked image into `filesDir/wallpapers/wp_<time>.jpg`.
     * Returns the new file path, or null when the image could not be read (never throws).
     * Must be called off the main thread.
     */
    fun import(context: Context, uri: Uri): String? {
        val target = targetLongSide(context)
        val bmp = decodeUri(context, uri, target) ?: return null
        return try {
            val dir = dir(context).apply { mkdirs() }
            val tmp = File(dir, "import.tmp")
            tmp.outputStream().use { out ->
                if (!bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)) error("compress failed")
            }
            val dest = File(dir, "wp_${System.currentTimeMillis()}.jpg")
            if (!tmp.renameTo(dest)) { tmp.copyTo(dest, overwrite = true); tmp.delete() }
            dest.path
        } catch (t: Throwable) {
            Log.w(TAG, "could not store wallpaper", t)
            null
        } finally {
            bmp.recycle()
        }
    }

    private fun decodeUri(context: Context, uri: Uri, target: Int): Bitmap? {
        // 1) ImageDecoder (Android 9+): applies EXIF rotation, handles HEIF/AVIF/Ultra HDR; sampled while decoding.
        if (Build.VERSION.SDK_INT >= 28) try {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(src) { d, info, _ ->
                val sz = info.size
                val scale = target.toFloat() / maxOf(sz.width, sz.height).coerceAtLeast(1)
                if (scale < 1f) d.setTargetSize((sz.width * scale).toInt().coerceAtLeast(1), (sz.height * scale).toInt().coerceAtLeast(1))
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                d.memorySizePolicy = ImageDecoder.MEMORY_POLICY_LOW_RAM
            }.let { if (it.config != Bitmap.Config.ARGB_8888) it.copy(Bitmap.Config.ARGB_8888, false) ?: it else it }
        } catch (t: Throwable) {
            Log.w(TAG, "ImageDecoder failed, trying BitmapFactory", t)
        }
        // 2) BitmapFactory with inSampleSize (bounds first, then a sampled decode).
        return try {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, target)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (t: Throwable) {
            Log.w(TAG, "could not decode picked image", t)
            null
        }
    }

    /** True for a file we created ourselves (path inside our private wallpaper folders). */
    fun isOwnFile(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank() || path.startsWith("content:") || path.startsWith("file:")) return false
        return runCatching {
            val f = File(path).canonicalFile
            val ok = listOf(dir(context), File(context.filesDir, OLD_DIR)).any { d -> f.parentFile == d.canonicalFile }
            ok && f.isFile && f.length() > 0
        }.getOrDefault(false)
    }

    /**
     * Decodes a stored wallpaper, sampled to [maxLongSide]. Null (=> matte fallback) when the file is
     * missing, not ours (e.g. an old content:// URI string), corrupt, or memory runs out. Never throws.
     */
    fun load(context: Context, path: String?, maxLongSide: Int = targetLongSide(context)): Bitmap? {
        if (!isOwnFile(context, path)) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply {
                    inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxLongSide)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                },
            )
        } catch (t: Throwable) {
            Log.w(TAG, "could not load wallpaper $path", t)
            null
        }
    }

    /** Deletes every stored wallpaper except [keep] (call only after the new path is saved). */
    fun deleteOthers(context: Context, keep: String?) {
        runCatching {
            val keepFile = keep?.let { File(it).canonicalFile }
            listOf(dir(context), File(context.filesDir, OLD_DIR)).forEach { d ->
                d.listFiles()?.forEach { f -> if (f.canonicalFile != keepFile) f.delete() }
            }
        }
    }
}
