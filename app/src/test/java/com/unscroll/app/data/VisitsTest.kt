package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitsTest {
    private fun page(from: Int, to: Int) = Session(Visits.PAGES, from * 1000L, to * 1000L)

    @Test
    fun firstOpenAndALongGapAreNewVisits() {
        assertTrue(Visits.isNew(null, 0L))
        assertTrue(Visits.isNew(10_000L, 16_000L))
        assertFalse(Visits.isNew(10_000L, 14_000L))
    }

    @Test
    fun goingThroughAPageIsOneOpen() {
        // Opened at 0 s, the page covers it from 1 to 21 s, "Open" brings it back.
        assertFalse(Visits.isNew(1_000L, 21_000L, listOf(page(1, 21))))
        // Left from the page to the home screen, and opened a minute later: a new visit.
        assertTrue(Visits.isNew(1_000L, 81_000L, listOf(page(1, 21))))
    }

    @Test
    fun aPageForAnotherVisitDoesntHideThisOne() {
        assertTrue(Visits.isNew(1_000L, 200_000L, listOf(page(150, 199))))
        assertTrue(Visits.isNew(100_000L, 200_000L, listOf(page(1, 21))))
    }

    @Test
    fun theWeeklyReportCountsItOnceToo() {
        val sessions = listOf(Session("a", 0L, 1_000L), Session("a", 21_000L, 120_000L), Session("a", 300_000L, 400_000L))
        val day = 24L * 3_600_000L
        assertEquals(3, WeekStats.splitDay(sessions, 0L, day, true).apps.getValue("a").opens)
        assertEquals(2, WeekStats.splitDay(sessions, 0L, day, true, listOf(page(1, 21))).apps.getValue("a").opens)
    }
}
