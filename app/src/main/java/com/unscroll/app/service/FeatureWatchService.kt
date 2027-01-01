package com.unscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.unscroll.app.UnscrollApplication
import com.unscroll.app.data.BadgeAway
import com.unscroll.app.data.Feature
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.MascotReward
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.data.PlayerShape
import com.unscroll.app.data.ReelCounter
import com.unscroll.app.data.ReelLimit
import com.unscroll.app.data.Strictness
import com.unscroll.app.data.Websites
import com.unscroll.app.data.db.FeatureLimit
import com.unscroll.app.data.db.TrackedApp
import com.unscroll.app.ui.mascot.MascotBitmap
import com.unscroll.app.widget.MascotWidgets
import com.unscroll.app.widget.WidgetData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Opt-in Accessibility service. It looks for two things only:
 *  - Instagram Reels / YouTube Shorts inside their apps (by view ID), and
 *  - the website of a limited app in a browser (by reading ONLY the address bar),
 *    including youtube.com/shorts and instagram.com/reels.
 *
 * It adds the time to today's totals in Room (minutes only, never the address),
 * and at a limit acts on the user's strictness (Chill nudge, Firm Pause screen
 * with +5 min, Beast locked Pause screen).
 *
 * In the Reels/Shorts viewer it also counts about how many videos were scrolled: each time a
 * different page fills the video pager (see [ReelCounter]; only the number is saved), and shows
 * the count with the mascot over the video ([ReelBadge], which the user can drag or swipe away) and on the reel widget.
 */
class FeatureWatchService : AccessibilityService() {

    /** What's on screen, as far as we care. */
    private data class Seen(
        val feature: Feature?,          // Reels/Shorts (in the app or on its website)
        val webAppPackage: String?,     // set when it's an app's website in a browser
        val floating: Boolean = false   // in a small window: picture-in-picture, split screen or a pop-up window
    )

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile private var featureLimits: Map<String, FeatureLimit> = emptyMap()
    @Volatile private var trackedApps: Map<String, TrackedApp> = emptyMap()
    @Volatile private var strictness = Strictness.FIRM
    @Volatile private var reelBadgeOn = true

    // Counting Reels/Shorts videos (in the apps only, not on websites).
    private val reelCounter = ReelCounter()
    private var visitFeature: Feature? = null      // the Reels/Shorts viewer open right now
    private var lastVisitFeature: Feature? = null
    private var visitEndedAt = 0L
    @Volatile private var badgeMascot: Pair<Bitmap, BadgeLook>? = null // the picture, and what it shows
    @Volatile private var widgetDrawnAt = 0L
    private var loggedPage: Int? = null
    private var badgeAway = false // the badge is hidden while Reels/Shorts play in a small window
    private val badgeSwiped = BadgeAway() // the user swiped it off the screen: back next time
    private val settleCheck = Runnable { checkScreen() } // look again once a new video has settled

    private var seen: Seen? = null
    private var lastCheckAt = 0L
    private val lastActionAt = mutableMapOf<String, Long>()
    private val appMinutesCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Int, Long>>() // package -> (minutes, read at)

    private val container by lazy { (application as UnscrollApplication).container }
    private val featureDao by lazy { container.database.featureDao() }

    // Re-checks every 2 s, so time keeps counting while the user just watches (no screen events).
    // Battery: it only runs while Reels/Shorts or a limited app's website is on screen; the rest of
    // the time screen events wake the service up (see checkScreen).
    private var heartbeatScheduled = false
    private val heartbeat = Runnable {
        heartbeatScheduled = false
        checkScreen() // schedules the next beat if something is still showing
    }

    // Watchdog: Android keeps Accessibility services alive much more reliably than normal
    // background services, so once a minute we make sure the BlockerService is running too.
    private val watchdog = object : Runnable {
        override fun run() {
            if (!BlockerService.isRunning) {
                debug("blocker not running, restarting it")
                BlockerService.startIfNeeded(this@FeatureWatchService)
            }
            handler.postDelayed(this, WATCHDOG_MS)
        }
    }

