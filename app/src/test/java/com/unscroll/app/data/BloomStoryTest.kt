package com.unscroll.app.data

import com.unscroll.app.data.BloomStory.Scene
import com.unscroll.app.data.GrowthStep.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BloomStoryTest {

    private val today = LocalDate.of(2026, 12, 1) // a Tuesday
    private fun d(daysAgo: Long) = today.minusDays(daysAgo).toString()
    private fun step(kind: Kind, daysAgo: Long, flowers: Int, days: Int) = GrowthStep(kind, d(daysAgo), flowers, days)

    @Test
    fun savesAndReadsBack() {
        val saved = BloomStory.Saved(1, 3, listOf(step(Kind.GROW, 2, 1, 4), step(Kind.SHRINK, 1, 1, 2)))
        val (from, text) = BloomStory.encode(saved)
        assertEquals(saved, BloomStory.decode(from, text))
        assertNull(BloomStory.decode(null, text))
        assertNull(BloomStory.decode("1,3", "nonsense"))
    }

    @Test
    fun keepsOnlyTheNewestStepsAndMovesTheStartAlong() {
        val steps = (0 until 70).map { GrowthStep(Kind.GROW, "2026-01-%02d".format(1 + it % 28), 0, it % 7) }
        val (from, text) = BloomStory.encode(BloomStory.Saved(0, 0, steps))
        val back = BloomStory.decode(from, text)!!
        assertEquals(BloomStory.MAX_STEPS, back.steps.size)
        assertEquals(steps[9].days, back.fromDays) // the pot right after the dropped steps
    }

    @Test
    fun goodDaysAreOneSmoothGrowthWithNoPopUp() {
        val saved = BloomStory.Saved(1, 2, listOf(step(Kind.GROW, 3, 1, 3), step(Kind.GROW, 2, 1, 4), step(Kind.GROW, 1, 1, 5)))
        val plan = BloomStory.plan(saved, today, null)
        assertEquals(listOf(Scene.Bud(1, 2, 5)), plan.scenes)
        assertNull(plan.popup)
        assertEquals(1 to 5, plan.endFlowers to plan.endDays)
    }

    @Test
    fun aNewFlowerOpensWithACelebration() {
        val saved = BloomStory.Saved(1, 6, listOf(step(Kind.FLOWER, 1, 2, 0)))
        val plan = BloomStory.plan(saved, today, null)
        assertEquals(listOf<Scene>(Scene.Bloom(2)), plan.scenes)
        assertEquals(BloomStory.Mood.CELEBRATE, plan.popup!!.mood)
        assertEquals("New flower!", plan.popup!!.title)
        assertTrue(plan.popup!!.text.contains("flower number 2"))
    }

    @Test
    fun twoFlowersWhileAway() {
        val steps = List(6) { step(Kind.GROW, 14L - it, 0, it + 1) } + step(Kind.FLOWER, 8, 1, 0) +
            List(6) { step(Kind.GROW, 7L - it, 1, it + 1) } + step(Kind.FLOWER, 1, 2, 0)
        val plan = BloomStory.plan(BloomStory.Saved(0, 0, steps), today, null)
        assertEquals("2 new flowers!", plan.popup!!.title)
        assertEquals(listOf(Scene.Bud(0, 0, 6), Scene.Bloom(1), Scene.Bud(1, 0, 6), Scene.Bloom(2)), plan.scenes)
        assertTrue(plan.seconds <= BloomStory.MAX_SECONDS)
    }

    @Test
    fun aLostFlowerIsCalm() {
        val saved = BloomStory.Saved(1, 2, listOf(step(Kind.LOST, 1, 0, 0)))
        val plan = BloomStory.plan(saved, today, null)
        assertEquals(listOf<Scene>(Scene.Lose(1)), plan.scenes)
        assertEquals(BloomStory.Mood.CALM, plan.popup!!.mood)
        assertEquals("A flower fell off", plan.popup!!.title)
        assertTrue(plan.popup!!.text.startsWith("Yesterday was a long one, and one of my flowers fell off."))
    }

    @Test
    fun aShrinkWarnsUntilTheWeekIsOver() {
        val saved = BloomStory.Saved(2, 4, listOf(step(Kind.SHRINK, 1, 2, 2)))
        val plan = BloomStory.plan(saved, today, missedOn = d(1)) // Monday: safe again next Monday
        assertEquals(listOf<Scene>(Scene.Bud(2, 4, 2)), plan.scenes)
        assertEquals("My bud shrank a little", plan.popup!!.title)
        assertEquals(
            "Yesterday went over your limit, so my bud lost a little growth. One more long day before next Monday and a flower falls off. You've got this. – Bloomy",
            plan.popup!!.text
        )
        // Fewer days away it's just the day; on the last day of the week "today"; after the week, no warning.
        assertTrue(BloomStory.plan(saved, today, missedOn = d(3)).popup!!.text.contains("before Saturday"))
        assertTrue(BloomStory.plan(saved, today, missedOn = d(6)).popup!!.text.contains("One more long day today"))
        assertTrue(!BloomStory.plan(saved, today, missedOn = d(7)).popup!!.text.contains("One more"))
    }

    @Test
    fun aFullPotGoesToTheGardenAndANewSeedStarts() {
        val saved = BloomStory.Saved(3, 6, listOf(step(Kind.POT, 1, 0, 0)))
        val plan = BloomStory.plan(saved, today, null)
        assertEquals(listOf<Scene>(Scene.FullPot), plan.scenes)
        assertEquals(0 to 0, plan.endFlowers to plan.endDays)
        assertTrue(plan.popup!!.toGarden)
    }

    @Test
    fun aMonthAwayIsShortAndEndsOnTheRealPot() {
        val steps = mutableListOf<GrowthStep>()
        var ago = 30L
        for (flower in 1..4) {
            repeat(6) { steps += step(Kind.GROW, ago--, flower - 1, it + 1) }
            steps += if (flower == 4) step(Kind.POT, ago--, 0, 0) else step(Kind.FLOWER, ago--, flower, 0)
        }
        steps += step(Kind.GROW, ago, 0, 1)
        val plan = BloomStory.plan(BloomStory.Saved(0, 0, steps), today, null)
        assertTrue(plan.seconds <= BloomStory.MAX_SECONDS)
        assertTrue(Scene.FullPot in plan.scenes)
        assertEquals(0 to 1, plan.endFlowers to plan.endDays)
        assertEquals("Full pot!", plan.popup!!.title)
    }
}
