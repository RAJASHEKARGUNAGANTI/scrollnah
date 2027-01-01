package com.unscroll.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * An app the user picked in Limits, with its daily budget.
 * [weekendLimitMinutes] = a different budget on Saturday and Sunday (null = same every day).
 * [breakMinutes] = its own break reminder time (null = use the general one).
 * [maxOpens] = how many times a day it may be opened (null = no open limit).
 */
@Entity(tableName = "tracked_apps")
data class TrackedApp(
    @PrimaryKey val packageName: String,
    val appName: String,
    val limitMinutes: Int,
    val enabled: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
    val breakMinutes: Int? = null,
    val weekendLimitMinutes: Int? = null,
    val maxOpens: Int? = null
) {
    /** The budget for [date]: the weekend one on Saturday and Sunday (if set), else the normal one. */
    fun limitOn(date: LocalDate = LocalDate.now()): Int =
        if (weekendLimitMinutes != null && isWeekend(date)) weekendLimitMinutes else limitMinutes
}

fun isWeekend(date: LocalDate): Boolean =
    date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

/** Sum of the enabled apps' budgets for [date]. */
fun List<TrackedApp>.totalLimitOn(date: LocalDate = LocalDate.now()): Int =
    filter { it.enabled }.sumOf { it.limitOn(date) }

/**
 * A shared budget: apps that get one daily limit together, e.g. "Social" = Instagram + Snapchat, 60 min.
 * Each app keeps its own limit too. [packages] = the member apps' package names, comma-separated.
 */
@Entity(tableName = "app_groups")
data class AppGroup(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val limitMinutes: Int,
    val enabled: Boolean = true,
    val packages: String = ""
) {
    fun members(): Set<String> = packages.split(',').filter { it.isNotBlank() }.toSet()

    fun withMembers(members: Collection<String>): AppGroup = copy(packages = members.sorted().joinToString(","))

    /** Today's minutes for the group: its members whose own limit is switched on ([enabledApps]). */
    fun usedMinutes(usedByApp: Map<String, Int>, enabledApps: Set<String>): Int =
        members().filter { it in enabledApps }.sumOf { usedByApp[it] ?: 0 }
}

/** Daily budget for an in-app feature like Instagram Reels or YouTube Shorts. */
@Entity(tableName = "feature_limits")
data class FeatureLimit(
    @PrimaryKey val featureId: String,
    val limitMinutes: Int,
    val enabled: Boolean,
    /**
     * Only on the daily reels number's row ([com.unscroll.app.data.ReelLimit.ID]): the Reels/Shorts
     * features left out of that number, comma-separated ("" = all of them count).
     */
    @ColumnInfo(defaultValue = "") val notCounted: String = ""
)

/**
 * How long a feature was on screen on one day (date is "yyyy-MM-dd"), and for Reels/Shorts
 * about how many videos were scrolled ([views], counted by the tracker; 0 for websites).
 */
@Entity(tableName = "feature_usage", primaryKeys = ["date", "featureId"])
data class FeatureUsage(
    val date: String,
    val featureId: String,
    val millis: Long,
    @ColumnInfo(defaultValue = "0") val views: Int = 0
)

/** One answer on the Pause screen: why the user was opening the app and what they chose. */
@Entity(tableName = "pause_log")
data class PauseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val reason: String?,
    val openedAnyway: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val idea: String? = null, // the "Do this instead" idea picked with "I'll do it" (2.6.5)
    /** True = an answer on the lime page before an app opened ("Show an idea first", 2.6.6), not on the Pause screen. */
    @ColumnInfo(defaultValue = "0") val beforeOpen: Boolean = false
)

/**
 * One finished day: minutes on limited apps (app + website time) vs the total
 * daily limit at that time. Saved so streaks don't depend on Android's short
 * (~1 week) usage history.
 */
@Entity(tableName = "daily_summary")
data class DailySummary(
    @PrimaryKey val date: String, // "yyyy-MM-dd"
    val usedMinutes: Int,
    val limitMinutes: Int
) {
    fun underLimit() = usedMinutes <= limitMinutes
}

/**
 * Break reminder history: one row when a reminder is shown ("shown") and one when
 * the user answers it ("break" or "snooze"). For the weekly report later.
 */
@Entity(tableName = "break_log")
data class BreakLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val sessionMinutes: Int,
    val action: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val SHOWN = "shown"
        const val BREAK = "break"
        const val SNOOZE = "snooze"
    }
}

/**
 * One limited app on one finished day: minutes (app + website), how many times it was
 * opened, and the first time it was opened after 4 AM ([firstUseMinute] = minutes after
 * midnight, null = not used). ScrollNah saves these itself because Android only keeps
 * detailed history for about a week. Used by the Stats screen.
 */
@Entity(tableName = "day_app_stats", primaryKeys = ["date", "packageName"])
data class DayAppStat(
    val date: String, // "yyyy-MM-dd"
    val packageName: String,
    val minutes: Int,
    val opens: Int,
    val firstUseMinute: Int?
)

/**
 * Minutes on limited apps in each hour of one finished day, saved as 24 numbers
 * ("0,0,5,..."; hour 0 = midnight to 1 AM). A row also means "we have data for that day".
 */
@Entity(tableName = "day_hours")
data class DayHours(
    @PrimaryKey val date: String, // "yyyy-MM-dd"
    val hourMinutes: String
) {
    fun minutesByHour(): IntArray =
        hourMinutes.split(',').map { it.toIntOrNull() ?: 0 }.let { list -> IntArray(24) { list.getOrElse(it) { 0 } } }

    companion object {
        fun of(date: String, minutesByHour: IntArray) = DayHours(date, minutesByHour.joinToString(","))
    }
}

/** A finished Bloomy pot (4 flowers) in the user's garden. Never deleted. */
@Entity(tableName = "garden_pots")
data class GardenPot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val completedOn: String, // "yyyy-MM-dd"
    val flowers: Int = 4
)
