package com.unscroll.app.data

import com.unscroll.app.data.StreakCard.Day
import com.unscroll.app.data.db.DailySummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StreakCardTest {

    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun daysAreOldestFirstWithTodayLast() {
        val summaries = listOf(
            DailySummary("2026-12-14", usedMinutes = 50, limitMinutes = 60),  // yesterday: under
            DailySummary("2026-12-13", usedMinutes = 90, limitMinutes = 60),  // over
            DailySummary("2026-12-01", usedMinutes = 10, limitMinutes = 60),  // older than 14 days: left out
        )
        val days = StreakCard.days(summaries, today)
        assertEquals(14, days.size)
        assertEquals(Day.TODAY, days.last())
        assertEquals(Day.UNDER, days[12])
        assertEquals(Day.OVER, days[11])
        assertEquals(Day.NO_DATA, days[0]) // 2 Dec: nothing saved
    }

    @Test
    fun exactlyAtTheLimitCountsAsUnder() {
        val days = StreakCard.days(listOf(DailySummary("2026-12-14", 60, 60)), today)
        assertEquals(Day.UNDER, days[12])
    }

    @Test
    fun bestLine() {
        assertNull(StreakCard.bestLine(current = 0, best = 0))
        assertEquals("My best ever!", StreakCard.bestLine(current = 12, best = 12))
        assertEquals("My best: 12 days", StreakCard.bestLine(current = 3, best = 12))
        assertEquals("My best: 1 day", StreakCard.bestLine(current = 0, best = 1))
    }

    @Test
    fun goalNamesTheNextMilestoneAndAnUnearnedReward() {
        assertEquals(
            "2 more days to a 14-day streak, and Blobby gets a beanie.",
            StreakCard.goalLine(current = 12, best = 12, theme = MascotTheme.BLOBBY)
        )
        assertEquals(
            "1 more day to a 3-day streak, and Bloomy gets a lilac pot.",
            StreakCard.goalLine(current = 2, best = 2, theme = MascotTheme.BLOOMY)
        )
    }

    @Test
    fun noStreakYetOnlyMentionsAReward() {
        assertEquals("A 3-day streak and Bloomy gets a lilac pot.", StreakCard.goalLine(current = 0, best = 0, theme = MascotTheme.BLOOMY))
        // The lilac pot is already earned (best 9): nothing more to say than the card's "start one" line.
        assertNull(StreakCard.goalLine(current = 0, best = 9, theme = MascotTheme.BLOOMY))
    }

    @Test
    fun aRewardAlreadyEarnedIsNotPromisedAgain() {
        // Best was 20, so the 14-day beanie is already Blobby's.
        assertEquals("1 more day to a 14-day streak.", StreakCard.goalLine(current = 13, best = 20, theme = MascotTheme.BLOBBY))
        // No reward at 60 days.
        assertEquals("10 more days to a 60-day streak.", StreakCard.goalLine(current = 50, best = 50, theme = MascotTheme.BLOBBY))
    }

    @Test
    fun pastTheLastMilestone() {
        assertNull(StreakCard.nextMilestone(100))
        assertEquals("Over 100 days in a row. Legendary.", StreakCard.goalLine(101, 101, MascotTheme.BLOBBY))
        assertEquals(3, StreakCard.nextMilestone(0))
        assertEquals(7, StreakCard.nextMilestone(3))
    }
}
