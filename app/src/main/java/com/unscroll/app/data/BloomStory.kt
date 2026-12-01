package com.unscroll.app.data

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Bloomy's catch-up on Home (2.3.4). Every night's change to the pot is saved as a [GrowthStep]
 * until Home opens; then Home plays what changed since it last showed Bloomy, once and quickly,
 * and Bloomy says what happened. Pure logic (no Android), tested in BloomStoryTest.
 *
 * - a good day: the bud grows a notch on the mood card (no pop-up)
 * - a new flower / full pot: a celebration pop-up with the flower opening (and the pot moving to the garden)
 * - a day over the limit / a lost flower: a calm pop-up, no confetti
 * Long absences are squeezed: at most about [MAX_SECONDS] of animation, always ending on the real pot.
 */
object BloomStory {
    const val MAX_STEPS = 60
    const val MAX_SECONDS = 5.5f

    /** What's saved: the pot before the first step ([fromFlowers], [fromDays]) and the steps since. */
    data class Saved(val fromFlowers: Int, val fromDays: Int, val steps: List<GrowthStep>)

    /** Saved as two short strings in the settings. Only the newest [MAX_STEPS] steps are kept. */
    fun encode(saved: Saved): Pair<String, String> {
        var s = saved
        if (s.steps.size > MAX_STEPS) {
            val drop = s.steps.size - MAX_STEPS
            val last = s.steps[drop - 1] // the pot right after the dropped steps
            s = Saved(last.flowers, last.days, s.steps.drop(drop))
        }
        return "${s.fromFlowers},${s.fromDays}" to s.steps.joinToString(";") { "${it.kind.name},${it.date},${it.flowers},${it.days}" }
    }

    fun decode(from: String?, text: String?): Saved? {
        if (from.isNullOrBlank() || text.isNullOrBlank()) return null
        val start = from.split(",").mapNotNull { it.toIntOrNull() }
        if (start.size != 2) return null
        val steps = text.split(";").mapNotNull { part ->
            val bits = part.split(",")
            val kind = GrowthStep.Kind.entries.find { it.name == bits.getOrNull(0) }
            val flowers = bits.getOrNull(2)?.toIntOrNull()
            val days = bits.getOrNull(3)?.toIntOrNull()
            if (bits.size != 4 || kind == null || flowers == null || days == null) null
            else GrowthStep(kind, bits[1], flowers, days)
        }
        return if (steps.isEmpty()) null else Saved(start[0], start[1], steps)
    }

    /** One moment Home plays. */
    sealed class Scene {
        abstract val seconds: Float

        /** The bud grows (or shrinks, after a long day) from [fromDays] to [toDays] good days. */
        data class Bud(val flowers: Int, val fromDays: Int, val toDays: Int) : Scene() {
            override val seconds get() = 0.9f
            val shrinks get() = toDays < fromDays
        }

        /** The bud opens into flower number [flowers]. */
        data class Bloom(val flowers: Int) : Scene() {
            override val seconds get() = 1.6f
        }

        /** The newest of [flowers] flowers loses a petal, closes and sinks into the soil. */
        data class Lose(val flowers: Int) : Scene() {
            override val seconds get() = 2.4f
        }

        /** The 4th flower opens, the full pot moves to the garden shelf and a new seed sprouts. */
        object FullPot : Scene() {
            override val seconds get() = 3.8f
        }
    }

    enum class Mood { CELEBRATE, CALM }

    /** What Bloomy says in the pop-up. */
    data class Popup(val mood: Mood, val title: String, val text: String, val toGarden: Boolean = false)

    /**
     * What Home shows: [scenes] in order, starting from the picture [startFlowers] + [startDays]
     * (the pot before the first scene) and ending on [endFlowers] + [endDays] (the real pot now).
     * [popup] null = only the little growth on the mood card.
     */
    data class Plan(
        val scenes: List<Scene>,
        val startFlowers: Int,
        val startDays: Int,
        val endFlowers: Int,
        val endDays: Int,
        val popup: Popup?
    ) {
        val seconds: Float get() = scenes.sumOf { it.seconds.toDouble() }.toFloat()
    }

