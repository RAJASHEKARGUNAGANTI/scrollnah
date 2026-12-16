package com.unscroll.app.data

import com.unscroll.app.data.db.DayAppStat
import com.unscroll.app.data.db.DayHours
import android.content.Context
import com.unscroll.app.data.db.DailySummary
import com.unscroll.app.data.db.UnscrollDatabase
import com.unscroll.app.data.db.totalLimitOn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Current and best streak (full days under the limit), plus how today is going. */
data class StreakInfo(
    val current: Int,
    val best: Int,
    val todayUsed: Int,
    val todayLimit: Int
) {
    val todayOnTrack get() = todayLimit > 0 && todayUsed <= todayLimit

    companion object {
        val EMPTY = StreakInfo(0, 0, 0, 0)
    }
}

/**
 * Streaks: saves each finished day (used vs limit) to Room and works out the
 * current and best streak from those saved days.
 */
class StreakRepository(
    private val context: Context,
    private val usage: UsageRepository,
    private val db: UnscrollDatabase,
    private val growth: GrowthRepository
) {

    /** Daily totals (app time + website time) for the last [days] days, oldest first, today last. */
    suspend fun dailyTotalsWithWeb(packages: Set<String>, days: Int): List<DayTotal> {
        val appDays = usage.dailyTotals(packages, days)
        val webKeys = packages.map { Websites.usageKey(it) }.toSet()
        val webRows = db.featureDao()
            .usageBetween(dateOf(appDays.first().dayStart).toString(), dateOf(appDays.last().dayStart).toString())
            .filter { it.featureId in webKeys }
        return appDays.map { day ->
            val date = dateOf(day.dayStart).toString()
            val webMs = webRows.filter { it.date == date }.sumOf { it.millis }
            day.copy(minutes = day.minutes + (webMs / 60_000L).toInt())
        }
    }

    /**
     * Saves any finished days from the last week that aren't saved yet, then lets
     * Bloomy's pot grow from them. Safe to call often (app open, blocker service).
     */
    suspend fun recordFinishedDays() {
        saveFinishedDays()
        growth.update()
    }

    /** Only adds days that are missing. */
    private suspend fun saveFinishedDays() {
        if (DemoMode.active) return // demo streak days are seeded directly
        if (!usage.hasUsageAccess()) return
        val enabled = db.trackedAppDao().getAll().filter { it.enabled }
        if (enabled.isEmpty()) return
        val packages = enabled.map { it.packageName }.toSet()

        val installDay = UsageRepository.dayStartOf(
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        )
        val saved = db.dailySummaryDao().all().map { it.date }.toSet()
        // Normally only days since ScrollNah was installed count. After a reinstall with a restored
        // backup, the days between the backup and the install count too, so the streak isn't broken.
        val firstDay = countFrom(dateOf(installDay), saved)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        recountOnce(packages, firstDay)
        val newDays = dailyTotalsWithWeb(packages, days = 8)
            .dropLast(1) // today isn't finished yet
            .filter { it.hasData && it.dayStart >= firstDay }
            .map { day ->
                val date = dateOf(day.dayStart)
                DailySummary(date.toString(), day.minutes, enabled.totalLimitOn(date)) // that day's budget
            }
            .filter { it.date !in saved }
        if (newDays.isNotEmpty()) db.dailySummaryDao().upsertAll(newDays)
        saveDayDetails(packages, firstDay)
    }

    /**
     * Once after the 2.6.4 update, and again after 2.6.5: on some Android 17 phones 2.6.3 counted
     * apps as open long after they were closed, and 2.6.4 still did after a screen came back from a
     * dialog (see [UsageSessions]), so saved days could be far too high. This recounts
     * the finished days Android still remembers (about a week), keeping each day's saved limit,
     * and lets the Stats details for those days be read again. Bloomy's past growth stays as it is.
     */
    private suspend fun recountOnce(packages: Set<String>, firstDay: Long) {
        val prefs = context.getSharedPreferences(RECOUNT_PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(RECOUNT_KEY, 0) >= RECOUNT_VERSION) return
        val days = dailyTotalsWithWeb(packages, days = 8)
            .dropLast(1) // today isn't finished yet
            .filter { it.hasData && it.dayStart >= firstDay }
        val saved = db.dailySummaryDao().all().associateBy { it.date }
        val fixed = days.mapNotNull { day ->
            val old = saved[dateOf(day.dayStart).toString()] ?: return@mapNotNull null
            if (old.usedMinutes == day.minutes) null else old.copy(usedMinutes = day.minutes)
        }
        if (fixed.isNotEmpty()) db.dailySummaryDao().upsertAll(fixed)
        // Let saveDayDetails read these days' Stats details again right after.
        val dates = days.map { dateOf(it.dayStart).toString() }
        if (dates.isNotEmpty()) {
            db.dayStatsDao().deleteAppsOn(dates)
            db.dayStatsDao().deleteHoursOn(dates)
        }
        prefs.edit().putInt(RECOUNT_KEY, RECOUNT_VERSION).apply()
    }

    /**
     * Saves per-app numbers (minutes, opens, first use) and minutes per hour for finished days
     * Android still remembers, so the Stats screen can show them after Android forgets them.
     */
    private suspend fun saveDayDetails(packages: Set<String>, firstDay: Long) {
        val saved = db.dayStatsDao().savedDates().toSet()
        val details = usage.dayDetails(packages, days = DETAIL_DAYS)
            .dropLast(1) // today isn't finished yet
            .filter { it.hasData && it.dayStart >= firstDay && dateOf(it.dayStart).toString() !in saved }
        if (details.isEmpty()) return
        val webRows = db.featureDao().usageBetween(
            dateOf(details.first().dayStart).toString(), dateOf(details.last().dayStart).toString()
        )
        val apps = details.flatMap { day ->
            val date = dateOf(day.dayStart).toString()
            packages.mapNotNull { pkg ->
                val app = day.apps[pkg]
                // Website time counts too (it has no hours or opens, only minutes).
                val webMinutes = ((webRows.find { it.date == date && it.featureId == Websites.usageKey(pkg) }?.millis ?: 0L) / 60_000L).toInt()
                if (app == null && webMinutes == 0) null
                else DayAppStat(date, pkg, (app?.minutes ?: 0) + webMinutes, app?.opens ?: 0, app?.firstUseMinute)
            }
        }
        db.dayStatsDao().upsertApps(apps)
        db.dayStatsDao().upsertHours(details.map { DayHours.of(dateOf(it.dayStart).toString(), it.minutesByHour) })
    }

    /** Streak numbers plus today's live usage. */
    suspend fun currentInfo(): StreakInfo {
        val enabled = db.trackedAppDao().getAll().filter { it.enabled }
        val (current, best) = computeStreaks(db.dailySummaryDao().all(), LocalDate.now())
        if (enabled.isEmpty() || !usage.hasUsageAccess()) return StreakInfo(current, best, 0, 0)
        val today = dailyTotalsWithWeb(enabled.map { it.packageName }.toSet(), days = 1).last()
        return StreakInfo(current, best, today.minutes, enabled.totalLimitOn())
    }

    companion object {
        fun dateOf(dayStart: Long): LocalDate =
            Instant.ofEpochMilli(dayStart).atZone(ZoneId.systemDefault()).toLocalDate()

        /**
         * The first day whose usage may be saved. Usually the install day: days before it weren't
         * watched, so they shouldn't start a streak. But if saved days from before the install exist
         * (a restored backup, e.g. after reinstalling), the days right after the newest of them count
         * too: otherwise the gap between the backup and the install would break the streak.
         * Android only remembers about a week, so older gaps stay gaps.
         */
        fun countFrom(installDay: LocalDate, savedDates: Collection<String>): LocalDate {
            val newestBefore = savedDates.map { LocalDate.parse(it) }.filter { it < installDay }.maxOrNull()
                ?: return installDay
            return newestBefore.plusDays(1)
        }

        /**
         * current = run of under-limit days ending yesterday (no gaps allowed);
         * best = longest such run ever saved (at least [current]).
         */
        fun computeStreaks(days: List<DailySummary>, today: LocalDate): Pair<Int, Int> {
            val byDate = days.associateBy { LocalDate.parse(it.date) }

            var current = 0
            var day = today.minusDays(1)
            while (byDate[day]?.underLimit() == true) {
                current++
                day = day.minusDays(1)
            }

            var best = 0
            var run = 0
            var previous: LocalDate? = null
            for (d in days.sortedBy { it.date }) {
                val date = LocalDate.parse(d.date)
                run = if (d.underLimit() && previous != null && date == previous.plusDays(1) && run > 0) run + 1
                else if (d.underLimit()) 1 else 0
                best = maxOf(best, run)
                previous = date
            }
            return current to maxOf(best, current)
        }

        /** How far back Android's history is read for the Stats details (it keeps about 7-10 days). */
        private const val DETAIL_DAYS = 10

        /** The one-time recount after a counting fix (2.6.4 = 1, 2.6.5 = 2; raise it to recount again). */
        private const val RECOUNT_PREFS = "usage_recount"
        private const val RECOUNT_KEY = "done_version"
        private const val RECOUNT_VERSION = 2

        /** Streak lengths the mascot celebrates. */
        val MILESTONES = listOf(3, 7, 14, 30, 60, 100)
    }
}
