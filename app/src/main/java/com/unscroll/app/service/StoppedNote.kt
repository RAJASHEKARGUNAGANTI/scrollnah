package com.unscroll.app.service

import android.content.Context
import com.unscroll.app.AppContainer
import com.unscroll.app.data.NoteKind
import com.unscroll.app.data.WatchGap
import com.unscroll.app.ui.components.duration

/**
 * "ScrollNah was stopped for a while", a note behind the bell on Home ([Inbox]; no Android
 * notification, developer 2026-12-11). While the blocker runs it notes the time ([alive], every
 * minute while the screen is on). When it starts again after a longer stop, [check] reads Android's
 * usage history for the limited apps used in between (rules in [WatchGap]) and posts a note.
 */
object StoppedNote {
    private const val PREFS = "watch_gap"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The blocker is running right now. */
    fun alive(context: Context) {
        prefs(context).edit().putLong("alive_at", System.currentTimeMillis()).apply()
    }

    /** The last time the blocker was seen running (0 = never). Read before [alive] is called again. */
    fun lastAlive(context: Context): Long = prefs(context).getLong("alive_at", 0L)

    /** Called when the blocker starts, with [lastAlive] from before it started. */
    suspend fun check(context: Context, container: AppContainer, aliveAt: Long) {
        val now = System.currentTimeMillis()
        if (aliveAt <= 0L || now - aliveAt < WatchGap.MIN_GAP_MS) return
        val apps = container.database.trackedAppDao().getAll().filter { it.enabled }
        if (apps.isEmpty()) return
        val sessions = container.usage.sessionsBetween(aliveAt - WatchGap.READ_BEFORE_MS, now, apps.map { it.packageName }.toSet())
        val missed = WatchGap.missed(aliveAt, now, sessions, apps.associate { it.packageName to it.appName })
        DebugLog.write(context, "StoppedNote", "away ${(now - aliveAt) / 60_000} min, ${sessions.size} sessions, missed ${missed?.minutes ?: 0} min of ${missed?.apps.orEmpty()}")
        if (missed == null) return
        // The mascot words it when it's shown (InboxScreen), from these facts; the plain words are a fallback.
        Inbox.post(
            context,
            NoteKind.STOPPED,
            title = "ScrollNah was stopped for a while",
            text = "From ${WatchGap.fromLabel(missed.from, missed.until)} it missed ${duration(missed.minutes)} on " +
                "${WatchGap.appList(missed.apps)}, so your limits didn't work then.",
            data = mapOf(
                "from" to missed.from.toString(),
                "until" to missed.until.toString(),
                "minutes" to missed.minutes.toString(),
                "apps" to missed.apps.joinToString("\n")
            )
        )
    }
}
