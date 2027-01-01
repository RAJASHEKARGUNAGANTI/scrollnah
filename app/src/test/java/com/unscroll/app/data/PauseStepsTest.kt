package com.unscroll.app.data

import com.unscroll.app.data.PauseSteps.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PauseStepsTest {
    private val ideas = listOf("Drink water", "Read a few pages", "Call someone")

    @Test
    fun oneQuestionAtATime() {
        assertEquals(Step.BREATHE, PauseSteps.step(breathingDone = false, locked = false, reason = null))
        assertEquals(Step.WHY, PauseSteps.step(breathingDone = true, locked = false, reason = null))
        assertEquals(Step.IDEA, PauseSteps.step(breathingDone = true, locked = false, reason = "Bored"))
    }

    @Test
    fun lockedScreensNeverAskWhy() {
        assertEquals(Step.BREATHE, PauseSteps.step(breathingDone = false, locked = true, reason = null))
        assertEquals(Step.IDEA, PauseSteps.step(breathingDone = true, locked = true, reason = null))
    }

    @Test
    fun plansSurviveSavingAndForgetRemovedIdeas() {
        val plan = mapOf("Bored" to "Read a few pages", "Pure habit" to "Drink water")
        assertEquals(plan, PauseSteps.parse(PauseSteps.format(plan)))
        assertTrue(PauseSteps.parse(null).isEmpty())
        assertTrue(PauseSteps.parse("Not a reason\tDrink water\nrubbish").isEmpty())
        assertEquals(mapOf("Pure habit" to "Drink water"), PauseSteps.keepOnly(plan, listOf("Drink water")))
    }

    @Test
    fun plannedIdeaOnlyIfItStillExists() {
        val plan = mapOf("Bored" to "Read a few pages", "Work thing" to "Gone")
        assertEquals("Read a few pages", PauseSteps.planned("Bored", plan, ideas))
        assertNull(PauseSteps.planned("Work thing", plan, ideas))
        assertNull(PauseSteps.planned("Pure habit", plan, ideas))
        assertNull(PauseSteps.planned(null, plan, ideas))
    }

    @Test
    fun printerLandsOnThePlannedIdeaFirstOnly() {
        repeat(30) { seed ->
            assertEquals("Call someone", IdeaSpin.next(ideas, null, emptyList(), Random(seed), first = "Call someone"))
            // The lever still gives another one.
            assertFalse(IdeaSpin.next(ideas, "Call someone", listOf("Call someone"), Random(seed), first = "Call someone") == "Call someone")
        }
        assertTrue(IdeaSpin.next(ideas, null, emptyList(), first = "Removed") in ideas)
    }

    @Test
    fun everyReasonHasItsOwnWords() {
        assertEquals(pauseReasons.size, pauseReasons.map(PauseSteps::ideaTitle).toSet().size)
        assertTrue(pauseReasons.all { PauseSteps.planTitle(it).startsWith("When ") })
    }
}
