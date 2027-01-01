package com.unscroll.app.data

/**
 * "Show an idea first" (developer idea, 2026-12-31; Settings > Before an app opens, off by
 * default): before an app on the list opens, a lime page suggests one of the user's "Do this
 * instead" ideas. What helps is mostly the easy way out and the short wait, not the message
 * (a 2023 study of a page like it: Grüning et al., PNAS), so "take me home" is a big button and
 * "Open" waits [WAIT_SECONDS]. It doesn't block: "Open" always works.
 *
 * It stays quiet if the person comes back within [QUIET_MS] (answering messages back and forth
 * would drive anyone mad). Only before the daily limit: after it, the Pause screen takes over.
 * Pure logic (tested); the times are kept in service/IdeaFirstPasses.
 */
object IdeaFirst {
    const val WAIT_SECONDS = 3
    const val QUIET_MINUTES = 5
    const val QUIET_MS = QUIET_MINUTES * 60_000L

    /** [lastSeen] = when the app was last in front after "Open" (null = not since ScrollNah started). */
    fun shouldShow(lastSeen: Long?, now: Long): Boolean = lastSeen == null || now - lastSeen !in 0 until QUIET_MS
}
