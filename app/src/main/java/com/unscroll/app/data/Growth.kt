package com.unscroll.app.data

import com.unscroll.app.data.db.DailySummary
import com.unscroll.app.data.db.GardenPot
import com.unscroll.app.data.db.UnscrollDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Bloomy's current pot.
 * @param flowers 0 = sprout, 1-4 flowers (4 = full pot, saved to the garden).
 * @param daysTowardNext good days counted toward the next flower (0-6).
 * @param lastDate the last finished day already counted ("yyyy-MM-dd"), null = none yet.
 * @param missedOn a recent day over the limit that only cost the bud a little; another one within
 *   7 days of it costs a flower (null = none).
 */
data class PotProgress(
    val flowers: Int = 0,
    val daysTowardNext: Int = 0,
    val lastDate: String? = null,
    val missedOn: String? = null
)

/**
 * One finished day's effect on the pot, kept until Bloomy shows it on Home (see BloomStory).
 * [flowers] and [days] are the pot right after it.
 */
data class GrowthStep(val kind: Kind, val date: String, val flowers: Int, val days: Int) {
    enum class Kind {
        GROW,   // a good day: the bud grew a notch
        FLOWER, // the 7th good day: the bud opened into a flower
        POT,    // the 4th flower: the pot is full and goes to the garden
        SHRINK, // a day over the limit: the bud lost a little growth (a warning: another one this week costs a flower)
        LOST,   // a second day over the limit within a week: the newest flower fell off
        RESTART // a second day over the limit within a week with no flower to lose: the bud starts over
    }
}

/**
 * The growth rules for Bloomy's pot. Pure logic (no Android), so it's easy to test.
 * Kinder since 2.3.4 (developer feedback: one long day turned a 12-day plant into a bare sprout):
 * one day over the limit only shrinks the bud; a flower falls only after a second one within a week;
 * a day with no data (phone off, service stopped) just pauses the count.
 */
object Growth {
    const val DAYS_PER_FLOWER = 7
    const val MAX_FLOWERS = 4

    /** Bud days one day over the limit costs (never below 0). */
    const val SHRINK_DAYS = 2

    /** A second day over the limit within this many days of the first costs a flower. */
    const val STRIKE_WINDOW_DAYS = 7

    /**
     * [grownOn] = the dates a flower grew ("new flower!", calendar marks); [steps] = every counted
     * day's effect, in order, for Bloomy's catch-up on Home.
     */
    data class Result(
        val progress: PotProgress,
        val finishedPots: List<String>,
        val grownOn: List<String> = emptyList(),
        val steps: List<GrowthStep> = emptyList()
    ) {
        val newFlowers: Int get() = grownOn.size
        val lostFlowers: Int get() = steps.count { it.kind == GrowthStep.Kind.LOST }
    }

    /**
     * Walks through finished days (oldest first) that come after [start].lastDate:
     * - a day under the limit counts; 7 counted days add a flower (days with no data in between
     *   only pause the count)
     * - a day over the limit costs the bud [SHRINK_DAYS] days; a second one within
     *   [STRIKE_WINDOW_DAYS] days makes the newest flower fall off (or, with no flower, the bud starts over)
     * - 4 flowers = a full pot: it goes to the garden (its date is returned) and a new seed starts
     */
    fun advance(start: PotProgress, days: List<DailySummary>): Result {
        var flowers = start.flowers
        var run = start.daysTowardNext
        var missed = start.missedOn?.let { LocalDate.parse(it) }
        var last = start.lastDate?.let { LocalDate.parse(it) }
        val finished = mutableListOf<String>()
        val grown = mutableListOf<String>()
        val steps = mutableListOf<GrowthStep>()

        for (day in days.sortedBy { it.date }) {
            val date = LocalDate.parse(day.date)
            if (last != null && !date.isAfter(last)) continue // already counted
            if (flowers >= MAX_FLOWERS) { // a full pot saved by an older version (it waited a day): start a new seed
                flowers = 0
                run = 0
                missed = null
            }
            val kind: GrowthStep.Kind
            if (day.underLimit()) {
                run++
                if (run == DAYS_PER_FLOWER) {
                    flowers++
                    grown += day.date
                    run = 0
                    missed = null // a fresh week for the new flower
                    if (flowers == MAX_FLOWERS) {
                        // A full pot: it goes to the garden tonight and a new seed starts straight away.
                        finished += day.date
                        flowers = 0
                        kind = GrowthStep.Kind.POT
                    } else {
                        kind = GrowthStep.Kind.FLOWER
                    }
                } else {
                    kind = GrowthStep.Kind.GROW
                }
            } else {
                val strike = missed != null && java.time.temporal.ChronoUnit.DAYS.between(missed, date) < STRIKE_WINDOW_DAYS
                when {
                    strike && flowers > 0 -> {
                        flowers-- // the newest flower falls off
                        run = 0
                        missed = null
                        kind = GrowthStep.Kind.LOST
                    }
                    strike -> {
                        run = 0
                        missed = null
                        kind = GrowthStep.Kind.RESTART
                    }
                    else -> {
                        run = (run - SHRINK_DAYS).coerceAtLeast(0)
                        missed = date
                        kind = GrowthStep.Kind.SHRINK
                    }
                }
            }
            steps += GrowthStep(kind, day.date, flowers, run)
            last = date
        }
        return Result(PotProgress(flowers, run, last?.toString(), missed?.toString()), finished, grown, steps)
    }

    /** Every date a flower grew, replaying all saved days from an empty pot (for the Stats calendar). */
    fun flowerDates(days: List<DailySummary>): Set<String> = advance(PotProgress(), days).grownOn.toSet()
}

/** Keeps Bloomy's pot up to date with the saved days and stores finished pots in the garden. */
class GrowthRepository(private val db: UnscrollDatabase, private val settings: SettingsRepository) {

    // The service and the screens can both call update(); one at a time avoids saving a pot twice.
    private val lock = Mutex()

    suspend fun update() = lock.withLock {
        val start = settings.potProgress.first()
        val result = Growth.advance(start, db.dailySummaryDao().all())
        if (result.progress == start) return@withLock
        result.finishedPots.forEach { db.gardenDao().insert(GardenPot(completedOn = it)) }
        settings.setPotProgress(result.progress)
        // Home replays these the next time it opens (BloomStory), for Bloomy only.
        settings.addBloomSteps(start, result.steps)
        result.steps.lastOrNull { it.kind == GrowthStep.Kind.FLOWER }?.let { settings.setLastFlowerDate(it.date) }
        // The morning notification: the biggest news of the night (only if Bloomy is the mascot).
        val event = when {
            result.finishedPots.isNotEmpty() -> BloomEvent.POT
            result.newFlowers > 0 -> BloomEvent.FLOWER
            result.lostFlowers > 0 -> BloomEvent.LOST
            else -> null
        }
        if (event != null && settings.mascotTheme.first() == MascotTheme.BLOOMY) settings.setBloomEvent(event)
    }
}

/**
 * News about Bloomy's pot for the morning notification: a new flower, a full pot moved to the
 * garden, or a flower that fell off (two days over the limit within a week).
 */
enum class BloomEvent { FLOWER, POT, LOST }
