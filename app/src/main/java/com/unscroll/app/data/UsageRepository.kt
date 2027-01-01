package com.unscroll.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import com.unscroll.app.PauseActivity
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.util.Calendar

/** One stretch of time an app was on screen. */
data class Session(val packageName: String, val start: Long, val end: Long)

/**
 * One app on the hidden "Count check" page (Settings > About, tap the version 5 times):
 * ScrollNah's own count next to Android's, for a screenshot when someone reports wrong numbers.
 */
data class CountCheck(
    val packageName: String,
    /** When Android's newest block began, or null if Android has no total for the app. */
    val blockBegin: Long?,
    /** ScrollNah's own finished visits in that block, before the safety net. */
    val oursInBlockMs: Long,
    /** Android's own total for that block (null = none). */
    val androidInBlockMs: Long?,
    /** Today since midnight, before the safety net. */
    val todayRawMs: Long,
    /** Today since midnight, as ScrollNah uses it. */
    val todayCheckedMs: Long,
)

/** Usage minutes for one calendar day. [hasData] is false if Android no longer keeps that day's history. */
data class DayTotal(val dayStart: Long, val minutes: Int, val hasData: Boolean)

/**
 * Reads real screen time from Android's UsageStatsManager.
 * Needs the "Usage access" special permission (see [hasUsageAccess]).
 */
class UsageRepository(context: Context) {

