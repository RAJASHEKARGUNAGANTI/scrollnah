package com.unscroll.app.data

import kotlin.random.Random

/**
 * The rules of the idea machine on the Pause screen (2.6.5, developer idea): after the breath,
 * the machine rolls its barrel by itself and lands on one of the user's "Do this instead" ideas;
 * the lever rolls it again for another. Pure logic (tested); drawn in ui/screens/IdeaMachine.kt.
 *
 * Built on purpose so it can't turn into a little slot machine of its own: no money, no
 * jackpots, and only [PULLS] spins with the lever ("That's 3 spins. Go with this one!").
 */
object IdeaSpin {

    /** Lever pulls after the machine's own first spin. */
    const val PULLS = 3

    /**
     * The idea to land on next: never the one showing now ([current]), ideas not shown yet
     * ([shown]) first, any of them at random. Null with no ideas. The very first landing is on
     * [first] if there is one: the idea the user planned for this reason ([PauseSteps]).
     */
    fun next(
        ideas: List<String>,
        current: String?,
        shown: Collection<String>,
        random: Random = Random.Default,
        first: String? = null
    ): String? {
        val all = ideas.distinct()
        if (all.isEmpty()) return null
        if (current == null && first in all) return first
        val others = all.filter { it != current }.ifEmpty { return all.first() }
        val fresh = others.filter { it !in shown }
        return (fresh.ifEmpty { others }).random(random)
    }

    /** True if the lever can still spin: more than one idea, pulls left, not spinning now. */
    fun canPull(ideaCount: Int, pullsLeft: Int, spinning: Boolean): Boolean =
        ideaCount > 1 && pullsLeft > 0 && !spinning

    /** The line under the machine: how many spins are left, or why the lever rests. */
    fun hint(ideaCount: Int, pullsLeft: Int): String = when {
        ideaCount <= 1 -> "Add more ideas in Settings > Do this instead"
        pullsLeft <= 0 -> "That's $PULLS spins. Go with this one!"
        pullsLeft == 1 -> "Pull the lever for another idea (1 spin left)"
        else -> "Pull the lever for another idea ($pullsLeft spins left)"
    }

    /** The short version, for the sideways layout. */
    fun shortHint(ideaCount: Int, pullsLeft: Int): String = when {
        ideaCount <= 1 -> "Add more in Settings"
        pullsLeft <= 0 -> "No spins left"
        pullsLeft == 1 -> "1 spin left"
        else -> "$pullsLeft spins left"
    }

    /**
     * The barrel has the ideas printed on it in order, round and round. Where a spin stops:
     * at least [minRows] rows on from [from], on a row showing idea number [target] of [count].
     */
    fun landingRow(from: Int, minRows: Int, target: Int, count: Int): Int {
        val start = from + minRows
        return start + Math.floorMod(target - start, count)
    }
}
