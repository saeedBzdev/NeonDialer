package com.neondialer.app.recording

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.neondialer.app.CrashLog
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * 1.3.4: where finished recordings go. A call is recorded into a private temp file first (so a
 * source that turns out silent can be thrown away and nothing half-written appears in shared
 * storage); [export] then copies it into:
 *  - the folder the user picked (Storage Access Framework tree, persisted permission), or
 *  - the default "Neon Dialer" folder: MediaStore Recordings/Neon Dialer (12+), Music/Neon Dialer
 *    (10-11), or Music/Neon Dialer on external storage (7-9, WRITE_EXTERNAL_STORAGE).
 * If none of these can be written the file stays in the app's own external folder: never lost.
 * Every call here is guarded; nothing throws to the caller.
 */
object RecordingStorage {

    /** [uri]: content:// URI or file path of the saved file (1.3.5: links it to the call history); [name]: its file name. */
    data class Saved(val label: String, val folderLost: Boolean, val uri: String? = null, val name: String? = null)

    /** Where one export went: the label shown to the user and the file's URI / path. */
    private data class Out(val label: String, val uri: String, val name: String)

    /** Label of the folder recordings currently go to (settings screen). */
    fun currentFolderLabel(context: Context, treeUri: String?): String =
        treeUri?.let { u -> treeLabel(context, u.toUri()) } ?: defaultFolderLabel()

    fun defaultFolderLabel(): String = RecordingLogic.defaultRelativeDir(Build.VERSION.SDK_INT)

    fun treeLabel(context: Context, tree: Uri): String? = runCatching {
        val docId = DocumentsContract.getTreeDocumentId(tree)
        RecordingLogic.treeLabel(tree.authority, docId) ?: run {
            val doc = DocumentsContract.buildDocumentUriUsingTree(tree, docId)
            context.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }
    }.getOrNull() ?: tree.lastPathSegment