    private val appContext = context.applicationContext
    private val usageStatsManager =
        appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /** True once the user has switched ScrollNah on in Settings > Usage access. */
    fun hasUsageAccess(): Boolean {
        if (DemoMode.active) return true
        val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Minutes each app in [packages] has been on screen since midnight. Pass null for every app. */
    fun todayUsageMinutes(packages: Set<String>?): Map<String, Int> {
        if (DemoMode.active) return DemoMode.todayUsage(packages)
        val now = System.currentTimeMillis()
        val totals = mutableMapOf<String, Long>()
        readSessions(startOfDay(0), now, packages).sessions.forEach { s ->
            totals[s.packageName] = (totals[s.packageName] ?: 0L) + (s.end - s.start)
        }
        return totals.mapValues { (it.value / 60_000L).toInt() }
    }

    /** The numbers for the hidden "Count check" page (see [CountCheck]). */
    fun countCheck(packages: Set<String>): List<CountCheck> {
        if (packages.isEmpty() || DemoMode.active) return emptyList()
        val now = System.currentTimeMillis()
        val start = startOfDay(0)
        val totals = systemTotals(start, now, packages)
        val newest = totals.maxOfOrNull { it.begin }
        val raw = buildSessions(minOf(start, newest ?: start), now, packages).sessions
        val checked = readSessions(start, now, packages).sessions
        fun msBetween(list: List<Session>, from: Long, to: Long) =
            list.sumOf { (minOf(it.end, to) - maxOf(it.start, from)).coerceAtLeast(0L) }
        return packages.map { pkg ->
            val mine = raw.filter { it.packageName == pkg }
            val block = totals.find { it.packageName == pkg && it.begin == newest }
            CountCheck(
                packageName = pkg,
                blockBegin = block?.begin,
                // Finished visits only: Android adds the one going on when it ends.
                oursInBlockMs = if (block == null) 0L else msBetween(mine.filter { it.end < now }, block.begin, block.end),
                androidInBlockMs = block?.ms,
                todayRawMs = msBetween(mine, start, now),
                todayCheckedMs = msBetween(checked.filter { it.packageName == pkg }, start, now),
            )
        }
    }

    /** Each time an app in [packages] was on screen between [start] and [end] (for WatchGap). */
    fun sessionsBetween(start: Long, end: Long, packages: Set<String>): List<Session> {
        if (DemoMode.active) return emptyList()
        return readSessions(start, end, packages).sessions
    }

    /**
     * How many separate times each app was opened today.
     * Gaps under 5 seconds and ScrollNah's own pages don't start a new visit (see [Visits]).
     */
    fun todayOpenCounts(packages: Set<String>): Map<String, Int> {
        if (DemoMode.active) return DemoMode.openCounts(packages)
        val counts = mutableMapOf<String, Int>()
        val result = readSessions(startOfDay(0), System.currentTimeMillis(), packages, check = false)
        result.sessions
            .groupBy { it.packageName }
            .forEach { (pkg, sessions) ->
                var visits = 0
                var lastEnd: Long? = null // null = no visit yet
                sessions.sortedBy { it.start }.forEach { s ->
                    if (Visits.isNew(lastEnd, s.start, result.pages)) visits++
                    lastEnd = s.end
                }
                counts[pkg] = visits
            }
        return counts
    }

    /**
     * Total minutes across [packages] for each of the last [days] days (oldest first, today last).
     * Days older than Android's kept history are marked with hasData = false.
     */
    fun dailyTotals(packages: Set<String>, days: Int): List<DayTotal> {
        if (DemoMode.active) return DemoMode.dailyTotals(days)
        val dayStarts = (days - 1 downTo 0).map { startOfDay(it) }
        val result = readSessions(dayStarts.first(), System.currentTimeMillis(), packages)
        val firstKnown = result.firstEventTime

        return dayStarts.map { dayStart ->
            val dayEnd = dayStart + DAY_MS
            // Clip each session to this day, so one crossing midnight is split correctly.
            val ms = result.sessions.sumOf { s ->
                (minOf(s.end, dayEnd) - maxOf(s.start, dayStart)).coerceAtLeast(0L)
            }
            val hasData = firstKnown != null && firstKnown < dayEnd && dayStart >= dayStartOf(firstKnown)
            DayTotal(dayStart, (ms / 60_000L).toInt(), hasData)
        }
    }

    /**
     * Per-app minutes, opens, first use and minutes per hour for each of the last [days] days
     * (oldest first, today last). Days older than Android's kept history have hasData = false.
     */
    fun dayDetails(packages: Set<String>, days: Int): List<DayDetail> {
        if (DemoMode.active) return DemoMode.dayDetails(days)
        val dayStarts = (days - 1 downTo 0).map { startOfDay(it) }
        val result = readSessions(dayStarts.first(), System.currentTimeMillis(), packages)
        val firstKnown = result.firstEventTime
        return dayStarts.map { dayStart ->
            val dayEnd = dayStart + DAY_MS
            val hasData = firstKnown != null && firstKnown < dayEnd && dayStart >= dayStartOf(firstKnown)
            val overlapping = result.sessions.filter { it.end > dayStart && it.start < dayEnd }
            WeekStats.splitDay(overlapping, dayStart, dayEnd, hasData, result.pages)
        }
    }

    /**
     * Which of [packages] are on screen but not in front: a floating picture-in-picture
     * window or the other half of split screen (see [FloatingWindows]). Needs Android 10+,
     * which reports "stopped"; older phones return nothing.
     */
    fun floatingApps(packages: Set<String>, now: Long): Set<String> {
        if (packages.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptySet()
        val list = mutableListOf<ActivityEvent>()
        // Three hours back: a floating window makes no new events while it plays.
        val events = usageStatsManager.queryEvents(now - 3 * 60 * 60_000L, now)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName in packages) {
                list += ActivityEvent(event.packageName, event.className.orEmpty(), event.eventType, event.timeStamp)
            }
        }
        return FloatingWindows.visibleNotInFront(list, now)
    }

