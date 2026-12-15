package com.unscroll.app.data

import com.unscroll.app.data.db.DailySummary
import java.time.LocalDate

/**
 * What the "My streak" card says. It's one of the week-in-review cards, and tapping a streak
 * anywhere (Home, Stats, the milestone pop-up, the widget, the evening streak note) opens it.
 * Pure Kotlin, so it's unit-tested.
 */
object StreakCard {
    /** One dot in the card's "last 2 weeks" row. */
    enum class Day { UNDER, OVER, NO_DATA, TODAY }

    /** The last [count] days, oldest first; the last one is today (not finished yet). */
    fun days(summaries: List<DailySummary>, today: LocalDate, count: Int = 14): List<Day> {
        val byDate = summaries.associateBy { it.date }
        return (count - 1 downTo 0).map { back ->
            if (back == 0) Day.TODAY
            else when (byDate[today.minusDays(back.toLong()).toString()]?.underLimit()) {
                true -> Day.UNDER
                false -> Day.OVER
                null -> Day.NO_DATA
            }
        }
    }

    /** "1 day" / "12 days". */
    fun count(days: Int) = if (days == 1) "1 day" else "$days days"

    /** The pill under the number: "My best ever!" or "My best: 12 days" (none before any streak). */
    fun bestLine(current: Int, best: Int): String? = when {
        best <= 0 -> null
        current >= best -> "My best ever!"
        else -> "My best: ${count(best)}"
    }

    /** The next milestone the streak is heading for (3, 7, 14, 30, 60, 100), or null after 100. */
    fun nextMilestone(current: Int): Int? = StreakRepository.MILESTONES.firstOrNull { it > current }

    /**
     * What's next, e.g. "2 more days to a 14-day streak, and Blobby gets a beanie."
     * A hat or pot colour is mentioned only if it isn't unlocked yet (rewards follow the best streak).
     * With no streak (the card already says "stay under today to start one") only a reward is worth a line.
     */
    fun goalLine(current: Int, best: Int, theme: MascotTheme): String? {
        val next = nextMilestone(current) ?: return "Over 100 days in a row. Legendary."
        val reward = MascotReward.forTheme(theme).firstOrNull { it.unlockDays == next && best < next }
        val gift = reward?.let { "${theme.mascotName} gets a ${it.title.lowercase()}" }
        if (current == 0) return gift?.let { "A $next-day streak and $it." }
        val toGo = next - current
        val days = if (toGo == 1) "1 more day" else "$toGo more days"
        return "$days to a $next-day streak" + (gift?.let { ", and $it" } ?: "") + "."
    }
}
