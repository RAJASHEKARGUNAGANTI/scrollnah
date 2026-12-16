package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class UsageSafetyNetTest {

    private val yt = "com.youtube"
    private val ig = "com.instagram"
    private val min = 60_000L

    private fun s(pkg: String, fromMin: Long, toMin: Long) = Session(pkg, fromMin * min, toMin * min)
    private fun minutes(list: List<Session>, pkg: String) = list.filter { it.packageName == pkg }.sumOf { it.end - it.start } / min

    @Test
    fun aVisitThatNeverEndedIsCutToAndroidsTotal() {
        // 16 Dec on a Nothing Phone: YouTube looked open for 45 min after a 1-min visit;
        // Android's own total for the block was 14 min.
        val sessions = listOf(s(yt, 100, 103), s(yt, 200, 210), s(yt, 300, 345))
        val out = UsageSafetyNet.trim(sessions, listOf(SystemTotal(yt, 0, 1_000 * min, 14 * min)), openUntil = 2_000 * min)
        assertEquals(14L, minutes(out, yt))
        // The longest visit took the cut; the others stay whole.
        assertEquals(listOf(s(yt, 100, 103), s(yt, 200, 210), s(yt, 300, 301)), out)
    }

    @Test
    fun smallDifferencesAreLeftAlone() {
        val sessions = listOf(s(ig, 100, 118))
        val totals = listOf(SystemTotal(ig, 0, 1_000 * min, 17 * min + 20_000))
        assertEquals(sessions, UsageSafetyNet.trim(sessions, totals, openUntil = 2_000 * min))
    }

    @Test
    fun neverAddsTime() {
        val sessions = listOf(s(ig, 100, 110))
        val totals = listOf(SystemTotal(ig, 0, 1_000 * min, 40 * min))
        assertEquals(sessions, UsageSafetyNet.trim(sessions, totals, openUntil = 2_000 * min))
    }

    @Test
    fun theVisitGoingOnNowIsNeverCut() {
        // Instagram has been open for 30 min and still is: Android adds that only when it ends.
        val sessions = listOf(s(ig, 100, 105), s(ig, 470, 500))
        val totals = listOf(SystemTotal(ig, 0, 500 * min, 5 * min))
        assertEquals(sessions, UsageSafetyNet.trim(sessions, totals, openUntil = 500 * min))
    }

    @Test
    fun anAppWithoutAnAndroidTotalIsLeftAlone() {
        val sessions = listOf(s(ig, 100, 160))
        val totals = listOf(SystemTotal(yt, 0, 1_000 * min, 0))
        assertEquals(sessions, UsageSafetyNet.trim(sessions, totals, openUntil = 2_000 * min))
    }

    @Test
    fun onlyTimeInsideTheBlockIsCut() {
        // A visit from 9:00 to 11:00 counted, the block ends at 10:00 with 10 min in it:
        // the part after the block stays as it is.
        val sessions = listOf(s(yt, 540, 660))
        val totals = listOf(SystemTotal(yt, 0, 600 * min, 10 * min))
        val out = UsageSafetyNet.trim(sessions, totals, openUntil = 2_000 * min)
        assertEquals(listOf(s(yt, 540, 550), s(yt, 600, 660)), out)
    }

    @Test
    fun eachBlockIsCheckedOnItsOwn() {
        // Two blocks: the first is right, the second has 50 extra minutes.
        val sessions = listOf(s(yt, 100, 120), s(yt, 1_500, 1_560))
        val totals = listOf(
            SystemTotal(yt, 0, 1_440 * min, 20 * min),
            SystemTotal(yt, 1_440 * min, 2_880 * min, 10 * min),
        )
        val out = UsageSafetyNet.trim(sessions, totals, openUntil = 3_000 * min)
        assertEquals(listOf(s(yt, 100, 120), s(yt, 1_500, 1_510)), out)
    }
}