    /** True while we still hold a persisted read+write grant for [tree]. */
    fun hasTreePermission(context: Context, tree: Uri): Boolean = runCatching {
        context.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission && it.isReadPermission }
    }.getOrDefault(false)

    fun persistTree(context: Context, tree: Uri): Boolean = runCatching {
        context.contentResolver.takePersistableUriPermission(
            tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        true
    }.getOrElse { CrashLog.nonFatal(context, "recording: persist folder permission failed", it); false }

    fun releaseTree(context: Context, tree: Uri) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    /** Private folder for the in-progress recording (not cache: must survive a low-storage cache trim mid-call). */
    fun tempDir(context: Context): File = File(context.filesDir, "rec_tmp").apply { mkdirs() }

    /** Removes temp files left behind by a killed process (an unfinished MP4 has no index and cannot be played). */
    fun sweepTemp(context: Context, keep: File?) {
        runCatching {
            tempDir(context).listFiles()?.forEach { f -> if (f != keep && System.currentTimeMillis() - f.lastModified() > 60_000L) f.delete() }
        }
    }

    /**
     * Copies [temp] into the target folder as [displayName]. [treeUri]: the picked folder or null.
     * Returns where it went, or null if even the last-resort private copy failed.
     */
    fun export(context: Context, temp: File, displayName: String, treeUri: String?): Saved? {
        var folderLost = false
        if (treeUri != null) {
            val tree = runCatching { treeUri.toUri() }.getOrNull()
            if (tree != null && hasTreePermission(context, tree)) {
                val o = runCatching { exportToTree(context, tree, temp, displayName) }
                    .onFailure { CrashLog.nonFatal(context, "recording: export to picked folder failed", it) }
                    .getOrNull()
                if (o != null) return Saved(o.label, false, o.uri, o.name)
            }
            folderLost = true
        }
        val o = runCatching {
            if (Build.VERSION.SDK_INT >= 29) exportToMediaStore(context, temp, displayName) else exportLegacy(context, temp, displayName)
        }.onFailure { CrashLog.nonFatal(context, "recording: export to default folder failed", it) }.getOrNull()
            ?: runCatching { exportPrivate(context, temp, displayName) }
                .onFailure { CrashLog.nonFatal(context, "recording: private export failed", it) }.getOrNull()
            ?: return null
        return Saved(o.label, folderLost, o.uri, o.name)
    }

    private fun exportToTree(context: Context, tree: Uri, temp: File, displayName: String): Out? {
        val cr = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val doc = DocumentsContract.createDocument(cr, parent, RecordingLogic.MIME, displayName) ?: return null
        val ok = runCatching { cr.openOutputStream(doc, "w")?.use { out -> copy(temp, out) } != null }.getOrDefault(false)
        if (!ok) {
            runCatching { DocumentsContract.deleteDocument(cr, doc) }
            return null
        }
        val name = displayNameOf(context, doc) ?: displayName
        return Out((treeLabel(context, tree) ?: "") + "/" + name, doc.toString(), name)
    }

    @RequiresApi(29)
    private fun exportToMediaStore(context: Context, temp: File, displayName: String): Out? {
        val cr = context.contentResolver
        val rel = RecordingLogic.defaultRelativeDir(Build.VERSION.SDK_INT)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, RecordingLogic.MIME)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$rel/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            if (Build.VERSION.SDK_INT >= 31) put(MediaStore.Audio.AudioColumns.IS_RECORDING, 1)
            else put(MediaStore.Audio.AudioColumns.IS_MUSIC, 0)
        }
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val item = cr.insert(collection, values) ?: return null
        val ok = runCatching { cr.openOutputStream(item, "w")?.use { out -> copy(temp, out) } != null }
            .onFailure { CrashLog.nonFatal(context, "recording: MediaStore write failed", it) }.getOrDefault(false)
        if (!ok) {
            runCatching { cr.delete(item, null, null) }
            return null
        }
        runCatching { cr.update(item, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) }
        val name = displayNameOf(context, item) ?: displayName
        return Out("$rel/$name", item.toString(), name)
    }

    @Suppress("DEPRECATION") // public external storage is the documented way on Android 7-9
    private fun exportLegacy(context: Context, temp: File, displayName: String): Out? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        if (!granted || Environment.getExternalStorageState() != Environment.MEDIA_MOUNTED) return null
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), RecordingLogic.FOLDER_NAME)
        if (!dir.isDirectory && !dir.mkdirs()) return null
        val dest = unique(dir, displayName)
        dest.outputStream().use { out -> copy(temp, out) }
        runCatching { MediaScannerConnection.scanFile(context.applicationContext, arrayOf(dest.path), arrayOf(RecordingLogic.MIME), null) }
        return Out(RecordingLogic.defaultRelativeDir(Build.VERSION.SDK_INT) + "/" + dest.name, dest.path, dest.name)
    }

    /** Last resort: Android/data/<app>/files/Music/Neon Dialer (needs no permission, removed with the app). */
    private fun exportPrivate(context: Context, temp: File, displayName: String): Out? {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(context.filesDir, "recordings")
        val dir = File(base, RecordingLogic.FOLDER_NAME)
        if (!dir.isDirectory && !dir.mkdirs()) return null
        val dest = unique(dir, displayName)
        dest.outputStream().use { out -> copy(temp, out) }
        return Out(dest.path, dest.path, dest.name)
    }

    private fun unique(dir: File, name: String): File {
        var f = File(dir, name)
        var i = 1
        val stem = name.substringBeforeLast('.')
        val ext = name.substringAfterLast('.', "")
        while (f.exists() && i < 100) { f = File(dir, "$stem ($i).$ext"); i++ }
        return f
    }

    private fun displayNameOf(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun copy(temp: File, out: OutputStream) {
        temp.inputStream().use { input: InputStream -> input.copyTo(out, 64 * 1024) }
        out.flush()
    }
}