    override fun onServiceConnected() {
        scope.launch { featureDao.observeLimits().collect { list -> featureLimits = list.associateBy { it.featureId } } }
        scope.launch { container.database.trackedAppDao().observeAll().collect { list -> trackedApps = list.associateBy { it.packageName } } }
        scope.launch { container.settings.strictness.collect { strictness = it } }
        scope.launch {
            container.settings.reelBadge.collect { on ->
                reelBadgeOn = on
                handler.post { if (on) refreshBadge() else ReelBadge.hide() }
            }
        }
        scope.launch { container.settings.reelBadgePlace.collect { place -> handler.post { ReelBadge.place = place } } }
        ReelBadge.onMoved = { place -> container.appScope.launch { container.settings.setReelBadgePlace(place) } }
        ReelBadge.onSwipedAway = {
            debug("badge swiped away")
            visitFeature?.let { badgeSwiped.swipedAway(it.packageName) }
        }
        lastCheckAt = SystemClock.elapsedRealtime()
        handler.post { checkScreen() }
        handler.post(watchdog)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (badgeSwiped.isAway && event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            badgeSwiped.onAppInFront(pkg, passing = pkg == packageName || pkg == "android" || pkg == "com.android.systemui" || pkg == keyboardPackage())
        }
        // Only react to the apps/browsers we care about, or when leaving one of them.
        if (seen != null) {
            checkScreen() // counting: react at once (swipes, leaving)
        } else if (Feature.entries.any { it.packageName == pkg } || pkg in Websites.browserUrlBars) {
            // Feeds change many times a second: while nothing we count is on screen, check at most
            // once a second (measured: this was 15% of a CPU core while scrolling a feed).
            val wait = IDLE_CHECK_MS - (SystemClock.elapsedRealtime() - lastIdleCheckAt)
            if (wait <= 0) idleCheck.run()
            else if (!idleCheckWaiting) {
                idleCheckWaiting = true
                handler.postDelayed(idleCheck, wait)
            }
        }
    }

    /** One check while nothing we count is on screen (see [onAccessibilityEvent]). */
    private val idleCheck = Runnable {
        idleCheckWaiting = false
        lastIdleCheckAt = SystemClock.elapsedRealtime()
        checkScreen()
    }
    private var lastIdleCheckAt = 0L
    private var idleCheckWaiting = false

    /** The keyboard the user types with: it comes up over an app, it isn't a new one. */
    private fun keyboardPackage(): String? =
        Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.substringBefore('/')

    /** The phone was turned (or unfolded): keep the count in its place. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handler.post { ReelBadge.settle() }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null) // heartbeat, watchdog, settle check, a waiting Pause screen
        ReelBadge.hide()
        scope.cancel()
        super.onDestroy()
    }

    /** The last walk of a screen without view names (see [nodesOfClass]), for the same root only. */
    private var walkCache: Pair<AccessibilityNodeInfo, List<AccessibilityNodeInfo>>? = null

    /** The same for a player without names (see [fullPlayer]). */
    private var playerCache: Pair<AccessibilityNodeInfo, FullPlayer?>? = null
    private var fullPage: AccessibilityNodeInfo? = null // its video that covers the window
    private var fullPageAt = 0L         // when one of its videos last covered the window
    private var videoPage: Int? = null  // the last page seen with a progress bar

