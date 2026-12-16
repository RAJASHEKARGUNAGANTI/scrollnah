package com.unscroll.app.data

/**
 * Android's own total for one app over one of its summary blocks. A block is about a day, but
 * it doesn't start at midnight (on one phone it ran from 12:13 pm to 12:13 pm). Android adds a
 * visit to the total when the visit ends; a visit still going on at the end of a block is
 * counted in it up to the block's end.
 */
data class SystemTotal(val packageName: String, val begin: Long, val end: Long, val ms: Long)

/**
 * The safety net under [UsageSessions] (2.6.5, developer: "add the safety ... yes do all").
 *
 * Ordinary apps get Android's usage records without the hidden screen IDs, so ScrollNah has to
 * work out when a screen closed, and a new pattern of records can make it count wrongly (Android
 * 17 on a Nothing Phone, twice). Android's own totals, which Digital Wellbeing shows, are worked
 * out with those IDs. So ScrollNah's finished visits in each of Android's blocks are compared
 * with Android's total for the block, both ways:
 * - Over by more than [TOLERANCE_MS]: the longest visits are cut until they match (a wrong count
 *   is almost always one visit that never ended).
 * - Under by more: the missing time is added where the app's visits were, in proportion to them
 *   (so a block crossing midnight shares it between the two days like the visits do).
 *
 * The visit going on now is never cut and never compared in the newest block: Android adds it
 * only when it ends (checked on a real phone: Digital Wellbeing's total was 26 s, its finished
 * visits 26 s, with the open one 30 s). An app with no Android total is left alone.
 * Pure Kotlin, so it is unit-tested.
 */
object UsageSafetyNet {

    /** Differences up to this are normal (a few seconds here and there add up). */
    const val TOLERANCE_MS = 60_000L

    /**
     * [sessions] made to agree with Android's [totals]. A visit that ends at [openUntil] or
     * later is still going on.
     */
    fun check(sessions: List<Session>, totals: List<SystemTotal>, openUntil: Long): List<Session> {
        val newest = totals.maxOfOrNull { it.begin } ?: return sessions
        var result = sessions
        for (block in totals) {
            if (block.end <= block.begin) continue
            val current = block.begin == newest
            // This app's visits inside the block: (position in the list, time inside the block).
            // In the newest block the visit going on now is left out (Android hasn't added it yet).
            val parts = result.mapIndexedNotNull { i, s ->
                if (s.packageName != block.packageName || (current && s.end >= openUntil)) return@mapIndexedNotNull null
                val inside = minOf(s.end, block.end) - maxOf(s.start, block.begin)
                if (inside > 0) i to inside else null
            }
            val diff = parts.sumOf { it.second } - block.ms
            result = when {
                diff > TOLERANCE_MS -> cut(result, block, parts, diff)
                -diff > TOLERANCE_MS -> add(result, block, parts, -diff)
                else -> result
            }
        }
        return result
    }

    /** Takes [extra] out of the longest visits first, from the end of their part inside [block]. */
    private fun cut(sessions: List<Session>, block: SystemTotal, parts: List<Pair<Int, Long>>, extra: Long): List<Session> {
        var left = extra
        val take = HashMap<Int, Long>()
        for ((i, inside) in parts.sortedByDescending { it.second }) {
            if (left <= 0) break
            take[i] = minOf(inside, left)
            left -= take.getValue(i)
        }
        return sessions.flatMapIndexed { i, s ->
            val t = take[i] ?: return@flatMapIndexed listOf(s)
            // Time outside the block stays as it was.
            val partEnd = minOf(s.end, block.end)
            val keepUntil = partEnd - t
            listOfNotNull(
                Session(s.packageName, s.start, keepUntil).takeIf { keepUntil > s.start },
                Session(s.packageName, partEnd, s.end).takeIf { s.end > partEnd },
            )
        }
    }

    /**
     * Adds [missing] as extra pieces lying over the app's visits in [block], each in proportion
     * to the visit's length. With no visits at all, one piece at the end of the block.
     */
    private fun add(sessions: List<Session>, block: SystemTotal, parts: List<Pair<Int, Long>>, missing: Long): List<Session> {
        val total = parts.sumOf { it.second }
        if (total <= 0) {
            return sessions + Session(block.packageName, maxOf(block.begin, block.end - missing), block.end)
        }
        val extra = parts.map { (i, inside) ->
            val s = sessions[i]
            val partEnd = minOf(s.end, block.end)
            val share = missing * inside / total
            Session(s.packageName, maxOf(block.begin, partEnd - share), partEnd)
        }
        return sessions + extra.filter { it.end > it.start }
    }
}
