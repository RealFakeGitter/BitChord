package com.music.bitchord.download

import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import com.music.bitchord.data.settings.AppSettings
import java.io.File

/**
 * A download folder of the user's own, outside this app's sandbox.
 *
 * Upstream keeps downloads in `filesDir/downloads` and offers one fixed
 * alternative, `Music/BitChord`, written through MediaStore. Neither is a
 * choice: the first is unreachable from a file manager, the second cannot be
 * pointed anywhere else. This asks for the one thing that makes any folder
 * work — all-files access — and then treats the folder as a plain [File], which
 * is what the downloader, the tagger and the player all already speak.
 *
 * MediaStore is deliberately not involved. Given the same bytes, the store
 * files a `.webm` under video and a `.m4a` under audio, and the app only
 * declares the music permission — which is why a bind mount of the private
 * folder elsewhere was unreadable, and why an exported `.webm` could be
 * written by the store but never read back. A file reached by path through
 * all-files access has no such split.
 */
object DownloadFolder {

    /** The folder's configured path, or null when downloads use app storage. */
    fun path(): String? = AppSettings.downloadFolderPath.value.trim().takeIf { it.isNotEmpty() }

    /** The configured folder whether or not it is usable, or null when none is set. */
    fun chosen(): File? = path()?.let(::File)

    /**
     * Whether this app may read and write shared storage at all.
     *
     * Granted at install below API 30; above it, a switch on the app's own
     * "All files access" page, which is why the picker sends the user there as
     * soon as a folder is chosen.
     */
    fun hasAllFilesAccess(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    /** A folder chosen but not yet granted access, which would otherwise fail silently. */
    fun blocked(): Boolean = path() != null && !hasAllFilesAccess()

    /**
     * The configured folder, made if need be, or null when it cannot be used.
     *
     * Null also covers a revoked grant: a download has somewhere to go only
     * when the app can write it, and [DownloadStore.begin] turns that into a
     * sentence rather than a half-written file.
     */
    fun usable(): File? {
        val folder = chosen() ?: return null
        if (!hasAllFilesAccess()) return null
        if (!folder.exists() && !folder.mkdirs()) return null
        return folder.takeIf { it.isDirectory && it.canWrite() }
    }

    /**
     * The filesystem path a picked tree URI names, or null when it names
     * something that is not a plain folder on a mounted volume.
     *
     * The system document picker hands back
     * `content://com.android.externalstorage.documents/tree/primary%3AMusic`, whose
     * document id is `primary:Music`. Turning that back into `/storage/emulated/0/Music`
     * is what lets the setting be a path the rest of the app can use; a SAF
     * grant would be useless to a downloader that writes with [File].
     */
    fun pathOfTreeUri(uri: Uri): String? = runCatching {
        val id = DocumentsContract.getTreeDocumentId(uri)
        val volume = id.substringBefore(':', "")
        val relative = id.substringAfter(':', "").trim('/')
        val root = when {
            volume.isBlank() -> return@runCatching null
            volume.equals("primary", ignoreCase = true) ->
                Environment.getExternalStorageDirectory().absolutePath
            else -> "/storage/$volume"
        }
        listOf(root.trimEnd('/'), relative)
            .filter { it.isNotBlank() }
            .joinToString("/")
    }.getOrNull()

    /** What the settings row shows: the folder, or what happens without one. */
    fun label(): String = path() ?: "App storage (default)"
}