    private fun checkScreen() {
        val now = SystemClock.elapsedRealtime()
        val screenOn = getSystemService(PowerManager::class.java).isInteractive
        val root = if (screenOn) rootInActiveWindow else null
        // All windows on screen, to also find Reels/Shorts in a small window: YouTube shrinks Shorts
        // into picture-in-picture (with a Next button) when you go to the home screen.
        val windowList = if (screenOn) try { windows } catch (e: Exception) { emptyList() } else emptyList()
        val activeIsPip = windowList.any { it.isActive && it.isInPictureInPictureMode }
        var found: Pair<Seen, AccessibilityNodeInfo>? = root?.let { r ->
            detect(r)?.let { s -> (if (activeIsPip && s.webAppPackage == null) s.copy(floating = true) else s) to r }
        }
        if (found == null) found = detectFloating(windowList)
        val detected = found?.first

        // Credit the time since the last check to whatever was showing then.
        // Capped so a long gap (phone asleep, service paused) can't add fake minutes.
        seen?.let { addTime(it, (now - lastCheckAt).coerceAtMost(MAX_CREDIT_MS)) }
        lastCheckAt = now
        if (detected != seen) debug("now showing: $detected")
        seen = detected
        updateVisit(detected?.takeIf { it.webAppPackage == null }?.feature, now)
        visitFeature?.let { feature -> found?.second?.let { checkPage(it, feature) } }
        // No badge over other apps while Reels/Shorts play in a small window (they're still counted).
        val away = detected?.floating == true
        if (away != badgeAway) {
            badgeAway = away
            if (away) ReelBadge.hide() else refreshBadge()
        }

        // Keep checking every 2 s only while something we count is on screen (screen off = nothing).
        if (seen != null && !heartbeatScheduled) {
            heartbeatScheduled = true
            handler.postDelayed(heartbeat, HEARTBEAT_MS)
        }
    }

    // ---- Counting Reels/Shorts ----

    /** Reels/Shorts opened or closed in the app: start or end a counting visit. */
    private fun updateVisit(feature: Feature?, now: Long) {
        if (feature == visitFeature) return
        visitFeature?.let {
            lastVisitFeature = it
            visitEndedAt = now
            ReelBadge.hide()
            updateReelWidget(force = true)
        }
        visitFeature = feature
        if (feature == null) return
        // Back within a minute (e.g. after reading a message) = the same visit, same video.
        val resumed = feature == lastVisitFeature && now - visitEndedAt < ReelCounter.RESUME_MS
        badgeSwiped.onOpened(feature.packageName, closedForMs = now - visitEndedAt)
        countVideos(feature, reelCounter.startVisit(resumed))
    }

    /**
     * Which page fills the Reels/Shorts pager right now. A different page = a new video
     * (see [ReelCounter]). Only the pages' positions are looked at, never what they show.
     */
    private fun checkPage(root: AccessibilityNodeInfo, feature: Feature) {
        val pkg = feature.packageName
        val players = when {
            feature.pageClass != null -> nodesOfClass(root, feature.pageClass)
            feature.pageId != null -> root.findAccessibilityNodeInfosByViewId("$pkg:id/${feature.pageId}").filter { it.isVisibleToUser }
            else -> null
        }
        players?.let { nodes ->
            // No pager to look in (Facebook, Facebook Lite): the players themselves are the pages.
            val pages = nodes
                .map { node -> node.hashCode() to Rect().also { node.getBoundsInScreen(it) } }
                .sortedBy { it.second.top }
            val filled = pages.firstOrNull { (_, box) -> PlayerShape.fills(PlayerShape.Box(box.width(), box.height()), feature.minTallness) }
            countPage(feature, filled?.first, pages.map { it.first })
            return
        }
        fullPlayer(root, feature)?.let {
            checkFullPlayer(it, feature)
            return
        }
        val pager = root.findAccessibilityNodeInfosByViewId("$pkg:id/${feature.pagerId}")
            .firstOrNull { it.isVisibleToUser } ?: return
        val pagerBox = Rect()
        pager.getBoundsInScreen(pagerBox)
        if (pagerBox.height() <= 0) return
        // The pages on screen, top to bottom: (which view, top, visible height).
        val pages = (0 until pager.childCount).mapNotNull { i ->
            val child = pager.getChild(i) ?: return@mapNotNull null
            val box = Rect()
            child.getBoundsInScreen(box)
            if (!box.intersect(pagerBox) || box.height() <= 0) null else Triple(child.hashCode(), box.top, box.height())
        }.sortedBy { it.second }
        val filled = pages.firstOrNull { it.third >= pagerBox.height() * ReelCounter.FILLED_SHARE }
        if (filled?.first != loggedPage && filled != null) {
            debug("page ${feature.id}: view ${filled.first}, pages " + pages.joinToString { "${it.first}@${it.second}+${it.third}" })
        }
        countPage(feature, filled?.first, pages.map { it.first })
    }

