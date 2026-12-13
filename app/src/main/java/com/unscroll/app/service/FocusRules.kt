package com.unscroll.app.service

import android.content.Context
import android.content.SharedPreferences
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Why a limited app is paused. OPENS = opened more times today than the user allows. */
/** Why something is paused. REELS = the daily reels limit (see [com.unscroll.app.data.ReelLimit]). */
/** Why the Pause screen is up. ASK_*: "Ask how long" (the picked time is up / 3 picks used in 2 hours). */
enum class PauseReason { LIMIT, BEDTIME, FOCUS, OPENS, WORK, REELS, ASK_TIME_UP, ASK_BLOCKED;
    val isAsk: Boolean get() = this == ASK_TIME_UP || this == ASK_BLOCKED
}

/**
 * Focus sessions ("lock my apps for 1 hour"), the bedtime schedule and work hours.
 *
 * Stored in SharedPreferences (like [Allowances]) because the blocker checks
 * them every second and needs a quick, synchronous read.
 */
object FocusRules {

    /** Bedtime schedule; times are minutes after midnight (22:00 = 1320). */
    data class Bedtime(val enabled: Boolean, val startMinutes: Int, val endMinutes: Int) {
        companion object {
            val DEFAULT = Bedtime(enabled = false, startMinutes = 22 * 60, endMinutes = 7 * 60)
        }
    }

    /** Work hours on some days of the week; times are minutes after midnight (may cross it, for night shifts). */
    data class WorkHours(val enabled: Boolean, val startMinutes: Int, val endMinutes: Int, val days: Set<DayOfWeek>) {
        companion object {
            val WEEKDAYS = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
            val DEFAULT = WorkHours(enabled = false, startMinutes = 9 * 60, endMinutes = 17 * 60, days = WEEKDAYS)
        }

        /** True if [at] is inside these work hours. A shift past midnight belongs to the day it started. */
        fun covers(at: LocalDateTime): Boolean {
            if (!enabled || startMinutes == endMinutes) return false
            val m = at.hour * 60 + at.minute
            val day = at.dayOfWeek
            return if (startMinutes < endMinutes) day in days && m in startMinutes until endMinutes
            else (day in days && m >= startMinutes) || (day.minus(1) in days && m < endMinutes)
        }
    }

    private lateinit var prefs: SharedPreferences

    /** Called once from UnscrollApplication.onCreate. */
    fun init(context: Context) {
        prefs = context.getSharedPreferences("focus", Context.MODE_PRIVATE)
    }

    // ---- Focus session ----

    fun startFocus(minutes: Int) {
        prefs.edit()
            .putLong("focus_until", System.currentTimeMillis() + minutes * 60_000L)
            .putInt("focus_minutes", minutes) // for the full-screen timer's ring
            .apply()
    }

    /** When the running focus ends, in milliseconds (0 = none). */
    fun focusEndsAt(): Long = prefs.getLong("focus_until", 0L)

    /** How long the running focus was set for, in minutes (0 if unknown). */
    fun focusLengthMinutes(): Int = prefs.getInt("focus_minutes", 0)

    /** The full-screen focus timer when focus starts from Home: ask each time, always show it, or never. */
    enum class TimerChoice { ASK, ALWAYS, NEVER }

    var timerChoice: TimerChoice
        get() = TimerChoice.entries.getOrElse(prefs.getInt("focus_timer", 0)) { TimerChoice.ASK }
        set(value) = prefs.edit().putInt("focus_timer", value.ordinal).apply()

    /** The last length picked with Home's "Custom", so the picker starts there next time. */
    var customMinutes: Int
        get() = prefs.getInt("focus_custom", 45)
        set(value) = prefs.edit().putInt("focus_custom", value).apply()

    // Custom focus lengths: 5 min to 4 hours (Beast mode can't end focus early, so not longer).
    const val CUSTOM_MIN_MINUTES = 5
    const val CUSTOM_MAX_MINUTES = 240

