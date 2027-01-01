package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdeaFirstTest {
    private val now = 1_800_000_000_000L

    @Test
    fun showsTheFirstTimeAndAfterAWhileAway() {
        assertTrue(IdeaFirst.shouldShow(null, now))
        assertTrue(IdeaFirst.shouldShow(now - 5 * 60_000L, now))
        assertTrue(IdeaFirst.shouldShow(now - 3 * 60 * 60_000L, now))
    }

    @Test
    fun quietWhileInTheAppAndOnAQuickReturn() {
        assertFalse(IdeaFirst.shouldShow(now, now))
        assertFalse(IdeaFirst.shouldShow(now - 1_000L, now))
        assertFalse(IdeaFirst.shouldShow(now - 4 * 60_000L, now))
    }

    @Test
    fun aClockSetBackDoesntSwitchItOff() {
        assertTrue(IdeaFirst.shouldShow(now + 60 * 60_000L, now))
    }

    @Test
    fun twoSwitchesShareOneListOfApps() {
        val apps = listOf("a", "b")
        assertEquals(emptySet<String>(), AskSettings(apps = apps).activeApps)
        AskSettings(on = true, apps = apps).let {
            assertEquals(setOf("a", "b"), it.howLongApps)
            assertEquals(emptySet<String>(), it.ideaApps)
            assertEquals(setOf("a", "b"), it.activeApps)
        }
        AskSettings(ideaFirst = true, apps = apps).let {
            assertEquals(emptySet<String>(), it.howLongApps)
            assertEquals(setOf("a", "b"), it.ideaApps)
            assertEquals(setOf("a", "b"), it.activeApps)
        }
    }
}