    /** The same for a player without a pager (LinkedIn's feed videos): its pages are found by shape. */
    private fun checkFullPlayer(player: FullPlayer, feature: Feature) {
        val pages = player.pages.sortedBy { node -> Rect().also { node.getBoundsInScreen(it) }.top }
        player.filled?.hashCode()?.let { if (it != loggedPage) debug("page ${feature.id}: view $it (full-screen player)") }
        countPage(feature, player.filled?.hashCode(), pages.map { it.hashCode() }, ownNumbers = true)
    }

    /** [filled] = the page that fills the viewer (null = a swipe in progress); [pages] top to bottom. */
    private fun countPage(feature: Feature, filled: Int?, pages: List<Int>, ownNumbers: Boolean = false) {
        if (filled != null) {
            val added = reelCounter.onPage(filled, SystemClock.elapsedRealtime(), ownNumbers)
            if (filled != loggedPage) {
                loggedPage = filled
                if (feature.pagerId.isEmpty()) debug("page ${feature.id}: view $filled")
            }
            if (added > 0) {
                debug("counted a new video in ${feature.id}")
                countVideos(feature, added)
            }
            // A new video waits [ReelCounter.SETTLE_MS] before it counts: check again right then
            // (not that long after the latest screen event, or a quick swiper's videos get lost).
            handler.removeCallbacks(settleCheck)
            reelCounter.settlesIn(SystemClock.elapsedRealtime())?.let { handler.postDelayed(settleCheck, it + 20) }
        } else if (pages.size >= 2) {
            reelCounter.onBetween(upper = pages[0], lower = pages[1]) // a swipe in progress
        }
    }

