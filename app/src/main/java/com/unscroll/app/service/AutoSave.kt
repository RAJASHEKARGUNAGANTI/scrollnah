package com.unscroll.app.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.unscroll.app.AppContainer
import com.unscroll.app.data.AutoSavePlan
import com.unscroll.app.data.Backup
import com.unscroll.app.data.NoteKind

/**
 * "Auto-save my backup" (Settings > Data, off by default): once a day ScrollNah writes the same file
 * as "Save a backup" to a place the user picked once, for example a Google Drive folder through
 * Android's own file picker. The Drive app does the upload, so ScrollNah still has no internet
 * permission. Also soon after limits are locked in ([markChanged]). [KeepAliveJob] checks about
 * every 15 minutes whether a save is due ([AutoSavePlan.due]); the check itself costs nothing.
 *
 * The place is kept only on this phone (not in Google backup or backup files): Android's
 * permission to write there belongs to this install.
 */
object AutoSave {
    private const val PREFS = "auto_save"
    const val FILE_NAME = "ScrollNah-backup.json"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun place(context: Context): Uri? = prefs(context).getString("uri", null)?.let(Uri::parse)

    fun lastSavedAt(context: Context): Long = prefs(context).getLong("last_at", 0L)

    /** "ScrollNah-backup.json in Google Drive" (or just the file name). */
    fun placeName(context: Context): String? {
        val uri = place(context) ?: return null
        val name = prefs(context).getString("name", null) ?: FILE_NAME
        return AutoSavePlan.whereLabel(uri.authority)?.let { "$name in $it" } ?: name
    }

    /** Turns auto-save on with the file the user just picked, and saves right away. False = can't save there. */
    suspend fun start(context: Context, container: AppContainer, uri: Uri): Boolean {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            DebugLog.write(context, "AutoSave", "can't keep access to $uri: $e")
            return false // that place only allows saving once
        }
        val old = place(context)
        prefs(context).edit().clear().putString("uri", uri.toString()).putString("name", displayName(context, uri)).commit()
        if (old != null && old != uri) release(context, old)
        val saved = saveNow(context, container)
        if (!saved) stop(context) // can't write there: stay off rather than fail every night
        return saved
    }

    fun stop(context: Context) {
        place(context)?.let { release(context, it) }
        prefs(context).edit().clear().apply()
    }

    /** Limits were locked in: save within about 15 minutes, not only tonight. */
    fun markChanged(context: Context) {
        if (place(context) != null) prefs(context).edit().putBoolean("changed", true).apply()
    }

    fun isDue(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        if (place(context) == null) return false
        val p = prefs(context)
        return AutoSavePlan.due(p.getLong("last_at", 0L), p.getBoolean("changed", false), now)
    }

    /** Writes the backup file. After two failures in a row the bell says so (once). */
    suspend fun saveNow(context: Context, container: AppContainer): Boolean {
        val uri = place(context) ?: return false
        val p = prefs(context)
        return try {
            Backup.write(context, container, uri)
            p.edit().putLong("last_at", System.currentTimeMillis()).putBoolean("changed", false)
                .putInt("fails", 0).putBoolean("warned", false).apply()
            true
        } catch (e: Exception) {
            DebugLog.write(context, "AutoSave", "save failed: $e")
            val fails = p.getInt("fails", 0) + 1
            p.edit().putInt("fails", fails).apply()
            if (fails >= 2 && !p.getBoolean("warned", false)) {
                p.edit().putBoolean("warned", true).apply()
                Inbox.post(
                    context, NoteKind.AUTO_SAVE_FAILED, "I couldn't save your backup",
                    "The place picked for auto-save stopped working. Pick it again in Settings > Data."
                )
            }
            false
        }
    }

    private fun release(context: Context, uri: Uri) {
        try {
            context.contentResolver.releasePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) {
            // Already gone.
        }
    }

    private fun displayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }
}
