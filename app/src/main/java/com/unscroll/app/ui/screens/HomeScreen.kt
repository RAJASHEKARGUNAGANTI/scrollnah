@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.unscroll.app.ui.screens

import com.unscroll.app.service.SoundFx
import com.unscroll.app.data.MascotReward

import androidx.compose.foundation.shape.CircleShape
import com.unscroll.app.ui.components.AppTile
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.unscroll.app.ui.components.spokenDuration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.FlowRow
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.unscroll.app.data.BloomStory
import com.unscroll.app.data.DemoMode
import com.unscroll.app.data.HomeNumbers
import com.unscroll.app.data.PotProgress
import com.unscroll.app.ui.mascot.LocalBudOverride
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.appContainer
import com.unscroll.app.data.BloomEvent
import com.unscroll.app.data.Feature
import com.unscroll.app.data.Growth
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.data.isAppInstalled
import com.unscroll.app.data.StreakInfo
import com.unscroll.app.data.Strictness
import com.unscroll.app.service.BlockerService
import com.unscroll.app.service.FeatureWatchService
import com.unscroll.app.service.FocusRules
import com.unscroll.app.service.FocusTileService
import com.unscroll.app.data.StreakRepository
import com.unscroll.app.data.ReelLimit
import com.unscroll.app.data.Websites
import com.unscroll.app.service.SetupChecks
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import com.unscroll.app.service.Inbox
import com.unscroll.app.data.InboxRules
import com.unscroll.app.ui.components.FireIcon
import com.unscroll.app.ui.components.ForwardChevronIcon
import com.unscroll.app.ui.components.SetupStepCard
import com.unscroll.app.ui.components.LockIcon
import com.unscroll.app.ui.components.UnlockDialog
import com.unscroll.app.data.ParentLock
import android.widget.Toast
import com.unscroll.app.data.TamperLog
import com.unscroll.app.ui.components.rememberSetupGuide
import com.unscroll.app.ui.components.rememberSetupOpener
import com.unscroll.app.ui.components.FunStat
import com.unscroll.app.ui.components.LetterTile
import com.unscroll.app.ui.components.AddWidgetDialog
import com.unscroll.app.ui.components.NeoButtonPrimary
import com.unscroll.app.FocusTimerActivity
import com.unscroll.app.ui.components.NeoButtonOutline
import com.unscroll.app.ui.components.CheckIcon
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import com.unscroll.app.widget.MascotWidgets
import com.unscroll.app.ui.components.CelebrationPopup
import com.unscroll.app.ui.components.Confetti
import com.unscroll.app.ui.components.NeoCard
import com.unscroll.app.ui.components.NeoPill
import com.unscroll.app.ui.components.NeoProgressBar
import com.unscroll.app.ui.components.MoonIcon
import com.unscroll.app.ui.components.Pic
import com.unscroll.app.ui.components.PicIcon
import com.unscroll.app.ui.components.PencilIcon
import com.unscroll.app.ui.components.SunIcon
import com.unscroll.app.ui.components.UpArrowIcon
import com.unscroll.app.ui.components.letterFor
import com.unscroll.app.ui.components.duration
import com.unscroll.app.ui.components.durationPair
import com.unscroll.app.ui.components.tileColorFor
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.mascot.MascotLook
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.unscroll.app.ui.mascot.MascotLines
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.ButtonShape
import com.unscroll.app.ui.theme.CardShapeLarge
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lilac
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.ui.theme.PillShape
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.ShadowOffsetLarge
import com.unscroll.app.ui.theme.TileShape
import com.unscroll.app.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** One row in "Today's limits": an app or an in-app feature, with real usage. */
private data class LimitProgress(
    val key: String,
    val name: String,
    val packageName: String, // for the app's icon (Reels/Shorts use their app's icon)
    val letter: String,
    val tileColor: Color,
    val usedMinutes: Int,
    val limitMinutes: Int,
    val opens: Int? = null,   // times opened today, for apps with an open limit
    val maxOpens: Int? = null,
    val detail: String? = null // a shared budget's apps, e.g. "Instagram + Snapchat"
)

