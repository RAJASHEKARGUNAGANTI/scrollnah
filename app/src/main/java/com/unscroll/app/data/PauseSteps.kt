package com.unscroll.app.data

/**
 * How the Pause screen looks (2.6.6). [CLASSIC] is the default for everyone: the breath, the
 * reasons, the idea printer and the buttons on one page. [STEPS] is chosen in Settings: one
 * question at a time (breathe, "Why are you opening it?", one idea for that reason).
 * Opt-in on purpose (developer, 2026-12-31): one more tap could irritate people into uninstalling.
 */
enum class PauseStyle { CLASSIC, STEPS }

/**
 * The step-by-step Pause screen: which step shows, and "My plan": the idea the user wants for
 * each reason ("When I'm bored" -> "Read a few pages of a book"). A planned answer to a moment
 * you know will come ("if bored, then read") works better than a random tip (research on habits:
 * Adriaanse et al., 2011). Saved like [IdeaApps], one "reason<TAB>idea" per line.
 * Pure logic (tested); drawn in ui/screens/PauseStepsPage.kt.
 */
object PauseSteps {
    enum class Step { BREATHE, WHY, IDEA }

    /** Beast, focus, bedtime and work hours ([locked]) don't ask why: the breath, then an idea. */
    fun step(breathingDone: Boolean, locked: Boolean, reason: String?): Step = when {
        !breathingDone -> Step.BREATHE
        !locked && reason == null -> Step.WHY
        else -> Step.IDEA
    }

    /** The planned idea for [reason], or null = "Surprise me" (nothing planned, or that idea was removed). */
    fun planned(reason: String?, plan: Map<String, String>, ideas: List<String>): String? =
        plan[reason]?.takeIf { it in ideas }

    fun format(plan: Map<String, String>): String = IdeaApps.format(plan)

    fun parse(text: String?): Map<String, String> = IdeaApps.parse(text).filterKeys { it in pauseReasons }

    /** Forgets plans whose idea was removed. */
    fun keepOnly(plan: Map<String, String>, ideas: List<String>): Map<String, String> = plan.filterValues { it in ideas }

    /** The words on step 2's button. The short ones in [pauseReasons] are what's saved and shown in Stats. */
    fun buttonText(reason: String): String = if (reason == "Bored") "I'm bored" else reason

    /** "When I'm bored" in Settings > Pause screen > My plan. */
    fun planTitle(reason: String): String = when (reason) {
        "Bored" -> "When I'm bored"
        "Replying to someone" -> "When I'm replying"
        "Pure habit" -> "When it's just habit"
        "Work thing" -> "When it's for work"
        else -> reason
    }

    /** Step 3's title, answering the reason (the mascot is speaking). */
    fun ideaTitle(reason: String?): String = when (reason) {
        "Bored" -> "Bored? Try this instead."
        "Replying to someone" -> "Replying? Maybe this first."
        "Pure habit" -> "Just habit? Try this instead."
        "Work thing" -> "For work? Maybe this first."
        else -> "Try this instead."
    }
}
