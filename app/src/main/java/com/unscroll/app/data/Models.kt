package com.unscroll.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

enum class Strictness(val title: String, val subtitle: String) {
    CHILL("Chill", "Gentle nudge"),
    FIRM("Firm", "Pause screen"),
    BEAST("Beast", "Hard lock")
}

val pauseReasons = listOf("Bored", "Replying to someone", "Pure habit", "Work thing")

/** The app's public GitHub repo (source code). */
const val REPO_URL = "https://github.com/RAJASHEKARGUNAGANTI/scrollnah"

/** The ScrollNah website (the `website/` folder, hosted on Vercel). */
const val WEBSITE_URL = "https://scrollnah.vercel.app"

/**
 * ScrollNah's Google Play page: in the Play Store app (where "Rate this app" is), and on the web
 * for phones without the Play Store. [packageName] is the app ID, "app.scrollnah".
 */
fun playListingUrls(packageName: String): Pair<String, String> =
    "market://details?id=$packageName" to "https://play.google.com/store/apps/details?id=$packageName"

/** The three kinds of message on the website's feedback page (its `?type=` values). */
enum class FeedbackType(val id: String, val title: String, val detail: String) {
    FEEDBACK("feedback", "Send feedback", "What you like, or what annoys you"),
    FEATURE("feature", "Request a feature", "Something you wish ScrollNah did"),
    BUG("bug", "Report a bug", "Your app version and phone are filled in")
}

/**
 * Link to the website's feedback form with the app details filled in, so people don't have to look
 * them up. The website shows them in editable boxes; nothing is sent until the person presses Send there.
 * [store] is the app version's store, "play" or "github" (BuildConfig.FLAVOR).
 */
fun websiteFeedbackUrl(type: FeedbackType, appVersion: String, android: String, device: String, store: String): String {
    fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    val src = if (store == "play" || store == "github") store else "unknown"
    return "$WEBSITE_URL/feedback?type=${type.id}&v=${enc(appVersion)}&android=${enc(android)}&device=${enc(device)}&src=$src"
}

const val MIN_LIMIT_MINUTES = 5
const val MAX_LIMIT_MINUTES = 180
const val LIMIT_STEP_MINUTES = 5
const val DEFAULT_APP_LIMIT_MINUTES = 30
const val DEFAULT_FEATURE_LIMIT_MINUTES = 15

/**
 * In-app features we can limit separately. Detected by the Accessibility
 * service, which looks for these view IDs on screen.
 *
 * Note: the IDs come from the apps' own layouts and can change when
 * Instagram/YouTube update. If detection stops working, re-check them with
 * `adb shell uiautomator dump` while the feature is open.
 */
