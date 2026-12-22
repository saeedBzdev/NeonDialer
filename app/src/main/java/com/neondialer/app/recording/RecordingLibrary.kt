package com.neondialer.app.recording

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.net.toUri
import com.neondialer.app.CrashLog
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 1.3.5: the recordings the call history can show.
 *
 * Every recording saved from 1.3.5 on is written to a small private index (recording_index.json:
 * URI, the other party's number, start and end time) right after it is exported, so it links to its
 * call-log entry by number + time (see [RecordingMatch]). Recordings made by 1.3.4 (no index entry)
 * are found by their file name ("NeonDialer_<name-or-number>_<yyyyMMdd_HHmmss>.m4a") in the
 * default folder, the picked folder and the private fallback folder.
 *
 * Missing files (deleted or moved in a file manager) are left out and dropped from the index.
 * Everything here is guarded and runs off the main thread; nothing throws to the caller.
 */
object RecordingLibrary {
    private const val INDEX_FILE = "recording_index.json"
    private const val MAX_ENTRIES = 2_000
    private val lock = Any()

    private fun indexFile(context: Context) = File(context.filesDir, INDEX_FILE)

    /** Remembers one exported recording (engine thread). */
    fun add(context: Context, ref: RecordingRef) {
        runCatching {
            synchronized(lock) {
                val list = readIndex(context).filter { it.uri != ref.uri } + ref
                writeIndex(context, list.takeLast(MAX_ENTRIES))
            }
        }.onFailure { CrashLog.nonFatal(context, "recording: index write failed", it) }
    }

    /** Drops index entries whose file is gone. */
    fun forget(context: Context, uris: Collection<String>) {
        if (uris.isEmpty()) return
        runCatching {
            synchronized(lock) { writeIndex(context, readIndex(context).filter { it.uri !in uris }) }
        }
    }

    /**
     * All playable recordings: the index plus 1.3.4 files found by name, duplicates removed, files
     * that no longer exist left out (and removed from the index). IO thread.
     */
    fun load(context: Context, treeUri: String?): List<RecordingRef> {
        val indexed = runCatching { synchronized(lock) { readIndex(context) } }.getOrDefault(emptyList())
        val missing = indexed.filter { !exists(context, it.uri) }.map { it.uri }.toSet()
        if (missing.isNotEmpty()) forget(context, missing)
        val legacy = runCatching { scanLegacy(context, treeUri) }
            .onFailure { CrashLog.nonFatal(context, "recording: folder scan failed", it) }.getOrDefault(emptyList())
        return RecordingMatch.dedupe(indexed.filter { it.uri !in missing } + legacy)
    }

    /**
     * 1.4.0: deletes one recording's file and drops it from the index. True when the file is gone
     * afterwards. Everything is guarded (a file another app owns can refuse the delete) and IO thread.
     */
    fun delete(context: Context, uri: String): Boolean {
        runCatching { deleteFile(context, uri) }
            .onFailure { CrashLog.nonFatal(context, "recording: delete failed", it) }
        forget(context, listOf(uri))
        return !exists(context, uri)
    }

    /** Deletes the file behind [uri]: MediaStore / SAF document, or a plain file path. */
    private fun deleteFile(context: Context, uri: String): Boolean {
        if (!uri.startsWith("content://")) return File(uri).delete()
        val u = uri.toUri()
        if (runCatching { context.contentResolver.delete(u, null, null) > 0 }.getOrDefault(false)) return true
        return runCatching { DocumentsContract.deleteDocument(context.contentResolver, u) }.getOrDefault(false)
    }

    fun exists(context: Context, uri: String): Boolean = runCatching {
        if (uri.startsWith("content://")) {
            context.contentResolver.openFileDescriptor(uri.toUri(), "r")?.use { true } ?: false
        } else File(uri).isFile
    }.getOrDefault(false)

    // ---- index file ----

    private fun readIndex(context: Context): List<RecordingRef> {
        val f = indexFile(context)
        if (!f.isFile) return emptyList()
        val arr = runCatching { JSONArray(f.readText()) }.getOrNull() ?: return emptyList()
        val out = ArrayList<RecordingRef>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val uri = o.optString("uri").takeIf { it.isNotBlank() } ?: continue
            out += RecordingRef(
                uri = uri,
                number = if (o.has("number") && !o.isNull("number")) o.optString("number") else "",
                startMs = o.optLong("start"),
                endMs = o.optLong("end"),
                label = o.optString("label").takeIf { it.isNotBlank() },
                displayName = o.optString("name").takeIf { it.isNotBlank() },
                durationMs = (o.optLong("end") - o.optLong("start")).coerceAtLeast(0L),
            )
        }
        return out
    }

    private fun writeIndex(context: Context, list: List<RecordingRef>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("uri", r.uri)
                put("number", r.number.orEmpty())
                put("start", r.startMs)
                put("end", r.endMs)
                r.label?.let { put("label", it) }
                r.displayName?.let { put("name", it) }
            })
        }
        val f = indexFile(context)
        val tmp = File(f.parentFile, "$INDEX_FILE.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(f)) { f.writeText(arr.toString()); tmp.delete() }
    }

    // ---- 1.3.4 recordings, found by file name ----

    private fun scanLegacy(context: Context, treeUri: String?): List<RecordingRef> {
        val out = ArrayList<RecordingRef>()
        if (Build.VERSION.SDK_INT >= 29) out += scanMediaStore(context) else out += scanDir(legacyPublicDir())
        out += scanDir(privateDir(context))
        if (treeUri != null) out += scanTree(context, treeUri)
        return out
    }

    private fun legacyRef(uri: String, name: String, durationMs: Long): RecordingRef? {
        val (label, start) = RecordingMatch.parseFileName(name) ?: return null
        return RecordingRef(
            uri = uri, number = null, startMs = start, endMs = start + durationMs.coerceAtLeast(0L),
            label = label, displayName = name, durationMs = durationMs.coerceAtLeast(0L),
        )
    }

    /** Recordings/Neon Dialer (12+) and Music/Neon Dialer (10-11) items this app wrote (visible without permission). */
    private fun scanMediaStore(context: Context): List<RecordingRef> {
        if (Build.VERSION.SDK_INT < 29) return emptyList()
        val out = ArrayList<RecordingRef>()
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val proj = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.Audio.AudioColumns.DURATION)
        val sel = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND (${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? OR ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?)"
        val args = arrayOf("${RecordingLogic.FILE_PREFIX}\\_%", "Recordings/${RecordingLogic.FOLDER_NAME}%", "Music/${RecordingLogic.FOLDER_NAME}%")
        context.contentResolver.query(collection, proj, "$sel ESCAPE '\\'", args, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                val uri = ContentUris.withAppendedId(collection, c.getLong(0)).toString()
                legacyRef(uri, name, if (c.isNull(2)) 0L else c.getLong(2))?.let(out::add)
            }
        }
        return out
    }

    @Suppress("DEPRECATION") // the documented shared folder on Android 7-9
    private fun legacyPublicDir(): File =
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), RecordingLogic.FOLDER_NAME)

    private fun privateDir(context: Context): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: File(context.filesDir, "recordings"), RecordingLogic.FOLDER_NAME)

    private fun scanDir(dir: File): List<RecordingRef> =
        dir.listFiles()?.mapNotNull { f -> if (f.isFile) legacyRef(f.path, f.name, 0L) else null }.orEmpty()

    /** The folder picked in Settings (Storage Access Framework), while its permission is held. */
    private fun scanTree(context: Context, treeUri: String): List<RecordingRef> {
        val tree = treeUri.toUri()
        if (!RecordingStorage.hasTreePermission(context, tree)) return emptyList()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val out = ArrayList<RecordingRef>()
        context.contentResolver.query(
            children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val name = c.getString(1) ?: continue
                if (!name.startsWith(RecordingLogic.FILE_PREFIX)) continue
                val uri: Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                legacyRef(uri.toString(), name, 0L)?.let(out::add)
            }
        }
        return out
    }
}
