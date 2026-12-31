package com.unscroll.app.data

/**
 * Facebook Lite's video player has the same name in Reels and in the news feed, so its shape tells
 * them apart: in Reels it nearly fills the screen (about 1.8 times taller than wide on a 20:9
 * phone, about 1.55 on an 18:9 one), in the feed it's at most a 4:5 video (1.25). Plain Kotlin, tested.
 */
object PlayerShape {
    const val REELS_TALLNESS = 1.4f

    /** A visible player's size on screen, in pixels (already cut to what's visible). */
    data class Box(val width: Int, val height: Int)

    /**
     * Is this the Reels viewer? One player tall enough. While a Reels visit is on ([visiting]), two
     * players share the screen during a swipe, each cut short, so their heights count together.
     */
    fun isReels(players: List<Box>, minTallness: Float, visiting: Boolean): Boolean {
        val width = players.maxOfOrNull { it.width } ?: return false
        if (width <= 0) return false
        val tall = { h: Int -> h >= width * minTallness }
        return players.any { tall(it.height) } || (visiting && tall(players.sumOf { it.height }))
    }

    /**
     * Only full-width views can be the Reels viewer (Facebook's feed has a carousel of tall reel
     * cards, about 1.8 times taller than wide, but only 63% of the screen wide).
     */
    fun fullWidth(width: Int, screenWidth: Int): Boolean = screenWidth > 0 && width >= screenWidth * 0.9f

    /** A page of a full-screen player: it covers at least this much of the window (the rest is the navigation bar). */
    private const val FULL_PAGE = 0.9f

    /** Does one page cover the whole window? (LinkedIn's player for feed videos; a post in the feed can't, below LinkedIn's top bar.) */
    fun fillsWindow(page: Box, window: Box): Boolean =
        fullWidth(page.width, window.width) && window.height > 0 && page.height >= window.height * FULL_PAGE

    /**
     * Is LinkedIn's full-screen player still showing, when the last video is gone and the next one
     * isn't ready? Only right after a video ([sinceFullMs] = how long ago one was there), while pages
     * still cover the window. Later it's something else, e.g. tall posts back in the feed.
     */
    fun isSwipe(pages: List<Box>, window: Box, sinceFullMs: Long): Boolean =
        sinceFullMs < SWIPE_MS && pages.isNotEmpty() &&
            fillsWindow(Box(pages.minOf { it.width }, pages.sumOf { it.height }), window)

    /** The longest a swipe between two videos may take (ms); a longer one just pauses the visit. */
    const val SWIPE_MS = 3_000L

    /** One player fills the viewer: that's the video on screen (a new one = a new reel). */
    fun fills(player: Box, minTallness: Float): Boolean =
        player.width > 0 && player.height >= player.width * minTallness
}