@Composable
fun HomeScreen(
    onEditLimits: () -> Unit = {},
    onOpenGarden: () -> Unit = {},
    onCountReels: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenStreak: () -> Unit = {}
) {
    val context = LocalContext.current
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val isDarkNow = Neo.colors.isDark

    // Start from the numbers Home showed last time today, never from zero: otherwise it shows
    // "0 reels" and "thriving" for a moment while it reads them again.
    val saved = remember { HomeNumbers.today() }
    val userName by container.settings.userName.collectAsStateWithLifecycle(saved?.userName.orEmpty())
    val today = remember { LocalDate.now().toString() } // the day this screen shows
    val loadedApps by container.database.trackedAppDao().observeAll().collectAsStateWithLifecycle(saved?.apps)
    val trackedApps = loadedApps.orEmpty()
    val featureLimits by container.database.featureDao().observeLimits().collectAsStateWithLifecycle(saved?.featureLimits.orEmpty())
    val groups by container.database.appGroupDao().observeAll().collectAsStateWithLifecycle(saved?.groups.orEmpty())
    val loadedFeatureUsage by remember { container.database.featureDao().observeUsage(today) }
        .collectAsStateWithLifecycle(saved?.featureUsage)
    val featureUsage = loadedFeatureUsage.orEmpty()

    var hasAccess by remember { mutableStateOf(container.usage.hasUsageAccess()) }
    // Reels/Shorts scrolled today (counted by the optional tracker; null = don't show a count).
    var trackerOn by remember { mutableStateOf(FeatureWatchService.isEnabled(context)) }
    // With a daily reels number, only the apps that count toward it ("32/50"); without one, all of them.
    val reelRow = featureLimits.find { it.featureId == ReelLimit.ID && it.enabled }
    val reelsToday = loadedFeatureUsage?.let { usage ->
        if (reelRow != null) ReelLimit.counted(usage, ReelLimit.notCounted(reelRow)) else usage.sumOf { it.views }
    }?.takeIf { FeatureWatchService.available && (trackerOn || it > 0) }
    val reelLimit = reelRow?.limitMinutes
    // "Put Blobby on your home screen": once, after setup, if no widget is placed yet.
    val widgetCardDone by container.settings.widgetCardDone.collectAsStateWithLifecycle(initialValue = true)
    // "Count your Reels & Shorts": while the tracker is off, if Instagram or YouTube is on this phone.
    val reelCardDone by container.settings.reelCardDone.collectAsStateWithLifecycle(initialValue = true)
    val reelAppsHere = remember { FeatureWatchService.available && Feature.entries.any { isAppInstalled(context, it.packageName) } }
    LaunchedEffect(trackerOn) { if (trackerOn) container.settings.setReelCardDone() } // found it: no need to show it again
    var widgetPlaced by remember { mutableStateOf(MascotWidgets.anyPlaced(context)) }
    var addingWidget by remember { mutableStateOf(false) }
    var usedMinutes by remember { mutableStateOf(saved?.usedMinutes.orEmpty()) }
    var openCounts by remember { mutableStateOf(saved?.openCounts.orEmpty()) } // only apps with an open limit
    // True once today's minutes have been read (or came from the saved numbers).
    var usageRead by remember { mutableStateOf(saved != null) }
    var refreshCount by remember { mutableIntStateOf(0) }
    var showNameDialog by remember { mutableStateOf(false) }
    var streak by remember { mutableStateOf(saved?.streak) } // null until loaded
    val strictness by container.settings.strictness.collectAsStateWithLifecycle(Strictness.FIRM)

    // Focus countdown: re-read every 15 s so the card stays current.
    var focusLeftMs by remember { mutableLongStateOf(FocusRules.focusRemainingMs()) }
    LaunchedEffect(Unit) {
        while (true) {
            focusLeftMs = FocusRules.focusRemainingMs()
            delay(15_000)
        }
    }
    val celebrated by container.settings.celebratedStreak.collectAsStateWithLifecycle(initialValue = -1)
    val bloomEvent by container.settings.bloomEvent.collectAsStateWithLifecycle(initialValue = null)
    val mascotTheme = LocalMascot.current.theme

    // Bloomy's catch-up (2.3.4): what happened to the pot since Home last showed it.
    LaunchedEffect(Unit) { DemoMode.loadBloomDemo(context, container.database, container.settings) } // debug builds only
    val bloomStory by container.settings.bloomStory.collectAsStateWithLifecycle(initialValue = null)
    val pot by container.settings.potProgress.collectAsStateWithLifecycle(initialValue = PotProgress())
    val gardenPots by container.database.gardenDao().observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val bloomPlan = remember(bloomStory, pot.missedOn) { bloomStory?.let { BloomStory.plan(it, LocalDate.now(), pot.missedOn) } }
    // Good days only: no pop-up, the bud just grows a notch on the mood card (budGrow < 0 = not now).
    val budGrow = remember { Animatable(-1f) }
    LaunchedEffect(bloomPlan, mascotTheme) {
        val plan = bloomPlan ?: return@LaunchedEffect
        if (mascotTheme != MascotTheme.BLOOMY) {
            // Blobby's pot grows quietly: switching to Bloomy later shows the right plant, no old news.
            container.settings.clearBloomStory()
            return@LaunchedEffect
        }
        if (plan.popup != null) return@LaunchedEffect // the pop-up plays it
        val motionOn = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        if (motionOn && plan.endDays > plan.startDays) {
            budGrow.snapTo(plan.startDays / Growth.DAYS_PER_FLOWER.toFloat())
            delay(700)
            budGrow.animateTo(plan.endDays / Growth.DAYS_PER_FLOWER.toFloat(), tween(900))
        }
        container.settings.clearBloomStory()
        budGrow.snapTo(-1f)
    }

    // Setup guide: only the switches this phone and these settings need, one at a time.
    val savedStrictness by container.settings.strictness.collectAsStateWithLifecycle<Strictness?>(initialValue = null)
    var setupAnswered by remember { mutableIntStateOf(0) }
    val setupGuide = rememberSetupGuide(savedStrictness, focusOn = focusLeftMs > 0, refresh = refreshCount + setupAnswered)
    val openSetupStep = rememberSetupOpener(onAnswered = { setupAnswered++ })
    // ScrollNah's own notes (the bell in the header, see Inbox): a dot while any is unread.
    val inboxNotes by remember { Inbox.notes(context) }.collectAsStateWithLifecycle()

    // Parent lock: the lock button in the header, and what to do once the PIN is right.
    val lock by ParentLock.state.collectAsStateWithLifecycle()
    val reportEvents by TamperLog.events.collectAsStateWithLifecycle()
    val reportSeenAt by TamperLog.seenAt.collectAsStateWithLifecycle()
    var afterUnlock by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Focus length waiting for "Full-screen timer or just start?" (null = not asking).
    var askTimerFor by remember { mutableStateOf<Int?>(null) }
    // "Custom" was tapped: asking how long to focus.
    var pickingFocusLength by remember { mutableStateOf(false) }
    /** Starts focus for [minutes], and the full-screen timer if wanted. */
    fun beginFocus(minutes: Int, showTimer: Boolean) {
        FocusRules.startFocus(minutes)
        focusLeftMs = FocusRules.focusRemainingMs()
        BlockerService.startIfNeeded(context)
        FocusTileService.refresh(context) // the Quick Settings tile shows it too
        if (showTimer) FocusTimerActivity.open(context)
    }
    /** A focus length was picked: start it, asking first about the full-screen timer if wanted. */
    fun chooseFocus(minutes: Int) {
        when (FocusRules.timerChoice) {
            FocusRules.TimerChoice.ASK -> askTimerFor = minutes
            FocusRules.TimerChoice.ALWAYS -> beginFocus(minutes, showTimer = true)
            FocusRules.TimerChoice.NEVER -> beginFocus(minutes, showTimer = false)
        }
    }
    /** Runs [action] now, or after the parent PIN when Parent lock is locked. */
    fun withParent(action: () -> Unit) {
        if (ParentLock.isLocked) afterUnlock = action else action()
    }

    // Every time the screen comes back into view (e.g. returning from Settings),
    // re-check the permission and reload today's numbers.
    LifecycleResumeEffect(Unit) {
        hasAccess = container.usage.hasUsageAccess()
        focusLeftMs = FocusRules.focusRemainingMs() // e.g. ended early on the full-screen timer
        trackerOn = FeatureWatchService.isEnabled(context)
        widgetPlaced = MascotWidgets.anyPlaced(context)
        refreshCount++
        onPauseOrDispose { }
    }

    LaunchedEffect(hasAccess, refreshCount, trackedApps) {
        if (hasAccess && trackedApps.isNotEmpty()) {
            val packages = trackedApps.map { it.packageName }.toSet()
            // Reading usage events can take a moment, so do it off the main thread.
            usedMinutes = withContext(Dispatchers.IO) { container.usage.todayUsageMinutes(packages) }
            val withOpenLimit = trackedApps.filter { it.maxOpens != null }.map { it.packageName }.toSet()
            openCounts = if (withOpenLimit.isEmpty()) emptyMap()
            else withContext(Dispatchers.IO) { container.usage.todayOpenCounts(withOpenLimit) }
            usageRead = true
            streak = withContext(Dispatchers.IO) {
                container.streaks.recordFinishedDays()
                container.streaks.currentInfo().also { container.settings.noteStreak(it.best) } // unlocks rewards
            }
        }
    }

    // Milestone celebration: show once per milestone; start over after a streak breaks.
    val reached = streak?.let { s -> StreakRepository.MILESTONES.lastOrNull { it <= s.current } }
    LaunchedEffect(streak?.current, celebrated) {
        if (streak?.current == 0 && celebrated > 0) container.settings.setCelebratedStreak(0)
    }

    // Build the rows: enabled apps first, then enabled Reels/Shorts limits.
    val appRows = trackedApps.filter { it.enabled }.map { app ->
        LimitProgress(
            key = app.packageName,
            packageName = app.packageName,
            name = app.appName,
            letter = letterFor(app.appName),
            tileColor = tileColorFor(app.packageName),
            // App time + time on its website in a browser.
            usedMinutes = (usedMinutes[app.packageName] ?: 0) +
                ((featureUsage.find { it.featureId == Websites.usageKey(app.packageName) }?.millis ?: 0L) / 60_000L).toInt(),
            limitMinutes = app.limitOn(), // today's budget (weekend one on Sat/Sun if set)
            opens = app.maxOpens?.let { openCounts[app.packageName] ?: 0 },
            maxOpens = app.maxOpens
        )
    }
    val featureRows = featureLimits.filter { it.enabled && FeatureWatchService.available }.mapNotNull { limit ->
        val feature = Feature.byId(limit.featureId) ?: return@mapNotNull null
        val ms = featureUsage.find { it.featureId == limit.featureId }?.millis ?: 0L
        LimitProgress(
            key = feature.id,
            packageName = feature.packageName,
            name = feature.title,
            letter = feature.letter,
            tileColor = tileColorFor(feature.packageName),
            usedMinutes = (ms / 60_000L).toInt(),
            limitMinutes = limit.limitMinutes
        )
    }
    // Shared budgets: one row each, counting the minutes of its apps whose own limit is on.
    val enabledApps = appRows.map { it.key }.toSet()
    val usedByApp = appRows.associate { it.key to it.usedMinutes }
    val groupRows = groups.filter { g -> g.enabled && g.members().any { it in enabledApps } }.map { g ->
        LimitProgress(
            key = "group:${g.id}",
            packageName = "group:${g.id}", // not an app, so it gets a letter tile
            name = g.name,
            letter = letterFor(g.name),
            tileColor = tileColorFor("group:${g.id}"),
            usedMinutes = g.usedMinutes(usedByApp, enabledApps),
            limitMinutes = g.limitMinutes,
            detail = appRows.filter { it.key in g.members() }.joinToString(" + ") { it.name }
        )
    }
    val rows = appRows + groupRows + featureRows

    // Today's numbers are all here (nothing below would be a stand-in zero), and so is the
    // setup card, so nothing pops in and pushes the list down a moment later.
    val numbersReady = loadedApps != null && loadedFeatureUsage != null &&
        (trackedApps.isEmpty() || usageRead) && setupGuide != null
    // Remember them, so the next time Home opens today it starts from these.
    SideEffect {
        if (hasAccess && numbersReady) HomeNumbers.save(
            HomeNumbers.Snapshot(today, userName, trackedApps, featureLimits, featureUsage, groups, usedMinutes, openCounts, streak)
        )
        if (!hasAccess || numbersReady) HomeNumbers.homeReady.value = true // the opening screen can go
    }

    // The mood only looks at whole apps (Reels/Shorts time is already inside the app's time).
    // A used-up shared budget counts like an app at its limit.
    val totalUsed = appRows.sumOf { it.usedMinutes }
    val totalLimit = appRows.sumOf { it.limitMinutes }
    val appAtLimit = (appRows + groupRows).firstOrNull { it.usedMinutes >= it.limitMinutes }?.name

    CompositionLocalProvider(LocalBudOverride provides budGrow.value.takeIf { it >= 0f }) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HomeHeader(
                lockOn = lock.on,
                locked = lock.locked,
                lockNews = reportEvents.count { it.at > reportSeenAt },
                onLock = {
                    if (ParentLock.isLocked) {
                        afterUnlock = { Toast.makeText(context, "Unlocked. Locks again when the screen turns off.", Toast.LENGTH_SHORT).show() }
                    } else {
                        ParentLock.lock()
                        Toast.makeText(context, "Locked", Toast.LENGTH_SHORT).show()
                    }
                },
                userName = userName,
                newNotes = InboxRules.unread(inboxNotes),
                onOpenNotes = onOpenInbox,
                isDark = Neo.colors.isDark,
                onToggleTheme = { scope.launch { container.settings.setDarkMode(!isDarkNow) } },
                onEditName = { showNameDialog = true }
            )
        }
        // Still reading today's numbers (a moment, hidden by the opening screen on a cold start):
        // show nothing yet rather than zeros.
        if (hasAccess && !numbersReady) return@LazyColumn
        item {
            when {
                !hasAccess -> UsageAccessCard(onGrant = { SetupChecks.openUsageAccess(context) })
                appRows.isEmpty() -> NoLimitsCard(onAdd = onEditLimits)
                else -> MascotMoodCard(totalUsed, totalLimit, appAtLimit, reelsToday, reelLimit)
            }
        }
        if (hasAccess && trackedApps.isNotEmpty() && setupGuide != null && (setupGuide.next != null || setupGuide.justDone != null)) {
            item {
                SetupStepCard(
                    guide = setupGuide,
                    onOpen = openSetupStep,
                    onConfirm = { step -> scope.launch { container.settings.setStepConfirmed(step) } },
                    onSkipTracker = { scope.launch { container.settings.setTrackerSetupSkipped() } }
                )
            }
        }
        val setupFinished = setupGuide != null && setupGuide.next == null && setupGuide.justDone == null
        val hasLimits = hasAccess && appRows.isNotEmpty()

        /** Focus, right under the mascot: one slim row, or a full card while it runs. */
        @Composable
        fun Focus() {
            FocusCard(
                focusLeftMs = focusLeftMs,
                canEndEarly = strictness != Strictness.BEAST,
                onStart = ::chooseFocus,
                onCustom = { pickingFocusLength = true },
                onShowTimer = { FocusTimerActivity.open(context) },
                onEnd = {
                    withParent {
                        FocusRules.endFocus()
                        focusLeftMs = 0
                        FocusTileService.refresh(context)
                    }
                }
            )
        }
        if (hasLimits) item { Focus() } // up here since 2026-12-11 (developer: "take it to the top")

        // What people open Home for: how much is left on each app. Right under the mascot.
        if (rows.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Today's limits", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text(
                        "Edit",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onEditLimits)
                            .semantics { contentDescription = "Edit limits" }
                            .padding(12.dp)
                    )
                }
            }
            items(rows, key = { it.key }) { row -> LimitRow(row) }
        }

        // One slim suggestion at a time, after the limits: counting reels first, then the widget.
        val showReelCard = hasAccess && setupFinished && reelAppsHere && !trackerOn && !reelCardDone
        if (showReelCard) {
            item {
                CountReelsCard(
                    onShow = onCountReels,
                    onNotNow = { scope.launch { container.settings.setReelCardDone() } }
                )
            }
        }
        if (hasLimits && setupFinished && !showReelCard && !widgetCardDone && !widgetPlaced) {
            item {
                AddWidgetCard(
                    mascotName = mascotTheme.mascotName,
                    onAdd = { addingWidget = true },
                    onNotNow = { scope.launch { container.settings.setWidgetCardDone() } }
                )
            }
        }
        if (hasLimits) {
            streak?.let { item { StreakCard(it, onOpen = onOpenStreak) } }
            item { FunStatCard(totalUsed) }
        }
    }
    } // LocalBudOverride

    // One celebration at a time: the streak first, then Bloomy's news (a new flower, a full pot, a lost flower...).
    val event = bloomEvent
    val plan = bloomPlan
    if (reached != null && celebrated >= 0 && reached > celebrated) {
        CelebrationDialog(
            days = reached,
            onDone = { scope.launch { container.settings.setCelebratedStreak(reached) } },
            onSeeStreak = {
                scope.launch { container.settings.setCelebratedStreak(reached) }
                onOpenStreak()
            }
        )
    } else if (plan?.popup != null && mascotTheme == MascotTheme.BLOOMY) {
        BloomStoryDialog(
            plan = plan,
            gardenPots = gardenPots.size,
            onDone = { scope.launch { container.settings.clearBloomStory() } },
            onOpenGarden = onOpenGarden
        )
    } else if (bloomStory == null && event != null && event != BloomEvent.LOST && mascotTheme == MascotTheme.BLOOMY) {
        // A celebration saved by a version before 2.3.4 (no story): the old pop-up, once.
        BloomDialog(
            event = event,
            onDone = { scope.launch { container.settings.setBloomEvent(null) } },
            onOpenGarden = onOpenGarden
        )
    }

    // The card goes away once a widget is really placed (checked when Home comes back into view),
    // so cancelling the phone's "Add to home screen" prompt keeps it.
    if (addingWidget) {
        AddWidgetDialog(onDismiss = { addingWidget = false })
    }

    if (pickingFocusLength) {
        FocusLengthDialog(
            beast = strictness == Strictness.BEAST,
            onDismiss = { pickingFocusLength = false },
            onStart = { minutes ->
                pickingFocusLength = false
                FocusRules.customMinutes = minutes
                chooseFocus(minutes)
            }
        )
    }

    askTimerFor?.let { minutes ->
        FocusTimerAskDialog(
            minutes = minutes,
            onDismiss = { askTimerFor = null },
            onStart = { showTimer, rememberChoice ->
                askTimerFor = null
                if (rememberChoice) FocusRules.timerChoice = if (showTimer) FocusRules.TimerChoice.ALWAYS else FocusRules.TimerChoice.NEVER
                beginFocus(minutes, showTimer)
            }
        )
    }

    afterUnlock?.let { action ->
        UnlockDialog(
            onUnlocked = {
                afterUnlock = null
                action()
            },
            onDismiss = { afterUnlock = null }
        )
    }

    if (showNameDialog) {
        NameDialog(
            currentName = userName,
            onDismiss = { showNameDialog = false },
            onSave = { name ->
                scope.launch { container.settings.setUserName(name) }
                showNameDialog = false
            }
        )
    }
}

