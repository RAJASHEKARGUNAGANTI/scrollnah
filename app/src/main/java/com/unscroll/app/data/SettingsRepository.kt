package com.unscroll.app.data

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

/** Small user settings stored with DataStore (name, strictness, light/dark mode, mascot, break reminders). */
class SettingsRepository(context: Context) {

    private val store = context.applicationContext.dataStore

    private val nameKey = stringPreferencesKey("user_name")
    private val strictnessKey = stringPreferencesKey("strictness")
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val celebratedKey = intPreferencesKey("celebrated_streak")
    private val onboardedKey = booleanPreferencesKey("onboarded")
    private val mascotKey = stringPreferencesKey("mascot_theme")
    private val potFlowersKey = intPreferencesKey("pot_flowers")
    private val potDaysKey = intPreferencesKey("pot_days")
    private val potLastDateKey = stringPreferencesKey("pot_last_date")
    private val potMissedKey = stringPreferencesKey("pot_missed")
    private val bloomStoryKey = stringPreferencesKey("bloom_story")          // steps Home hasn't shown yet (BloomStory)
    private val bloomStoryFromKey = stringPreferencesKey("bloom_story_from") // the pot before the first of them
    private val gardenSeenKey = intPreferencesKey("garden_seen")             // pots the garden has shown arriving
    private val lastFlowerKey = stringPreferencesKey("last_flower_date")     // the day the newest flower grew (widget)
    private val bloomEventKey = stringPreferencesKey("bloom_event")
    private val bloomNoteKey = booleanPreferencesKey("bloom_note")
    private val timeLeftBubbleKey = booleanPreferencesKey("time_left_bubble")
    private val reelBadgeKey = booleanPreferencesKey("reel_badge")
    private val reelBadgeXKey = floatPreferencesKey("reel_badge_x")
    private val reelBadgeYKey = floatPreferencesKey("reel_badge_y")
    private val widgetCardDoneKey = booleanPreferencesKey("widget_card_done")
    private val reelCardDoneKey = booleanPreferencesKey("reel_card_done")
    private val trackerSetupSkippedKey = booleanPreferencesKey("tracker_setup_skipped")
    private val soundsKey = booleanPreferencesKey("sounds")
    private val slowPlanOnKey = booleanPreferencesKey("slow_plan_on")
    private val slowPlanStepKey = intPreferencesKey("slow_plan_step")
    private val slowPlanGoalKey = intPreferencesKey("slow_plan_goal")
    private val slowPlanLastKey = stringPreferencesKey("slow_plan_last")
    private val popupsConfirmedKey = booleanPreferencesKey("popups_confirmed")
    private val autostartConfirmedKey = booleanPreferencesKey("autostart_confirmed")
    // About this phone's own switches: not backed up, and kept when a backup is restored.
    private val phoneKeys = listOf(popupsConfirmedKey, autostartConfirmedKey)
    private val weekReadyNoteKey = booleanPreferencesKey("week_ready_note")
    private val askOnKey = booleanPreferencesKey("ask_how_long_on")
    private val askAppsKey = stringPreferencesKey("ask_how_long_apps") // package names, one per line (so backups keep it)
    private val ideaFirstKey = booleanPreferencesKey("idea_first_on") // "Show an idea first", with the same apps
    private val pauseStyleKey = stringPreferencesKey("pause_style") // PauseStyle name; missing = CLASSIC
    private val pausePlanKey = stringPreferencesKey("pause_plan") // PauseSteps: the idea planned for each reason
    private val insteadIdeasKey = stringPreferencesKey("instead_ideas")
    private val insteadAppsKey = stringPreferencesKey("instead_apps") // IdeaApps: which app each idea opens
    private val breakEnabledKey = booleanPreferencesKey("break_enabled")
    private val breakMinutesKey = intPreferencesKey("break_minutes")
    private val breakStyleKey = stringPreferencesKey("break_style")
    private val breakRepeatKey = booleanPreferencesKey("break_repeat")

