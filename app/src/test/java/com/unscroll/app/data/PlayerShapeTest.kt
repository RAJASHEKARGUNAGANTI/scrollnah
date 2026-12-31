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

    // LinkedIn's player for videos tapped in the feed (Nothing Phone 2a, LinkedIn 4.1.1288, 2026-12-31).
    private val window = PlayerShape.Box(1084, 2412)

    @Test
    fun linkedInFeedPlayerCoversTheWindow() {
        assertTrue(PlayerShape.fillsWindow(box(2328), window))
        // A video in the feed: 1042 x 1563, between the bars.
        assertFalse(PlayerShape.fillsWindow(PlayerShape.Box(1042, 1563), window))
        // The tallest a post can be between LinkedIn's top bar and the bottom of the screen.
        assertFalse(PlayerShape.fillsWindow(box(2412 - 242), window))
        assertFalse(PlayerShape.fillsWindow(box(0), PlayerShape.Box(1084, 0)))
    }

    @Test
    fun linkedInSwipeKeepsTheVisitGoing() {
        // One video leaving at the top, the next coming in, with the navigation bar's gap between them.
        val swipe = listOf(box(2328 - 1100), box(1016))
        assertTrue(PlayerShape.isSwipe(swipe, window, sinceFullMs = 300))
        // Back in the feed: tall posts share the screen too, but the last video is longer ago.
        assertFalse(PlayerShape.isSwipe(swipe, window, sinceFullMs = PlayerShape.SWIPE_MS))
        assertFalse(PlayerShape.isSwipe(swipe, window, sinceFullMs = Long.MAX_VALUE))
        assertFalse(PlayerShape.isSwipe(listOf(box(1563)), window, sinceFullMs = 300))
        assertFalse(PlayerShape.isSwipe(emptyList(), window, sinceFullMs = 300))
    }

    @Test
    fun smallPhoneWithThreeButtonsStillFits() {
        // 360 x 640 dp with a 48 dp navigation bar.
        assertTrue(PlayerShape.fillsWindow(PlayerShape.Box(720, 1184), PlayerShape.Box(720, 1280)))
    }
}
