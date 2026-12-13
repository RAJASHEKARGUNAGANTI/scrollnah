package com.unscroll.app.data

import com.unscroll.app.data.db.FeatureLimit
import com.unscroll.app.data.db.FeatureUsage

/**
 * The daily reels limit: "50 Reels & Shorts a day" (counted by the tracker, so only where the
 * tracker is on). At the limit the Pause screen comes up, like the minute limits.
 *
 * By default every Reels/Shorts app counts toward it. The user can leave some out (2.6.3: someone
 * who only wants to limit Instagram shouldn't get paused on YouTube Shorts): those are saved in
 * [FeatureLimit.notCounted] on this row, never count and are never paused by this number (their
 * own minute limit still works). Their videos still show in the totals and the weekly report.
 *
 * It's saved as a FeatureLimit row with [ID], the number of videos in its limitMinutes field, so it
 * saves with "Lock it in", goes into backups and gets Beast mode's cool-down like the other
 * Reels/Shorts limits.
 */
object ReelLimit {
    const val ID = "reel_count"
    const val DEFAULT = 50
    const val STEP = 10
    const val MIN = 10
    const val MAX = 500

    /** Key for "Open for 5 minutes" and the tracker's pauses at the reels limit. */
    const val PASS_KEY = "reels"

    /** The features left out of the daily number, from its saved row (null = no row yet: all count). */
    fun notCounted(row: FeatureLimit?): Set<String> =
        row?.notCounted.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    /** How [notCounted] is saved: "youtube_shorts" or "" (sorted, so the same choice is the same text). */
    fun notCountedText(ids: Set<String>): String = ids.sorted().joinToString(",")

    /** The videos in [usage] that count toward the daily number. */
    fun counted(usage: List<FeatureUsage>, notCounted: Set<String>): Int =
        usage.filter { it.featureId !in notCounted }.sumOf { it.views }

    /** "32/50" while there's a limit, else just "32". */
    fun progress(count: String, limit: Int?): String = if (limit == null) count else "$count/$limit"

    /** The numbers offered in setup ("How many Reels & Shorts a day is enough?"). */
    val CHOICES = listOf(30, 50, 100, 200, 300)

    /** A typical Reel or Short is watched for about this long (for setup's comparison, before we've counted any). */
    const val SECONDS_EACH = 15

    /**
     * What [count] videos a day add up to, for setup: about how many minutes a day, how many a
     * year, and how tall the phone screens would be stacked up (with something that tall).
     */
    fun compare(count: Int): Comparison {
        val metres = count * WeekStats.SCREEN_METRES
        val like = when {
            metres < 6 -> "about as tall as a double-decker bus"
            metres < 10 -> "about as tall as a 2-storey house"
            else -> Math.round(metres / 3).let { storeys -> "about ${aOrAn(storeys)} $storeys-storey building" }
        }
        return Comparison(
            minutesADay = Math.round(count * SECONDS_EACH / 60.0).toInt(),
            perYear = count * 365,
            towerMetres = metres,
            towerLike = like
        )
    }

    /** "an" before numbers said with a vowel sound: an 8-, 11-, 18-, 80-something-storey building. */
    private fun aOrAn(n: Long): String = if (n == 8L || n == 11L || n == 18L || n.toString().startsWith("8")) "an" else "a"

    class Comparison(val minutesADay: Int, val perYear: Int, val towerMetres: Double, val towerLike: String)
}
