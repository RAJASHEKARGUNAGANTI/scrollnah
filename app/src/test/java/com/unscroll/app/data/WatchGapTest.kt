package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class WatchGapTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private val names = mapOf("ig" to "Instagram", "yt" to "YouTube", "fb" to "Facebook")

    @Test
    fun countsOnlyTheLimitedAppTimeWhileTheBlockerWasStopped() {
        val stopped = at(11, 8)
        val back = at(11, 10)
        val sessions = listOf(
            Session("ig", at(11, 7, 50), at(11, 8, 20)), // open when it stopped: only the 20 min after count
            Session("yt", at(11, 9), at(11, 9, 12)),
            Session("ig", at(11, 9, 30), at(11, 9, 40))
        )
        val missed = WatchGap.missed(stopped, back, sessions, names)!!
        assertEquals(42, missed.minutes)
        assertEquals(listOf("Instagram", "YouTube"), missed.apps) // most used first
        assertEquals(stopped, missed.from)
        assertEquals(back, missed.until)
    }

    @Test
    fun theStartIsWhenTheFirstMissedAppOpened() {
        val missed = WatchGap.missed(at(11, 1), at(11, 9), listOf(Session("yt", at(11, 8, 5), at(11, 8, 50))), names)!!
        assertEquals(at(11, 8, 5), missed.from) // not 1 AM: the phone was asleep until then
        assertEquals(45, missed.minutes)
    }

    @Test
    fun saysNothingForShortStopsLittleUseOrAFreshInstall() {
        val sessions = listOf(Session("ig", at(11, 8), at(11, 9)))
        assertNull(WatchGap.missed(at(11, 8), at(11, 8, 9), sessions, names)) // a restart, under 10 min
        assertNull(WatchGap.missed(0L, at(11, 9), sessions, names)) // never ran before
        val little = listOf(Session("ig", at(11, 8, 30), at(11, 8, 34)))
        assertNull(WatchGap.missed(at(11, 8), at(11, 9), little, names)) // 4 min
        assertNull(WatchGap.missed(at(11, 8), at(11, 9), emptyList(), names)) // phone off or not used
    }

    @Test
    fun listsAppsShortly() {
        assertEquals("Instagram", WatchGap.appList(listOf("Instagram")))
        assertEquals("Instagram and YouTube", WatchGap.appList(listOf("Instagram", "YouTube")))
        assertEquals("Instagram, YouTube and 2 more", WatchGap.appList(listOf("Instagram", "YouTube", "Facebook", "X")))
    }

    @Test
    fun saysWhenItStartedInWordsThatStayTrue() {
        val found = at(11, 10)
        assertEquals("8:05 AM", WatchGap.fromLabel(at(11, 8, 5), found, zone))
        assertEquals("Thu 11:40 PM", WatchGap.fromLabel(at(10, 23, 40), found, zone)) // not "yesterday": read later too
    }
}
