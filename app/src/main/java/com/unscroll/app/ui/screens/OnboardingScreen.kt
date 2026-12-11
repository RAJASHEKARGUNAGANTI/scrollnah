@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class) // stickyHeader

package com.unscroll.app.ui.screens

import com.unscroll.app.ui.theme.Ink
import androidx.compose.foundation.layout.FlowRow
import com.unscroll.app.data.SlowDownPlan
import androidx.compose.foundation.layout.wrapContentHeight
import com.unscroll.app.ui.components.AppTile
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.unscroll.app.appContainer
import com.unscroll.app.data.DEFAULT_APP_LIMIT_MINUTES
import com.unscroll.app.data.InstalledApp
import com.unscroll.app.data.BeastGuard
import com.unscroll.app.data.Strictness
import com.unscroll.app.data.db.TrackedApp
import com.unscroll.app.data.launchableApps
import com.unscroll.app.service.BlockerService
import com.unscroll.app.service.PauseFallback
import com.unscroll.app.service.NO_OVERLAY_NOTE
import com.unscroll.app.service.SetupChecks
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.widget.MascotWidgets
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.components.AppSearchField
import com.unscroll.app.ui.components.LetterTile
import com.unscroll.app.ui.components.NeoButtonPrimary
import com.unscroll.app.ui.components.NeoButtonOutline
import com.unscroll.app.ui.components.ConfirmStepLink
import com.unscroll.app.ui.components.SetLockContent
import com.unscroll.app.data.ParentLock
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.PaddingValues
import com.unscroll.app.ui.components.SetupDoneNote
import com.unscroll.app.ui.components.SetupDots
import com.unscroll.app.ui.components.rememberSetupGuide
import com.unscroll.app.ui.components.rememberSetupOpener
import com.unscroll.app.ui.components.setupWords
import com.unscroll.app.data.SetupStep
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.unscroll.app.data.Feature
import com.unscroll.app.data.ReelLimit
import com.unscroll.app.data.WeekStats
import com.unscroll.app.data.isAppInstalled
import com.unscroll.app.data.db.FeatureLimit
import com.unscroll.app.service.FeatureWatchService
import com.unscroll.app.ui.components.SkipTrackerLink
import com.unscroll.app.ui.components.countText
import com.unscroll.app.ui.components.NeoCard
import com.unscroll.app.ui.components.NeoPill
import com.unscroll.app.ui.components.letterFor
import com.unscroll.app.ui.components.duration
import com.unscroll.app.ui.components.tileColorFor
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.ui.theme.Orange
import com.unscroll.app.ui.theme.PillShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Keeps the ticked apps when the screen is rebuilt (e.g. turned sideways): saved as package, label, package, label... */
private val PickedAppsSaver = listSaver<SnapshotStateList<InstalledApp>, String>(
    save = { list -> list.flatMap { listOf(it.packageName, it.label) } },
    restore = { saved -> saved.chunked(2).map { (pkg, label) -> InstalledApp(pkg, label) }.toMutableStateList() }
)

/** Setup's pages in order ([REELS] only where Reels/Shorts can be counted). */
private enum class SetupPage { BUDDY, HI, NAME, OVERLAY, USAGE, APPS, REALITY, REELS, STRICT, PARENT, SWITCHES }