/**
 * "Hey [name]" + wordmark on the left, light/dark switch on the right.
 * Tapping the name reveals a small edit (pencil) button next to it.
 */
@Composable
private fun HomeHeader(
    lockOn: Boolean,
    locked: Boolean,
    lockNews: Int,
    onLock: () -> Unit,
    userName: String,
    newNotes: Int,
    onOpenNotes: () -> Unit,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onEditName: () -> Unit
) {
    var showEdit by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (userName.isBlank()) "Hey there" else "Hey $userName",
                    fontWeight = FontWeight.Medium,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(onClickLabel = "show the edit name button") { showEdit = !showEdit }
                        .padding(vertical = 4.dp)
                )
                if (showEdit) {
                    Box(
                        Modifier
                            .padding(start = 8.dp)
                            .size(36.dp)
                            .clip(PillShape)
                            .background(Lime, PillShape)
                            .border(BorderWidth, Neo.colors.outline, PillShape)
                            .clickable(role = Role.Button) {
                                showEdit = false
                                onEditName()
                            }
                            .semantics { contentDescription = "Edit your name" },
                        contentAlignment = Alignment.Center
                    ) { PencilIcon(tint = Ink) }
                }
            }
            Text("scrollnah", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Parent lock (only when it's turned on in Settings): closed = locked, open + lime = unlocked.
            // An orange dot means the lock's report has something new.
            if (lockOn) {
                Box {
                    HeaderButton(
                        onClick = onLock,
                        label = if (locked) "Parent lock is on. Unlock" else "Unlocked. Lock now",
                        background = if (locked) Neo.colors.surface else Lime
                    ) { LockIcon(open = !locked, tint = if (locked) Neo.colors.content else Ink) }
                    if (lockNews > 0) NewDot(Modifier.align(Alignment.TopEnd))
                }
            }
            // ScrollNah's own notes (see Inbox): an orange dot while any is unread.
            Box {
                HeaderButton(
                    onClick = onOpenNotes,
                    label = if (newNotes > 0) "Notifications, $newNotes new" else "Notifications"
                ) { PicIcon(Pic.BELL) }
                if (newNotes > 0) NewDot(Modifier.align(Alignment.TopEnd))
            }
            // Light/dark switch: shows the mode you'll switch TO.
            HeaderButton(onClick = onToggleTheme, label = if (isDark) "Switch to light mode" else "Switch to dark mode") {
                if (isDark) SunIcon() else MoonIcon()
            }
        }
    }
}