    /**
     * Full-width views of [className] on screen, for apps without view names (Facebook). Looks only
     * inside full-width views that aren't tiny and stops at a match, so the walk stays short; the
     * result is kept for the rest of this check (detecting and counting both need it).
     */
    private fun nodesOfClass(root: AccessibilityNodeInfo, className: String): List<AccessibilityNodeInfo> {
        walkCache?.let { (cachedRoot, nodes) -> if (cachedRoot === root) return nodes }
        val screenWidth = Rect().also { root.getBoundsInScreen(it) }.width()
        val found = mutableListOf<AccessibilityNodeInfo>()
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        var looked = 0
        while (queue.isNotEmpty() && looked < MAX_WALK) {
            val node = queue.removeFirst()
            looked++
            val box = Rect().also { node.getBoundsInScreen(it) }
            if (!node.isVisibleToUser || !PlayerShape.fullWidth(box.width(), screenWidth) || box.height() < screenWidth * 0.3f) continue
            if (node.className == className) found += node
            else for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        walkCache = root to found
        return found
    }

    /** A full-screen player's pages on screen; [filled] = the video that covers the window (null = a swipe in progress). */
    private class FullPlayer(val pages: List<AccessibilityNodeInfo>, val filled: AccessibilityNodeInfo?)

    /**
     * The full-screen player without names ([Feature.hasFullPlayer]), or null when it isn't showing.
     * A video is a tappable page that covers the window and has a progress bar, so a photo or a tall
     * post isn't one. Only full-width views are entered, and the walk stops at a tappable one.
     * Nothing on a page is read, only its kind and place.
     */
    private fun fullPlayer(root: AccessibilityNodeInfo, feature: Feature): FullPlayer? {
        if (!feature.hasFullPlayer) return null
        playerCache?.let { (cachedRoot, player) -> if (cachedRoot === root) return player }
        val now = SystemClock.elapsedRealtime()
        val sinceFull = if (feature == visitFeature) now - fullPageAt else Long.MAX_VALUE
        val window = boxOf(root)
        // Battery: while one video plays, only its page is asked if it's still there.
        fullPage?.takeIf { feature == visitFeature && it.refresh() && it.isVisibleToUser && PlayerShape.fillsWindow(boxOf(it), window) }?.let {
            fullPageAt = now
            return FullPlayer(listOf(it), it).also { player -> playerCache = root to player }
        }
        val pages = mutableListOf<AccessibilityNodeInfo>()
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        var looked = 0
        while (queue.isNotEmpty() && looked < MAX_WALK) {
            val node = queue.removeFirst()
            looked++
            val box = boxOf(node)
            // During a swipe the pages are cut short; otherwise only what covers the window matters.
            val worthALook = if (sinceFull < PlayerShape.SWIPE_MS) PlayerShape.fullWidth(box.width, window.width) && box.height > 0
            else PlayerShape.fillsWindow(box, window)
            if (!worthALook || !node.isVisibleToUser) continue
            // The Video tab's pager has pages like these too, but it uses their numbers again: see checkPage.
            if (node.className?.contains("Pager") == true || node.className?.contains("RecyclerView") == true) continue
            if (node.isClickable) pages += node
            else for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        val filled = pages.firstOrNull { PlayerShape.fillsWindow(boxOf(it), window) && isVideoPage(it) }
        fullPage = filled
        // Mid-swipe the last video is still partly there (each page has its own number).
        val showing = filled != null || pages.any { it.hashCode() == videoPage }
        if (showing) fullPageAt = now
        val player = if (showing || PlayerShape.isSwipe(pages.map { boxOf(it) }, window, sinceFull)) FullPlayer(pages, filled) else null
        playerCache = root to player
        return player
    }

    /** Has [page] a progress bar? Remembered for the page on screen, as the bar may fade away. */
    private fun isVideoPage(page: AccessibilityNodeInfo): Boolean {
        if (page.hashCode() == videoPage) return true
        return hasProgressBar(page).also { if (it) videoPage = page.hashCode() }
    }

    /** Is there a progress bar (the one you can drag) near the top of [page]'s tree? */
    private fun hasProgressBar(page: AccessibilityNodeInfo): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(page) }
        var looked = 0
        while (queue.isNotEmpty() && looked < MAX_PAGE_WALK) {
            val node = queue.removeFirst()
            looked++
            if (node.className == "android.widget.SeekBar") return true
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        return false
    }

    /** A view's visible size on screen. */
    private fun boxOf(node: AccessibilityNodeInfo): PlayerShape.Box {
        val box = Rect().also { node.getBoundsInScreen(it) }
        return PlayerShape.Box(box.width(), box.height())
    }

    /** Saves [added] videos (0 = just show the count) and updates the badge. */
    private fun countVideos(feature: Feature, added: Int) {
        scope.launch {
            if (added > 0) featureDao.addViews(LocalDate.now().toString(), feature.id, added)
            showBadge(feature)
            if (added > 0) updateReelWidget()
        }
    }

    /** The reel count widget follows along, at most every 3 s while scrolling (and when Reels/Shorts close). */
    private fun updateReelWidget(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - widgetDrawnAt < 3_000L) return
        widgetDrawnAt = now
        container.appScope.launch { MascotWidgets.updateReelCount(this@FeatureWatchService) }
    }

    /** Shows the count with the mascot, while that viewer is still open. */
    private suspend fun showBadge(feature: Feature) {
        if (!reelBadgeOn) return
        // The badge's mascot reacts to reels only (the count against the daily number), not to time.
        // In an app left out of the daily number: just that app's count, with no number.
        val status = WidgetData.reelStatus(this, feature)
        val mascot = mascotForBadge(status.mood)
        handler.post {
            if (visitFeature == feature && reelBadgeOn && !badgeAway && !badgeSwiped.isAway) ReelBadge.show(this@FeatureWatchService, status.count, status.limit, mascot)
        }
    }

