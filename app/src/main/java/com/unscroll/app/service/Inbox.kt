package com.unscroll.app.service

import android.content.Context
import com.unscroll.app.data.InboxNote
import com.unscroll.app.data.InboxRules
import com.unscroll.app.data.NoteKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * ScrollNah's own notes, behind the bell on Home (rules in [InboxRules]). Saved on this phone as
 * a small JSON list; nothing is sent anywhere and they aren't part of Backup. To post a new kind
 * of note: add it to [NoteKind], then call [post].
 */
object Inbox {
    private const val PREFS = "inbox"
    private val notes = MutableStateFlow<List<InboxNote>>(emptyList())
    @Volatile private var loaded = false

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Every note, newest first (Home's bell and the Notifications page watch this). */
    fun notes(context: Context): StateFlow<List<InboxNote>> {
        load(context)
        return notes
    }

    /** Adds a note at the top of the list, unread. */
    @Synchronized
    fun post(context: Context, kind: NoteKind, title: String, text: String, data: Map<String, String> = emptyMap()) {
        load(context)
        val now = System.currentTimeMillis()
        val id = maxOf(now, (notes.value.maxOfOrNull { it.id } ?: 0L) + 1) // unique, even twice in a millisecond
        val note = InboxNote(id = id, kind = kind, time = now, title = title, text = text, data = data)
        save(context, InboxRules.add(notes.value, note, now))
    }

    @Synchronized
    fun markRead(context: Context, id: Long) = save(context, InboxRules.markRead(notes.value, id))

    @Synchronized
    fun markAllRead(context: Context) = save(context, InboxRules.markAllRead(notes.value))

    @Synchronized
    private fun load(context: Context) {
        if (loaded) return
        val list = try {
            val array = JSONArray(prefs(context).getString("notes", "[]"))
            (0 until array.length()).mapNotNull { i -> fromJson(array.getJSONObject(i)) }
        } catch (e: Exception) {
            emptyList()
        }
        notes.value = InboxRules.tidy(list, System.currentTimeMillis()) // month-old notes go
        loaded = true
    }

    private fun save(context: Context, list: List<InboxNote>) {
        notes.value = list
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        prefs(context).edit().putString("notes", array.toString()).apply()
    }

    private fun toJson(n: InboxNote) = JSONObject()
        .put("id", n.id).put("kind", n.kind.name).put("time", n.time)
        .put("title", n.title).put("text", n.text).put("read", n.read)
        .put("data", JSONObject(n.data))

    // A kind this version doesn't know (saved by a newer one) is skipped.
    private fun fromJson(o: JSONObject): InboxNote? {
        val kind = NoteKind.entries.find { it.name == o.optString("kind") } ?: return null
        val data = o.optJSONObject("data")
        return InboxNote(
            id = o.getLong("id"), kind = kind, time = o.getLong("time"),
            title = o.optString("title"), text = o.optString("text"), read = o.optBoolean("read"),
            data = data?.keys()?.asSequence()?.associateWith { data.optString(it) }.orEmpty()
        )
    }
}
