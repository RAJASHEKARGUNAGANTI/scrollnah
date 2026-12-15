package com.unscroll.app.data

/**
 * Turns Android's usage events into "on screen" sessions, one app at a time.
 * Pure Kotlin (no Android classes), so every rule is unit-tested.
 *
 * Android writes "resumed" when a screen of an app comes to the front and "paused" when it
 * leaves. Counting from one to the other is exact on most phones, but not always:
 * - Since Nothing OS 5 / Android 17 (seen on a Nothing Phone, 2026-12-15) some screens go
 *   straight from "resumed" to "stopped" with no "paused" at all, so an app looked open for hours.
 * - An app keeps several screens; two of the same kind (e.g. Instagram's main screen twice)
 *   can overlap, so a "stopped" may belong to the old one.
 * - A swipe-home gesture can bring the launcher up for a moment without pausing the app.
 *
 * The rules, all checked against a real phone's records (they match Android's own totals):
 * 1. Each screen (class) of an app is counted separately; the app is on screen while any is.
 * 2. "paused" closes a screen. "stopped" closes one only if it wasn't paused first (the
 *    missing-"paused" case); a "stopped" for a screen that was paused just finishes it.
 * 3. Screen off (and a phone restart) ends every session. Open apps carry on when the screen
 *    comes back on; an app coming to the front also means the screen is on.
 * 4. Safety net: an app that stays covered by another app for over [COVERED_GRACE_MS] with no
 *    news of its own is treated as closed from the moment it was covered.
 *    (Split screen is rare; there the app touched last counts.)
 *
 * Feed events in time order with [add], then call [finish]. Feed events from
 * [LOOK_BACK_MS] before [start] too, so an app already open at [start] (e.g. at midnight)
 * is counted from [start].
 */
class UsageSessions(
    private val start: Long,
    private val end: Long,
    /** Apps to return sessions for; null = every app. All apps are still tracked (rule 4). */
    private val packages: Set<String>?,
) {
    private class App {
        val open = HashMap<String, Int>()    // screens in front, by class
        val paused = HashMap<String, Int>()  // screens paused but not stopped yet, by class
        var lastResumed = 0L // order of its latest "resumed" among all events (not a time: two can share a millisecond)
        var sessionStart: Long? = null
        var coveredSince: Long? = null
        fun openCount() = open.values.sum()
        /** Nothing open and nothing waiting to stop: the app can be forgotten. */
        fun done() = openCount() == 0 && paused.values.all { it == 0 }
    }

    private val apps = HashMap<String, App>()
    private val sessions = mutableListOf<Session>()
    private var screenOn = true
    private var resumeCount = 0L

    fun add(time: Long, type: Int, packageName: String, className: String) {
        if (time > end) return
        expireCovered(time)
        when (type) {
            RESUMED -> {
                if (!screenOn) turnScreen(true, time) // an app came to the front: the screen is on
                val app = apps.getOrPut(packageName) { App() }
                app.open.merge(className, 1, Int::plus)
                app.lastResumed = ++resumeCount
                if (app.sessionStart == null) app.sessionStart = time
            }
            PAUSED -> {
                val app = apps[packageName] ?: return
                if ((app.open[className] ?: 0) > 0) {
                    app.open.merge(className, -1, Int::plus)
                    app.paused.merge(className, 1, Int::plus)
                    if (app.openCount() == 0) leave(packageName, app, time)
                }
            }
            STOPPED, DESTROYED -> {
                val app = apps[packageName] ?: return
                val waiting = app.paused[className] ?: 0
                if (waiting > 0) {
                    // The normal end of a screen that was already paused.
                    app.paused[className] = if ((app.open[className] ?: 0) == 0) 0 else waiting - 1
                } else if ((app.open[className] ?: 0) > 0) {
                    // Stopped without ever being paused: it left the front now.
                    app.open.merge(className, -1, Int::plus)
                    if (app.openCount() == 0) leave(packageName, app, time)
                }
            }
            SCREEN_OFF -> turnScreen(false, time)
            SCREEN_ON -> turnScreen(true, time)
            SHUTDOWN, STARTUP -> {
                apps.forEach { (pkg, app) -> endSession(pkg, app, time) }
                apps.clear()
                screenOn = true
            }
            else -> return
        }
        // Forget apps that are fully closed, so each event only looks at a handful of apps.
        if (apps[packageName]?.done() == true) apps.remove(packageName)
        updateCovered(time)
    }

    /** Ends everything still open at [end] and returns the sessions, oldest first. */
    fun finish(): List<Session> {
        expireCovered(end)
        apps.forEach { (pkg, app) -> endSession(pkg, app, end) }
        apps.clear()
        return sessions.sortedBy { it.start }
    }

    private fun turnScreen(on: Boolean, time: Long) {
        if (on == screenOn) return
        screenOn = on
        if (on) {
            // Apps still open carry on from now.
            apps.values.forEach { if (it.openCount() > 0 && it.sessionStart == null) it.sessionStart = time }
        } else {
            apps.forEach { (pkg, app) -> endSession(pkg, app, time) }
        }
    }

    /** The app's last screen left the front (it may still have paused screens, e.g. a floating window). */
    private fun leave(pkg: String, app: App, time: Long) {
        endSession(pkg, app, time)
        app.coveredSince = null
    }

    private fun endSession(pkg: String, app: App, time: Long) {
        val began = app.sessionStart ?: return
        app.sessionStart = null
        val from = maxOf(began, start)
        val to = minOf(time, end)
        if (to > from && (packages == null || pkg in packages)) sessions += Session(pkg, from, to)
    }

    /** Marks every open app that isn't the one most recently brought to the front as covered. */
    private fun updateCovered(time: Long) {
        val top = apps.entries.filter { it.value.openCount() > 0 }.maxByOrNull { it.value.lastResumed }?.key
        apps.forEach { (pkg, app) ->
            if (app.openCount() == 0 || pkg == top) app.coveredSince = null
            else if (app.coveredSince == null) app.coveredSince = time
        }
    }

    /** Rule 4: closes apps covered for too long, from the moment they were covered. */
    private fun expireCovered(time: Long) {
        val it = apps.entries.iterator()
        while (it.hasNext()) {
            val (pkg, app) = it.next()
            val since = app.coveredSince ?: continue
            if (time - since > COVERED_GRACE_MS && app.openCount() > 0) {
                endSession(pkg, app, since)
                it.remove()
            }
        }
    }

    companion object {
        // Event types, as in android.app.usage.UsageEvents.Event (kept here so tests need no Android).
        const val RESUMED = 1
        const val PAUSED = 2
        const val SCREEN_ON = 15   // SCREEN_INTERACTIVE (Android 9+)
        const val SCREEN_OFF = 16  // SCREEN_NON_INTERACTIVE (Android 9+)
        const val STOPPED = 23     // Android 10+
        const val DESTROYED = 24   // Android 10+
        const val SHUTDOWN = 26    // DEVICE_SHUTDOWN (Android 10+)
        const val STARTUP = 27     // DEVICE_STARTUP (Android 10+)

        /** The event types this class looks at; the rest can be skipped while reading. */
        val TYPES = setOf(RESUMED, PAUSED, SCREEN_ON, SCREEN_OFF, STOPPED, DESTROYED, SHUTDOWN, STARTUP)

        /** How far before the start to read, so an app open at midnight is known. */
        const val LOOK_BACK_MS = 3 * 60 * 60_000L

        /** Rule 4: how long an app may be covered without news before it counts as closed. */
        const val COVERED_GRACE_MS = 60_000L
    }
}
