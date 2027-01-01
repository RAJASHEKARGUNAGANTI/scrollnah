package com.unscroll.app.data

/**
 * Search in Settings (2.6.5, developer: "add search ... it should work very efficiently, not just
 * keyword matching"). Everything runs on the phone: no AI model, no internet.
 *
 * It finds a setting by what people mean, not only the words on screen:
 * - related words: "kid", "child" or "password" find Parent lock; "dark", "night mode" or
 *   "colour" find Light or dark; "google drive" finds Auto-save my backup ([concepts]);
 * - word forms: "counting" = "count", "reminders" = "reminder" ([stem]);
 * - typos: "notifcations", "pasword", "drak" ([typo]);
 * - half-typed words: "noti" finds Notifications;
 * - whole questions: "how do I stop Instagram at night" finds Bedtime: little words like
 *   "how do I" are ignored, and a word that fits many settings ("stop") counts for less than
 *   one that fits few ("night"), like in a search engine; app names count for less too.
 * Settings on the Limits tab and pages opened from it are found too ([Place]).
 * Pure Kotlin, so it is unit-tested.
 */
object SettingsSearch {

    /** Where a result opens. [SETTINGS] scrolls to [SearchEntry.section] in Settings. */
    enum class Place { SETTINGS, LIMITS, LIMITS_REELS, BREAKS, GARDEN, INBOX }

    /** One thing that can be found: a setting, or a page with settings. */
    data class SearchEntry(
        val id: String,
        val title: String,
        /** Where it is, shown under the title ("Settings > Data"). */
        val where: String,
        val place: Place,
        /** For [Place.SETTINGS]: the section to scroll to (see [SECTIONS]). */
        val section: String? = null,
        /** Words people might use for it, besides the title. */
        val words: String = "",
        /** For [Place.SETTINGS]: the title of the row to light up (null = the whole section). */
        val row: String? = null,
    )

    /** Settings' sections, in their order on screen (keys of the list's items). */
    val SECTIONS = listOf(
        "you", "parent_lock", "mascot", "look", "reminders", "ask", "pause", "instead",
        "permissions", "focus", "data", "feedback", "about",
    )

    // Ids of entries that only some phones or versions have (the screen hides them).
    const val ID_REEL_BADGE = "reel_badge"
    const val ID_TRACKER = "tracker"
    const val ID_PAYMENT = "payment"
    const val ID_RATE = "rate"
    const val ID_REELS_DAY = "reels_day"
    const val ID_REELS_MINUTES = "reels_minutes"

    private fun s(id: String, section: String, title: String, sectionName: String, words: String, row: String? = title) =
        SearchEntry(id, title, "Settings > $sectionName", Place.SETTINGS, section, words, row)

    private fun limits(id: String, title: String, words: String, place: Place = Place.LIMITS) =
        SearchEntry(id, title, if (place == Place.LIMITS_REELS) "Limits > Reels & Shorts" else "Limits", place, null, words)