/** The orange "something new" dot on a header button. */
@Composable
private fun NewDot(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(14.dp)
            .clip(PillShape)
            .background(Orange, PillShape)
            .border(BorderWidth, Neo.colors.outline, PillShape)
    )
}

@Composable
private fun HeaderButton(
    onClick: () -> Unit,
    label: String,
    background: androidx.compose.ui.graphics.Color = Neo.colors.surface,
    icon: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(46.dp)
            .clip(ButtonShape)
            .background(background, ButtonShape)
            .border(BorderWidth, Neo.colors.outline, ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { icon() }
}

/** Once, after setup: put the mascot widget on the home screen (Android's own "Add" prompt). */
@Composable
private fun AddWidgetCard(mascotName: String, onAdd: () -> Unit, onNotNow: () -> Unit) {
    SuggestionStrip(
        title = "Put $mascotName on your home screen",
        text = "See today's mood without opening ScrollNah.",
        action = "Add widget",
        onAction = onAdd,
        onNotNow = onNotNow
    ) {
        Mascot(mood = MoodLevel.HAPPY, size = 40.dp, animated = false)
    }
}

/**
 * Points people to reel counting, which otherwise sits on Limits' second tab. "Show me" opens that
 * tab, where the tracker's full disclosure comes before Android's settings (Google Play's rule).
 */
@Composable
private fun CountReelsCard(onShow: () -> Unit, onNotNow: () -> Unit) {
    SuggestionStrip(
        title = "Count your Reels & Shorts",
        text = "See the number while you scroll and set a daily amount. Optional, needs one more switch.",
        action = "Show me",
        onAction = onShow,
        onNotNow = onNotNow,
        background = Lilac
    ) {
        // What the count looks like while scrolling (the lime badge at the top of the screen).
        Row(
            Modifier
                .clip(PillShape)
                .background(Lime, PillShape)
                .border(BorderWidth, Ink, PillShape)
                .padding(start = 4.dp, end = 10.dp, top = 3.dp, bottom = 3.dp)
                .clearAndSetSemantics { },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Mascot(mood = MoodLevel.HAPPY, size = 26.dp, animated = false)
            Text("12", fontWeight = FontWeight.ExtraBold, color = Ink, modifier = Modifier.padding(start = 3.dp))
        }
    }
}

/**
 * A slim suggestion (counting reels, adding the widget): a small picture, a title and one line,
 * then "Not now" and the action. Smaller than the cards about today, so it never outranks them.
 */
@Composable
private fun SuggestionStrip(
    title: String,
    text: String,
    action: String,
    onAction: () -> Unit,
    onNotNow: () -> Unit,
    background: Color = Neo.colors.surface,
    picture: @Composable () -> Unit
) {
    NeoCard(modifier = Modifier.fillMaxWidth(), backgroundColor = background, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            picture()
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            // Text on a bright card (lilac) stays ink in dark mode too.
            val quiet = if (background == Neo.colors.surface) Neo.colors.content else Ink
            TextButton(onClick = onNotNow) { Text("Not now", fontWeight = FontWeight.Bold, color = quiet) }
            Box(
                Modifier
                    .padding(start = 4.dp, top = 4.dp, bottom = 6.dp)
                    .clip(PillShape)
                    .background(Lime, PillShape)
                    .border(BorderWidth, Ink, PillShape)
                    .clickable(role = Role.Button, onClick = onAction)
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(action, fontWeight = FontWeight.Bold, color = Ink)
            }
        }
    }
}

