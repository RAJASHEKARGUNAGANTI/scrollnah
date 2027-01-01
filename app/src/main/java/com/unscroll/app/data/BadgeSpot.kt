package com.unscroll.app.data

import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Where the reel count badge sits, and when a drag means "go away" (see service/ReelBadge.kt).
 * Plain numbers only, so it can be tested.
 */
object BadgeSpot {

    /**
     * A place as a share of the free space, so it also fits after a rotation, on another phone and
     * when the number gets wider: [x] 0 = left, 1 = right; [y] 0 = top, 1 = bottom.
     */
    data class Place(val x: Float, val y: Float)

    /** Top centre, where the badge always was. */
    val DEFAULT = Place(0.5f, 0f)

    /** The screen in pixels, and how far from each side the badge stays (status bar, navigation bar, camera hole). */
    data class Screen(val width: Int, val height: Int, val left: Int, val top: Int, val right: Int, val bottom: Int)

    /** The badge's top left corner for [place]. */
    fun corner(place: Place, screen: Screen, badgeWidth: Int, badgeHeight: Int): Pair<Int, Int> {
        val freeX = (screen.width - screen.left - screen.right - badgeWidth).coerceAtLeast(0)
        val freeY = (screen.height - screen.top - screen.bottom - badgeHeight).coerceAtLeast(0)
        return (screen.left + freeX * place.x.coerceIn(0f, 1f)).roundToInt() to
            (screen.top + freeY * place.y.coerceIn(0f, 1f)).roundToInt()
    }

    /** The place for a badge dropped with its top left corner at [x], [y] (the nearest one inside the screen). */
    fun placeAt(x: Int, y: Int, screen: Screen, badgeWidth: Int, badgeHeight: Int): Place {
        val freeX = screen.width - screen.left - screen.right - badgeWidth
        val freeY = screen.height - screen.top - screen.bottom - badgeHeight
        return Place(
            if (freeX <= 0) 0f else ((x - screen.left) / freeX.toFloat()).coerceIn(0f, 1f),
            if (freeY <= 0) 0f else ((y - screen.top) / freeY.toFloat()).coerceIn(0f, 1f)
        )
    }

    /** How much of the badge is past the screen's edge: 0 = none of it, 1 = all of it. */
    fun outside(x: Float, y: Float, screen: Screen, badgeWidth: Int, badgeHeight: Int): Float {
        if (badgeWidth <= 0 || badgeHeight <= 0) return 0f
        val acrossX = maxOf(-x, x + badgeWidth - screen.width) / badgeWidth
        val acrossY = maxOf(-y, y + badgeHeight - screen.height) / badgeHeight
        return maxOf(acrossX, acrossY).coerceIn(0f, 1f)
    }

    /**
     * Was the badge swiped off the screen? Either it was dropped well past an edge, or let go
     * with a quick flick that would carry it there. Speeds are in pixels per second.
     */
    fun swipedOff(
        x: Int, y: Int, speedX: Float, speedY: Float, density: Float,
        screen: Screen, badgeWidth: Int, badgeHeight: Int
    ): Boolean {
        if (outside(x.toFloat(), y.toFloat(), screen, badgeWidth, badgeHeight) >= DROPPED_OUTSIDE) return true
        if (hypot(speedX, speedY) < FLICK_DP_PER_S * density) return false
        return outside(x + speedX * FLICK_CARRIES_S, y + speedY * FLICK_CARRIES_S, screen, badgeWidth, badgeHeight) >= FLICKED_OUTSIDE
    }

    /**
     * How fast the finger left, in pixels per second: the [measured][measuredX] speed, or for a quick
     * flick of [tookMs] its average over the way [dx], [dy] when that's more (few positions = a poor measure).
     */
    fun flickSpeed(measuredX: Float, measuredY: Float, dx: Float, dy: Float, tookMs: Long): Pair<Float, Float> {
        if (tookMs !in 1..QUICK_MS) return measuredX to measuredY
        val averageX = dx * 1000f / tookMs
        val averageY = dy * 1000f / tookMs
        return if (hypot(averageX, averageY) > hypot(measuredX, measuredY)) averageX to averageY else measuredX to measuredY
    }

    private const val QUICK_MS = 250L
    private const val DROPPED_OUTSIDE = 0.3f
    private const val FLICKED_OUTSIDE = 0.5f
    private const val FLICK_DP_PER_S = 700f
    private const val FLICK_CARRIES_S = 0.15f
}

/**
 * The badge was swiped away: it stays away for the rest of this visit and comes back the next time
 * Reels/Shorts are opened. A short look at the comments or a profile isn't a new visit; leaving the
 * app is, even for a moment.
 */
class BadgeAway {
    var isAway = false
        private set
    private var app: String? = null
    private var leftApp = false

    /** Swiped off the screen while [app]'s Reels/Shorts were open. */
    fun swipedAway(app: String) {
        isAway = true
        this.app = app
        leftApp = false
    }

    /** [pkg] came to the front; [passing] = a keyboard, the notification shade or ScrollNah's own window. */
    fun onAppInFront(pkg: String, passing: Boolean) {
        if (isAway && pkg != app && !passing) leftApp = true
    }

    /** Reels/Shorts opened in [app], [closedForMs] after they were last open. */
    fun onOpened(app: String, closedForMs: Long) {
        if (app != this.app || leftApp || closedForMs >= ReelCounter.RESUME_MS) isAway = false
    }
}
