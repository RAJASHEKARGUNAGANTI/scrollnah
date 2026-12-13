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

    /** One player fills the viewer: that's the video on screen (a new one = a new reel). */
    fun fills(player: Box, minTallness: Float): Boolean =
        player.width > 0 && player.height >= player.width * minTallness
}