    val entries: List<SearchEntry> = listOf(
        s("name", "you", "Your name", "You", "name nickname call me first name greeting hey", row = "Name"),
        s("parent_lock", "parent_lock", "Parent lock", "Parent lock",
            "parent child kid son daughter teen family lock pin pattern password protect against changes to limits and settings"),
        s("fingerprint", "parent_lock", "Fingerprint unlock", "Parent lock", "fingerprint biometric finger touch unlock parent lock", row = "Parent lock"),
        s("uninstall", "parent_lock", "Uninstall protection", "Parent lock", "uninstall remove delete app protect device admin child", row = "Parent lock"),
        s("tamper", "parent_lock", "Tampering report", "Parent lock", "report tampering cheat log force stop child changed", row = "Parent lock"),
        s("mascot", "mascot", "Choose your mascot", "Mascot", "mascot buddy character blobby bloomy blob plant pet companion switch", row = null),
        s("sounds", "mascot", "Sounds", "Mascot", "sound audio noise volume mute quiet silent chirp"),
        s("widget", "mascot", "Home-screen widget", "Mascot", "widget homescreen launcher add"),
        s("rewards", "mascot", "Hats and pot colours", "Mascot", "hat reward prize unlock potcolour outfit costume streak", row = null),
        SearchEntry("garden", "Garden", "Your full pots", Place.GARDEN, words = "garden pot flower bloomy collection saved full"),
        s("look", "look", "Light or dark", "Look", "dark light theme colour appearance black white follow phone system", row = null),
        s("time_left", "reminders", "Show time left", "Reminders", "time left bubble popup minutes remaining open app"),
        s(ID_REEL_BADGE, "reminders", "Reel count while scrolling", "Reminders", "reel short count counter badge bubble floating number overlay move drag hide"),
        s("week_note", "reminders", "Week in review on Sundays", "Reminders", "week review report summary sunday notification"),
        s("idea_first", "ask", "Show an idea first", "Before an app opens",
            "idea first before opening app launch suggestion instead redirect delay wait mindful think twice green page"),
        s("ask", "ask", "Ask how long", "Before an app opens", "ask how long question before opening 5 10 minute intention"),
        s("pause_style", "pause", "Pause screen: Classic or Step by step", "Pause screen",
            "pause style look design simple simpler one question at a time everything page", row = null),
        s("pause_plan", "pause", "My plan", "Pause screen", "plan reason bored boredom habit replying work idea match why", row = null),
        s("instead", "instead", "Do this instead ideas", "Do this instead", "idea instead alternative activity suggestion pause screen hobby machine spin lever open app duolingo productive learn call phone", row = null),
        s("usage", "permissions", "Usage access", "Permissions", "usage access permission count minute wrong number screen time"),
        s("notifications", "permissions", "Notifications", "Permissions", "notification permission allow alert reminder not showing"),
        s("overlay", "permissions", "Display over other apps", "Permissions", "overlay display over permission pause screen not showing popup"),
        s("battery", "permissions", "Run in background", "Permissions", "battery background optimisation killed stop asleep"),
        s("autostart", "permissions", "Start by itself", "Permissions", "autostart start stop killed asleep xiaomi vivo oppo samsung neversleep"),
        s(ID_TRACKER, "permissions", "Reels, Shorts & website tracker", "Permissions",
            "tracker accessibility reel short website browser chrome count video permission"),
        s(ID_PAYMENT, "permissions", "Payment app not opening?", "Permissions", "upi bank payment phonepe gpay paytm bhim refuse accessibility"),
        s("app_info", "permissions", "App info", "Permissions", "app info system force stop extra phone settings"),
        s("focus_timer", "focus", "Full-screen focus timer", "Focus & passes", "focus timer fullscreen countdown study concentrate", row = null),
        s("passes", "focus", "Leftover +5 passes", "Focus & passes", "pass extra minute more allowance snooze clear"),
        s("backup", "data", "Save a backup", "Data", "backup save export file copy"),
        s("autosave", "data", "Auto-save my backup", "Data", "autosave backup daily drive cloud sync automatic"),
        s("restore", "data", "Restore a backup", "Data", "restore import newphone transfer move recover load"),
        s("google_backup", "data", "Google backup", "Data", "google backup account reset restore", row = null),
        s("clear", "data", "Clear history", "Data", "clear delete erase reset wipe history stats streak start over"),
        s("feedback", "feedback", "Send feedback", "Feedback", "feedback bug problem contact help support idea feature request suggest"),
        s(ID_RATE, "feedback", "Rate ScrollNah", "Feedback", "rate review star play store"),
        s("about", "about", "About ScrollNah", "About", "about version website source code github open privacy", row = null),
        limits("limits", "App limits", "limit daily time minute add app set how long per day"),
        limits("weekend", "Weekend limits", "weekend weekday saturday sunday different day limit"),
        limits("opens", "Opens a day", "open times visit count limit launch"),
        limits("budgets", "Shared budgets", "shared budget group together combined total several limit"),
        limits("strictness", "How strict: Chill, Firm, Beast", "strict chill firm beast hard lock block"),
        limits("pause_preview", "See the Pause screen", "pause screen preview"),
        limits("slow_down", "Slow-down plan", "slow down plan gradual reduce lower every week goal"),
        limits("bedtime", "Bedtime", "bedtime sleep night bed schedule"),
        limits("work_hours", "Work hours", "work hour office job school schedule weekday"),
        limits(ID_REELS_DAY, "Reels & Shorts a day", "reel short daily number count limit video", Place.LIMITS_REELS),
        limits(ID_REELS_MINUTES, "Reels & Shorts minute limits", "reel short minute time limit", Place.LIMITS_REELS),
        SearchEntry("breaks", "Break reminders", "Limits", Place.BREAKS, words = "break reminder remind rest straight session nudge"),
        SearchEntry("inbox", "Notes from your mascot", "Home > bell", Place.INBOX, words = "bell note inbox message notification"),
    )

