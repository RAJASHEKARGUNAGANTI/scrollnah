package com.unscroll.app.data

/**
 * Counts Reels and Shorts. Plain Kotlin (no Android), so it's tested in ReelCounterTest.
 *
 * Instagram and YouTube show one video per page in a vertical pager. The tracker looks at which
 * page fills the pager (a page = one of the pager's child views, known by a number Android gives
 * each view, [onPage]). When a different page fills it, the user swiped to a new video.
 *
 * This works even though YouTube's Shorts pager hides its scrolling from Accessibility services
 * (no page numbers, almost no scroll events), as seen on a Nothing Phone in Nov 2026. Nothing on
 * the screen is read: only which view is showing.
 *
 * A new page only counts once it has stayed on screen for [SETTLE_MS]: YouTube reports the next
 * page as soon as it covers most of the screen, so a half swipe that springs back (or a swipe and
 * a quick swipe back) would otherwise count. Videos skipped faster than that don't count.
 *
 * Snapchat swaps the opening video's page for another one while it loads: a new page within
 * [OPENING_MS] of the opening one, with no swipe seen, is still the same video.
 *
 * Swiping back up to the video before doesn't count, when the tracker caught the moment both
 * pages were on screen ([onBetween]) and the new one was above. It's an estimate: ads count as
 * videos.
 */
class ReelCounter {

    private var currentPage: Int? = null           // the counted page filling the pager
    private var between: Pair<Int, Int>? = null     // (upper, lower) seen while two pages shared the screen
    private var pending: Pair<Int, Long>? = null    // a new page waiting to settle: (page, first seen at)
    private var openedAt: Long? = null              // when the opening video's page first showed
    private val counted = mutableSetOf<Int>()       // pages counted this visit (only used when numbers aren't reused)

    /**
     * A visit to Reels/Shorts starts. The video on screen counts as one, unless the user is
     * back within a minute ([resumed]), when it's usually the same video as before.
     * Returns how many videos to add (0 or 1).
     */
    fun startVisit(resumed: Boolean): Int {
        if (!resumed) {
            currentPage = null
            counted.clear()
        }
        between = null
        pending = null
        openedAt = null
        return if (resumed) 0 else 1
    }

    /** A new page is waiting to settle: check again in this many ms (null = nothing is waiting). */
    fun settlesIn(now: Long): Long? = pending?.let { (_, since) -> (since + SETTLE_MS - now).coerceAtLeast(0) }

    /** Two pages share the screen (a swipe in progress): [upper] is above [lower]. */
    fun onBetween(upper: Int, lower: Int) {
        between = upper to lower
    }

    /**
     * One page fills the pager ([now] in milliseconds). Returns how many new videos that is (0 or 1).
     * Call it again later while the page stays: the count comes once it has settled.
     * [ownNumbers] = this app never uses a page's number again for another video (LinkedIn's feed
     * player), so a page that was counted before is an earlier video: swiped back to, not new.
     */
    fun onPage(page: Int, now: Long, ownNumbers: Boolean = false): Int {
        if (ownNumbers && page != currentPage && page in counted) {
            currentPage = page
            pending = null
            between = null
            return 0
        }
        val added = countPage(page, now)
        if (ownNumbers) currentPage?.let { counted += it }
        return added
    }

    private fun countPage(page: Int, now: Long): Int {
        val before = currentPage
        if (before == null) { // the opening video (already counted when the visit started)
            currentPage = page
            openedAt = now
            return 0
        }
        val opened = openedAt
        if (opened != null && page != before && between == null && now - opened < OPENING_MS) {
            currentPage = page // the opening video got a new page while loading (Snapchat)
            pending = null
            return 0
        }
        if (page == before) { // still the same video: a peek at another one sprang back
            pending = null
            between = null
            return 0
        }
        val waiting = pending
        if (waiting == null || waiting.first != page) {
            pending = page to now // a new page: wait and see if it stays
            // The one before it was waiting too, but the phone was too slow to check it in time. This
            // long after it filled the screen it must have stayed, so it counts now.
            if (waiting != null && now - waiting.second >= SURELY_STAYED_MS) {
                currentPage = waiting.first
                return 1
            }
            return 0
        }
        if (now - waiting.second < SETTLE_MS) return 0
        // It stayed: the user is on a new video.
        val swipe = between
        currentPage = page
        pending = null
        between = null
        // Swiped back up: the new page came down from above the old one.
        if (swipe != null && swipe.first == page && swipe.second == before) return 0
        return 1
    }

    companion object {
        /** A new page this soon after the opening one, with no swipe seen, is the same video (ms). */
        const val OPENING_MS = 1_000L

        /** How long a new page must stay on screen to count (ms). */
        const val SETTLE_MS = 800L

        /** A new page followed by another one this much later stayed on screen, even with the swipe between them (ms). */
        const val SURELY_STAYED_MS = 1_600L

        /** A page "fills" the pager when it covers at least this part of it. */
        const val FILLED_SHARE = 0.6f

        /** Back in Reels/Shorts within this long = the same visit continues. */
        const val RESUME_MS = 60_000L
    }
}
