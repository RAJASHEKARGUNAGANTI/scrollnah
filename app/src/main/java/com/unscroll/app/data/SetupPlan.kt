package com.unscroll.app.data

/** Switches ScrollNah may need turned on, in the order the setup guide asks for them. */
enum class SetupStep { NOTIFICATIONS, OVERLAY, POPUPS, BATTERY, AUTOSTART, TRACKER, UNINSTALL_GUARD }

/**
 * Which switches are on right now. null = this phone doesn't need that switch:
 * [popups] only exists on Xiaomi and vivo phones, and Google Pixels don't stop apps in the
 * background, so [battery] is null there. [autostart] (Autostart, auto launch, never sleeping) only exists
 * on brands that stop apps nobody opened for a while (see Autostart). Android Go phones can't turn on [overlay] at all
 * (null there: the Pause screen comes as a notification instead). [uninstallGuard] is only asked for when a parent
 * chose Parent lock's uninstall protection. [tracker] (the Reels & Shorts tracker) is null in a
 * version without it.
 */
data class SetupFacts(
    val notifications: Boolean,
    val overlay: Boolean?,
    val popups: Boolean?,
    val battery: Boolean?,
    val autostart: Boolean? = null,
    val uninstallGuard: Boolean? = null,
    val tracker: Boolean? = null
)

/** Which features the user's choices rely on. */
data class SetupUses(
    val pauseScreen: Boolean,          // Firm, Beast or focus mode
    val bubbles: Boolean,              // "X min left" bubble or break-reminder bubble
    val reelCounting: Boolean = false  // a reels number or Reels/Shorts limit is on (and the user didn't say "Not now")
)

/** Decides what the setup guide asks for, so nobody is asked for a switch they don't need. */
object SetupPlan {

    fun uses(strictness: Strictness, focusOn: Boolean, timeLeftBubble: Boolean, breaks: BreakSettings) = SetupUses(
        // Chill only sends notifications, but focus mode always uses the Pause screen.
        pauseScreen = strictness != Strictness.CHILL || focusOn,
        bubbles = timeLeftBubble || (breaks.enabled && breaks.useBubble)
    )

    /** The steps still to do on this phone for these choices, in order. Empty = all set. */
    fun missing(facts: SetupFacts, uses: SetupUses): List<SetupStep> = buildList {
        if (!facts.notifications) add(SetupStep.NOTIFICATIONS)
        if ((uses.pauseScreen || uses.bubbles) && facts.overlay == false) add(SetupStep.OVERLAY)
        // The pop-up switch only matters for the Pause screen (bubbles are overlays, not screens).
        if (uses.pauseScreen && facts.popups == false) add(SetupStep.POPUPS)
        if (facts.battery == false) add(SetupStep.BATTERY)
        if (facts.autostart == false) add(SetupStep.AUTOSTART)
        // Counting Reels & Shorts needs the tracker (its step shows Google's disclosure first).
        if (uses.reelCounting && facts.tracker == false) add(SetupStep.TRACKER)
        if (facts.uninstallGuard == false) add(SetupStep.UNINSTALL_GUARD)
    }

    /**
     * "Step [first] of [second]". [firstMissing] = what was missing when the guide first showed,
     * so the count stays the same while the user works through it (and grows if a new need appears).
     */
    fun position(firstMissing: Set<SetupStep>, missing: List<SetupStep>): Pair<Int, Int> {
        val total = (firstMissing + missing).size
        return (total - missing.size + 1) to total
    }
}
