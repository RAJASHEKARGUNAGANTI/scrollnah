package com.unscroll.app.ui.navigation

enum class Destination(val route: String, val label: String) {
    HOME("home", "Home"),
    LIMITS("limits", "Limits"),
    STATS("stats", "Stats"),
    SETTINGS("settings", "Settings")
}

/** Not a bottom-nav tab, so it lives outside the enum. */
const val ADD_APP_ROUTE = "add_app"
/** Adding an app to "Ask how long" (from Settings). */
const val ASK_ADD_APP_ROUTE = "ask_add_app"
const val IDEA_APP_ROUTE = "idea_app?idea={idea}" // what a "Do this instead" idea opens

fun ideaAppRoute(idea: String) = "idea_app?idea=" + android.net.Uri.encode(idea)
/** Preview of the Pause screen (opened from Limits; the real one is PauseActivity). */
const val PAUSE_PREVIEW_ROUTE = "pause_preview"
const val BREAKS_ROUTE = "breaks"
const val GARDEN_ROUTE = "garden"
const val WEEK_REVIEW_ROUTE = "week_review"
/** ScrollNah's own notes, from the bell on Home (see Inbox). */
const val INBOX_ROUTE = "inbox"
