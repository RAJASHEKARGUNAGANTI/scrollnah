package com.unscroll.app.service

import com.unscroll.app.data.IdeaFirst
import java.util.concurrent.ConcurrentHashMap

/**
 * "Show an idea first": when each app was last in front after its page was answered with "Open".
 * Coming back within a few minutes doesn't show the page again (see [IdeaFirst.shouldShow]).
 * Only in memory: after a restart the page simply shows once more.
 */
object IdeaFirstPasses {
    private val lastSeen = ConcurrentHashMap<String, Long>()

    /** "Open" was tapped, or the app is still in front: the quiet minutes start again from now. */
    fun seen(packageName: String, now: Long = System.currentTimeMillis()) {
        lastSeen[packageName] = now
    }

    fun shouldShow(packageName: String, now: Long): Boolean = IdeaFirst.shouldShow(lastSeen[packageName], now)
}