/** "85 reels" (or "32/50 reels" with a daily reels limit) next to the mood pill: Reels + Shorts today. */
@Composable
private fun ReelCountSticker(reels: Int, limit: Int?, onOrangeCard: Boolean, modifier: Modifier = Modifier) {
    val number = remember(reels) { java.text.NumberFormat.getIntegerInstance().format(reels) }
    val spoken = (if (reels == 1) "1 reel today" else "$number reels today") + (if (limit != null) " of $limit" else "")
    // White with an ink line, so it doesn't look like a second mood pill. Orange from 80% of the
    // daily reels number (the mascot here is about time; the reel badge and widget react to reels).
    val nearLimit = limit != null && limit > 0 && reels >= limit * 0.8
    Text(
        (if (reels == 1 && limit == null) "1 reel" else "${ReelLimit.progress(number, limit)} reels").uppercase(),
        color = Ink,
        fontWeight = FontWeight.Bold,
        fontSize = MaterialTheme.typography.labelSmall.fontSize,
        letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
        modifier = modifier
            .clearAndSetSemantics { contentDescription = spoken }
            .clip(PillShape)
            .background(if (nearLimit && !onOrangeCard) Orange else White, PillShape)
            .border(BorderWidth, Ink, PillShape)
            .padding(horizontal = 9.dp, vertical = 2.dp)
    )
}