    /**
     * Reads the events between [from] and [to] and works out which app is in
     * front now. [current] is the answer from last time (null = nothing / unknown).
     */
    fun latestForegroundApp(from: Long, to: Long, current: String?): String? {
        var foreground = current
        val events = usageStatsManager.queryEvents(from, to)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageSessions.RESUMED -> foreground = event.packageName
                UsageSessions.PAUSED -> if (event.packageName == foreground) foreground = null
                // Some phones (Android 17 on Nothing OS 5) skip "paused" when the screen turns
                // off, so the screen going off (or a restart) also means nothing is in front.
                // "stopped" isn't used here: it can belong to an older screen of the same app.
                UsageSessions.SCREEN_OFF, UsageSessions.SHUTDOWN, UsageSessions.STARTUP -> foreground = null
            }
        }
        return foreground
    }

    /** [pages] = when ScrollNah's own Pause, idea and "Ask how long" pages were showing (see [Visits]). */
    private class SessionResult(val sessions: List<Session>, val pages: List<Session>, val firstEventTime: Long?)

    /**
     * The sessions of [packages] between [start] and [end], checked against Android's own
     * totals both ways ([UsageSafetyNet]) unless [check] is false. [packages] = null (every app, for
     * lists like "Add an app") is never checked.
     */
    private fun readSessions(start: Long, end: Long, packages: Set<String>?, check: Boolean = true): SessionResult {
        val raw = buildSessions(start, end, packages)
        if (!check || packages.isNullOrEmpty()) return raw
        val totals = systemTotals(start, end, packages)
        if (totals.isEmpty()) return raw
        // Android's first block may begin before [start] (e.g. yesterday 12:13 pm): its visits
        // before [start] are needed too. They never change, so they're read once and kept.
        val blockStart = totals.minOf { it.begin }
        val before = if (blockStart < start) sessionsBefore(blockStart, start, packages) else emptyList()
        val checked = UsageSafetyNet.check(before + raw.sessions, totals, openUntil = end)
            // Back to [start]..[end]: drop the visits before [start], clip time added across it.
            .mapNotNull { s -> Session(s.packageName, maxOf(s.start, start), minOf(s.end, end)).takeIf { it.end > it.start } }
        return SessionResult(checked, raw.pages, raw.firstEventTime)
    }

    /** Android's own per-app totals for its daily blocks overlapping [start]..[end] (see [SystemTotal]). */
    private fun systemTotals(start: Long, end: Long, packages: Set<String>): List<SystemTotal> {
        val stats = try {
            usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        } catch (e: Exception) {
            null
        } ?: return emptyList()
        return stats
            .filter { it.packageName in packages }
            // Only sensible blocks: about a day long, ending after [start].
            .filter { it.lastTimeStamp > it.firstTimeStamp && it.lastTimeStamp - it.firstTimeStamp <= MAX_BLOCK_MS && it.lastTimeStamp > start }
            .map { SystemTotal(it.packageName, it.firstTimeStamp, it.lastTimeStamp, it.totalTimeInForeground) }
    }

    /** Sessions between [from] and [to], both in the past; kept, as they can't change. */
    private fun sessionsBefore(from: Long, to: Long, packages: Set<String>): List<Session> {
        val key = Triple(from, to, packages)
        synchronized(beforeCache) { beforeCache[key]?.let { return it } }
        val sessions = buildSessions(from, to, packages).sessions
        synchronized(beforeCache) {
            beforeCache[key] = sessions
            while (beforeCache.size > 4) beforeCache.remove(beforeCache.keys.first())
        }
        return sessions
    }
    private val beforeCache = LinkedHashMap<Triple<Long, Long, Set<String>>, List<Session>>()

    /**
     * Walks through Android's raw usage events and turns them into on-screen sessions
     * (the rules are in [UsageSessions]). More accurate than the daily summary buckets,
     * which don't start at midnight. Reads a little before [start] so an app that was
     * already open then is counted from [start].
     */
    private fun buildSessions(start: Long, end: Long, packages: Set<String>?): SessionResult {
        val events = usageStatsManager.queryEvents(start - UsageSessions.LOOK_BACK_MS, end)
        val builder = UsageSessions(start, end, packages?.plus(Visits.PAGES))
        var firstEventTime: Long? = null
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (firstEventTime == null && event.timeStamp >= start) firstEventTime = event.timeStamp
            if (event.eventType in UsageSessions.TYPES) {
                val className = event.className.orEmpty()
                val page = event.packageName == appContext.packageName && className == PauseActivity::class.java.name
                builder.add(event.timeStamp, event.eventType, if (page) Visits.PAGES else event.packageName, className)
            }
        }
        val (pages, sessions) = builder.finish().partition { it.packageName == Visits.PAGES }
        return SessionResult(sessions, pages, firstEventTime)
    }

    companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000

        /** Android's daily blocks are 24 h (23 or 25 on a clock change); anything longer is ignored. */
        private const val MAX_BLOCK_MS = 26L * 60 * 60 * 1000

        /** Midnight [daysAgo] days ago, in local time. */
        fun startOfDay(daysAgo: Int): Long = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        /** Midnight of the day that contains [time]. */
        fun dayStartOf(time: Long): Long = Calendar.getInstance().apply {
            timeInMillis = time
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        /** Opens Settings > Usage access, jumping straight to ScrollNah where the phone supports it. */
        fun openUsageAccessSettings(context: Context) {
            val direct = Intent(
                Settings.ACTION_USAGE_ACCESS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
            try {
                context.startActivity(direct)
            } catch (e: Exception) {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        }
    }
}