    /**
     * One step longer: the next 5 minutes up to 1 hour, then the next quarter hour. A typed length
     * first lands on that grid (41 -> 45, 63 -> 75), so the buttons always give neat times.
     */
    fun customStepUp(minutes: Int): Int {
        val next = if (minutes < 60) (minutes / 5 + 1) * 5 else (minutes / 15 + 1) * 15
        return next.coerceIn(CUSTOM_MIN_MINUTES, CUSTOM_MAX_MINUTES)
    }

    /** One step shorter, the same way down (41 -> 40, 63 -> 60, 75 -> 60, 60 -> 55). */
    fun customStepDown(minutes: Int): Int {
        val previous = if (minutes <= 60) (minutes - 1) / 5 * 5 else (minutes - 1) / 15 * 15
        return previous.coerceIn(CUSTOM_MIN_MINUTES, CUSTOM_MAX_MINUTES)
    }

    /** A typed length that can be used (5 min to 4 hours), else null. */
    fun customFromText(text: String): Int? = text.toIntOrNull()?.takeIf { it in CUSTOM_MIN_MINUTES..CUSTOM_MAX_MINUTES }

    fun endFocus() = prefs.edit().remove("focus_until").apply()

    /** Milliseconds of focus left (0 when no session is running). */
    fun focusRemainingMs(): Long = (prefs.getLong("focus_until", 0L) - System.currentTimeMillis()).coerceAtLeast(0L)

    fun focusActive(): Boolean = focusRemainingMs() > 0

    // ---- Bedtime ----

    fun bedtime(): Bedtime = Bedtime(
        enabled = prefs.getBoolean("bed_enabled", Bedtime.DEFAULT.enabled),
        startMinutes = prefs.getInt("bed_start", Bedtime.DEFAULT.startMinutes),
        endMinutes = prefs.getInt("bed_end", Bedtime.DEFAULT.endMinutes)
    )

    fun setBedtime(b: Bedtime) {
        prefs.edit()
            .putBoolean("bed_enabled", b.enabled)
            .putInt("bed_start", b.startMinutes)
            .putInt("bed_end", b.endMinutes)
            .apply()
    }

    /** True if [now] falls inside the bedtime window (which may cross midnight, e.g. 22:00-07:00). */
    fun bedtimeActive(now: LocalTime = LocalTime.now()): Boolean {
        val b = bedtime()
        if (!b.enabled || b.startMinutes == b.endMinutes) return false
        val m = now.hour * 60 + now.minute
        return if (b.startMinutes < b.endMinutes) m in b.startMinutes until b.endMinutes
        else m >= b.startMinutes || m < b.endMinutes
    }

    // ---- Work hours ----

    fun workHours(): WorkHours = WorkHours(
        enabled = prefs.getBoolean("work_enabled", WorkHours.DEFAULT.enabled),
        startMinutes = prefs.getInt("work_start", WorkHours.DEFAULT.startMinutes),
        endMinutes = prefs.getInt("work_end", WorkHours.DEFAULT.endMinutes),
        // Saved as day numbers, e.g. "12345" = Monday to Friday.
        days = prefs.getString("work_days", null)
            ?.mapNotNull { it.digitToIntOrNull()?.takeIf { n -> n in 1..7 }?.let(DayOfWeek::of) }?.toSet()
            ?: WorkHours.DEFAULT.days
    )

    fun setWorkHours(w: WorkHours) {
        prefs.edit()
            .putBoolean("work_enabled", w.enabled)
            .putInt("work_start", w.startMinutes)
            .putInt("work_end", w.endMinutes)
            .putString("work_days", w.days.sorted().joinToString("") { it.value.toString() })
            .apply()
    }

    fun workHoursActive(now: LocalDateTime = LocalDateTime.now()): Boolean = workHours().covers(now)

    /** The rule pausing limited apps right now, or null. Focus wins over bedtime, bedtime over work hours. */
    fun activeRule(): PauseReason? = when {
        focusActive() -> PauseReason.FOCUS
        bedtimeActive() -> PauseReason.BEDTIME
        workHoursActive() -> PauseReason.WORK
        else -> null
    }

    /** 1320 -> "10:00 PM" (in the phone's locale). */
    fun formatTime(minutes: Int): String =
        LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
}