    /** The setting was switched on while Reels/Shorts are open. */
    private fun refreshBadge() {
        val feature = visitFeature ?: return
        countVideos(feature, 0)
    }

    /** What the badge's mascot looks like: redrawn only when one of these changes (e.g. the reels mood). */
    private data class BadgeLook(val theme: MascotTheme, val mood: MoodLevel, val flowers: Int, val budDays: Int, val reward: MascotReward?)

    /** The chosen mascot (Blobby or Bloomy, read from the settings) in the reels [mood]. */
    private suspend fun mascotForBadge(mood: MoodLevel): Bitmap {
        val settings = container.settings
        val pot = settings.potProgress.first()
        val look = BadgeLook(settings.mascotTheme.first(), mood, pot.flowers, pot.daysTowardNext, settings.activeReward.first())
        badgeMascot?.let { (bitmap, drawnFor) -> if (drawnFor == look) return bitmap }
        val sizePx = (ReelBadge.MASCOT_DP * resources.displayMetrics.density).toInt()
        val bitmap = MascotBitmap.render(look.theme, look.mood, look.flowers, sizePx, budDays = look.budDays, reward = look.reward)
        badgeMascot = bitmap to look
        return bitmap
    }

    /**
     * Reels/Shorts in a window the user isn't using right now: picture-in-picture, the other half of
     * split screen, or a pop-up window. Only Instagram and YouTube windows are looked at (not websites).
     */
    private fun detectFloating(windowList: List<AccessibilityWindowInfo>): Pair<Seen, AccessibilityNodeInfo>? {
        for (window in windowList) {
            if (window.type != AccessibilityWindowInfo.TYPE_APPLICATION || window.isActive) continue
            val root = window.root ?: continue
            val pkg = root.packageName?.toString() ?: continue
            if (Feature.entries.none { it.packageName == pkg }) continue
            val seen = detect(root)?.takeIf { it.webAppPackage == null } ?: continue
            return seen.copy(floating = true) to root
        }
        return null
    }

    private fun detect(root: AccessibilityNodeInfo): Seen? {
        val pkg = root.packageName?.toString() ?: return null

        // 1. Reels/Shorts inside the app.
        Feature.entries.firstOrNull { feature ->
            if (feature.packageName != pkg) false
            else if (feature.pageClass != null) {
                // Facebook: no view names, so look for its videos by kind and shape.
                val shown = nodesOfClass(root, feature.pageClass)
                shown.isNotEmpty() && PlayerShape.isReels(shown.map { boxOf(it) }, feature.minTallness, visiting = feature == visitFeature)
            } else fullPlayer(root, feature) != null || feature.viewIds.any { id ->
                val shown = root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").filter { it.isVisibleToUser }
                shown.isNotEmpty() && (feature.minTallness <= 0f ||
                    // Facebook Lite: only a tall player is Reels (the feed has the same player, smaller).
                    PlayerShape.isReels(shown.map { boxOf(it) }, feature.minTallness, visiting = feature == visitFeature))
            }
        }?.let { return Seen(feature = it, webAppPackage = null) }

        // 2. A browser: read only the address bar and match it to an app's website.
        val urlBarIds = Websites.browserUrlBars[pkg] ?: return null
        val address = urlBarIds.firstNotNullOfOrNull { id ->
            root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").firstOrNull()?.text?.toString()
        } ?: return null
        val site = Websites.match(address) ?: return null
        return Seen(feature = site.feature, webAppPackage = site.appPackage)
    }

