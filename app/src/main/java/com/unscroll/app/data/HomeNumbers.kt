package com.unscroll.app.data

import com.unscroll.app.data.db.AppGroup
import com.unscroll.app.data.db.FeatureLimit
import com.unscroll.app.data.db.FeatureUsage
import com.unscroll.app.data.db.TrackedApp
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

/**
 * Keeps Home from showing stand-in zeros while it reads today's numbers.
 *
 * Reading today's usage takes a moment. Home used to start from zero while it read them, so
 * for a split second it showed "0 reels", "thriving" and "No scrolling yet today!". Now:
 * - Home remembers what it showed ([save]) and starts from that the next time it opens today.
 * - On a cold start the opening screen stays until Home has its numbers ([homeReady], MainActivity).
 * Only in memory; a new day starts empty.
 */
object HomeNumbers {

    data class Snapshot(
        val day: String,
        val userName: String,
        val apps: List<TrackedApp>,
        val featureLimits: List<FeatureLimit>,
        val featureUsage: List<FeatureUsage>,
        val groups: List<AppGroup>,
        val usedMinutes: Map<String, Int>,
        val openCounts: Map<String, Int>,
        val streak: StreakInfo?
    )

    @Volatile private var last: Snapshot? = null

    /** True once Home has drawn with all of today's numbers; the opening screen waits for it. */
    val homeReady = MutableStateFlow(false)

    /** Today's numbers, or null if none were read today yet. */
    fun today(): Snapshot? = last?.takeIf { it.day == LocalDate.now().toString() }

    fun save(snapshot: Snapshot) {
        last = snapshot
    }
}