    val userName: Flow<String> = store.data.map { it[nameKey].orEmpty() }

    val strictness: Flow<Strictness> = store.data.map { prefs ->
        Strictness.entries.find { it.name == prefs[strictnessKey] } ?: Strictness.FIRM
    }

    /** true = dark, false = light, null = not chosen yet (follow the phone's setting). */
    val darkMode: Flow<Boolean?> = store.data.map { it[darkModeKey] }

    suspend fun setDarkMode(dark: Boolean) {
        store.edit { it[darkModeKey] = dark }
    }

    /** Back to following the phone's light/dark setting. */
    suspend fun followSystemTheme() {
        store.edit { it.remove(darkModeKey) }
    }

    /** Highest streak milestone the mascot already celebrated (reset to 0 when a streak breaks). */
    val celebratedStreak: Flow<Int> = store.data.map { it[celebratedKey] ?: 0 }

    suspend fun setCelebratedStreak(days: Int) {
        store.edit { it[celebratedKey] = days }
    }

    /** true after the first-run walkthrough; null on a fresh install (never set). */
    val onboarded: Flow<Boolean?> = store.data.map { it[onboardedKey] }

    suspend fun setOnboarded(done: Boolean) {
        store.edit { it[onboardedKey] = done }
    }

    /** Blobby (default) or Bloomy. */
    val mascotTheme: Flow<MascotTheme> = store.data.map { prefs ->
        MascotTheme.entries.find { it.name == prefs[mascotKey] } ?: MascotTheme.BLOBBY
    }

    suspend fun setMascotTheme(theme: MascotTheme) {
        store.edit { it[mascotKey] = theme.name }
    }

    // ---- Rewards (hats and pot colours earned with streaks) ----

    private val bestStreakEverKey = intPreferencesKey("best_streak_ever")
    private fun rewardKey(theme: MascotTheme) = stringPreferencesKey("reward_${theme.name.lowercase()}")

    /** The longest streak ever seen. Only goes up, so "Clear history" doesn't take rewards away. */
    val bestStreakEver: Flow<Int> = store.data.map { it[bestStreakEverKey] ?: 0 }

    suspend fun noteStreak(best: Int) {
        store.edit { if (best > (it[bestStreakEverKey] ?: 0)) it[bestStreakEverKey] = best }
    }

    /** What the current mascot wears (null = nothing), if it's still unlocked. */
    val activeReward: Flow<MascotReward?> = store.data.map { prefs ->
        val theme = MascotTheme.entries.find { it.name == prefs[mascotKey] } ?: MascotTheme.BLOBBY
        MascotReward.entries.find { it.name == prefs[rewardKey(theme)] && it.theme == theme }
    }

    suspend fun setReward(theme: MascotTheme, reward: MascotReward?) {
        store.edit { if (reward == null) it.remove(rewardKey(theme)) else it[rewardKey(theme)] = reward.name }
    }

    /** Bloomy's current pot (see Growth). Finished pots are in the garden table instead. */
    val potProgress: Flow<PotProgress> = store.data.map { prefs ->
        PotProgress(prefs[potFlowersKey] ?: 0, prefs[potDaysKey] ?: 0, prefs[potLastDateKey], prefs[potMissedKey])
    }

    suspend fun setPotProgress(progress: PotProgress) {
        store.edit { prefs ->
            prefs[potFlowersKey] = progress.flowers
            prefs[potDaysKey] = progress.daysTowardNext
            if (progress.lastDate == null) prefs.remove(potLastDateKey) else prefs[potLastDateKey] = progress.lastDate
            if (progress.missedOn == null) prefs.remove(potMissedKey) else prefs[potMissedKey] = progress.missedOn
        }
    }