/** "49 min left today" with a bar (or "12 min over") for all limited apps together, on the mascot card. */
@Composable
private fun TimeLeftBar(used: Int, limit: Int, modifier: Modifier = Modifier) {
    if (limit <= 0) return
    val left = limit - used
    val label = when {
        left > 0 -> "${duration(left)} left today"
        left == 0 -> "No time left today"
        else -> "${duration(-left)} over today"
    }
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "${spokenDuration(used)} used of ${spokenDuration(limit)}. $label" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(12.dp)
                .clip(PillShape)
                .background(White, PillShape)
                .border(BorderWidth, Ink, PillShape)
        ) {
            Box(
                Modifier
                    .fillMaxWidth((used.toFloat() / limit).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Ink, PillShape)
            )
        }
        Text(label, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(start = 10.dp))
    }
}

/** The mascot's mood comes from today's real usage compared to the user's limits. */
@Composable
private fun MascotMoodCard(totalUsed: Int, totalLimit: Int, appAtLimit: String?, reelsToday: Int?, reelLimit: Int?) {
    val mood = MoodLevel.from(totalUsed, totalLimit, anyAppAtLimit = appAtLimit != null)
    val overLimit = mood == MoodLevel.OVER
    val cardColor = if (overLimit) Orange else Lime
    val text = MascotLines.moodCard(LocalMascot.current.theme, mood, totalUsed, totalLimit, appAtLimit)

    // On narrow phones with big text the pill would wrap next to the mascot; then it moves on top.
    var pillOnTop by remember(text.pill) { mutableStateOf(false) }

    NeoCard(
        modifier = Modifier.fillMaxWidth(), // same width whatever the text length
        shape = CardShapeLarge,
        backgroundColor = cardColor,
        shadowOffset = ShadowOffsetLarge,
        contentPadding = PaddingValues(18.dp)
    ) {
        // The mood pill, with today's Reels/Shorts count next to it (it wraps below on narrow phones).
        @Composable
        fun Pills(modifier: Modifier = Modifier) {
            FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NeoPill(text.pill, onLineCount = { if (it > 1) pillOnTop = true })
                reelsToday?.let { ReelCountSticker(it, reelLimit, onOrangeCard = overLimit) }
            }
        }
        if (pillOnTop) Pills(Modifier.padding(bottom = 10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mascot(
                mood = mood,
                size = 110.dp,
                onOrange = overLimit,
                contentDescription = LocalMascot.current.theme.mascotName,
                pokeable = true // tap for a jump and a wiggle
            )
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!pillOnTop) Pills()
                Text(text.headline, style = MaterialTheme.typography.headlineSmall, lineHeight = 24.sp)
                Text(text.line, style = MaterialTheme.typography.bodyMedium)
            }
        }
        // What's left today, at a glance (all limited apps together).
        TimeLeftBar(totalUsed, totalLimit, Modifier.padding(top = 14.dp))
        // Bloomy: how close the next flower is (the bud on the plant grows with these days).
        val look = LocalMascot.current
        if (look.theme == MascotTheme.BLOOMY && look.flowers < Growth.MAX_FLOWERS) {
            NextFlowerProgress(look.budDays, Modifier.padding(top = 12.dp))
        }
    }
}

/**
 * "Next flower" with 7 dots: one filled for each good day counted so far. While Home shows a day's
 * growth (LocalBudOverride), the dots follow the bud and each new one pops in.
 */
@Composable
private fun NextFlowerProgress(days: Int, modifier: Modifier = Modifier) {
    val total = Growth.DAYS_PER_FLOWER
    val growing = LocalBudOverride.current
    val done = (growing?.let { (it * total + 0.001f).toInt() } ?: days).coerceIn(0, total)
    FlowRow(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = "Next flower: $done of $total days under your limits"
        },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Next flower", fontWeight = FontWeight.Bold)
        // The dots and "4 of 7 days" stay together (they wrap below the label on narrow phones).
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                // A dot filling in pops a little (springy), then settles.
                val fill by animateFloatAsState(if (i < done) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 500f), label = "dot")
                Box(
                    Modifier
                        .size(14.dp)
                        .border(2.dp, Ink, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (fill > 0.01f) Box(Modifier.size(14.dp * fill.coerceAtMost(1.25f)).background(Ink, CircleShape))
                }
            }
            Text("$done of $total days", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 4.dp))
        }
    }
    // The rule in one line, so a lost flower is never a surprise.
    Text(
        "A day over your limit shrinks the bud. Two in a week cost a flower. Your garden is never lost.",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(top = 6.dp)
    )
}

/** Shown instead of the mascot card until the user grants Usage access. */
@Composable
private fun UsageAccessCard(onGrant: () -> Unit) {
    NeoCard(
        shape = CardShapeLarge,
        backgroundColor = Lilac,
        shadowOffset = ShadowOffsetLarge,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mascot(mood = MoodLevel.HAPPY, size = 90.dp)
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeoPill("Getting started")
                Text("Count your screen time", style = MaterialTheme.typography.headlineSmall, lineHeight = 24.sp)
            }
        }
        Text(
            "ScrollNah needs Usage access to count your minutes. Your data stays on this phone.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp)
        )
        NeoButtonPrimary(text = "Turn on usage access", onClick = onGrant, backgroundColor = Orange)
    }
}

/** Shown when the user hasn't picked any apps to limit yet. */
@Composable
private fun NoLimitsCard(onAdd: () -> Unit) {
    NeoCard(
        shape = CardShapeLarge,
        backgroundColor = Lime,
        shadowOffset = ShadowOffsetLarge,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mascot(mood = MoodLevel.HAPPY, size = 90.dp)
            Column(
                modifier = Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeoPill("Step 2 of 2")
                Text("Which apps eat your day?", style = MaterialTheme.typography.headlineSmall, lineHeight = 24.sp)
            }
        }
        Text(
            "Pick the apps you want to scroll less, and give each one a daily budget.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp)
        )
        NeoButtonPrimary(text = "Pick my time-sinks", onClick = onAdd, backgroundColor = Orange)
    }
}

