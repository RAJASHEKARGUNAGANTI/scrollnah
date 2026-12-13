package com.unscroll.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sizes measured on a Nothing Phone 2a (1084 x 2412) in Facebook Lite, 2026-12-13. */
class PlayerShapeTest {
    private val k = PlayerShape.REELS_TALLNESS
    private fun box(h: Int) = PlayerShape.Box(1084, h)

    @Test
    fun reelsAreTallFeedVideosAreNot() {
        assertTrue(PlayerShape.isReels(listOf(box(1927)), k, visiting = false))   // Reels tab
        assertFalse(PlayerShape.isReels(listOf(box(1355)), k, visiting = false))  // a 4:5 video in the feed
        assertFalse(PlayerShape.isReels(listOf(box(1084)), k, visiting = false))  // a square one
        assertFalse(PlayerShape.isReels(emptyList(), k, visiting = true))
    }

    @Test
    fun mainFacebookReelsAreTallFullWidthButtons() {
        assertTrue(PlayerShape.isReels(listOf(box(2105)), k, visiting = false))  // Reels viewer
        assertFalse(PlayerShape.isReels(listOf(box(1355)), k, visiting = false)) // a reel in the feed
        assertFalse(PlayerShape.isReels(listOf(box(1316)), k, visiting = false)) // the same, half scrolled in
        // The feed's carousel of reel cards: tall, but not full width, so never looked at.
        assertFalse(PlayerShape.fullWidth(686, 1084))
        assertTrue(PlayerShape.fullWidth(1084, 1084))
        assertFalse(PlayerShape.fullWidth(1084, 0))
    }

    @Test
    fun duringASwipeTwoHalvesStillCount() {
        val halves = listOf(box(900), box(850))
        assertTrue(PlayerShape.isReels(halves, k, visiting = true))
        // Not enough to start Reels from the feed, where two videos can show at once.
        assertFalse(PlayerShape.isReels(halves, k, visiting = false))
        assertFalse(PlayerShape.fills(box(900), k))
        assertTrue(PlayerShape.fills(box(1927), k))
    }
}