    /** What happened to Bloomy's pot since Home last showed it (null = nothing new). */
    val bloomStory: Flow<BloomStory.Saved?> = store.data.map { prefs ->
        BloomStory.decode(prefs[bloomStoryFromKey], prefs[bloomStoryKey])
    }

    /** Adds the nights' [steps] to the story; [before] = the pot before them (kept if a story is already waiting). */
    suspend fun addBloomSteps(before: PotProgress, steps: List<GrowthStep>) {
        if (steps.isEmpty()) return
        store.edit { prefs ->
            val saved = BloomStory.decode(prefs[bloomStoryFromKey], prefs[bloomStoryKey])
                ?: BloomStory.Saved(before.flowers, before.daysTowardNext, emptyList())
            val (from, text) = BloomStory.encode(saved.copy(steps = saved.steps + steps))
            prefs[bloomStoryFromKey] = from
            prefs[bloomStoryKey] = text
        }
    }

    /** Home showed the story: forget it (and the morning note, so nothing is said twice). */
    suspend fun clearBloomStory() {
        store.edit { prefs ->
            prefs.remove(bloomStoryKey)
            prefs.remove(bloomStoryFromKey)
            prefs.remove(bloomEventKey)
            prefs.remove(bloomNoteKey)
        }
    }

    /** The finished day the newest flower grew for ("yyyy-MM-dd"): the next day the widget shows it opening. */
    val lastFlowerDate: Flow<String?> = store.data.map { it[lastFlowerKey] }

    suspend fun setLastFlowerDate(date: String) {
        store.edit { it[lastFlowerKey] = date }
    }

    /** How many garden pots the garden has already shown arriving (newer ones slide in once). */
    val gardenSeen: Flow<Int> = store.data.map { it[gardenSeenKey] ?: -1 }

    suspend fun setGardenSeen(count: Int) {
        store.edit { it[gardenSeenKey] = count }
    }

    /** Show "12 min of Instagram left today" when a limited app is opened (default on). */
    val timeLeftBubble: Flow<Boolean> = store.data.map { it[timeLeftBubbleKey] ?: true }

    suspend fun setTimeLeftBubble(on: Boolean) {
        store.edit { it[timeLeftBubbleKey] = on }
    }

    /** Show today's Reels/Shorts count with the mascot while Reels or Shorts are open (default on; needs the tracker). */
    val reelBadge: Flow<Boolean> = store.data.map { it[reelBadgeKey] ?: true }

    suspend fun setReelBadge(on: Boolean) {
        store.edit { it[reelBadgeKey] = on }
    }

    /** Where the user dragged the count to (top centre until then). */
    val reelBadgePlace: Flow<BadgeSpot.Place> = store.data.map {
        BadgeSpot.Place(it[reelBadgeXKey] ?: BadgeSpot.DEFAULT.x, it[reelBadgeYKey] ?: BadgeSpot.DEFAULT.y)
    }

    suspend fun setReelBadgePlace(place: BadgeSpot.Place) {
        store.edit {
            it[reelBadgeXKey] = place.x
            it[reelBadgeYKey] = place.y
        }
    }

    /** The mascot's sounds in the app and on notifications (default on; see SoundFx). */
    val sounds: Flow<Boolean> = store.data.map { it[soundsKey] ?: true }

    suspend fun setSounds(on: Boolean) {
        store.edit { it[soundsKey] = on }
    }

    /** The slow-down plan (limits a little lower every week, see [SlowDownPlan]). */
    val slowPlan: Flow<SlowPlan> = store.data.map {
        SlowPlan(
            on = it[slowPlanOnKey] ?: false,
            stepMinutes = it[slowPlanStepKey] ?: SlowDownPlan.DEFAULT_STEP,
            goalMinutes = it[slowPlanGoalKey] ?: SlowDownPlan.DEFAULT_GOAL,
            lastStep = it[slowPlanLastKey]
        )
    }