/** "Lock my apps for a while" card, or the running focus countdown. */
@Composable
private fun FocusCard(
    focusLeftMs: Long,
    canEndEarly: Boolean,
    onStart: (Int) -> Unit,
    onCustom: () -> Unit,
    onShowTimer: () -> Unit,
    onEnd: () -> Unit
) {
    val focusOn = focusLeftMs > 0
    NeoCard(modifier = Modifier.fillMaxWidth(), backgroundColor = if (focusOn) Lime else Neo.colors.surface, contentPadding = PaddingValues(14.dp)) {
        if (focusOn) {
            val minutes = ((focusLeftMs + 59_999L) / 60_000L).toInt()
            Text("Focus mode: ${duration(minutes)} left", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Your time-sinks are locked. I'm guarding the door. – ${LocalMascot.current.theme.mascotName}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(
                    "Show timer",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(PillShape)
                        .clickable(role = Role.Button, onClick = onShowTimer)
                        .semantics { contentDescription = "Show the full-screen focus timer" }
                        .padding(vertical = 12.dp)
                )
                if (canEndEarly) {
                    Text(
                        "End early",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable(role = Role.Button, onClick = onEnd)
                            .semantics { contentDescription = "End focus early" }
                            .padding(vertical = 12.dp)
                    )
                }
            }
            if (!canEndEarly) {
                Text(
                    "Beast mode: no ending early.",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            // "Focus", then the three lengths and "Custom" in a row (they wrap on narrow phones).
            if (FocusRules.bedtimeActive()) {
                Text(
                    "Bedtime is on until ${FocusRules.formatTime(FocusRules.bedtime().endMinutes)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Text(
                "Focus",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { contentDescription = "Focus: lock your time-sinks for a while, no extra minutes until it ends" }
            )
            FlowRow(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(30 to "30 min", 60 to "1 hour", 120 to "2 hours").forEach { (minutes, label) ->
                    Box(
                        Modifier
                            .clip(PillShape)
                            .background(Lime, PillShape)
                            .border(BorderWidth, Neo.colors.outline, PillShape)
                            .clickable(role = Role.Button) { onStart(minutes) }
                            .semantics { contentDescription = "Focus for $label" }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Text(label, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
                // Any other length: opens a picker (FocusLengthDialog). Outlined, as it doesn't start right away.
                Box(
                    Modifier
                        .clip(PillShape)
                        .background(Neo.colors.surface, PillShape)
                        .border(BorderWidth, Neo.colors.outline, PillShape)
                        .clickable(role = Role.Button, onClick = onCustom)
                        .semantics { contentDescription = "Focus for a time you choose" }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text("Custom", fontWeight = FontWeight.Bold, color = Neo.colors.content)
                }
            }
        }
    }
}

/** "Custom" focus: pick a length (5 min to 4 hours, starts at the last one picked), then start. */
@Composable
private fun FocusLengthDialog(beast: Boolean, onDismiss: () -> Unit, onStart: (Int) -> Unit) {
    // What's in the box: tapping it opens the number pad, so any length works (41, 33...);
    // − and + step to the nearest neat time (see FocusRules.customStepUp).
    var text by remember { mutableStateOf(FocusRules.customMinutes.toString()) }
    val minutes = FocusRules.customFromText(text)
    val focusManager = LocalFocusManager.current
    fun step(change: (Int) -> Int) {
        text = change(text.toIntOrNull()?.coerceIn(FocusRules.CUSTOM_MIN_MINUTES, FocusRules.CUSTOM_MAX_MINUTES) ?: FocusRules.customMinutes).toString()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neo.colors.surface,
        textContentColor = Neo.colors.content,
        title = { Text("Focus for how long?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Your time-sinks stay locked until it ends.", style = MaterialTheme.typography.bodyLarge)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepperButton("−", "Shorter focus") { step(FocusRules::customStepDown) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { new -> text = new.filter(Char::isDigit).take(3) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                        suffix = { Text("min", fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .widthIn(min = 112.dp, max = 140.dp)
                            .semantics { contentDescription = "Focus length in minutes. Double-tap to type it." },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Neo.colors.surface,
                            unfocusedContainerColor = Neo.colors.surface,
                            focusedBorderColor = Neo.colors.outline,
                            unfocusedBorderColor = Neo.colors.outline
                        )
                    )
                    StepperButton("+", "Longer focus") { step(FocusRules::customStepUp) }
                }
                Text(
                    if (minutes == null) "Type 5 to 240 minutes (up to 4 hours)." else "Tap the number to type any length.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (minutes == null) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (beast) Text("Beast mode: no ending early.", fontWeight = FontWeight.Bold)
                NeoButtonPrimary(
                    if (minutes == null) "Start focus" else "Start ${duration(minutes)} focus",
                    onClick = { minutes?.let(onStart) },
                    enabled = minutes != null
                )
                NeoButtonOutline("Cancel", onClick = onDismiss)
            }
        },
        confirmButton = {}
    )
}

/** Current/best streak and how today is going. Tapping it opens the "My streak" card. */
@Composable
private fun StreakCard(info: StreakInfo, onOpen: () -> Unit) {
    NeoCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "open my streak card", role = Role.Button, onClick = onOpen)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Orange, TileShape)
                    .border(BorderWidth, Neo.colors.outline, TileShape),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides Ink) { FireIcon() }
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(
                    when (info.current) {
                        0 -> "No streak yet"
                        1 -> "1-day streak"
                        else -> "${info.current}-day streak"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                // (What's left is on the mascot card now.)
                val today = when {
                    info.todayLimit == 0 -> ""
                    info.todayOnTrack -> "Today: on track"
                    else -> "Today: over the limit"
                }
                val best = if (info.best > 0) "Best: ${info.best} ${if (info.best == 1) "day" else "days"}" else "Stay under today to start one"
                Text(listOf(best, today).filter { it.isNotEmpty() }.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
            ForwardChevronIcon(Modifier.padding(start = 8.dp))
        }
    }
}

/** Shown once when the streak hits 3, 7, 14, 30, 60 or 100 days, with a burst of confetti. */
@Composable
private fun CelebrationDialog(days: Int, onDone: () -> Unit, onSeeStreak: () -> Unit) {
    val name = LocalMascot.current.theme.mascotName
    val context = LocalContext.current
    LaunchedEffect(Unit) { SoundFx.play(context, SoundFx.Sfx.HAPPY) }
    // A streak milestone can also unlock a hat (Blobby) or a pot colour (Bloomy): the mascot tries it on.
    val reward = MascotReward.unlockedAt(days).find { it.theme == LocalMascot.current.theme }
    val look = LocalMascot.current
    var wearing by remember { mutableStateOf(look.reward) }
    LaunchedEffect(reward) {
        if (reward != null) {
            delay(900) // after the confetti starts, the hat drops on (or the new colour paints the pot)
            wearing = reward
        }
    }
    CelebrationPopup(
        confetti = Confetti.STREAK,
        title = "$days-day streak!",
        text = "$days days in a row under your limits. I'm doing a very wobbly happy dance!" +
            (reward?.let { " And I earned a ${it.title.lowercase()}! Put it on me any time in Settings." } ?: "") +
            " – $name",
        onDismiss = onDone,
        picture = { modifier -> Mascot(mood = MoodLevel.THRIVING, size = 96.dp, look = look.copy(reward = wearing), modifier = modifier) },
        buttons = {
            TextButton(onClick = onSeeStreak) { Text("See my streak", fontWeight = FontWeight.Bold, color = Ink) }
            TextButton(onClick = onDone) { Text("Yay!", fontWeight = FontWeight.Bold, color = Ink) }
        }
    )
}

/** Bloomy grew a flower or filled a pot: shown once, the next time Home opens, with petals and confetti. */
@Composable
private fun BloomDialog(event: BloomEvent, onDone: () -> Unit, onOpenGarden: () -> Unit) {
    val flowers = if (event == BloomEvent.POT) Growth.MAX_FLOWERS else LocalMascot.current.flowers
    // A little "pop": the plant springs up when the dialog opens.
    val pop = remember { Animatable(0.5f) }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        SoundFx.play(context, SoundFx.Sfx.HAPPY)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 250f))
    }
    val look = LocalMascot.current.copy(theme = MascotTheme.BLOOMY, flowers = flowers) // keeps a pot colour
    CelebrationPopup(
        confetti = if (event == BloomEvent.POT) Confetti.FULL_POT else Confetti.FLOWER,
        title = if (event == BloomEvent.POT) "Full pot!" else "New flower!",
        text = when {
            event == BloomEvent.POT ->
                "Four flowers! This pot is moving to your garden, and I'm starting a new seed. – Bloomy"
            flowers > 0 ->
                "Seven good days under your limits, so I grew flower number $flowers. Thanks for the sunshine! – Bloomy"
            else -> "Seven good days under your limits, so I grew a new flower. Thanks for the sunshine! – Bloomy"
        },
        onDismiss = onDone,
        picture = { modifier ->
            Mascot(
                mood = MoodLevel.THRIVING,
                look = look,
                size = 112.dp,
                modifier = modifier.graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    transformOrigin = TransformOrigin(0.5f, 1f) // grows up out of the pot
                }
            )
        },
        buttons = {
            if (event == BloomEvent.POT) {
                TextButton(onClick = { onDone(); onOpenGarden() }) {
                    Text("See garden", fontWeight = FontWeight.Bold, color = Ink)
                }
            }
            TextButton(onClick = onDone) { Text("Yay!", fontWeight = FontWeight.Bold, color = Ink) }
        }
    )
}

