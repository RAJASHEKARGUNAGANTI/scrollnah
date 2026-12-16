package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** The idea machine's rules ([IdeaSpin]). */
class IdeaSpinTest {

    private val ideas = listOf("Drink a glass of water", "Go for a walk", "Call a friend", "Read 2 pages")

    @Test
    fun neverLandsOnTheIdeaShowingNow() {
        repeat(50) { seed ->
            val next = IdeaSpin.next(ideas, current = "Go for a walk", shown = listOf("Go for a walk"), random = Random(seed))
            assertNotEquals("Go for a walk", next)
        }
    }

    @Test
    fun ideasNotShownYetComeFirst() {
        val shown = listOf("Drink a glass of water", "Go for a walk", "Call a friend")
        repeat(20) { seed ->
            assertEquals("Read 2 pages", IdeaSpin.next(ideas, "Call a friend", shown, Random(seed)))
        }
        // Once all were shown, any other one.
        val next = IdeaSpin.next(ideas, "Read 2 pages", ideas, Random(1))
        assertTrue(next in ideas && next != "Read 2 pages")
    }

    @Test
    fun oneIdeaOrNone() {
        assertEquals("Go for a walk", IdeaSpin.next(listOf("Go for a walk"), current = "Go for a walk", shown = emptyList()))
        assertNull(IdeaSpin.next(emptyList(), null, emptyList()))
    }

    @Test
    fun theLeverRestsAfterThreeSpins() {
        assertTrue(IdeaSpin.canPull(ideaCount = 4, pullsLeft = 3, spinning = false))
        assertFalse(IdeaSpin.canPull(ideaCount = 4, pullsLeft = 0, spinning = false))
        assertFalse(IdeaSpin.canPull(ideaCount = 4, pullsLeft = 2, spinning = true))
        assertFalse(IdeaSpin.canPull(ideaCount = 1, pullsLeft = 3, spinning = false))
        assertEquals("That's 3 spins. Go with this one!", IdeaSpin.hint(4, 0))
        assertEquals("Pull the lever for another idea (1 spin left)", IdeaSpin.hint(4, 1))
        assertEquals("Add more ideas in Settings > Do this instead", IdeaSpin.hint(1, 3))
        assertEquals("2 spins left", IdeaSpin.shortHint(4, 2))
        assertEquals("No spins left", IdeaSpin.shortHint(4, 0))
    }

    @Test
    fun theReelsShowEveryPictureAndDifferOnEachReel() {
        val first = (0 until IdeaKind.entries.size).map { IdeaSpin.filler(0, it) }.toSet()
        assertEquals(IdeaKind.entries.toSet(), first)
        assertNotEquals(IdeaSpin.filler(0, 5), IdeaSpin.filler(1, 5))
    }
}