    /** Switching the plan on starts the week from [today]; off forgets the date. */
    suspend fun setSlowPlanOn(on: Boolean, today: java.time.LocalDate = java.time.LocalDate.now()) {
        store.edit {
            it[slowPlanOnKey] = on
            if (on) it[slowPlanLastKey] = today.toString() else it.remove(slowPlanLastKey)
        }
    }

    suspend fun setSlowPlanStep(minutes: Int) {
        store.edit { it[slowPlanStepKey] = minutes }
    }

    suspend fun setSlowPlanGoal(minutes: Int) {
        store.edit { it[slowPlanGoalKey] = minutes }
    }

    suspend fun setSlowPlanLastStep(day: java.time.LocalDate) {
        store.edit { it[slowPlanLastKey] = day.toString() }
    }

    /**
     * After a restore from Google backup: forget what was about the old phone (its switches, and that a
     * widget was placed there), so setup and Home ask again on this one.
     */
    suspend fun forgetThisPhone() {
        store.edit { prefs ->
            phoneKeys.forEach { prefs.remove(it) }
            prefs.remove(widgetCardDoneKey)
        }
    }

    /** Home's "Put me on your home screen" card was used or closed, so it doesn't come back. */
    val widgetCardDone: Flow<Boolean> = store.data.map { it[widgetCardDoneKey] ?: false }

    suspend fun setWidgetCardDone() {
        store.edit { it[widgetCardDoneKey] = true }
    }

    /** Home's "Count your Reels & Shorts" card was closed, or the tracker was turned on: it doesn't come back. */
    val reelCardDone: Flow<Boolean> = store.data.map { it[reelCardDoneKey] ?: false }

    suspend fun setReelCardDone() {
        store.edit { it[reelCardDoneKey] = true }
    }

    /** "Not now" on the setup guide's "Count Reels & Shorts" step: it isn't asked again (Limits still offers it). */
    val trackerSetupSkipped: Flow<Boolean> = store.data.map { it[trackerSetupSkippedKey] ?: false }

    suspend fun setTrackerSetupSkipped() {
        store.edit { it[trackerSetupSkippedKey] = true }
    }

    /**
     * Setup steps the user said are done because the phone can't be asked: vivo/iQOO's pop-ups in the
     * background, and Autostart on brands other than Xiaomi (see SetupChecks.needsConfirming).
     */
    val confirmedSteps: Flow<Set<SetupStep>> = store.data.map { prefs ->
        buildSet {
            if (prefs[popupsConfirmedKey] == true) add(SetupStep.POPUPS)
            if (prefs[autostartConfirmedKey] == true) add(SetupStep.AUTOSTART)
        }
    }

    /** "I've done it" on a step in [confirmedSteps]. */
    suspend fun setStepConfirmed(step: SetupStep) {
        when (step) {
            SetupStep.POPUPS -> store.edit { it[popupsConfirmedKey] = true }
            SetupStep.AUTOSTART -> store.edit { it[autostartConfirmedKey] = true }
            else -> Unit // the phone can tell us about the others
        }
    }

    /** Sunday evening note that the week in review is ready. On by default. */
    val weekReadyNote: Flow<Boolean> = store.data.map { it[weekReadyNoteKey] ?: true }

    suspend fun setWeekReadyNote(on: Boolean) {
        store.edit { it[weekReadyNoteKey] = on }
    }

    /** "Before an app opens": "Ask how long", "Show an idea first" (both off by default) and their apps. */
    val askHowLong: Flow<AskSettings> = store.data.map { prefs ->
        AskSettings(
            on = prefs[askOnKey] ?: false,
            apps = prefs[askAppsKey]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList(),
            ideaFirst = prefs[ideaFirstKey] ?: false
        )
    }

    suspend fun setIdeaFirstOn(on: Boolean) {
        store.edit { it[ideaFirstKey] = on }
    }

