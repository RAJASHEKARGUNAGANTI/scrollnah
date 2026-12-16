package com.unscroll.app.data

import com.unscroll.app.data.UsageSessions.Companion.DESTROYED
import com.unscroll.app.data.UsageSessions.Companion.PAUSED
import com.unscroll.app.data.UsageSessions.Companion.RESUMED
import com.unscroll.app.data.UsageSessions.Companion.SCREEN_OFF
import com.unscroll.app.data.UsageSessions.Companion.SCREEN_ON
import com.unscroll.app.data.UsageSessions.Companion.SHUTDOWN
import com.unscroll.app.data.UsageSessions.Companion.STARTUP
import com.unscroll.app.data.UsageSessions.Companion.STOPPED
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The sequences here are copied (times rounded) from a real phone's usage records, mostly a
 * Nothing Phone right after its Nothing OS 5 / Android 17 update, which skips "paused" at times.
 */
class UsageSessionsTest {

    private val ig = "com.instagram.android"
    private val home = "com.launcher"
    private val clock = "com.clock"
    private val s = 1_000L // one second

    private class Ev(val t: Long, val type: Int, val pkg: String, val cls: String)

    private fun ev(sec: Long, type: Int, pkg: String = "", cls: String = "Main") = Ev(sec * s, type, pkg, cls)

    /** Total seconds per app between [from] and [to] (seconds). */
    private fun seconds(events: List<Ev>, from: Long = 0, to: Long = 10_000, packages: Set<String>? = null): Map<String, Long> {
        val b = UsageSessions(from * s, to * s, packages)
        events.forEach { b.add(it.t, it.type, it.pkg, it.cls) }
        return b.finish().groupBy { it.packageName }.mapValues { (_, l) -> l.sumOf { it.end - it.start } / s }
    }

    @Test
    fun normalOpenAndClose() {
        val events = listOf(
            ev(100, RESUMED, ig), ev(160, PAUSED, ig), ev(160, RESUMED, home), ev(161, STOPPED, ig),
        )
        assertEquals(60L, seconds(events, to = 200)[ig])
    }

    @Test
    fun stoppedWithoutPausedEndsTheVisit() {
        // Clock opened at 10:00:07; the launcher came back at :12; the Clock was only "stopped" at :13.
        val events = listOf(
            ev(100, RESUMED, clock, "DeskClock"), ev(105, RESUMED, home), ev(106, STOPPED, clock, "DeskClock"),
        )
        // Before the fix this counted until now (3+ hours on the phone).
        assertEquals(6L, seconds(events, to = 5_000)[clock])
    }

    @Test
    fun anOldScreenStoppingDoesNotEndTheNewOne() {
        // Instagram swaps its main screen for a new one of the same kind; the old one stops a
        // second later, and the new one is used for 40 s (stopped without "paused").
        val events = listOf(
            ev(100, RESUMED, ig), ev(105, PAUSED, ig), ev(105, RESUMED, ig), ev(106, STOPPED, ig),
            ev(146, STOPPED, ig), ev(146, RESUMED, home),
        )
        assertEquals(46L, seconds(events, to = 500)[ig])
    }