    private fun addTime(what: Seen, deltaMs: Long) {
        if (deltaMs <= 0) return
        scope.launch {
            val today = LocalDate.now().toString()

            val rule = FocusRules.activeRule()

            // Reels/Shorts limit (shared between the app and the website).
            what.feature?.let { feature ->
                val totalMs = featureDao.addAndGet(today, feature.id, deltaMs)
                val limit = featureLimits[feature.id]
                val overLimit = limit != null && limit.enabled && totalMs >= limit.limitMinutes * 60_000L
                val ruleApplies = limit != null && limit.enabled && rule != null && !(rule != PauseReason.FOCUS && passActive(feature.id))
                if (ruleApplies || (overLimit && !passActive(feature.id))) {
                    val target = PauseTarget(
                        feature.id, feature.title, feature.packageName, limit!!.limitMinutes,
                        openCount = null, reason = if (ruleApplies) rule!! else PauseReason.LIMIT
                    )
                    // In the app we press Back to leave Shorts; in a browser we just cover the page;
                    // in a small window we pause the video.
                    handler.post {
                        act(
                            target, stillShowing = { seen?.feature == feature },
                            pressBack = what.webAppPackage == null && !what.floating, floating = what.floating
                        )
                    }
                    return@launch
                }

                // The daily reels limit (the apps that count toward it, together; counted in the apps only).
                // An app left out of it is never paused by it.
                val reelLimit = featureLimits[ReelLimit.ID]?.takeIf { it.enabled }
                val notCounted = ReelLimit.notCounted(reelLimit)
                if (reelLimit != null && what.webAppPackage == null && feature.id !in notCounted && !passActive(ReelLimit.PASS_KEY) &&
                    ReelLimit.counted(featureDao.usageBetween(today, today), notCounted) >= reelLimit.limitMinutes
                ) {
                    val target = PauseTarget(
                        ReelLimit.PASS_KEY, feature.title, feature.packageName, 0,
                        openCount = null, reason = PauseReason.REELS, maxOpens = reelLimit.limitMinutes
                    )
                    handler.post {
                        act(target, stillShowing = { seen?.feature == feature }, pressBack = !what.floating, floating = what.floating)
                    }
                    return@launch
                }
            }

            // Whole-app limit, when its website is open in a browser: app time + website time.
            what.webAppPackage?.let { pkg ->
                val allowed = allowedWebMs(today, deltaMs)
                if (allowed <= 0) return@launch
                val webMs = featureDao.addAndGet(today, Websites.usageKey(pkg), allowed)
                val app = trackedApps[pkg]?.takeIf { it.enabled } ?: return@launch
                val usedMinutes = appMinutes(pkg) + (webMs / 60_000L).toInt()
                val ruleApplies = rule != null && !(rule != PauseReason.FOCUS && passActive(pkg))
                if (ruleApplies || (usedMinutes >= app.limitOn() && !passActive(pkg))) {
                    val target = PauseTarget(
                        pkg, app.appName, pkg, app.limitOn(),
                        openCount = null, reason = if (ruleApplies) rule!! else PauseReason.LIMIT
                    )
                    handler.post { act(target, stillShowing = { seen?.webAppPackage == pkg }, pressBack = false) }
                }
            }
        }
    }

    private fun debug(message: String) = DebugLog.write(this, "Tracker", message)

    /** "+5 min" pass, ignored in Beast mode. */
    private fun passActive(key: String) = strictness != Strictness.BEAST && Allowances.isActive(key)

    /**
     * Safety net (2.6.5): how much of [deltaMs] of website time may be added, so that today's
     * website time never goes past the browsers' own time on screen ([Websites.allowedWebMs]).
     * The browsers' time is re-read right away (at most every 10 s) before anything is refused.
     */
    private suspend fun allowedWebMs(today: String, deltaMs: Long): Long {
        if (!container.usage.hasUsageAccess()) return deltaMs // nothing to check against
        val webMs = featureDao.usageBetween(today, today)
            .filter { it.featureId.startsWith(Websites.USAGE_KEY_PREFIX) }.sumOf { it.millis }
        var allowed = Websites.allowedWebMs(deltaMs, webMs, browserMs(fresh = false))
        if (allowed < deltaMs) allowed = Websites.allowedWebMs(deltaMs, webMs, browserMs(fresh = true))
        if (allowed < deltaMs) debug("website time held back: ${deltaMs - allowed} ms (browsers ${browserMsCache.first} ms, websites $webMs ms)")
        return allowed
    }