    /** How the Pause screen looks. Everyone has [PauseStyle.CLASSIC] until they choose the other. */
    val pauseStyle: Flow<PauseStyle> = store.data.map { prefs ->
        PauseStyle.entries.find { it.name == prefs[pauseStyleKey] } ?: PauseStyle.CLASSIC
    }

    suspend fun setPauseStyle(style: PauseStyle) {
        store.edit { it[pauseStyleKey] = style.name }
    }

    /** "My plan": the idea wanted for each Pause screen reason (see [PauseSteps]). */
    val pausePlan: Flow<Map<String, String>> = store.data.map { PauseSteps.parse(it[pausePlanKey]) }

    /** [idea] null = "Surprise me". */
    suspend fun setPlannedIdea(reason: String, idea: String?) {
        store.edit { prefs ->
            val plan = PauseSteps.parse(prefs[pausePlanKey])
            prefs[pausePlanKey] = PauseSteps.format(if (idea == null) plan - reason else plan + (reason to IdeaApps.clean(idea)))
        }
    }

    suspend fun setAskHowLongOn(on: Boolean) {
        store.edit { it[askOnKey] = on }
    }

    suspend fun addAskApp(packageName: String) {
        store.edit { prefs ->
            val apps = prefs[askAppsKey]?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()
            if (packageName !in apps) prefs[askAppsKey] = (apps + packageName).joinToString("\n")
        }
    }

    suspend fun removeAskApp(packageName: String) {
        store.edit { prefs ->
            val apps = prefs[askAppsKey]?.split('\n')?.filter { it.isNotBlank() && it != packageName } ?: emptyList()
            prefs[askAppsKey] = apps.joinToString("\n")
        }
    }

    /** "Do this instead" ideas for the Pause screen (saved one per line). Never edited = a starter list. */
    val insteadIdeas: Flow<List<String>> = store.data.map { prefs ->
        prefs[insteadIdeasKey]?.split('\n')?.filter { it.isNotBlank() } ?: STARTER_IDEAS
    }

    suspend fun setInsteadIdeas(ideas: List<String>) {
        store.edit { prefs ->
            val clean = ideas.map(IdeaApps::clean)
            prefs[insteadIdeasKey] = clean.joinToString("\n")
            // A removed idea forgets its app.
            prefs[insteadAppsKey] = IdeaApps.format(IdeaApps.keepOnly(IdeaApps.parse(prefs[insteadAppsKey]), clean))
            // ...and a reason it was planned for goes back to "Surprise me".
            prefs[pausePlanKey] = PauseSteps.format(PauseSteps.keepOnly(PauseSteps.parse(prefs[pausePlanKey]), clean))
        }
    }

    /** The app each idea opens from the Pause screen, as the user picked it (see [IdeaApps]). */
    val insteadApps: Flow<Map<String, String>> = store.data.map { prefs -> IdeaApps.parse(prefs[insteadAppsKey]) }

    /** [app] = a package, [IdeaApps.PHONE] / [IdeaApps.MESSAGES], or [IdeaApps.NONE] ("just go home"). */
    suspend fun setInsteadApp(idea: String, app: String) {
        store.edit { prefs ->
            prefs[insteadAppsKey] = IdeaApps.format(IdeaApps.parse(prefs[insteadAppsKey]) + (IdeaApps.clean(idea) to app))
        }
    }

    /** A new flower or full pot Bloomy hasn't celebrated yet (null = nothing to show). */
    val bloomEvent: Flow<BloomEvent?> = store.data.map { prefs ->
        BloomEvent.entries.find { it.name == prefs[bloomEventKey] }
    }

    /**
     * A full pot beats a flower: never replace a pending POT with FLOWER (a lost flower is news
     * of its own and replaces either). null clears it.
     * A new event also queues the morning notification (BloomNotice); clearing it (the user
     * saw the Home pop-up) drops the notification too, so it never says it twice.
     */
    suspend fun setBloomEvent(event: BloomEvent?) {
        store.edit { prefs ->
            when {
                event == null -> {
                    prefs.remove(bloomEventKey)
                    prefs.remove(bloomNoteKey)
                }
                event == BloomEvent.FLOWER && prefs[bloomEventKey] == BloomEvent.POT.name -> Unit
                else -> {
                    prefs[bloomEventKey] = event.name
                    prefs[bloomNoteKey] = true
                }
            }
        }
    }

