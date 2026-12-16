package com.unscroll.app.data

/**
 * Android's own total for one app over one of its summary blocks. A block is about a day, but
 * it doesn't start at midnight (on one phone it ran from 12:13 pm to 12:13 pm). Android adds a
 * visit to the total when the visit ends.
 */
data class SystemTotal(val packageName: String, val begin: Long, val end: Long, val ms: Long)

/**
 * The safety net under [UsageSessions] (2.6.5, developer: "add the safety").
 *
 * Ordinary apps get Android's usage records without the hidden screen IDs, so ScrollNah has to
 * work out when a screen closed, and a new pattern of records can make it think an app is still
 * open (Android 17 on a Nothing Phone, twice). Android's own totals, which Digital Wellbeing
 * shows, are worked out with those IDs. So when ScrollNah's finished visits inside one of
 * Android's blocks add up to clearly more than Android's total, the longest visits are cut until
 * they match: a wrong count is almost always one visit that never ended.
 *
 * It never adds time, never touches a visit still going on (Android hasn't added it yet), and
 * leaves an app alone when Android has no total for it. Pure Kotlin, so it is unit-tested.
 */
object UsageSafetyNet {

    /** Differences up to this are normal (a few seconds here and there add up). */
    const val TOLERANCE_MS = 60_000L

    /**
     * [sessions] with the extra time cut out. A visit that ends at [openUntil] or later is
     * still going on and is left as it is.
     */
    fun trim(sessions: List<Session>, totals: List<SystemTotal>, openUntil: Long): List<Session> {
        var result = sessions
        for (block in totals) {
            if (block.end <= block.begin) continue
            // This app's finished visits inside the block: (position in the list, time inside the block).
            val parts = result.mapIndexedNotNull { i, s ->
                if (s.packageName != block.packageName || s.end >= openUntil) return@mapIndexedNotNull null
                val inside = minOf(s.end, block.end) - maxOf(s.start, block.begin)
                if (inside > 0) i to inside else null
            }
            val extra = parts.sumOf { it.second } - block.ms
            if (extra <= TOLERANCE_MS) continue

            // Take the extra time from the longest visits first.
            var left = extra
            val cut = HashMap<Int, Long>()
            for ((i, inside) in parts.sortedByDescending { it.second }) {
                if (left <= 0) break
                val take = minOf(inside, left)
                cut[i] = take
                left -= take
            }
            result = result.flatMapIndexed { i, s ->
                val take = cut[i] ?: return@flatMapIndexed listOf(s)
                // Cut from the end of the part inside the block; time outside the block stays.
                val partEnd = minOf(s.end, block.end)
                val keepUntil = partEnd - take
                listOfNotNull(
                    Session(s.packageName, s.start, keepUntil).takeIf { keepUntil > s.start },
                    Session(s.packageName, partEnd, s.end).takeIf { s.end > partEnd },
                )
            }
        }
        return result
    }
}