    @Test
    fun theSameScreenPausedTwiceStillClosesLater() {
        // A screen paused, brought back, paused again and stopped once; a later visit that is
        // only "stopped" must still end there.
        val events = listOf(
            ev(100, RESUMED, ig), ev(101, PAUSED, ig), ev(101, RESUMED, ig), ev(102, PAUSED, ig),
            ev(102, RESUMED, ig, "Other"), ev(103, STOPPED, ig), ev(160, PAUSED, ig, "Other"),
            ev(160, RESUMED, home), ev(161, STOPPED, ig, "Other"),
            ev(200, RESUMED, ig), ev(230, STOPPED, ig), ev(230, RESUMED, home),
        )
        assertEquals(60L + 30L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun aQuickLookAtTheLauncherKeepsTheAppCounting() {
        // A swipe-home gesture brings the launcher up for 8 s; LinkedIn was never paused and
        // stays on screen, so its time goes on (as in Android's own totals).
        val events = listOf(
            ev(100, RESUMED, ig), ev(280, RESUMED, home), ev(288, PAUSED, home), ev(289, STOPPED, home),
            ev(363, RESUMED, home), ev(364, STOPPED, ig),
        )
        assertEquals(264L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun anAppWithNoEndAtAllStopsWhenCoveredForAMinute() {
        // No "paused" and no "stopped" ever came: the safety net ends it when another app took over.
        val events = listOf(ev(100, RESUMED, ig), ev(130, RESUMED, home), ev(400, PAUSED, home))
        assertEquals(30L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun screenOffEndsTheSessionAndScreenOnContinuesIt() {
        // The screen went off for 5 minutes with Instagram open, then on again without new app events.
        val events = listOf(
            ev(100, RESUMED, ig), ev(160, SCREEN_OFF), ev(460, SCREEN_ON), ev(490, PAUSED, ig),
        )
        assertEquals(90L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun aScreenBackFromADialogEndsWhenStoppedAfterGoingHome() {
        // Nothing Phone, 16 Dec: a permission dialog pauses YouTube for 6 s, YouTube comes back,
        // then the user goes home and YouTube is only "stopped". It used to stay open for 45 min.
        val yt = "com.youtube"
        val perm = "com.permissions"
        val events = listOf(
            ev(100, RESUMED, yt), ev(125, PAUSED, yt), ev(125, RESUMED, perm), ev(131, PAUSED, perm),
            ev(131, RESUMED, yt), ev(131, STOPPED, perm), ev(270, RESUMED, home), ev(272, STOPPED, yt),
            ev(273, SCREEN_OFF), ev(274, SCREEN_ON), ev(274, PAUSED, home), ev(274, STOPPED, home),
        )
        assertEquals(25L + 141L, seconds(events, to = 4_000)[yt])
    }

    @Test
    fun theLauncherBehindTheLockScreenIsNotTheScreenOn() {
        // Nothing Phone: right after the screen goes off, the launcher comes up behind the lock
        // screen for a second. An app still open must wait for the real "screen on".
        val events = listOf(
            ev(100, RESUMED, ig), ev(160, SCREEN_OFF), ev(160, RESUMED, home), ev(161, PAUSED, home),
            ev(161, STOPPED, home), ev(2_000, SCREEN_ON), ev(2_030, PAUSED, ig),
        )
        assertEquals(60L + 30L, seconds(events, to = 4_000)[ig])
    }

    @Test
    fun anAppComingToTheFrontMeansTheScreenIsOn() {
        // A phone that never writes "screen on" must not stop counting for good.
        val events = listOf(ev(50, SCREEN_OFF), ev(100, RESUMED, ig), ev(160, PAUSED, ig))
        assertEquals(60L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun anAppOpenAtTheStartCountsFromTheStart() {
        // Opened at 23:50, still open at midnight (start = 1 000 s here).
        val events = listOf(ev(400, RESUMED, ig), ev(1_300, PAUSED, ig))
        assertEquals(300L, seconds(events, from = 1_000, to = 2_000)[ig])
    }

    @Test
    fun aRestartClosesEverything() {
        val events = listOf(
            ev(100, RESUMED, ig), ev(200, SHUTDOWN), ev(260, STARTUP), ev(300, RESUMED, home),
        )
        assertEquals(100L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun onlyTheAskedAppsAreReturnedButOthersStillCount() {
        // The launcher isn't asked for, but it still covers Instagram (safety net).
        val events = listOf(ev(100, RESUMED, ig), ev(130, RESUMED, home))
        assertEquals(mapOf(ig to 30L), seconds(events, to = 1_000, packages = setOf(ig)))
    }

    @Test
    fun destroyedWithoutPausedAlsoEndsTheVisit() {
        val events = listOf(ev(100, RESUMED, ig), ev(150, DESTROYED, ig), ev(150, RESUMED, home))
        assertEquals(50L, seconds(events, to = 1_000)[ig])
    }

    @Test
    fun aFloatingWindowIsNotCounted() {
        // YouTube shrinks into picture-in-picture: paused, not stopped. Only time in front counts.
        val yt = "com.youtube"
        val events = listOf(ev(100, RESUMED, yt), ev(220, PAUSED, yt), ev(220, RESUMED, home))
        assertEquals(120L, seconds(events, to = 1_000)[yt])
    }
}
