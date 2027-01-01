package com.unscroll.app.data

/**
 * When does coming back to an app count as opening it again? Used for "Opens a day", "3rd time
 * today" and the visits in the weekly report. Pure logic (tested).
 *
 * Not a new visit: a gap of a few seconds (switching screens inside the app), and a gap that was
 * only one of ScrollNah's own pages: the Pause screen, "Show an idea first" or "Ask how long".
 * Going through a page and then tapping "Open" is still one open (2.6.6; before, it counted
 * twice and used up "Opens a day" twice as fast).
 */
object Visits {
    /** Visits closer together than this count as one. */
    const val SAME_VISIT_GAP_MS = 5_000L

    /** The made-up app name ScrollNah's own pages (PauseActivity) get in [UsageSessions]. */
    const val PAGES = "scrollnah:page"

    /** [lastEnd] = when the app was last left (null = not opened yet); [pages] = when ScrollNah's pages were showing. */
    fun isNew(lastEnd: Long?, start: Long, pages: List<Session> = emptyList()): Boolean {
        if (lastEnd == null) return true
        var covered: Long = lastEnd
        // Follow the page (or a few in a row) that began right as the app was left.
        for (page in pages.sortedBy { it.start }) {
            if (page.end > covered && page.start < start && page.start - covered <= SAME_VISIT_GAP_MS) covered = page.end
        }
        return start - covered > SAME_VISIT_GAP_MS
    }
}