/** Turns today's real minutes into an everyday comparison (see FunStat). */
@Composable
private fun FunStatCard(totalMinutes: Int) {
    val text = FunStat.line(totalMinutes, LocalMascot.current.theme.mascotName)
    NeoCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Orange, TileShape),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides Ink) { UpArrowIcon() } // ink on orange
            }
            // The number first, so "That's a walk to the park" says what "that" is.
            Column(Modifier.padding(start = 14.dp)) {
                if (totalMinutes > 0) {
                    Text("${duration(totalMinutes)} of scrolling today", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                }
                Text(text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun LimitRow(limit: LimitProgress) {
    val progress = if (limit.limitMinutes > 0) limit.usedMinutes.toFloat() / limit.limitMinutes else 0f
    val barColor = if (progress >= 0.7f) Orange else Lime

    // One TalkBack stop per app: "YouTube, 20 of 30 minutes used".
    NeoCard(
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "${limit.name}, ${spokenDuration(limit.usedMinutes)} used of ${spokenDuration(limit.limitMinutes)}" +
                (if (limit.maxOpens != null) ", opened ${limit.opens} of ${limit.maxOpens} times" else "") +
                (limit.detail?.let { ", shared by $it" } ?: "")
        },
        shadow = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppTile(limit.packageName, limit.name, letter = limit.letter, color = limit.tileColor)
            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(limit.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(durationPair(limit.usedMinutes, limit.limitMinutes, " / "), style = MaterialTheme.typography.bodyMedium)
                }
                NeoProgressBar(progress = progress, color = barColor)
                if (limit.maxOpens != null) {
                    Text("${limit.opens} / ${limit.maxOpens} opens", style = MaterialTheme.typography.bodyMedium)
                }
                limit.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

/** "Full-screen timer or just start?" when focus starts from Home, with "Remember my choice". */
@Composable
private fun FocusTimerAskDialog(minutes: Int, onDismiss: () -> Unit, onStart: (showTimer: Boolean, rememberChoice: Boolean) -> Unit) {
    var rememberChoice by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neo.colors.surface,
        textContentColor = Neo.colors.content,
        title = { Text("Focus for ${duration(minutes)}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Show a big timer while you focus? The screen stays on and dims after a minute.",
                    style = MaterialTheme.typography.bodyLarge
                )
                // A tick box drawn like the rest of the app (2 dp ink border, lime when ticked).
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(PillShape)
                        .toggleable(value = rememberChoice, role = Role.Checkbox) { rememberChoice = it }
                        .heightIn(min = 44.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .background(if (rememberChoice) Lime else Neo.colors.surface, RoundedCornerShape(6.dp))
                            .border(BorderWidth, Neo.colors.outline, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (rememberChoice) CheckIcon(size = 16.dp, tint = Ink)
                    }
                    Text(
                        "Remember my choice (change it in Settings)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
                NeoButtonPrimary("Full-screen timer", onClick = { onStart(true, rememberChoice) })
                NeoButtonOutline("Just start", onClick = { onStart(false, rememberChoice) })
            }
        },
        confirmButton = {}
    )
}

/** Small dialog behind the settings button, so "Hey [name]" uses the user's real name. */
@Composable
private fun NameDialog(currentName: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neo.colors.surface,
        title = { Text("What should ${LocalMascot.current.theme.mascotName} call you?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(20) },
                singleLine = true,
                placeholder = { Text("Your name") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text("Save", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Neo.colors.content) }
        }
    )
}