    /**
     * Turns the saved story into what Home plays. [today] and [missedOn] (the pot's open warning, if
     * any) make the words right ("Yesterday...", "before Sunday").
     */
    fun plan(saved: Saved, today: LocalDate, missedOn: String?): Plan {
        // 1. Every step as a scene, with the pot before it.
        data class Step(val scene: Scene, val beforeFlowers: Int, val beforeDays: Int)
        val raw = mutableListOf<Step>()
        var flowers = saved.fromFlowers.coerceIn(0, Growth.MAX_FLOWERS)
        var days = saved.fromDays.coerceIn(0, Growth.DAYS_PER_FLOWER - 1)
        for (step in saved.steps) {
            if (flowers >= Growth.MAX_FLOWERS) { flowers = 0; days = 0 } // an older version kept a full pot for a day
            val scene: Scene = when (step.kind) {
                GrowthStep.Kind.GROW, GrowthStep.Kind.SHRINK, GrowthStep.Kind.RESTART -> Scene.Bud(flowers, days, step.days)
                GrowthStep.Kind.FLOWER -> Scene.Bloom(step.flowers)
                GrowthStep.Kind.POT -> Scene.FullPot
                GrowthStep.Kind.LOST -> Scene.Lose(flowers)
            }
            raw += Step(scene, flowers, days)
            flowers = step.flowers
            days = step.days
        }
        if (flowers >= Growth.MAX_FLOWERS) { flowers = 0; days = 0 }

        // 2. Good days in a row become one smooth growth.
        val merged = mutableListOf<Step>()
        for (s in raw) {
            val prev = merged.lastOrNull()?.scene
            if (prev is Scene.Bud && s.scene is Scene.Bud && !prev.shrinks && !s.scene.shrinks && prev.flowers == s.scene.flowers) {
                merged[merged.size - 1] = merged.last().copy(scene = prev.copy(toDays = s.scene.toDays))
            } else {
                merged += s
            }
        }
        // A growth that ends where it started (a no-change shrink at 0 days) shows nothing.
        merged.removeAll { (it.scene as? Scene.Bud)?.let { b -> b.fromDays == b.toDays } == true }

        // 3. Long absences: drop the oldest small moments first, then the oldest big ones.
        while (merged.size > 1 && merged.sumOf { it.scene.seconds.toDouble() } > MAX_SECONDS) {
            val small = merged.indexOfFirst { it.scene is Scene.Bud }
            merged.removeAt(if (small >= 0 && small < merged.size - 1) small else 0)
        }

        val first = merged.firstOrNull()
        return Plan(
            scenes = merged.map { it.scene },
            startFlowers = first?.beforeFlowers ?: flowers,
            startDays = first?.beforeDays ?: days,
            endFlowers = flowers,
            endDays = days,
            popup = popup(saved.steps, flowers, today, missedOn)
        )
    }

    private fun popup(steps: List<GrowthStep>, flowersNow: Int, today: LocalDate, missedOn: String?): Popup? {
        val pots = steps.count { it.kind == GrowthStep.Kind.POT }
        val grown = steps.count { it.kind == GrowthStep.Kind.FLOWER } + pots
        val lost = steps.count { it.kind == GrowthStep.Kind.LOST }
        val last = steps.lastOrNull { it.kind != GrowthStep.Kind.GROW }
        val yesterday = today.minusDays(1).toString()
        return when {
            pots > 0 -> Popup(
                Mood.CELEBRATE, "Full pot!",
                "Four flowers! This pot is in your garden now, and I'm starting a new seed. – Bloomy",
                toGarden = true
            )
            grown > 0 && lost == 0 -> Popup(
                Mood.CELEBRATE,
                if (grown == 1) "New flower!" else "$grown new flowers!",
                when {
                    grown > 1 -> "While you were away I grew $grown new flowers. Thanks for the sunshine! – Bloomy"
                    flowersNow > 1 -> "Seven good days under your limits, so I grew flower number $flowersNow. Thanks for the sunshine! – Bloomy"
                    else -> "Seven good days under your limits, so my first flower opened. Thanks for the sunshine! – Bloomy"
                }
            )
            grown > 0 -> Popup(
                Mood.CELEBRATE, "New flower!",
                "Some days were long and I lost a flower, but I grew ${if (grown == 1) "a new one" else "$grown new ones"} too. Thanks for the sunshine! – Bloomy"
            )
            lost > 0 -> Popup(
                Mood.CALM,
                if (lost == 1) "A flower fell off" else "$lost flowers fell off",
                (if (last?.kind == GrowthStep.Kind.LOST && last.date == yesterday) "Yesterday was a long one, and "
                else "A few days were long, and ") +
                    (if (lost == 1) "one of my flowers fell off. " else "$lost of my flowers fell off. ") +
                    "I'm still here. Seven good days and it grows back, and your garden is safe. – Bloomy"
            )
            steps.any { it.kind == GrowthStep.Kind.RESTART } -> Popup(
                Mood.CALM, "My bud started over",
                "Two long days in a week, so my bud starts again from the beginning. I'm still here, and your garden is safe. – Bloomy"
            )
            steps.any { it.kind == GrowthStep.Kind.SHRINK } -> {
                val shrink = steps.last { it.kind == GrowthStep.Kind.SHRINK }
                val whenText = if (shrink.date == yesterday) "Yesterday went over your limit" else "A day went over your limit"
                // The warning, while it still applies: a second long day within the week costs a flower.
                // [safe] = the first day a long day would only shrink the bud again.
                val safe = missedOn?.let { LocalDate.parse(it).plusDays(Growth.STRIKE_WINDOW_DAYS.toLong()) }
                val loss = if (flowersNow > 0) "a flower falls off" else "my bud starts over"
                val warning = when {
                    safe == null || !safe.isAfter(today) -> ""
                    safe == today.plusDays(1) -> " One more long day today and $loss. You've got this."
                    else -> {
                        // "before Thursday"; almost a week away it's "next Monday" (yesterday may have been a Monday).
                        val day = safe.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                        val next = if (java.time.temporal.ChronoUnit.DAYS.between(today, safe) >= 6) "next " else ""
                        " One more long day before $next$day and $loss. You've got this."
                    }
                }
                Popup(Mood.CALM, "My bud shrank a little", "$whenText, so my bud lost a little growth.$warning – Bloomy")
            }
            else -> null
        }
    }
}