    /**
     * The entries matching [query], best first (at most [max]). [hidden] = ids this phone
     * doesn't show. An empty or meaningless query finds nothing.
     */
    fun search(query: String, hidden: Set<String> = emptySet(), max: Int = 8): List<SearchEntry> {
        val terms = tokens(query)
            .filter { it !in STOP_WORDS && it + "e" !in STOP_WORDS } // "changing" -> "chang" = "change"
            .filter { it.length >= 2 || it[0].isDigit() }
            .distinct()
        if (terms.isEmpty()) return emptyList()
        val shown = indexed.filter { it.entry.id !in hidden }
        // How well each word matches each entry.
        val matches = terms.map { t -> shown.map { e -> maxOf(bestMatch(t, e.title), bestMatch(t, e.rest) * REST_WEIGHT) } }
        // A word that fits many entries says less ("stop") than one that fits few ("night").
        val weights = terms.mapIndexed { i, t ->
            val fits = matches[i].count { it >= MIN_MATCH }.coerceAtLeast(1)
            (if (t in APP_NAMES) 0.5 else 1.0) / (1.0 + kotlin.math.ln(fits.toDouble()))
        }
        val totalWeight = weights.sum()
        val scored = shown.indices.mapNotNull { j ->
            val best = terms.indices.maxOf { matches[it][j] }
            if (best < MIN_MATCH) return@mapNotNull null
            shown[j].entry to terms.indices.sumOf { matches[it][j] * weights[it] } / totalWeight
        }
        val top = scored.maxOfOrNull { it.second } ?: return emptyList()
        return scored
            .filter { it.second >= top * RELATIVE_CUTOFF }
            .sortedByDescending { it.second } // stable: equal scores keep the list's order
            .take(max)
            .map { it.first }
    }

    // ---- How well one search word matches one entry's words (0 = not at all, 1 = the same word) ----

    private const val REST_WEIGHT = 0.8     // a word in the title counts more than one in the description
    private const val MIN_MATCH = 0.45      // an entry needs at least one word matching this well
    private const val RELATIVE_CUTOFF = 0.3 // and a score near the best result's

    private class Indexed(val entry: SearchEntry, val title: List<String>, val rest: List<String>)

    private val indexed by lazy {
        entries.map { e -> Indexed(e, tokens(e.title), tokens(e.where + " " + e.words)) }
    }

    private fun bestMatch(term: String, words: List<String>): Double = words.maxOfOrNull { match(term, it) } ?: 0.0

    private fun match(term: String, word: String): Double {
        if (term == word) return 1.0
        if (term.length >= 3 && word.startsWith(term)) return 0.8 // still typing: "noti"
        if (word.length >= 5 && term.startsWith(word)) return 0.7 // "stricter" -> "strict"
        val termConcepts = conceptsOf(term)
        val wordConcepts = CONCEPT_OF[word].orEmpty()
        if (termConcepts.exact.any { it in wordConcepts }) return 0.75 // "kid" -> parent lock
        if (term.length >= 4 && typo(term, word)) return 0.6
        if (termConcepts.near.any { it in wordConcepts }) return 0.5 // "pasword" -> "password" -> lock
        return 0.0
    }

    /** The groups a search word belongs to: [exact] as written, [near] after a typo or as a half-typed word. */
    private class Concepts(val exact: Set<Int>, val near: Set<Int>)

    private val conceptCache = HashMap<String, Concepts>()