    /** true = Bloomy's "new flower" notification hasn't gone out yet. */
    val bloomNotePending: Flow<Boolean> = store.data.map { it[bloomNoteKey] ?: false }

    suspend fun setBloomNoteSent() {
        store.edit { it.remove(bloomNoteKey) }
    }

    /** Break reminder choices (defaults: on, 20 min, notification + bubble, keep reminding). */
    val breakSettings: Flow<BreakSettings> = store.data.map { prefs ->
        BreakSettings(
            enabled = prefs[breakEnabledKey] ?: true,
            minutes = prefs[breakMinutesKey] ?: BreakSettings.DEFAULT_MINUTES,
            style = ReminderStyle.entries.find { it.name == prefs[breakStyleKey] } ?: ReminderStyle.BOTH,
            repeat = prefs[breakRepeatKey] ?: true
        )
    }

    suspend fun setBreakSettings(settings: BreakSettings) {
        store.edit { prefs ->
            prefs[breakEnabledKey] = settings.enabled
            prefs[breakMinutesKey] = settings.minutes
            prefs[breakStyleKey] = settings.style.name
            prefs[breakRepeatKey] = settings.repeat
        }
    }

    /**
     * Every setting as JSON, for Backup: {"key": {"t": "s|i|l|b|f|d", "v": value}}.
     * Generic, so settings added later are backed up too.
     */
    suspend fun exportJson(): JSONObject {
        val json = JSONObject()
        store.data.first().asMap().forEach { (key, value) ->
            if (key in phoneKeys) return@forEach // about this phone, not something to restore on a new one
            val (type, v) = when (value) {
                is String -> "s" to value
                is Int -> "i" to value
                is Long -> "l" to value
                is Boolean -> "b" to value
                is Float -> "f" to value.toDouble()
                is Double -> "d" to value
                else -> return@forEach // (string sets aren't used)
            }
            json.put(key.name, JSONObject().put("t", type).put("v", v))
        }
        return json
    }

    /** Replaces every setting with the ones from [json] (see [exportJson]). */
    suspend fun importJson(json: JSONObject) {
        store.edit { prefs ->
            val onThisPhone = phoneKeys.associateWith { prefs[it] } // stays with this phone
            prefs.clear()
            onThisPhone.forEach { (key, value) -> if (value != null) prefs[key] = value }
            json.keys().forEach { name ->
                val entry = json.getJSONObject(name)
                when (entry.getString("t")) {
                    "s" -> prefs[stringPreferencesKey(name)] = entry.getString("v")
                    "i" -> prefs[intPreferencesKey(name)] = entry.getInt("v")
                    "l" -> prefs[longPreferencesKey(name)] = entry.getLong("v")
                    "b" -> prefs[booleanPreferencesKey(name)] = entry.getBoolean("v")
                    "f" -> prefs[floatPreferencesKey(name)] = entry.getDouble("v").toFloat()
                    "d" -> prefs[doublePreferencesKey(name)] = entry.getDouble("v")
                }
            }
        }
    }

    suspend fun setUserName(name: String) {
        store.edit { it[nameKey] = name.trim() }
    }

    suspend fun setStrictness(strictness: Strictness) {
        store.edit { it[strictnessKey] = strictness.name }
    }

    companion object {
        /** What the Pause screen suggests until the user writes their own ideas. */
        val STARTER_IDEAS = listOf(
            "Drink a glass of water",
            "Stretch for one minute",
            "Step outside for some air",
            "Read a few pages of a book",
            "Call someone you like"
        )
    }
}
