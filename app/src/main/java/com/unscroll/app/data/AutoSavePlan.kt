package com.unscroll.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The plain rules behind "Auto-save my backup" (see service/AutoSave.kt), kept here so they can be tested. */
object AutoSavePlan {

    /**
     * Time to save again? Once a day (the first check after midnight), and soon after limits were
     * locked in ([changed]). A clock moved back counts as a new day too.
     */
    fun due(lastSavedAt: Long, changed: Boolean, now: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        changed || lastSavedAt <= 0L || lastSavedAt > now || dateOf(lastSavedAt, zone) != dateOf(now, zone)

    /** Where the picked file lives, from its provider: "Google Drive", "Downloads"... (null = don't say). */
    fun whereLabel(authority: String?): String? = when {
        authority == null -> null
        authority.startsWith("com.google.android.apps.docs") -> "Google Drive"
        authority == "com.android.providers.downloads.documents" -> "Downloads"
        authority == "com.android.externalstorage.documents" -> "this phone"
        authority.contains("onedrive", ignoreCase = true) -> "OneDrive"
        authority.contains("dropbox", ignoreCase = true) -> "Dropbox"
        else -> null
    }

    /** "today, 12:31 AM", "yesterday, 9:05 PM", "Dec 11" (null = never saved). */
    fun lastSavedText(lastSavedAt: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String? {
        if (lastSavedAt <= 0L) return null
        val day = dateOf(lastSavedAt, zone)
        val time = DateTimeFormatter.ofPattern("h:mm a", Locale.US).format(Instant.ofEpochMilli(lastSavedAt).atZone(zone))
        return when (day) {
            dateOf(now, zone) -> "today, $time"
            dateOf(now, zone).minusDays(1) -> "yesterday, $time"
            else -> DateTimeFormatter.ofPattern("MMM d", Locale.US).format(day)
        }
    }

    private fun dateOf(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
}
