package com.unscroll.app.data

import com.unscroll.app.data.GrowthStep.Kind
import com.unscroll.app.data.db.DailySummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class GrowthTest {

    private val start = LocalDate.of(2026, 10, 1)

    /** Builds consecutive days from [from]: true = under the limit, false = over. */
    private fun days(vararg under: Boolean, from: LocalDate = start) = under.mapIndexed { i, ok ->
        DailySummary(from.plusDays(i.toLong()).toString(), usedMinutes = if (ok) 30 else 90, limitMinutes = 60)
    }

    private fun good(n: Int) = BooleanArray(n) { true }
    private val yesterday = start.minusDays(1).toString()

    @Test
    fun sevenGoodDaysGrowOneFlower() {
        val result = Growth.advance(PotProgress(), days(*good(7)))
        assertEquals(PotProgress(1, 0, start.plusDays(6).toString()), result.progress)
        assertEquals(emptyList<String>(), result.finishedPots)
        assertEquals(1, result.newFlowers)
        assertEquals(List(6) { Kind.GROW } + Kind.FLOWER, result.steps.map { it.kind })
    }

    @Test
    fun sixGoodDaysAreNotEnough() {
        val result = Growth.advance(PotProgress(), days(*good(6)))
        assertEquals(0, result.progress.flowers)
        assertEquals(6, result.progress.daysTowardNext)
        assertEquals(0, result.newFlowers)
    }

    @Test
    fun oneBadDayOnlyShrinksTheBud() {
        val result = Growth.advance(PotProgress(2, 4, yesterday), days(false))
        assertEquals(PotProgress(2, 2, start.toString(), missedOn = start.toString()), result.progress)
        assertEquals(listOf(GrowthStep(Kind.SHRINK, start.toString(), 2, 2)), result.steps)
    }

    @Test
    fun aSecondBadDayWithinAWeekDropsTheNewestFlower() {
        val result = Growth.advance(PotProgress(2, 4, yesterday), days(false, true, false))
        assertEquals(1, result.progress.flowers)
        assertEquals(0, result.progress.daysTowardNext)
        assertNull(result.progress.missedOn) // a fresh start: the next long day only shrinks the bud again
        assertEquals(listOf(Kind.SHRINK, Kind.GROW, Kind.LOST), result.steps.map { it.kind })
        assertEquals(1, result.lostFlowers)
    }

    @Test
    fun badDaysAWeekApartOnlyShrinkTheBud() {
        val result = Growth.advance(PotProgress(2, 0, yesterday), days(false, *good(6), false))
        assertEquals(2, result.progress.flowers)
        assertEquals(Kind.SHRINK, result.steps.last().kind)
    }

    @Test
    fun aSecondBadDayWithNoFlowerRestartsTheBud() {
        val result = Growth.advance(PotProgress(0, 5, yesterday), days(false, false))
        assertEquals(PotProgress(0, 0, start.plusDays(1).toString()), result.progress)
        assertEquals(listOf(Kind.SHRINK, Kind.RESTART), result.steps.map { it.kind })
    }

    @Test
    fun aMissingDayPausesTheCount() {
        val before = PotProgress(2, 5, start.minusDays(2).toString()) // yesterday has no data
        val result = Growth.advance(before, days(true))
        assertEquals(2, result.progress.flowers)
        assertEquals(6, result.progress.daysTowardNext)
    }

    @Test
    fun missingDaysDontResetTheWarning() {
        // A long day, three days with no data, then another long day: still within the week.
        val first = Growth.advance(PotProgress(1, 3, yesterday), days(false))
        val second = Growth.advance(first.progress, days(false, from = start.plusDays(4)))
        assertEquals(0, second.progress.flowers)
        assertEquals(Kind.LOST, second.steps.single().kind)
    }

    @Test
    fun fourWeeksFillAPotWhichGoesToTheGardenAndANewSeedStarts() {
        val result = Growth.advance(PotProgress(), days(*good(28)))
        assertEquals(PotProgress(0, 0, start.plusDays(27).toString()), result.progress)
        assertEquals(listOf(start.plusDays(27).toString()), result.finishedPots)
        assertEquals(4, result.newFlowers)
        assertEquals(GrowthStep(Kind.POT, start.plusDays(27).toString(), 0, 0), result.steps.last())
    }

    @Test
    fun aFullPotSavedByAnOlderVersionStartsANewSeedTheNextDay() {
        val result = Growth.advance(PotProgress(4, 0, yesterday), days(true))
        assertEquals(0, result.progress.flowers)
        assertEquals(1, result.progress.daysTowardNext)
    }

    @Test
    fun daysAlreadyCountedAreSkipped() {
        val first = Growth.advance(PotProgress(), days(*good(3)))
        val again = Growth.advance(first.progress, days(*good(3)))
        assertEquals(first.progress, again.progress)
        assertEquals(emptyList<GrowthStep>(), again.steps)
    }
}