enum class Feature(
    val id: String,
    val packageName: String,
    val title: String,
    val letter: String,
    val viewIds: List<String>,
    val webPaths: List<String>, // the same feature on the website, e.g. youtube.com/shorts/...
    val pagerId: String,        // the vertical pager of videos; its scrolling counts them (ReelCounter)
    val appName: String,        // short name, e.g. for the "Counts toward it" chips
    // For apps that hide their pager (Facebook Lite): each video is a view with this id, and only
    // a player at least [minTallness] times taller than wide is the Reels viewer (see PlayerShape).
    val pageId: String? = null,
    // For apps that remove all view names (Facebook): each video is a full-width view of this kind.
    val pageClass: String? = null,
    val minTallness: Float = 0f,
    // For a second player without a pager or names (LinkedIn): the view it's in. There each video is
    // a tappable page that covers the whole window (see FeatureWatchService.fullPlayer).
    val fullPlayerIn: String? = null
) {
    INSTAGRAM_REELS(
        id = "instagram_reels",
        packageName = "com.instagram.android",
        title = "Instagram Reels",
        letter = "R",
        viewIds = listOf("clips_viewer_view_pager", "clips_viewer_container", "clips_video_container"),
        webPaths = listOf("reels", "reel/"),
        pagerId = "clips_viewer_view_pager",
        appName = "Instagram"
    ),
    YOUTUBE_SHORTS(
        id = "youtube_shorts",
        packageName = "com.google.android.youtube",
        title = "YouTube Shorts",
        letter = "S",
        viewIds = listOf("reel_recycler", "reel_player_page_container", "reel_watch_player"),
        webPaths = listOf("shorts"),
        pagerId = "reel_recycler",
        appName = "YouTube"
    ),

    /**
     * Snapchat hides almost all of its view names ("0_resource_name_obfuscated"), but two stay
     * readable (checked on a Nothing Phone 2a with Snapchat, 2026-12-13, `adb shell dumpsys activity
     * com.snapchat.android/.LandingPageActivity`): "spotlight_container" exists only while the
     * Spotlight tab is open (not on Camera, Stories or Chat), and "opera_viewer" holds one view per
     * video, a new one for each swipe, so videos count the same way as Reels and Shorts.
     */
    SNAPCHAT_SPOTLIGHT(
        id = "snapchat_spotlight",
        packageName = "com.snapchat.android",
        title = "Snapchat Spotlight",
        letter = "S",
        viewIds = listOf("spotlight_container"),
        webPaths = listOf("spotlight"),
        pagerId = "opera_viewer",
        appName = "Snapchat"
    ),

    /**
     * LinkedIn's vertical videos. It has two players (checked on the same phone):
     *  - the Video tab: "media_viewer_vertical_view_pager" is a ViewPager2 with one page per video,
     *    and it sits in a hidden part of the screen on the other tabs (2026-12-13);
     *  - a video tapped in the feed: since LinkedIn 4.1.1288 (Dec 2026) a new player made with
     *    Compose, with no pager and no names except the view around it, "sdui_compose_view", which
     *    the feed itself uses too. Each video is a tappable page that covers the whole window, with
     *    a progress bar in it (2026-12-31).
     * No website version.
     */
    LINKEDIN_VIDEOS(
        id = "linkedin_videos",
        packageName = "com.linkedin.android",
        title = "LinkedIn videos",
        letter = "L",
        viewIds = listOf("media_viewer_vertical_view_pager"),
        webPaths = emptyList(),
        pagerId = "media_viewer_vertical_view_pager",
        appName = "LinkedIn",
        fullPlayerIn = "sdui_compose_view"
    ),

    /**
     * The main Facebook app removes all its view names, so neither ids nor words (they change
     * with the app's language) are used: each video is a full-width Button, and in Reels it is about
     * 1.9 times taller than wide, while the feed's reels are at most 1.25 times (checked on a Nothing
     * Phone 2a, Facebook 590, 2026-12-13; the feed's reel carousel cards are tall but not full width).
     * Each reel gets its own view, so those Buttons are the pages, as in Facebook Lite.
     */
    FACEBOOK_REELS(
        id = "facebook_reels",
        packageName = "com.facebook.katana",
        title = "Facebook Reels",
        letter = "F",
        viewIds = emptyList(),
        webPaths = listOf("reels", "reel/"),
        pagerId = "",
        appName = "Facebook",
        pageClass = "android.widget.Button",
        minTallness = PlayerShape.REELS_TALLNESS
    ),

    /**
     * Facebook Lite draws its screens itself: no tab names, nothing "selected", only the video
     * player keeps a name, "video_view" (checked on a Nothing Phone 2a, Lite 542, 2026-12-13). The
     * same player is in the news feed, but there it's at most about 1.25 times taller than wide
     * (4:5 videos), while in Reels it's about 1.8 times. So Reels = a player at least 1.4 times
     * taller than wide ([PlayerShape]). Each reel gets its own player view (two take turns), so
     * those views are the pages. Full-screen Stories look the same and count too. The main
     * Facebook app (com.facebook.katana) isn't checked yet.
     */
    FACEBOOK_LITE_REELS(
        id = "facebook_lite_reels",
        packageName = "com.facebook.lite",
        title = "Facebook Lite Reels",
        letter = "F",
        viewIds = listOf("video_view"),
        webPaths = emptyList(),
        pagerId = "",
        appName = "Facebook Lite",
        pageId = "video_view",
        minTallness = PlayerShape.REELS_TALLNESS
    );

    companion object {
        fun byId(id: String) = entries.find { it.id == id }
    }
}

/** An app the user could add to their limits. */
data class InstalledApp(val packageName: String, val label: String)

/** Every app that has an icon in the launcher, except ScrollNah itself. */
fun launchableApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

fun isAppInstalled(context: Context, packageName: String): Boolean = try {
    context.packageManager.getApplicationInfo(packageName, 0)
    true
} catch (e: PackageManager.NameNotFoundException) {
    false
}
