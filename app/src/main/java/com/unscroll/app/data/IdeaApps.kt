package com.unscroll.app.data

/**
 * Which app "I'll do it" opens for a "Do this instead" idea on the Pause screen (2.6.5, developer
 * idea): "Call someone you like" opens the Phone app, "Practice Spanish" could open Duolingo, and
 * an idea with no app ("Drink a glass of water") goes to the home screen, as before.
 *
 * Saved per idea, one "idea<TAB>app" per line. The app is a package name, [PHONE] or [MESSAGES]
 * (whatever this phone's own Phone / Messages app is, so it also works after a restore on another
 * phone), or [NONE] when the user chose "just go home". An idea with nothing saved gets
 * [defaultFor]. Pure logic (tested); the Android side is in ui/screens/InsteadApps.kt.
 */
object IdeaApps {
    const val PHONE = "@phone"
    const val MESSAGES = "@messages"
    const val NONE = ""

    // Whole words only: "call" opens the Phone app, but "calligraphy" or "put the phone away" don't.
    private val PHONE_WORDS = setOf("call", "calls", "calling", "ring", "talk", "talking", "dial", "facetime")
    private val MESSAGE_WORDS = setOf("text", "texts", "texting", "message", "messages", "sms")

    /** What an idea opens when the user hasn't picked anything for it. */
    fun defaultFor(idea: String): String? {
        val words = idea.lowercase().split(Regex("[^a-z]+")).toSet()
        return when {
            words.any { it in PHONE_WORDS } -> PHONE
            words.any { it in MESSAGE_WORDS } -> MESSAGES
            else -> null
        }
    }

    /** What [idea] opens: the user's own choice, else the default (null = the home screen). */
    fun choice(idea: String, saved: Map<String, String>): String? =
        if (idea in saved) saved.getValue(idea).ifEmpty { null } else defaultFor(idea)

    /** The saved choice -> one "idea<TAB>app" per line. */
    fun format(saved: Map<String, String>): String =
        saved.entries.joinToString("\n") { (idea, app) -> "${clean(idea)}\t$app" }

    fun parse(text: String?): Map<String, String> =
        text.orEmpty().split('\n').mapNotNull { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0) null else line.substring(0, tab) to line.substring(tab + 1).trim()
        }.toMap()

    /** Forgets the choices of ideas that were removed. */
    fun keepOnly(saved: Map<String, String>, ideas: List<String>): Map<String, String> =
        saved.filterKeys { it in ideas }

    /** Ideas can't hold tabs or new lines (they'd break the saved list). */
    fun clean(idea: String): String = idea.replace('\t', ' ').replace('\n', ' ')

    /**
     * Whether "I'll do it" may open [packageName]: never an app the user limits or asks about
     * (that would just bring the Pause screen back), and never the app being paused.
     */
    fun allowed(packageName: String, limited: Set<String>, paused: String? = null): Boolean =
        packageName.isNotEmpty() && packageName !in limited && packageName != paused
}