    private fun conceptsOf(term: String): Concepts = synchronized(conceptCache) {
        conceptCache.getOrPut(term) {
            val exact = CONCEPT_OF[term].orEmpty()
            val near = if (exact.isNotEmpty()) emptySet() else CONCEPT_OF.entries
                .filter { (w, _) -> (term.length >= 3 && w.startsWith(term)) || (term.length >= 4 && typo(term, w)) }
                .flatMap { it.value }.toSet()
            Concepts(exact, near)
        }
    }

    /**
     * True if [a] is [b] with a small typo: one letter wrong, missing, extra or two swapped
     * (two for words of 7 letters or more).
     */
    internal fun typo(a: String, b: String): Boolean {
        if (minOf(a.length, b.length) < 4) return false // too short to guess
        val allowed = if (minOf(a.length, b.length) >= 7) 2 else 1
        if (kotlin.math.abs(a.length - b.length) > allowed) return false
        // Damerau-Levenshtein (optimal string alignment) distance.
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
        }
        return d[a.length][b.length] in 1..allowed
    }

    // ---- Turning text into words ----

    /** Lower case, phrases joined ("google drive" -> "drive"), split, each word in its base form. */
    internal fun tokens(text: String): List<String> {
        var t = " " + text.lowercase()
            .replace("&", " and ")
            .replace("+5", " pass ")
            .replace("'", "")
            .replace(Regex("[^a-z0-9]+"), " ") + " "
        for ((phrase, word) in PHRASES) t = t.replace(" $phrase ", " $word ")
        return t.split(' ').filter { it.isNotEmpty() }.map(::stem)
    }

    /** A rough English base form: "reminders" -> "reminder", "counting" -> "count", "stopped" -> "stop". */
    internal fun stem(word: String): String {
        var w = word
        when {
            w.length > 5 && w.endsWith("ing") -> w = undouble(w.dropLast(3))
            w.length > 4 && w.endsWith("ies") -> w = w.dropLast(3) + "y"
            w.length > 4 && w.endsWith("ed") && !w.endsWith("eed") -> w = undouble(w.dropLast(2))
            w.length > 4 && (w.endsWith("ches") || w.endsWith("shes") || w.endsWith("xes") || w.endsWith("sses")) -> w = w.dropLast(2)
            w.length > 3 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us") -> w = w.dropLast(1)
        }
        return w
    }

    /** "stopp" -> "stop" (but "scroll" stays). */
    private fun undouble(w: String): String =
        if (w.length >= 4 && w[w.length - 1] == w[w.length - 2] && w.last() !in "lsz") w.dropLast(1) else w

    // ---- What people mean ----

    /** Phrases that mean one thing (after lower-casing and removing punctuation). */
    private val PHRASES = listOf(
        "do not disturb" to "focus", "dont disturb" to "focus",
        "night mode" to "dark", "dark mode" to "dark", "light mode" to "light",
        "home screen" to "homescreen", "google drive" to "drive", "new phone" to "newphone",
        "screen time" to "usage", "how many" to "count", "pop up" to "popup", "back up" to "backup",
        "auto save" to "autosave", "auto start" to "autostart", "full screen" to "fullscreen",
        "force stop" to "forcestop", "five more" to "pass", "5 more" to "pass", "more time" to "pass",
        "time limit" to "limit", "step by step" to "stepbystep",
        "pause screen" to "pausescreen", "block screen" to "pausescreen", "blocking screen" to "pausescreen", "play store" to "playstore", "start over" to "reset",
        "never sleeping" to "neversleep", "pot colours" to "potcolour", "pot colour" to "potcolour", "pot colors" to "potcolour", "pot color" to "potcolour",
    )

    /** Words that don't say what someone looks for ("how do I turn on ..."). */
    private val STOP_WORDS = setOf(
        "how", "do", "does", "i", "the", "a", "an", "to", "my", "me", "can", "could", "where", "is", "it", "its",
        "of", "for", "on", "off", "in", "at", "and", "or", "turn", "set", "change", "make", "want", "get", "find",
        "show", "see", "setting", "option", "enable", "disable", "switch", "mode", "please", "what", "which",
        "app", "this", "that", "with", "when", "why", "keep", "be", "are", "was", "from", "up", "too", "so", "not",
        "dont", "doesnt", "you", "your", "scrollnah", "there", "any", "some", "use", "using", "need",
    ).map(::stem).toSet()

    /** App names: they say which app, not which setting, so they count for less. */
    private val APP_NAMES = setOf(
        "instagram", "insta", "youtube", "yt", "facebook", "fb", "snapchat", "snap", "linkedin", "reddit",
        "twitter", "whatsapp", "netflix", "threads", "tiktok", "game",
    )

    /** Groups of words that mean the same thing here (each word in its base form, see [stem]). */
    private val CONCEPTS: List<List<String>> = listOf(
        listOf("lock", "pin", "password", "passcode", "pattern", "protect", "secure", "code"),
        listOf("child", "kid", "son", "daughter", "teen", "teenager", "family", "parent", "parental", "children"),
        listOf("uninstall", "remove", "delete"),
        listOf("mascot", "buddy", "character", "pet", "companion", "blob", "blobby", "bloomy", "avatar", "plant"),
        listOf("sound", "audio", "noise", "volume", "mute", "quiet", "silent", "beep", "chirp", "music"),
        listOf("dark", "light", "theme", "colour", "color", "appearance", "black", "white"),
        listOf("notification", "notify", "alert", "ping", "buzz", "message"),
        listOf("break", "rest", "stretch", "breather"),
        listOf("remind", "reminder", "nudge"),
        listOf("bedtime", "sleep", "night", "bed", "late", "evening", "midnight"),
        listOf("work", "office", "job", "school", "class", "college"),
        listOf("focus", "concentrate", "study", "exam", "distraction", "distract"),
        listOf("strict", "chill", "firm", "beast", "hard", "harsh", "block", "force", "stop"),
        listOf("backup", "save", "export", "copy", "drive", "cloud", "sync"),
        listOf("restore", "import", "recover", "transfer", "move", "newphone", "load"),
        listOf("clear", "erase", "reset", "wipe", "delete"),
        listOf("reel", "short", "spotlight", "tiktok", "video", "clip"),
        listOf("website", "site", "browser", "chrome", "web", "url"),
        listOf("battery", "background", "kill", "asleep", "neversleep", "forcestop", "stop", "optimisation", "optimization"),
        listOf("autostart", "boot", "restart"),
        listOf("feedback", "bug", "problem", "issue", "crash", "contact", "help", "support", "suggest", "idea", "request"),
        listOf("widget", "homescreen", "launcher"),
        listOf("limit", "cap", "restrict", "restriction", "quota", "maximum", "max"),
        listOf("name", "nickname", "call"),
        listOf("hat", "reward", "prize", "outfit", "costume", "accessory"),
        listOf("count", "counter", "number", "tally"),
        listOf("upi", "bank", "payment", "pay", "phonepe", "gpay", "paytm", "bhim", "money"),
        listOf("garden", "pot", "flower", "collection"),
        listOf("week", "weekly", "sunday", "summary", "report", "review", "stat", "statistic"),
        listOf("pass", "extra", "allowance", "snooze"),
        listOf("permission", "access", "allow", "grant", "accessibility", "overlay"),
        listOf("instead", "alternative", "activity", "hobby", "idea"),
        listOf("time", "minute", "hour", "usage"),
        listOf("weekend", "saturday", "sunday", "weekday"),
        listOf("slow", "gradual", "reduce", "lower", "less", "decrease"),
        listOf("share", "budget", "together", "combine", "group", "total"),
        listOf("ask", "question", "intention"),
        listOf("open", "launch", "visit"),
        listOf("instagram", "insta", "youtube", "yt", "facebook", "fb", "snapchat", "snap", "linkedin", "reddit",
            "twitter", "whatsapp", "netflix", "threads", "game", "app"),
    )

    /** Base-form word -> the groups it is in. */
    private val CONCEPT_OF: Map<String, Set<Int>> by lazy {
        val map = HashMap<String, MutableSet<Int>>()
        CONCEPTS.forEachIndexed { i, group -> group.forEach { map.getOrPut(stem(it)) { mutableSetOf() }.add(i) } }
        map
    }
}
