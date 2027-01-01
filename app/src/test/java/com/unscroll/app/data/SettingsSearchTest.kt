package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Search in Settings ([SettingsSearch]): what people type, and what should come first. */
class SettingsSearchTest {

    private fun first(query: String) = SettingsSearch.search(query).firstOrNull()?.id
    private fun ids(query: String) = SettingsSearch.search(query).map { it.id }

    @Test
    fun theWordsOnScreenAreFound() {
        assertEquals("sounds", first("sounds"))
        assertEquals("look", first("Dark"))
        assertEquals("bedtime", first("bedtime"))
        assertEquals("clear", first("Clear history"))
    }

    @Test
    fun relatedWordsAreFound() {
        assertEquals("parent_lock", first("kid"))
        assertEquals("parent_lock", first("password"))
        assertEquals("look", first("night mode"))
        assertEquals("look", first("change the colour"))
        assertEquals("autosave", first("google drive"))
        assertEquals("restore", first("new phone"))
        assertEquals("sounds", first("mute"))
        assertEquals("battery", first("battery"))
        assertEquals("strictness", first("block"))
        assertEquals("focus_timer", first("study"))
        assertEquals("passes", first("5 more minutes"))
    }

    @Test
    fun wholeQuestionsFindWhatTheyMean() {
        assertEquals("bedtime", first("how do I stop Instagram at night"))
        assertEquals("parent_lock", first("my kid keeps changing the limits"))
        assertEquals("reel_badge", first("hide the reel count"))
        assertTrue(first("it keeps stopping") in setOf("battery", "autostart"))
        assertEquals("restore", first("move my data to a new phone"))
        assertEquals("slow_down", first("reduce my time slowly"))
        assertEquals("weekend", first("different limit on saturday"))
    }

    @Test
    fun typosAndHalfTypedWordsAreFound() {
        assertEquals("look", first("drak"))
        assertEquals("notifications", first("notifcations"))
        assertEquals("parent_lock", first("pasword"))
        assertEquals("uninstall", first("uninstal"))
        assertEquals("notifications", first("noti"))
        assertEquals("strictness", first("stricter"))
        assertEquals("backup", first("backu"))
    }

    @Test
    fun wordFormsMatch() {
        assertEquals(SettingsSearch.stem("reminder"), SettingsSearch.stem("reminders"))
        assertEquals("count", SettingsSearch.stem("counting"))
        assertEquals("stop", SettingsSearch.stem("stopped"))
        assertEquals("scroll", SettingsSearch.stem("scrolling"))
        assertTrue(SettingsSearch.typo("notifcation", "notification"))
        assertTrue(SettingsSearch.typo("drak", "dark")) // two letters swapped
        assertFalse(SettingsSearch.typo("dark", "dark")) // the same word isn't a typo
        assertFalse(SettingsSearch.typo("bed", "red"))   // too short to guess
    }

    @Test
    fun nothingMeaningfulFindsNothing() {
        assertTrue(ids("").isEmpty())
        assertTrue(ids("how do I").isEmpty())
        assertTrue(ids("zzzz qqqq").isEmpty())
    }

    @Test
    fun findsTheNewPauseAndBeforeOpeningSettings() {
        assertEquals("idea_first", SettingsSearch.search("show an idea before opening").first().id)
        assertEquals("ask", SettingsSearch.search("ask how long").first().id)
        assertEquals("pause_style", SettingsSearch.search("step by step").first().id)
        assertEquals("pause_plan", SettingsSearch.search("when i'm bored").first().id)
        assertTrue("pause_style" in SettingsSearch.search("block screen").take(2).map { it.id })
        assertTrue("pause_style" in SettingsSearch.search("pause").map { it.id })
    }

    @Test
    fun hiddenEntriesAreLeftOut() {
        val all = SettingsSearch.search("reels shorts").map { it.id }
        assertTrue(SettingsSearch.ID_TRACKER in all)
        val without = SettingsSearch.search("reels shorts", hidden = setOf(SettingsSearch.ID_TRACKER)).map { it.id }
        assertFalse(SettingsSearch.ID_TRACKER in without)
    }

    @Test
    fun everySettingsEntryPointsToARealSection() {
        SettingsSearch.entries.filter { it.place == SettingsSearch.Place.SETTINGS }.forEach {
            assertTrue("${it.id}: ${it.section}", it.section in SettingsSearch.SECTIONS)
        }
        assertEquals(SettingsSearch.entries.size, SettingsSearch.entries.map { it.id }.toSet().size)
    }
}
