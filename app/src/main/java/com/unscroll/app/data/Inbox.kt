package com.unscroll.app.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * What a note is about: decides its picture and its button. New kinds go here
 * (for example Parent lock news or tips), plus their look in InboxScreen.
 */
enum class NoteKind {
    /** ScrollNah wasn't running while limited apps were used (see [WatchGap]). Button: the switch that keeps it running. */
    STOPPED,

    /** Android brought ScrollNah back from Google backup (new phone or reinstall). */
    RESTORED,

    /** "Auto-save my backup" couldn't write to the picked place twice in a row. */
    AUTO_SAVE_FAILED
}

/**
 * A note in ScrollNah's own list behind the bell on Home (developer, 2026-12-11). Not an Android
 * notification: it only shows inside the app. [read] = tapped, or "Mark all as read".
 * [data] = the facts behind it (e.g. minutes, apps), so the mascot can word it when it's shown, with
 * today's name and mascot; [title] and [text] are the plain words used if that isn't possible.
 */
data class InboxNote(
    val id: Long,
    val kind: NoteKind,
    val time: Long,
    val title: String,
    val text: String,
    val read: Boolean = false,
    val data: Map<String, String> = emptyMap()
)

/** The list's rules (saved by service/Inbox). Newest first, at most [MAX_NOTES], each kept [KEEP_FOR_MS]. */
object InboxRules {
    const val MAX_NOTES = 50
    const val KEEP_FOR_MS = 30L * 24 * 60 * 60_000

    fun add(notes: List<InboxNote>, note: InboxNote, now: Long): List<InboxNote> = tidy(listOf(note) + notes, now)

    /** Drops notes older than a month and keeps the newest [MAX_NOTES]. */
    fun tidy(notes: List<InboxNote>, now: Long): List<InboxNote> =
        notes.filter { now - it.time < KEEP_FOR_MS }.sortedByDescending { it.time }.take(MAX_NOTES)

    fun markRead(notes: List<InboxNote>, id: Long) = notes.map { if (it.id == id) it.copy(read = true) else it }

    fun markAllRead(notes: List<InboxNote>) = notes.map { it.copy(read = true) }

    /** How many are new: the bell on Home has a dot while this is above 0. */
    fun unread(notes: List<InboxNote>) = notes.count { !it.read }

    /** "Today 9:30 AM", "Yesterday 9:30 AM", "Tue 9:30 AM" (this week), else "3 Dec". */
    fun timeLabel(time: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val at = Instant.ofEpochMilli(time).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val clock = at.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
        val day = at.toLocalDate()
        return when {
            day == today -> "Today $clock"
            day == today.minusDays(1) -> "Yesterday $clock"
            day.isAfter(today.minusDays(7)) -> at.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)) + " $clock"
            else -> at.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
        }
    }
}

/**
 * A note's words as the mascot says them (developer, 2026-12-11: "address the user"). Worked out when
 * the note is shown, not when it's saved, so a new name or a switch to Bloomy changes old notes too.
 * Signed by the mascot, the user's first name once in the title (see [Greeting]).
 */
object NoteWords {
    /** (title, text); the note's saved plain words if its facts are missing. [duration]: 52 -> "52 min". */
    fun of(note: InboxNote, mascotName: String, userName: String, duration: (Int) -> String): Pair<String, String> =
        when (note.kind) {
            NoteKind.STOPPED -> stopped(note.data, mascotName, userName, duration)
            NoteKind.RESTORED -> Greeting.title(mascotName, userName, "welcome back!") to
                "I brought back your limits, history and garden from your Google backup. A few switches on this phone need turning on again."
            NoteKind.AUTO_SAVE_FAILED -> "$mascotName: I couldn't save your backup" to
                "The place picked for auto-save stopped working. Pick it again in Settings > Data."
        } ?: (note.title to note.text)

    /** The line above "Fix it" when a switch is still off. */
    fun fixLine(kind: NoteKind): String = when (kind) {
        NoteKind.STOPPED -> "One switch keeps me awake."
        NoteKind.RESTORED, NoteKind.AUTO_SAVE_FAILED -> "" // no button
    }

    private fun stopped(data: Map<String, String>, mascotName: String, userName: String, duration: (Int) -> String): Pair<String, String>? {
        val from = data["from"]?.toLongOrNull() ?: return null
        val until = data["until"]?.toLongOrNull() ?: return null
        val minutes = data["minutes"]?.toIntOrNull() ?: return null
        val apps = data["apps"].orEmpty().split("\n").filter { it.isNotBlank() }
        // "Asleep", not "your phone stopped me": it may also have been a force stop.
        return Greeting.title(mascotName, userName, "I was asleep for a while") to
            "From ${WatchGap.fromLabel(from, until)} I missed ${duration(minutes)} on ${WatchGap.appList(apps)}, so your limits didn't work then."
    }
}