/**
 * First-run walkthrough: pick a mascot -> meet it -> name -> display over other apps (optional;
 * first, so the Settings hints can help with the switches after it) -> usage access -> pick apps
 * -> reality check (+ slow-down plan) -> strictness -> Parent lock -> permissions.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    val scope = rememberCoroutineScope()

    // Saveable, so turning the phone sideways (which rebuilds the screen) keeps the page and the answers.
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var strictness by rememberSaveable { mutableStateOf(Strictness.FIRM) }
    val picked = rememberSaveable(saver = PickedAppsSaver) { mutableStateListOf<InstalledApp>() }

    // Permissions are re-checked each time the user comes back from Android Settings.
    var resumeCount by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeCount++
        onPauseOrDispose { }
    }
    val hasUsage = remember(resumeCount) { container.usage.hasUsageAccess() }
    val hasOverlay = remember(resumeCount) { SetupChecks.canShowPauseScreen(context) }

    BackHandler(enabled = step > 0) { step-- }

    // "How many Reels & Shorts a day?" only if Instagram or YouTube is here (and this version counts them).
    val showReels = remember { FeatureWatchService.available && Feature.entries.any { isAppInstalled(context, it.packageName) } }
    // Android Go phones can't turn on "Display over other apps" (their Settings page is a dead end): no page for it.
    val noOverlay = remember { PauseFallback.overlayUnavailable(context) }
    val pages = remember(showReels, noOverlay) {
        SetupPage.entries.filter { (it != SetupPage.REELS || showReels) && (it != SetupPage.OVERLAY || !noOverlay) }
    }
    val page = pages[step.coerceIn(0, pages.lastIndex)]
    val label = "Step ${step - 1}" // the welcome and "Hi" pages have no number

    fun finish() {
        scope.launch {
            container.settings.setUserName(name)
            container.settings.setStrictness(strictness)
            picked.forEach { app ->
                container.database.trackedAppDao().insert(TrackedApp(app.packageName, app.label, DEFAULT_APP_LIMIT_MINUTES))
            }
            container.settings.setOnboarded(true)
            BeastGuard.startSettlingIn() // the first hour: limits can be fine-tuned freely, even in Beast mode
            BlockerService.startIfNeeded(context)
            onFinished()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Neo.colors.background)
            .systemBarsPadding()
            .imePadding() // the Next button stays above the keyboard
            .wrapContentWidth() // sideways phones: keep the steps a readable width in the middle
            .widthIn(max = 640.dp)
            .padding(horizontal = 22.dp, vertical = 16.dp)
    ) {
        // Progress dots
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 18.dp)) {
            repeat(pages.size) { i ->
                Box(
                    Modifier
                        .height(8.dp)
                        .width(if (i == step) 28.dp else 8.dp)
                        .clip(PillShape)
                        .background(if (i <= step) Orange else Neo.colors.surface, PillShape)
                        .border(BorderWidth, Neo.colors.outline, PillShape)
                )
            }
        }

        when (page) {
            SetupPage.BUDDY -> Step(
                pill = "Welcome to ScrollNah",
                title = "Pick your buddy",
                body = "Your buddy keeps an eye on your scrolling and reacts to it. You can switch later in Settings.",
                button = "Next",
                onNext = { step++ }
            ) {
                val current = LocalMascot.current.theme
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(IntrinsicSize.Max) // both cards as tall as the taller one
                ) {
                    MascotTheme.entries.forEach { theme ->
                        MascotChoice(
                            theme = theme,
                            flowers = 2, // show Bloomy with a couple of flowers, as a taste of what's coming
                            selected = current == theme,
                            onClick = {
                                scope.launch {
                                    container.settings.setMascotTheme(theme)
                                    MascotWidgets.refresh(context)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            mascotSize = if (isShortScreen()) 84.dp else 110.dp,
                            detail = when (theme) {
                                MascotTheme.BLOBBY -> "An orange blob who gets happier the less you scroll."
                                MascotTheme.BLOOMY -> "A little plant that grows a flower for every week under your limits."
                            }
                        )
                    }
                }
                // New phone? Bring everything over from a backup instead of setting up again.
                RestoreBackupAction { start ->
                    Text(
                        "Moving from another phone? Restore a backup",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = start)
                            .heightIn(min = 44.dp)
                            .wrapContentHeight()
                    )
                }
            }

            SetupPage.HI -> Step(
                pill = "Hi there",
                title = "Hi, I'm ${LocalMascot.current.theme.mascotName}.",
                body = "I'm your ScrollNah buddy. I keep an eye on your scrolling and give you a nudge when it's time to put the phone down. No guilt trips. Let's set things up in under a minute.",
                mood = MoodLevel.THRIVING,
                button = "Let's go",
                onNext = { step++ }
            )

            SetupPage.NAME -> Step(
                pill = label,
                title = "What should I call you?",
                body = "Just a first name or a nickname. You can change it later.",
                button = if (name.isBlank()) "Skip" else "Next",
                onNext = { step++ }
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    singleLine = true,
                    placeholder = { Text("Your name") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Neo.colors.surface,
                        unfocusedContainerColor = Neo.colors.surface,
                        focusedBorderColor = Neo.colors.outline,
                        unfocusedBorderColor = Neo.colors.outline
                    )
                )
            }

            SetupPage.OVERLAY -> Step(
                pill = label,
                title = "Allow display over other apps",
                body = "To show the Pause screen, and small hints while you turn on the next switches. " +
                    "Optional: you can do it later. Find ScrollNah in the list and turn it on.",
                mood = MoodLevel.HAPPY,
                button = if (hasOverlay) "Next" else "Skip for now",
                onNext = { step++ }
            ) {
                if (hasOverlay) {
                    Text("Display over other apps is on. Nice!", fontWeight = FontWeight.Bold)
                } else {
                    NeoButtonPrimary("Open settings", onClick = { SetupChecks.openStep(context, SetupStep.OVERLAY) }, backgroundColor = Orange)
                }
            }

            SetupPage.USAGE -> Step(
                pill = label,
                title = "Count your screen time",
                body = "ScrollNah needs Usage access to count your minutes. Your data stays on this phone.",
                mood = MoodLevel.HAPPY,
                button = if (hasUsage) "Next" else "Skip for now",
                onNext = { step++ }
            ) {
                if (hasUsage) {
                    Text("Usage access is on. Nice!", fontWeight = FontWeight.Bold)
                } else {
                    NeoButtonPrimary("Turn on usage access", onClick = { SetupChecks.openUsageAccess(context) }, backgroundColor = Orange)
                }
            }

            SetupPage.APPS -> AppPickerStep(
                label = label,
                picked = picked,
                hasUsage = hasUsage,
                onNext = { step++ }
            )

            SetupPage.REALITY -> RealityCheckStep(label = label, onNext = { step++ })

            SetupPage.REELS -> ReelsStep(label = label, onNext = { step++ })

            SetupPage.STRICT -> Step(
                pill = label,
                title = "How strict should I be?",
                body = when (strictness) {
                    Strictness.CHILL -> "A notification when you hit a limit. You can take 5 more minutes."
                    Strictness.FIRM -> "The Pause screen pops up at your limit. 5 more minutes after a breath."
                    Strictness.BEAST -> "Apps lock at your limit until midnight. No extra minutes. After your first hour, giving yourself more time needs a 10-minute wait."
                } + if (noOverlay && strictness != Strictness.CHILL) " $NO_OVERLAY_NOTE" else "",
                button = "Next",
                onNext = { step++ }
            ) {
                OptionCardRow(
                    options = Strictness.entries.map { it.title to it.subtitle },
                    selectedIndex = strictness.ordinal,
                    onSelect = { strictness = Strictness.entries[it] },
                    pics = Strictness.entries.map { it.pic }
                )
            }

            SetupPage.PARENT -> ParentLockStep(label = label, onNext = { step++ })

            SetupPage.SWITCHES -> PermissionsStep(strictness = strictness, resumeCount = resumeCount, onFinish = { finish() })
        }
    }
}

/** One walkthrough page: pill, title, body, optional content, button at the bottom. */
@Composable
private fun ColumnScope.Step(
    pill: String,
    title: String,
    body: String,
    button: String,
    onNext: () -> Unit,
    mood: MoodLevel? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    // Scrolls on small phones / large text, so the button below is never pushed off screen.
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (mood != null) {
            Mascot(mood = mood, size = if (isShortScreen()) 104.dp else 150.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        NeoPill(pill)
        Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text(body, style = MaterialTheme.typography.bodyLarge)
        content()
    }
    Spacer(Modifier.height(12.dp))
    NeoButtonPrimary(button, onClick = onNext)
}

/**
 * Step 5: "How long do you scroll on a normal day?" A friendly year projection, and an offer to
 * lower the limits slowly (the slow-down plan). Playful, never a guilt trip.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.RealityCheckStep(label: String, onNext: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    var hours by rememberSaveable { mutableStateOf<Int?>(null) }
    var planOn by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeoPill(label)
        Text("How long do you scroll on a normal day?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text("A guess is fine. It stays on this phone.", style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..5).forEach { h ->
                ChoicePill(if (h == 5) "5 h+" else "$h h", selected = hours == h) { hours = h }
            }
        }
        hours?.let { h ->
            val daysAYear = Math.round(h * 365 / 24.0)
            NeoCard(backgroundColor = Lime, contentPadding = PaddingValues(16.dp)) {
                Text("About $daysAYear days a year", style = MaterialTheme.typography.headlineSmall, color = Ink)
                Text(
                    "That's a lot of thumb workouts. Win back 30 minutes a day and you get about 8 days a year to spend on anything else.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text("Lower my limits a little each week", fontWeight = FontWeight.Bold)
                    Text(
                        "${SlowDownPlan.DEFAULT_STEP} min less every week, until each app is at ${SlowDownPlan.DEFAULT_GOAL} min. Change it anytime in Limits.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                NeoSwitch(checked = planOn, onToggle = { planOn = !planOn }, label = "Lower my limits a little each week")
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    NeoButtonPrimary(
        text = if (hours == null) "Skip" else "Next",
        onClick = {
            if (planOn) scope.launch { container.settings.setSlowPlanOn(true) }
            onNext()
        }
    )
}

/**
 * "How many Reels & Shorts a day is enough?" (only where Instagram or YouTube is installed): the daily
 * reels number, with what it adds up to (minutes a day, a year, a stack of phone screens). Counting
 * needs the tracker, asked for in the last step, after its disclosure.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.ReelsStep(label: String, onNext: () -> Unit) {
    val container = appContainer()
    val scope = rememberCoroutineScope()
    var count by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeoPill(label)
        Text("How many Reels & Shorts a day is enough?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text(
            "Instagram Reels and YouTube Shorts together. ScrollNah counts them and steps in at your number. " +
                "It needs one more switch, at the end.",
            style = MaterialTheme.typography.bodyLarge
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReelLimit.CHOICES.forEach { n -> ChoicePill("$n", selected = count == n) { count = n } }
        }
        count?.let { n ->
            // Any other number, in steps of 10.
            Stepper(
                minutes = n,
                onDecrease = { count = (n - ReelLimit.STEP).coerceAtLeast(ReelLimit.MIN) },
                onIncrease = { count = (n + ReelLimit.STEP).coerceAtMost(ReelLimit.MAX) },
                what = "reels a day",
                text = { "$it a day" },
                spoken = { "$it reels" }
            )
            val c = ReelLimit.compare(n)
            NeoCard(modifier = Modifier.fillMaxWidth(), backgroundColor = Lime, contentPadding = PaddingValues(16.dp)) {
                Text("$n a day", style = MaterialTheme.typography.headlineSmall, color = Ink)
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("About ${duration(c.minutesADay)} of videos a day (around ${ReelLimit.SECONDS_EACH} s each)", style = MaterialTheme.typography.bodyMedium, color = Ink)
                    Text("${countText(c.perYear)} a year", style = MaterialTheme.typography.bodyMedium, color = Ink)
                    Text(
                        "Stacked up, $n phone screens would be ${WeekStats.screenTower(n)} tall, ${c.towerLike}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    NeoButtonPrimary(
        text = if (count == null) "Skip" else "Next",
        onClick = {
            count?.let { n -> scope.launch { container.database.featureDao().upsertLimits(listOf(FeatureLimit(ReelLimit.ID, n, true))) } }
            onNext()
        }
    )
}

/** Step 4: tick the apps to limit (most used today first). */
@Composable
private fun ColumnScope.AppPickerStep(label: String, picked: MutableList<InstalledApp>, hasUsage: Boolean, onNext: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    var apps by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var minutes by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(hasUsage) {
        withContext(Dispatchers.IO) {
            if (hasUsage) minutes = container.usage.todayUsageMinutes(packages = null)
            apps = launchableApps(context).sortedWith(
                compareByDescending<InstalledApp> { minutes[it.packageName] ?: 0 }.thenBy { it.label.lowercase() }
            )
        }
    }

    // The intro scrolls away with the list, but the search box sticks to the top,
    // so there's room for apps on small phones and while the keyboard is open.
    LazyColumn(
        Modifier
            .weight(1f)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column {
                NeoPill(label)
                Text("Which apps eat your day?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 10.dp))
                Text(
                    "Tick a few. Each gets $DEFAULT_APP_LIMIT_MINUTES min a day to start, and you can change that later.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        stickyHeader {
            AppSearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier
                    .background(Neo.colors.background) // covers the list scrolling underneath
                    .padding(vertical = 6.dp)
            )
        }
        // Apps the user already ticked stay visible while searching, so they can untick them.
        val list = apps?.filter { app ->
            query.isBlank() || app.label.contains(query.trim(), ignoreCase = true) ||
                picked.any { it.packageName == app.packageName }
        }
        if (list == null) {
            item { Text("Finding your apps...") }
        } else if (list.isEmpty()) {
            item { Text("No app called \"${query.trim()}\".") }
        } else {
            items(list, key = { it.packageName }) { app ->
                val selected = picked.any { it.packageName == app.packageName }
                NeoCard(
                    // A checkbox for TalkBack: "Instagram, checked".
                    modifier = Modifier.toggleable(value = selected, role = Role.Checkbox) {
                        if (selected) picked.removeAll { it.packageName == app.packageName } else picked.add(app)
                    },
                    shadow = false,
                    backgroundColor = if (selected) Lime else Neo.colors.surface,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppTile(app.packageName, app.label)
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(app.label, fontWeight = FontWeight.Bold)
                            val m = minutes[app.packageName] ?: 0
                            if (m > 0) Text("${duration(m)} today", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(if (selected) "Added" else "Add", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    NeoButtonPrimary(
        when (picked.size) {
            0 -> "Skip for now"
            1 -> "Next (1 app)"
            else -> "Next (${picked.size} apps)"
        },
        onClick = onNext
    )
}

/**
 * Last step: the switches this phone and the chosen strictness need, one at a time
 * (kept short and calm on purpose). Anything skipped stays on Home's "Almost ready" card.
 */
@Composable
private fun ColumnScope.PermissionsStep(strictness: Strictness, resumeCount: Int, onFinish: () -> Unit) {
    val container = appContainer()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var answered by remember { mutableIntStateOf(0) }
    val guide = rememberSetupGuide(strictness, focusOn = false, refresh = resumeCount + answered)
    val open = rememberSetupOpener(onAnswered = { answered++ })
    val step = guide?.next

    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (guide == null) return@Column // settings still loading (a split second)
        Mascot(
            mood = if (step == null) MoodLevel.THRIVING else MoodLevel.HAPPY,
            size = if (isShortScreen()) 84.dp else 120.dp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        // "Last step" + a dot per switch (ticked when done), and a short "... is on" after each one.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NeoPill("Last step")
            if (guide.total > 0) SetupDots(guide)
        }
        SetupDoneNote(guide)
        if (step == null) {
            Text("You're all set", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            Text("ScrollNah has what it needs on this phone. You can check it anytime in Settings.", style = MaterialTheme.typography.bodyLarge)
        } else {
            val words = setupWords(step, guide.uses)
            Text(words.title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(words.why, style = MaterialTheme.typography.bodyLarge)
            if (words.how != null) Text(words.how, style = MaterialTheme.typography.bodyLarge)
            NeoButtonPrimary(words.button, onClick = { open(step) })
            if (SetupChecks.needsConfirming(context, step)) {
                ConfirmStepLink(onConfirm = { scope.launch { container.settings.setStepConfirmed(step) } })
            }
            // The tracker step shows its disclosure, so it also needs a way to say no.
            if (step == SetupStep.TRACKER) SkipTrackerLink(onSkip = { scope.launch { container.settings.setTrackerSetupSkipped() } })
        }
    }
    Spacer(Modifier.height(12.dp))
    if (step == null) {
        NeoButtonPrimary("Finish", onClick = onFinish, backgroundColor = Orange)
    } else {
        NeoButtonOutline("Skip for now", onClick = onFinish)
    }
}

/**
 * Step 7: is this phone for a child? Then a parent sets a PIN or pattern here, and can ask for
 * uninstall protection (switched on in the last step). Off by default; also in Settings later.
 */
@Composable
private fun ColumnScope.ParentLockStep(label: String, onNext: () -> Unit) {
    val lock by ParentLock.state.collectAsStateWithLifecycle()
    var forChild by rememberSaveable { mutableStateOf(if (lock.on) true else null) } // null = not answered yet
    var guardUninstall by rememberSaveable { mutableStateOf(true) }

    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NeoPill(label)
        Text("Is this phone for a child?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        Text(
            "A Parent lock keeps the limits you set safe. With it on, changing limits or settings, taking extra minutes, " +
                "ending focus early and turning the lock off all need your PIN or pattern. " +
                "It also notes if someone stops ScrollNah or turns off something it needs.",
            style = MaterialTheme.typography.bodyLarge
        )
        OptionCardRow(
            options = listOf("Yes" to "Add a Parent lock", "No" to "It's my own phone"),
            selectedIndex = when (forChild) { true -> 0; false -> 1; null -> -1 },
            onSelect = { i ->
                forChild = i == 0
                if (i == 1 && lock.on) ParentLock.turnOff() // changed their mind
            }
        )
        if (forChild == true) {
            if (!lock.on) {
                NeoCard(contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        SetLockContent(title = "Set the parent lock", onDone = {})
                    }
                }
            } else {
                Text("Parent lock is set.", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text("Also guard against uninstalling", fontWeight = FontWeight.Bold)
                        Text(
                            "Android will ask before ScrollNah can be removed. You'll switch it on in the last step.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    NeoSwitch(checked = guardUninstall, onToggle = { guardUninstall = !guardUninstall }, label = "Guard against uninstalling")
                }
                Text("You can change all of this later in Settings.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    NeoButtonPrimary(
        text = when {
            forChild == true && !lock.on -> "Set the PIN or pattern first"
            forChild == null -> "Choose one to go on"
            else -> "Next"
        },
        enabled = forChild == false || (forChild == true && lock.on),
        onClick = {
            if (lock.on) ParentLock.uninstallProtection = guardUninstall
            onNext()
        }
    )
}

/** Small phones (or big display size): use smaller pictures so the text fits. */
@Composable
private fun isShortScreen() = LocalConfiguration.current.screenHeightDp < 700