    /** The browsers' time on screen today (all of them together), re-read at most every 30 s, or 10 s if [fresh]. */
    private fun browserMs(fresh: Boolean): Long {
        val now = System.currentTimeMillis()
        val (ms, readAt) = browserMsCache
        if (now - readAt < if (fresh) 10_000L else 30_000L) return ms
        // Minutes are rounded down: add one back so a browser is never short-changed.
        val minutes = container.usage.todayUsageMinutes(Websites.browserUrlBars.keys).values
        val read = minutes.sumOf { (it + 1) * 60_000L }
        browserMsCache = read to now
        return read
    }
    @Volatile private var browserMsCache = 0L to 0L // (ms, read at)

    /** Today's minutes in the app itself (from UsageStats), re-read at most every 30 s. */
    private fun appMinutes(pkg: String): Int {
        val now = System.currentTimeMillis()
        appMinutesCache[pkg]?.let { (minutes, readAt) -> if (now - readAt < 30_000L) return minutes }
        val minutes = if (container.usage.hasUsageAccess()) container.usage.todayUsageMinutes(setOf(pkg))[pkg] ?: 0 else 0
        appMinutesCache[pkg] = minutes to now
        return minutes
    }

    /** A limit was used up while it was on screen. */
    private fun act(target: PauseTarget, stillShowing: () -> Boolean, pressBack: Boolean, floating: Boolean = false) {
        if (!stillShowing()) {
            debug("${target.key} over limit but no longer on screen")
            return
        }
        val now = SystemClock.elapsedRealtime()
        val minGap = if (strictness == Strictness.CHILL) 5 * 60_000L else 3_000L
        if (now - (lastActionAt[target.key] ?: 0L) < minGap) return
        lastActionAt[target.key] = now
        debug("${target.key} over limit, strictness=$strictness, pauseShowing=${com.unscroll.app.PauseActivity.isShowing} -> acting")

        // In a small window: pause the video and say why, instead of a Pause screen over another app.
        if (floating && strictness != Strictness.CHILL) {
            if (MediaPauser.isPlaying(this)) {
                MediaPauser.pausePlayback(this)
                LimitActions.showFloatingPaused(this, target.name, target.reason)
            }
            return
        }
        if (pressBack && strictness != Strictness.CHILL) {
            performGlobalAction(GLOBAL_ACTION_BACK)
            // Give the app a moment to leave Reels/Shorts first. Covered while a video is still
            // open, YouTube shrinks it into a small (black, paused) window over the Pause screen.
            handler.postDelayed({ LimitActions.onLimitReached(this, target, strictness) }, BACK_SETTLE_MS)
            return
        }
        LimitActions.onLimitReached(this, target, strictness)
    }

    companion object {
        /** False in the Play Store version, which doesn't include this service at all. */
        val available: Boolean = com.unscroll.app.BuildConfig.TRACKER_AVAILABLE

        private const val HEARTBEAT_MS = 2_000L
        /** While nothing we count is on screen, the screen is checked at most this often. */
        private const val IDLE_CHECK_MS = 1_000L
        /** At most this many views looked at in one walk of Facebook's screen. */
        private const val MAX_WALK = 300
        /** The most views looked at inside one page for its progress bar (it's about the 10th). */
        private const val MAX_PAGE_WALK = 100
        /** How long after pressing Back the Pause screen opens (see [act]). */
        private const val BACK_SETTLE_MS = 500L
        private const val MAX_CREDIT_MS = 5_000L
        private const val WATCHDOG_MS = 60_000L

        /** True if the user has switched this service on in Accessibility settings. */
        fun isEnabled(context: Context): Boolean {
            if (!available) return false
            val me = ComponentName(context, FeatureWatchService::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }

        fun openAccessibilitySettings(context: Context) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            SettingsHint.show(context, "Tap ScrollNah under Downloaded apps, then turn it on.")
        }
    }
}
