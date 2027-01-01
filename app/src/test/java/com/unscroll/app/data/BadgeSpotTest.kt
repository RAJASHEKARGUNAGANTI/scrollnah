package com.unscroll.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BadgeSpotTest {

    // A 1080x2400 phone at 2.625 density: 6 dp from the sides, below the status bar, above the navigation bar.
    private val upright = BadgeSpot.Screen(1080, 2400, left = 16, top = 90, right = 16, bottom = 76)
    private val sideways = BadgeSpot.Screen(2400, 1080, left = 100, top = 16, right = 16, bottom = 76)
    private val w = 200
    private val h = 110
    private val density = 2.625f

    private fun off(x: Int, y: Int, speedX: Float = 0f, speedY: Float = 0f) =
        BadgeSpot.swipedOff(x, y, speedX, speedY, density, upright, w, h)

    @Test
    fun startsAtTheTopInTheMiddle() {
        assertEquals(440 to 90, BadgeSpot.corner(BadgeSpot.DEFAULT, upright, w, h))
    }

    @Test
    fun staysWhereItWasDropped() {
        val place = BadgeSpot.placeAt(700, 1500, upright, w, h)
        assertEquals(700 to 1500, BadgeSpot.corner(place, upright, w, h))
    }

    @Test
    fun aDropOverTheEdgeIsPutBackInside() {
        assertEquals(16 to 90, BadgeSpot.corner(BadgeSpot.placeAt(-30, 20, upright, w, h), upright, w, h))
        assertEquals(864 to 2214, BadgeSpot.corner(BadgeSpot.placeAt(900, 2350, upright, w, h), upright, w, h))
    }

    @Test
    fun aWiderNumberStaysOnTheScreenAtTheRightEdge() {
        val right = BadgeSpot.placeAt(864, 1000, upright, w, h)
        val (x, _) = BadgeSpot.corner(right, upright, 320, h) // "9" became "107/150"
        assertEquals(1080 - 16 - 320, x)
    }

    @Test
    fun keepsItsPlaceWhenThePhoneIsTurned() {
        val bottomRight = BadgeSpot.Place(1f, 1f)
        assertEquals(2400 - 16 - w to 1080 - 76 - h, BadgeSpot.corner(bottomRight, sideways, w, h))
        assertEquals(1080 - 16 - w to 2400 - 76 - h, BadgeSpot.corner(bottomRight, upright, w, h))
    }

    @Test
    fun aBadgeBiggerThanTheScreenDoesNotCrash() {
        val tiny = BadgeSpot.Screen(100, 80, 10, 10, 10, 10)
        assertEquals(10 to 10, BadgeSpot.corner(BadgeSpot.Place(1f, 1f), tiny, w, h))
        assertEquals(BadgeSpot.Place(0f, 0f), BadgeSpot.placeAt(50, 50, tiny, w, h))
    }

    @Test
    fun draggedWellPastAnEdgeGoesAway() {
        assertTrue(off(-80, 1000))      // left
        assertTrue(off(960, 1000))      // right
        assertTrue(off(400, -50))       // top
        assertTrue(off(400, 2340))      // bottom
        assertFalse(off(-40, 1000))     // only a little past it: put back inside
        assertFalse(off(440, 1000))
    }

    @Test
    fun aQuickFlickTowardsAnEdgeGoesAway() {
        assertTrue(off(440, 90, speedY = -3000f))  // up, from where it starts
        assertTrue(off(700, 1000, speedX = 6000f))
        assertFalse(off(440, 1200, speedY = -3000f)) // ends up in the middle of the screen
        assertFalse(off(860, 1000, speedX = 800f))   // placed at the edge with a slow finger
    }

    @Test
    fun aVeryShortFlickUsesItsAverageSpeed() {
        assertEquals(-3000f to 0f, BadgeSpot.flickSpeed(0f, 0f, dx = -300f, dy = 0f, tookMs = 100)) // nothing measured
        assertEquals(-5000f to 0f, BadgeSpot.flickSpeed(-5000f, 0f, dx = -300f, dy = 0f, tookMs = 100))
        assertEquals(0f to 0f, BadgeSpot.flickSpeed(0f, 0f, dx = -300f, dy = 0f, tookMs = 900)) // a drag that stopped
        assertEquals(0f to 0f, BadgeSpot.flickSpeed(0f, 0f, dx = 5f, dy = 0f, tookMs = 0))
    }

    @Test
    fun comesBackTheNextTimeTheAppIsOpened() {
        val away = BadgeAway()
        away.swipedAway("instagram")
        assertTrue(away.isAway)
        away.onAppInFront("launcher", passing = false)
        away.onOpened("instagram", closedForMs = 3_000) // straight back in
        assertFalse(away.isAway)
    }

    @Test
    fun staysAwayAfterALookAtTheComments() {
        val away = BadgeAway()
        away.swipedAway("instagram")
        away.onAppInFront("instagram", passing = false)
        away.onAppInFront("keyboard", passing = true)
        away.onOpened("instagram", closedForMs = 20_000)
        assertTrue(away.isAway)
        away.onOpened("instagram", closedForMs = ReelCounter.RESUME_MS) // a longer break = a new visit
        assertFalse(away.isAway)
    }

    @Test
    fun anotherAppsReelsShowTheBadgeAgain() {
        val away = BadgeAway()
        away.swipedAway("instagram")
        away.onOpened("youtube", closedForMs = 1_000)
        assertFalse(away.isAway)
    }

    @Test
    fun leavingBeforeTheSwipeDoesNotCount() {
        val away = BadgeAway()
        away.onAppInFront("launcher", passing = false)
        away.swipedAway("instagram")
        away.onOpened("instagram", closedForMs = 5_000)
        assertTrue(away.isAway)
    }
}
