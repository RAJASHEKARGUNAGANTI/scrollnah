@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.unscroll.app.ui.screens

import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material3.LocalContentColor
import com.unscroll.app.ui.theme.ButtonShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import com.unscroll.app.data.Feature
import com.unscroll.app.data.isAppInstalled
import com.unscroll.app.data.SettingsSearch
import androidx.compose.runtime.mutableLongStateOf
import com.unscroll.app.data.AutoSavePlan
import com.unscroll.app.service.AutoSave
import androidx.compose.foundation.layout.RowScope
import com.unscroll.app.ui.components.PicTitle
import com.unscroll.app.ui.components.PicIcon
import com.unscroll.app.ui.components.Pic
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.unscroll.app.data.Backup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.FlowRow
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.appContainer
import com.unscroll.app.data.Growth
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.MoodLevel
import com.unscroll.app.data.PotProgress
import com.unscroll.app.BuildConfig
import com.unscroll.app.data.FeedbackType
import com.unscroll.app.data.REPO_URL
import com.unscroll.app.data.WEBSITE_URL
import com.unscroll.app.data.playListingUrls
import com.unscroll.app.data.websiteFeedbackUrl
import com.unscroll.app.service.Allowances
import com.unscroll.app.service.FeatureWatchService
import com.unscroll.app.service.SoundFx
import com.unscroll.app.ui.components.AddWidgetDialog
import com.unscroll.app.service.FocusRules
import com.unscroll.app.service.SetupChecks
import com.unscroll.app.data.SetupFacts
import com.unscroll.app.data.ParentFingerprint
import com.unscroll.app.ui.components.duration
import com.unscroll.app.ui.components.AppTile
import com.unscroll.app.data.BeastGuard
import com.unscroll.app.data.AskSettings
import com.unscroll.app.data.AskHowLong
import com.unscroll.app.data.IdeaFirst
import com.unscroll.app.data.IdeaKind
import com.unscroll.app.data.PauseSteps
import com.unscroll.app.data.PauseStyle
import com.unscroll.app.data.pauseReasons
import com.unscroll.app.data.ParentLock
import com.unscroll.app.data.Strictness
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.unscroll.app.data.TamperLog
import com.unscroll.app.service.TamperWatch
import com.unscroll.app.ui.components.SetLockDialog
import com.unscroll.app.ui.components.UnlockDialog
import com.unscroll.app.data.SetupStep
import com.unscroll.app.ui.components.ConfirmStepLink
import com.unscroll.app.ui.components.NeoCard
import com.unscroll.app.ui.components.TrackerDisclosureDialog
import com.unscroll.app.ui.mascot.LocalMascot
import com.unscroll.app.ui.mascot.Mascot
import com.unscroll.app.ui.mascot.MascotLook
import com.unscroll.app.ui.theme.CardShape
import com.unscroll.app.ui.theme.contentColorOn
import com.unscroll.app.widget.MascotWidgets
import com.unscroll.app.ui.theme.BorderWidth
import com.unscroll.app.ui.theme.Ink
import com.unscroll.app.ui.theme.Lime
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.ui.theme.PillShape
import kotlinx.coroutines.launch
import com.unscroll.app.ui.components.IdeaIcon
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

/** Everything adjustable in one place: name, mascot, look, permissions, focus/passes, data, about. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onOpenGarden: () -> Unit = {},
    onAddAskApp: () -> Unit = {},
    onPickIdeaApp: (idea: String) -> Unit = {},
    // Search results on other pages (see SettingsSearch.Place).
    onOpenLimits: (reels: Boolean) -> Unit = {},
    onOpenBreaks: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onPreviewPause: () -> Unit = {},
) {
    val context = LocalContext.current
    val container = appContainer()
    val scope = rememberCoroutineScope()

    val userName by container.settings.userName.collectAsStateWithLifecycle("")
    val darkMode by container.settings.darkMode.collectAsStateWithLifecycle(null)
    val timeLeftBubble by container.settings.timeLeftBubble.collectAsStateWithLifecycle(true)
    val reelBadge by container.settings.reelBadge.collectAsStateWithLifecycle(true)
    val sounds by container.settings.sounds.collectAsStateWithLifecycle(true)
    var addingWidget by remember { mutableStateOf(false) }
    var showingCountCheck by remember { mutableStateOf(false) }

    // Search (SettingsSearch): while it's open the sections are hidden and the results show.
    val listState = rememberLazyListState()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var highlighted by remember { mutableStateOf<SettingsSearch.SearchEntry?>(null) } // the result opened, lit up for a moment
    val hiddenResults = remember {
        buildSet {
            if (!FeatureWatchService.available) addAll(listOf(SettingsSearch.ID_REEL_BADGE, SettingsSearch.ID_TRACKER))
            // The Reels & Shorts tab only exists with a Reels/Shorts app on the phone (like Limits).
            if (!FeatureWatchService.available || Feature.entries.none { isAppInstalled(context, it.packageName) }) {
                addAll(listOf(SettingsSearch.ID_REELS_DAY, SettingsSearch.ID_REELS_MINUTES))
            }
            if (!BuildConfig.RATE_ON_PLAY) add(SettingsSearch.ID_RATE)
        }
    }
    fun closeSearch() {
        searching = false
        query = ""
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun openResult(entry: SettingsSearch.SearchEntry) {
        keyboard?.hide()
        focusManager.clearFocus()
        closeSearch()
        when (entry.place) {
            SettingsSearch.Place.SETTINGS -> highlighted = entry
            SettingsSearch.Place.LIMITS -> onOpenLimits(false)
            SettingsSearch.Place.LIMITS_REELS -> onOpenLimits(true)
            SettingsSearch.Place.BREAKS -> onOpenBreaks()
            SettingsSearch.Place.GARDEN -> onOpenGarden()
            SettingsSearch.Place.INBOX -> onOpenInbox()
        }
    }
    // Scroll to the section a result opened (item 0 is the title) and light it up for a moment.
    LaunchedEffect(highlighted) {
        val section = highlighted?.section ?: return@LaunchedEffect
        listState.animateScrollToItem(1 + SettingsSearch.SECTIONS.indexOf(section))
        delay(2_500)
        highlighted = null
    }
    BackHandler(enabled = searching) { closeSearch() }
    val weekReadyNote by container.settings.weekReadyNote.collectAsStateWithLifecycle(true)
    val insteadIdeas by container.settings.insteadIdeas.collectAsStateWithLifecycle(emptyList())
    val insteadApps = rememberIdeaApps(insteadIdeas)
    val mascot = LocalMascot.current
    val pot by container.settings.potProgress.collectAsStateWithLifecycle(PotProgress())
    val gardenPots by container.database.gardenDao().observeAll().collectAsStateWithLifecycle(emptyList())
    val bestStreakEver by container.settings.bestStreakEver.collectAsStateWithLifecycle(0)

    // Permission states are re-read whenever the screen comes back (e.g. from Android Settings).
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val confirmedSteps by container.settings.confirmedSteps.collectAsStateWithLifecycle(emptySet())
    val perms = remember(refresh, confirmedSteps) {
        Perms(
            usage = container.usage.hasUsageAccess(),
            switches = SetupChecks.facts(context, confirmedSteps),
            tracker = FeatureWatchService.isEnabled(context),
            focusOn = FocusRules.focusActive()
        )
    }

    var editingName by remember { mutableStateOf(false) }
    var planning by remember { mutableStateOf<String?>(null) } // "My plan": the reason whose idea is being picked
    var confirmClear by remember { mutableStateOf(false) }
    // Before Android's "Save to" page: how to find Google Drive there (it hides Drive behind its menu).
    var autoSaveHelp by remember { mutableStateOf(false) }

    // Parent lock: its switch, change PIN, uninstall protection and report.
    val lock by ParentLock.state.collectAsStateWithLifecycle()
    val reportEvents by TamperLog.events.collectAsStateWithLifecycle()
    val strictness by container.settings.strictness.collectAsStateWithLifecycle(Strictness.FIRM)
    val guardActive = remember(refresh) { TamperWatch.isGuardActive(context) }
    var settingLock by remember { mutableStateOf(false) }
    var confirmLockOff by remember { mutableStateOf(false) }
    var addingFingerprint by remember { mutableStateOf(false) }

    // "Ask how long": its switch and apps. Loosening it in Beast mode needs the cool-down first.
    val ask by container.settings.askHowLong.collectAsStateWithLifecycle(AskSettings())
    val limitedApps by container.database.trackedAppDao().observeAll().collectAsStateWithLifecycle(emptyList())
    var askGuard by remember { mutableStateOf<BeastGuard.State?>(null) }
    fun loosenAsk(change: suspend () -> Unit) {
        scope.launch {
            val guarded = strictness == Strictness.BEAST && !ParentLock.isOn // Parent lock already asked for the PIN
            val state = BeastGuard.state()
            if (guarded && !state.allowsLoosening) {
                askGuard = state
                return@launch
            }
            change()
            if (guarded) BeastGuard.used() // the next loosening needs a new cool-down
        }
    }
    val fingerprintReady = remember(refresh) { ParentFingerprint.ready(context) }
    // A fingerprint opens Settings, but turning the lock off, changing the PIN, turning off uninstall
    // protection and the fingerprint switch need the PIN or pattern: this asks for it first if needed.
    var afterSecret by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun withSecret(action: () -> Unit) {
        if (ParentLock.unlockedWithSecret) action() else afterSecret = action
    }
    var showingTrackerDisclosure by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }

    // Android's own "save as" and "open" screens: the user picks where the file goes (no permission needed).
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) container.appScope.launch {
            val message = try {
                Backup.write(context, container, uri)
                "Backup saved"
            } catch (e: Exception) {
                (e as? Backup.BackupException)?.message ?: "Couldn't save the backup. Try another place?"
            }
            withContext(Dispatchers.Main) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
        }
    }

    // "Auto-save my backup": the picked file (null = off) and when it was last written.
    var autoSaveName by remember { mutableStateOf(AutoSave.placeName(context)) }
    var autoSaveLast by remember { mutableLongStateOf(AutoSave.lastSavedAt(context)) }
    fun refreshAutoSave() {
        autoSaveName = AutoSave.placeName(context)
        autoSaveLast = AutoSave.lastSavedAt(context)
    }
    LifecycleResumeEffect(Unit) {
        refreshAutoSave() // it saves in the background
        onPauseOrDispose { }
    }
    val pickAutoSave = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) container.appScope.launch {
            val ok = AutoSave.start(context, container, uri)
            withContext(Dispatchers.Main) {
                refreshAutoSave()
                Toast.makeText(
                    context,
                    if (ok) "Auto-save is on" else "Can't save there every day. Try another place, like a Google Drive folder.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // The payment-app row is only there while the tracker is on.
    val hiddenNow = if (perms.tracker) hiddenResults else hiddenResults + SettingsSearch.ID_PAYMENT
    val results = remember(query, hiddenNow) { SettingsSearch.search(query, hiddenNow) }
    CompositionLocalProvider(LocalLitRow provides highlighted?.row) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .imePadding(), // the feedback box and the search results stay above the keyboard
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { ScreenTitle("Settings", onBack) }
                if (!searching) SearchButton(onClick = { searching = true })
            }
        }

        if (searching) {
            item(key = "search") { SearchBox(query, onQuery = { query = it }, onClose = ::closeSearch) }
            when {
                query.isBlank() -> item(key = "search_hint") {
                    Text(
                        "Type what you're looking for, in your own words: \"dark\", \"backup\", \"my kid\", \"stop at night\".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                results.isEmpty() -> item(key = "search_none") {
                    Text("Nothing found for \"${query.trim()}\". Try another word.", style = MaterialTheme.typography.bodyMedium)
                }
                else -> items(results, key = { "result_" + it.id }) { entry -> SearchResultRow(entry) { openResult(entry) } }
            }
        }

        if (!searching) item(key = "you") {
            Section("You", Pic.PERSON, highlight = highlighted?.let { it.section == "you" && it.row == null } == true) {
                SettingRow(
                    title = "Name",
                    detail = userName.ifBlank { "Not set" },
                    action = "Edit",
                    onClick = { editingName = true }
                )
            }
        }

        if (!searching) item(key = "parent_lock") {
            Section("Parent lock", Pic.LOCK, highlight = highlighted?.let { it.section == "parent_lock" && it.row == null } == true) {
                Text(
                    "For a child's phone. With it on, changing limits or settings, taking extra minutes, " +
                        "ending focus early and turning the lock off need a PIN or pattern.",
                    style = MaterialTheme.typography.bodyMedium
                )
                SwitchRow(
                    "Parent lock",
                    if (lock.on) "On. Use the lock button on Home to lock it again." else "Off",
                    lock.on
                ) { if (lock.on) withSecret { confirmLockOff = true } else settingLock = true }
                if (lock.on) {
                    val noun = if (lock.kind == ParentLock.Kind.PIN) "PIN" else "pattern"
                    SettingRow("PIN or pattern", "Uses a $noun", "Change", onClick = { withSecret { settingLock = true } })
                    // Fingerprint unlock (Android 11+ with a fingerprint sensor): see ParentFingerprint.
                    if (lock.fingerprint || fingerprintReady != ParentFingerprint.Ready.NOT_SUPPORTED) {
                        SwitchRow(
                            "Fingerprint",
                            when {
                                lock.fingerprint -> "On. Turning the lock off or changing the $noun still needs the $noun."
                                fingerprintReady == ParentFingerprint.Ready.NO_FINGERPRINT -> "Add your fingerprint in the phone's settings first"
                                else -> "Unlock with a parent's fingerprint"
                            },
                            lock.fingerprint
                        ) {
                            when {
                                lock.fingerprint -> withSecret {
                                    ParentLock.setFingerprint(false)
                                    ParentFingerprint.forget()
                                }
                                fingerprintReady == ParentFingerprint.Ready.NO_FINGERPRINT -> openFingerprintSettings(context)
                                else -> withSecret { addingFingerprint = true }
                            }
                        }
                    }
                    SwitchRow(
                        "Uninstall protection",
                        "Android asks to turn this off before ScrollNah can be removed",
                        ParentLock.uninstallProtection && guardActive
                    ) {
                        if (ParentLock.uninstallProtection && guardActive) withSecret {
                            ParentLock.uninstallProtection = false
                            TamperWatch.removeGuard(context)
                            refresh++
                        } else {
                            ParentLock.uninstallProtection = true
                            context.startActivity(TamperWatch.guardActivationIntent(context))
                        }
                    }
                    SettingRow(
                        "Report",
                        if (reportEvents.isEmpty()) "Nothing unusual so far" else
                            "${reportEvents.size} ${if (reportEvents.size == 1) "thing" else "things"} noted, newest ${TamperLog.whenText(reportEvents.first().at)}",
                        "View",
                        onClick = { showReport = true }
                    )
                    Text(
                        "Android always lets someone stop or remove an app; the report shows when that happens. " +
                            "For a lock nobody can remove, also use Google Family Link.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (!searching) item(key = "mascot") {
            Section("Mascot", Pic.SMILE, highlight = highlighted?.let { it.section == "mascot" && it.row == null } == true) {
                Text("Who keeps you company? Both react to your scrolling the same way.", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MascotTheme.entries.forEach { theme ->
                        MascotChoice(
                            theme = theme,
                            flowers = pot.flowers,
                            budDays = pot.daysTowardNext, // the growing bud, like on Home
                            selected = mascot.theme == theme,
                            onClick = {
                                container.appScope.launch {
                                    container.settings.setMascotTheme(theme)
                                    MascotWidgets.refresh(context) // show the new mascot on the home screen too
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                SwitchRow(
                    "Sounds",
                    "${mascot.theme.mascotName}'s little sounds when you tap it, finish something or get a nudge. Quiet when your phone is on silent.",
                    checked = sounds,
                    onToggle = {
                        scope.launch {
                            container.settings.setSounds(!sounds)
                            if (!sounds) {
                                SoundFx.enabled = true
                                SoundFx.play(context, SoundFx.Sfx.HAPPY) // a little sample
                            }
                        }
                    }
                )
                SettingRow(
                    title = "Home-screen widget",
                    detail = "${mascot.theme.mascotName} on your home screen, in today's mood",
                    action = "Add",
                    onClick = { addingWidget = true }
                )
                RewardsPicker(
                    theme = mascot.theme,
                    best = bestStreakEver,
                    selected = mascot.reward,
                    onPick = { reward ->
                        container.appScope.launch {
                            container.settings.setReward(mascot.theme, reward)
                            MascotWidgets.refresh(context) // the home-screen mascot wears it too
                        }
                    }
                )
                if (mascot.theme == MascotTheme.BLOOMY) {
                    Text("Your pot", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    Text(potDescription(pot), style = MaterialTheme.typography.bodyMedium)
                    SettingRow(
                        title = "Garden",
                        detail = when (gardenPots.size) {
                            0 -> "No full pots yet"
                            1 -> "1 full pot"
                            else -> "${gardenPots.size} full pots"
                        },
                        action = "Open",
                        onClick = onOpenGarden
                    )
                }
            }
        }

        if (!searching) item(key = "look") {
            Section("Look", Pic.SUN, highlight = highlighted?.let { it.section == "look" && it.row == null } == true) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoicePill("Light", selected = darkMode == false) { scope.launch { container.settings.setDarkMode(false) } }
                    ChoicePill("Dark", selected = darkMode == true) { scope.launch { container.settings.setDarkMode(true) } }
                    ChoicePill("Follow phone", selected = darkMode == null) { scope.launch { container.settings.followSystemTheme() } }
                }
            }
        }

        if (!searching) item(key = "reminders") {
            Section("Reminders", Pic.BELL, highlight = highlighted?.let { it.section == "reminders" && it.row == null } == true) {
                SwitchRow(
                    "Show time left",
                    "When you open a limited app, ${LocalMascot.current.theme.mascotName} pops up for a moment: \"18 min of YouTube left today.\"",
                    checked = timeLeftBubble,
                    onToggle = { scope.launch { container.settings.setTimeLeftBubble(!timeLeftBubble) } }
                )
                if (FeatureWatchService.available) {
                    SwitchRow(
                        "Reel count while scrolling",
                        "While Reels or Shorts are open, ${LocalMascot.current.theme.mascotName} shows how many you've scrolled today. " +
                            "Drag it anywhere, or swipe it off the screen to hide it until next time. " +
                            "Needs the Reels, Shorts & website tracker.",
                        checked = reelBadge,
                        onToggle = { scope.launch { container.settings.setReelBadge(!reelBadge) } }
                    )
                }
                SwitchRow(
                    "Week in review on Sundays",
                    "A note on Sunday evening when your week's cards are ready.",
                    checked = weekReadyNote,
                    onToggle = { scope.launch { container.settings.setWeekReadyNote(!weekReadyNote) } }
                )
            }
        }

        // Two switches, one shared list of apps: "Show an idea first" and "Ask how long".
        if (!searching) item(key = "ask") {
            Section("Before an app opens", Pic.HOURGLASS, highlight = highlighted?.let { it.section == "ask" && it.row == null } == true) {
                val name = LocalMascot.current.theme.mascotName
                Text(
                    "A quick page from $name before the apps you choose. Use one, or both. With both on, you still see just one page.",
                    style = MaterialTheme.typography.bodyMedium
                )
                SwitchRow(
                    "Show an idea first",
                    "$name suggests something else to do. You can still open the app after ${IdeaFirst.WAIT_SECONDS} seconds. " +
                        "It stays quiet if you're back within ${IdeaFirst.QUIET_MINUTES} minutes.",
                    ask.ideaFirst
                ) {
                    if (ask.ideaFirst) loosenAsk { container.settings.setIdeaFirstOn(false) }
                    else scope.launch { container.settings.setIdeaFirstOn(true) }
                }
                SwitchRow(
                    "Ask how long",
                    "You pick 5 or 10 minutes. When the time's up, the app closes with no extra minutes. " +
                        "${AskHowLong.PICKS} times in ${AskHowLong.WINDOW_TEXT} for each app, never past its daily limit.",
                    ask.on
                ) {
                    if (ask.on) loosenAsk { container.settings.setAskHowLongOn(false) }
                    else scope.launch { container.settings.setAskHowLongOn(true) }
                }
                if (ask.on || ask.ideaFirst) {
                    Text("For these apps", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    ask.apps.forEach { pkg ->
                        val label = remember(pkg) { appLabel(context, pkg) }
                        val limit = limitedApps.find { it.packageName == pkg && it.enabled }?.limitOn()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            AppTile(pkg, label, size = 36.dp)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(label, fontWeight = FontWeight.Bold)
                                Text(
                                    if (limit != null) "Daily limit ${duration(limit)} too" else "No daily limit",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            ActionPill("Remove", { loosenAsk { container.settings.removeAskApp(pkg) } }, spoken = "Remove $label")
                        }
                    }
                    SettingRow(
                        "Add an app",
                        if (ask.apps.isEmpty()) "None yet. One to three works best." else "The ones you open without thinking",
                        "Add",
                        onClick = onAddAskApp
                    )
                }
            }
        }

        // How the Pause screen looks. Classic is the default; step by step is a choice (PauseSteps).
        if (!searching) item(key = "pause") {
            Section("Pause screen", Pic.PAUSE, highlight = highlighted?.let { it.section == "pause" && it.row == null } == true) {
                val pauseStyle by container.settings.pauseStyle.collectAsStateWithLifecycle(PauseStyle.CLASSIC)
                val plan by container.settings.pausePlan.collectAsStateWithLifecycle(emptyMap())
                StyleChoice("Classic", "Everything on one page", pauseStyle == PauseStyle.CLASSIC) {
                    scope.launch { container.settings.setPauseStyle(PauseStyle.CLASSIC) }
                }
                StyleChoice(
                    "Step by step", "One question at a time: breathe, say why, get one idea", pauseStyle == PauseStyle.STEPS
                ) { scope.launch { container.settings.setPauseStyle(PauseStyle.STEPS) } }
                SettingRow("Try it", "A preview. Nothing is saved.", "See it", onClick = onPreviewPause)
                if (pauseStyle == PauseStyle.STEPS && insteadIdeas.isNotEmpty()) {
                    Text("My plan", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    Text(
                        "Optional: choose the idea you want for each reason.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    pauseReasons.forEach { reason ->
                        SettingRow(
                            PauseSteps.planTitle(reason),
                            PauseSteps.planned(reason, plan, insteadIdeas) ?: "Surprise me",
                            "Change",
                            onClick = { planning = reason },
                            pic = reasonPic(reason)
                        )
                    }
                }
            }
        }

        if (!searching) item(key = "instead") {
            Section("Do this instead", Pic.BULB, highlight = highlighted?.let { it.section == "instead" && it.row == null } == true) {
                InsteadIdeasEditor(
                    mascotName = LocalMascot.current.theme.mascotName,
                    ideas = insteadIdeas,
                    apps = insteadApps,
                    onChange = { scope.launch { container.settings.setInsteadIdeas(it) } },
                    onPickApp = onPickIdeaApp
                )
            }
        }

        if (!searching) item(key = "permissions") {
            Section("Permissions", Pic.SHIELD, highlight = highlighted?.let { it.section == "permissions" && it.row == null } == true) {
                PermissionRow(Pic.CHART, "Usage access", "Counts your minutes", perms.usage) {
                    SetupChecks.openUsageAccess(context)
                }
                PermissionRow(Pic.BELL, "Notifications", "For reminders", perms.switches.notifications) {
                    SetupChecks.openStep(context, SetupStep.NOTIFICATIONS)
                }
                val overlay = perms.switches.overlay
                if (overlay == null) {
                    // Android Go: the switch doesn't exist, so there's nothing to allow.
                    PermissionRow(Pic.LAYERS, "Display over other apps", "Not on this phone. The pause screen comes as a notification.", granted = false, onAllow = null)
                } else {
                    PermissionRow(Pic.LAYERS, "Display over other apps", "To show the pause screen", overlay) {
                        SetupChecks.openStep(context, SetupStep.OVERLAY)
                    }
                }
                // Only the switches this phone has (see SetupChecks.facts).
                perms.switches.battery?.let { on ->
                    PermissionRow(Pic.BATTERY, "Run in background", "Keeps reminders on time", on) {
                        SetupChecks.openStep(context, SetupStep.BATTERY)
                    }
                }
                // Autostart / never sleeping: only on brands that stop apps nobody opened (see Autostart).
                perms.switches.autostart?.let { on ->
                    PermissionRow(Pic.BATTERY, "Start by itself", "So the phone doesn't stop ScrollNah", on) {
                        SetupChecks.openStep(context, SetupStep.AUTOSTART)
                    }
                    if (!on && SetupChecks.needsConfirming(context, SetupStep.AUTOSTART)) {
                        ConfirmStepLink(onConfirm = { scope.launch { container.settings.setStepConfirmed(SetupStep.AUTOSTART) } })
                    }
                }
                perms.switches.popups?.let { on ->
                    PermissionRow(Pic.WINDOW, "Pop-ups in the background", "So the pause screen can open", on) {
                        SetupChecks.openStep(context, SetupStep.POPUPS)
                    }
                    if (!on && SetupChecks.needsConfirming(context, SetupStep.POPUPS)) {
                        ConfirmStepLink(onConfirm = { scope.launch { container.settings.setStepConfirmed(SetupStep.POPUPS) } })
                    }
                }
                if (FeatureWatchService.available) {
                    PermissionRow(Pic.PLAY, "Reels, Shorts & website tracker", "Optional, for Reels, Shorts & websites", perms.tracker) {
                        // Turning it on: say what it reads first (Google Play's prominent disclosure).
                        if (perms.tracker) FeatureWatchService.openAccessibilitySettings(context) else showingTrackerDisclosure = true
                    }
                }
                if (perms.tracker) {
                    // UPI/bank apps (e.g. BHIM) often block apps that use Accessibility.
                    SettingRow(
                        pic = Pic.INFO,
                        title = "Payment app not opening?",
                        detail = "UPI and bank apps like BHIM may block apps that use Accessibility. Turn the tracker off while you pay.",
                        action = "Open",
                        onClick = { FeatureWatchService.openAccessibilitySettings(context) }
                    )
                }
                SettingRow(pic = Pic.TOOLS, title = "App info", detail = "Extra settings on some phones", action = "Open", onClick = { SetupChecks.openAppInfo(context) })
            }
        }

        if (!searching) item(key = "focus") {
            Section("Focus & passes", Pic.TARGET, highlight = highlighted?.let { it.section == "focus" && it.row == null } == true) {
                // The full-screen timer when focus starts from Home (Home asks until a choice is remembered).
                var timerChoice by remember { mutableStateOf(FocusRules.timerChoice) }
                Column {
                    Text("Full-screen focus timer", fontWeight = FontWeight.Bold)
                    Text(
                        "A big countdown with ${LocalMascot.current.theme.mascotName} while you focus. The screen stays on and dims after a minute.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        FocusRules.TimerChoice.ASK to "Ask me",
                        FocusRules.TimerChoice.ALWAYS to "Always",
                        FocusRules.TimerChoice.NEVER to "Never"
                    ).forEach { (choice, label) ->
                        ChoicePill(label, selected = timerChoice == choice) {
                            FocusRules.timerChoice = choice
                            timerChoice = choice
                        }
                    }
                }
                // Beast mode: focus can't end early (same as Home and the Quick Settings tile).
                if (perms.focusOn && strictness != Strictness.BEAST) {
                    SettingRow("Focus mode is on", "End it now", "End", onClick = {
                        FocusRules.endFocus()
                        refresh++
                    })
                }
                SettingRow("Leftover +5 passes", "Make ${LocalMascot.current.theme.mascotName} step in again right away", "Clear", onClick = {
                    Allowances.clear()
                    Toast.makeText(context, "Passes cleared", Toast.LENGTH_SHORT).show()
                })
            }
        }

        if (!searching) item(key = "data") {
            Section("Data", Pic.ARCHIVE, highlight = highlighted?.let { it.section == "data" && it.row == null } == true) {
                SettingRow(
                    "Save a backup",
                    "Limits, history, streaks, garden and settings, in one file you choose. Nothing is uploaded.",
                    "Save",
                    onClick = { saveBackup.launch(Backup.fileName()) }
                )
                SwitchRow(
                    "Auto-save my backup",
                    if (autoSaveName == null) "Once a day, to a file you pick once, for example in Google Drive. ScrollNah itself sends nothing."
                    else "Every day, and soon after you change your limits." +
                        (AutoSavePlan.lastSavedText(autoSaveLast, System.currentTimeMillis())?.let { " Last saved $it." } ?: ""),
                    checked = autoSaveName != null,
                    onToggle = {
                        if (autoSaveName != null) {
                            AutoSave.stop(context)
                            refreshAutoSave()
                        } else {
                            autoSaveHelp = true
                        }
                    }
                )
                autoSaveName?.let { name ->
                    SettingRow("Auto-save place", name, "Change", onClick = { autoSaveHelp = true })
                }
                RestoreBackupAction { start ->
                    SettingRow(
                        "Restore a backup",
                        "From a ScrollNah backup file, for example on a new phone.",
                        "Open",
                        onClick = start
                    )
                }
                // Android's own Google backup (see res/xml/data_extraction_rules.xml): nothing to switch here.
                Column {
                    Text("Google backup", fontWeight = FontWeight.Bold)
                    Text(
                        "If Google backup is on for this phone, Android also keeps your limits, history and garden in your Google account, about once a day. After a reset, restore the phone from that backup and they come back.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                SettingRow(
                    "Clear history",
                    "Stats, streaks and Pause answers. Your limits stay.",
                    "Clear",
                    onClick = { confirmClear = true }
                )
            }
        }

        if (!searching) item(key = "feedback") {
            Section("Feedback", Pic.CHAT, highlight = highlighted?.let { it.section == "feedback" && it.row == null } == true) {
                // Each row opens the website's form with the app details filled in (no account needed).
                Text("Ideas, bugs or questions? Tell me on the ScrollNah website. No account needed.", style = MaterialTheme.typography.bodyMedium)
                FeedbackType.entries.forEach { type ->
                    SettingRow(type.title, type.detail, "Open", onClick = {
                        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
                        val device = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
                        openLink(context, websiteFeedbackUrl(type, version, android.os.Build.VERSION.RELEASE, device, BuildConfig.FLAVOR))
                    })
                }
                Text(
                    "Opens the website in your browser. Your app version, Android version and phone model are filled in " +
                        "to help with bugs; you can change or remove them before sending.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (BuildConfig.RATE_ON_PLAY) {
                    SettingRow(
                        "Rate ScrollNah",
                        "On Google Play. A short review helps other people find it.",
                        "Rate",
                        onClick = { openPlayListing(context) }
                    )
                }
            }
        }

        if (!searching) item(key = "about") {
            Section("About", Pic.INFO, highlight = highlighted?.let { it.section == "about" && it.row == null } == true) {
                val version = remember {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
                }
                // Tapping the version 5 times opens the hidden "Count check" (for bug reports).
                var versionTaps by remember { mutableStateOf(0) }
                Text(
                    "ScrollNah $version",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClickLabel = null, role = null) {
                        versionTaps++
                        if (versionTaps >= 5) { versionTaps = 0; showingCountCheck = true }
                    }
                )
                Text(
                    "Everything stays on your phone. ScrollNah has no account and sends nothing anywhere.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (BuildConfig.WEBSITE_LINK) {
                    SettingRow(
                        "Website",
                        "Features, what's coming next, and a way to say thanks",
                        "Visit",
                        onClick = { openLink(context, WEBSITE_URL) }
                    )
                }
                SettingRow(
                    "Source code",
                    "ScrollNah is open on GitHub",
                    "View",
                    onClick = { openLink(context, REPO_URL) }
                )
            }
        }
    }
    }

    if (editingName) {
        var text by remember { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            containerColor = Neo.colors.surface,
            title = { Text("What should ${LocalMascot.current.theme.mascotName} call you?", style = MaterialTheme.typography.headlineSmall) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.take(20) }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { container.settings.setUserName(text) }
                    editingName = false
                }) { Text("Save", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
            },
            dismissButton = { TextButton(onClick = { editingName = false }) { Text("Cancel", color = Neo.colors.content) } }
        )
    }

    if (addingWidget) {
        AddWidgetDialog(onDismiss = { addingWidget = false })
    }

    if (showingCountCheck) {
        CountCheckDialog(onDismiss = { showingCountCheck = false })
    }

    if (showingTrackerDisclosure) {
        TrackerDisclosureDialog(
            onAgree = {
                showingTrackerDisclosure = false
                FeatureWatchService.openAccessibilitySettings(context)
            },
            onDismiss = { showingTrackerDisclosure = false }
        )
    }

    if (settingLock) {
        SetLockDialog(
            title = if (lock.on) "Change the parent lock" else "Set the parent lock",
            onDone = {
                settingLock = false
                TamperWatch.checkSwitches(context) // start the report from how things are now
                Toast.makeText(context, "Parent lock is on", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { settingLock = false }
        )
    }

    if (confirmLockOff) {
        AlertDialog(
            onDismissRequest = { confirmLockOff = false },
            containerColor = Neo.colors.surface,
            title = { Text("Turn off Parent lock?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Limits and settings won't need the PIN any more. Uninstall protection turns off and the report is cleared.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLockOff = false
                    TamperWatch.removeGuard(context)
                    TamperLog.clear()
                    ParentLock.turnOff()
                    ParentFingerprint.forget()
                    refresh++
                }) { Text("Turn off", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
            },
            dismissButton = { TextButton(onClick = { confirmLockOff = false }) { Text("Cancel", color = Neo.colors.content) } }
        )
    }

    askGuard?.let { state ->
        BeastGuardDialog(
            state = state,
            onStart = {
                BeastGuard.startCooldown()
                askGuard = null
            },
            onKeepStrict = { askGuard = null },
            onClose = { askGuard = null },
            why = "This lets an app open without asking"
        )
    }

    afterSecret?.let { action ->
        UnlockDialog(
            subtitle = "This needs the parent PIN or pattern. A fingerprint isn't enough for it.",
            secretOnly = true,
            onUnlocked = {
                afterSecret = null
                action()
            },
            onDismiss = { afterSecret = null }
        )
    }

    if (addingFingerprint) {
        AlertDialog(
            onDismissRequest = { addingFingerprint = false },
            containerColor = Neo.colors.surface,
            title = { Text("Unlock with a fingerprint?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Any fingerprint saved on this phone will open Parent lock, including your child's. " +
                        "Turn this on only if every fingerprint in this phone's settings is yours.\n\n" +
                        "If a fingerprint is added or removed later (even yours), fingerprint unlock turns off by itself " +
                        "and the report shows it. Turning Parent lock off, changing the PIN or pattern and turning off " +
                        "uninstall protection still need the PIN or pattern."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    addingFingerprint = false
                    turnOnFingerprint(context)
                }) { Text("They're all mine", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
            },
            dismissButton = { TextButton(onClick = { addingFingerprint = false }) { Text("Cancel", color = Neo.colors.content) } }
        )
    }

    if (showReport) {
        LaunchedEffect(Unit) { TamperLog.markSeen() }
        AlertDialog(
            onDismissRequest = { showReport = false },
            containerColor = Neo.colors.surface,
            title = { Text("Parent lock report", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (reportEvents.isEmpty()) {
                        Text("Nothing unusual so far. If ScrollNah is stopped, a switch it needs is turned off, the clock is moved or the PIN is guessed wrong, it shows up here.")
                    }
                    reportEvents.forEach { e ->
                        Column {
                            Text(TamperLog.whenText(e.at), fontWeight = FontWeight.Bold)
                            Text(TamperLog.describe(e), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReport = false }) { Text("Close", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
            },
            dismissButton = if (reportEvents.isEmpty()) null else {
                { TextButton(onClick = { TamperLog.clear() }) { Text("Clear", color = Neo.colors.content) } }
            }
        )
    }

    if (autoSaveHelp) {
        AlertDialog(
            onDismissRequest = { autoSaveHelp = false },
            containerColor = Neo.colors.surface,
            title = { Text("Pick a place for your backup", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Android's \"Save to\" page opens next. To keep your backup in Google Drive, tap the menu (three lines, top left), pick Drive, open a folder and tap Save. " +
                        "A folder on the phone works too, but a phone reset wipes it."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    autoSaveHelp = false
                    pickAutoSave.launch(AutoSave.FILE_NAME)
                }) { Text("Choose a place", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
            },
            dismissButton = { TextButton(onClick = { autoSaveHelp = false }) { Text("Not now", color = Neo.colors.content) } }
        )
    }

    planning?.let { reason ->
        PlanDialog(
            reason = reason,
            ideas = insteadIdeas,
            onPick = { idea ->
                scope.launch { container.settings.setPlannedIdea(reason, idea) }
                planning = null
            },
            onDismiss = { planning = null }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = Neo.colors.surface,
            title = { Text("Clear your history?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    if (FeatureWatchService.available) {
                        "This deletes saved streak days, Reels/Shorts and website minutes, Pause screen answers and break reminder history. Your apps, limits and garden stay."
                    } else {
                        "This deletes saved streak days, Pause screen answers and break reminder history. Your apps, limits and garden stay."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    container.appScope.launch {
                        container.database.dailySummaryDao().deleteAll()
                        container.database.featureDao().deleteAllUsage()
                        container.database.pauseLogDao().deleteAll()
                        container.database.breakLogDao().deleteAll()
                        container.database.dayStatsDao().deleteAllApps()
                        container.database.dayStatsDao().deleteAllHours()
                        container.settings.setCelebratedStreak(0)
                    }
                    Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Clear", fontWeight = FontWeight.Bold, color = Neo.colors.content) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = Neo.colors.content) } }
        )
    }
}

/**
 * A theme card: the mascot preview, its name, lime when picked. [detail] replaces the
 * "Picked / Tap to pick" line (setup uses it to say what each mascot does).
 */
@Composable
internal fun MascotChoice(
    theme: MascotTheme,
    flowers: Int,
    selected: Boolean,
    onClick: () -> Unit,
    budDays: Int = 0,
    modifier: Modifier = Modifier,
    mascotSize: Dp = 84.dp,
    detail: String? = null
) {
    val background = if (selected) Lime else Neo.colors.surface
    Column(
        modifier
            .clip(CardShape)
            .background(background, CardShape)
            .border(BorderWidth, Neo.colors.outline, CardShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // The current mascot shows what it wears; the other one is shown plain.
        val look = LocalMascot.current.let { if (it.theme == theme) it.copy(flowers = flowers, budDays = budDays) else MascotLook(theme, flowers, budDays) }
        Mascot(mood = MoodLevel.HAPPY, look = look, size = mascotSize, animated = selected)
        Text(theme.mascotName, fontWeight = FontWeight.Bold, color = contentColorOn(background), modifier = Modifier.padding(top = 6.dp))
        Text(
            detail ?: if (selected) "Picked" else "Tap to pick",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = contentColorOn(background)
        )
    }
}

/** "2 flowers. 3 more good days for the next one." */
private fun potDescription(pot: PotProgress): String {
    val flowers = when (pot.flowers) {
        0 -> "A little sprout."
        1 -> "1 flower."
        Growth.MAX_FLOWERS -> return "Full pot! It's in your garden now, and a new seed is starting."
        else -> "${pot.flowers} flowers."
    }
    val left = Growth.DAYS_PER_FLOWER - pot.daysTowardNext
    val next = if (left == 1) "1 more good day" else "$left more good days"
    return "$flowers $next under your limits for the next flower. A day over shrinks the bud; two in a week cost a flower."
}

/** Opens a web link in the browser. */
private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        Toast.makeText(context, "No browser found to open the page", Toast.LENGTH_SHORT).show()
    }
}

/** Opens ScrollNah's page in the Play Store app, or in the browser when there's no Play Store. */
private fun openPlayListing(context: Context) {
    val (market, web) = playListingUrls(context.packageName)
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(market)).setPackage("com.android.vending"))
    } catch (e: Exception) {
        openLink(context, web)
    }
}

/** Snapshot of permission switches, re-read each time the screen resumes. */
private data class Perms(
    val usage: Boolean,
    val switches: SetupFacts, // null inside = this phone doesn't have that switch
    val tracker: Boolean,
    val focusOn: Boolean
)

@Composable
private fun Section(title: String, pic: Pic, highlight: Boolean = false, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PicTitle(title, pic)
        // Lime for a moment when a search result opened it.
        NeoCard(contentPadding = PaddingValues(14.dp), backgroundColor = if (highlight) Lime else Neo.colors.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        }
    }
}

/** One look of the Pause screen: lime with a filled dot when it's the chosen one. */
@Composable
private fun StyleChoice(title: String, detail: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Lime else Neo.colors.surface, shape)
            .border(BorderWidth, Neo.colors.outline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val color = if (selected) Ink else Neo.colors.content
        Box(
            Modifier
                .padding(end = 12.dp)
                .size(20.dp)
                .border(BorderWidth, color, CircleShape)
                .padding(5.dp)
                .background(if (selected) color else Color.Transparent, CircleShape)
        )
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = color)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = color)
        }
    }
}

/** "My plan": which idea the step-by-step Pause screen gives for [reason]. */
@Composable
private fun PlanDialog(reason: String, ideas: List<String>, onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neo.colors.surface,
        title = { Text("${PauseSteps.planTitle(reason)}...", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (listOf<String?>(null) + ideas.distinct()).forEach { idea ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onPick(idea) }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (idea == null) PicIcon(Pic.REPEAT, size = 24.dp) else IdeaIcon(IdeaKind.of(idea), size = 24.dp)
                        Text(idea ?: "Surprise me", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Neo.colors.content) }
        }
    )
}

/** A title, a short explanation and a switch. */
@Composable
private fun SwitchRow(title: String, detail: String, checked: Boolean, onToggle: () -> Unit) = LitRow(title) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
        NeoSwitch(checked = checked, onToggle = onToggle, label = title)
    }
}

@Composable
private fun SettingRow(title: String, detail: String, action: String, onClick: () -> Unit, pic: Pic? = null) = LitRow(title) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (pic != null) RowPic(pic)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
        ActionPill(action, onClick, spoken = "$action $title") // e.g. "Edit Name"
    }
}

@Composable
private fun PermissionRow(pic: Pic, title: String, detail: String, granted: Boolean, onAllow: (() -> Unit)?) = LitRow(title) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RowPic(pic)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
        if (granted) {
            Text("On", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp))
        } else if (onAllow != null) { // null: this phone can't turn it on
            ActionPill("Allow", onAllow, spoken = "Allow $title")
        }
    }
}

/** The little picture at the start of a row, level with its title (e.g. a bell for "Notifications"). */
@Composable
private fun RowScope.RowPic(pic: Pic) {
    PicIcon(pic, Modifier.align(Alignment.Top).padding(top = 1.dp, end = 12.dp))
}

@Composable
private fun ActionPill(text: String, onClick: () -> Unit, spoken: String = text) {
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .clip(PillShape)
            .background(Lime, PillShape)
            .border(BorderWidth, Neo.colors.outline, PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** Lime pill. [isChoice] = one of a pick-one set (TalkBack says "selected"); false = a plain button. */
@Composable
internal fun ChoicePill(text: String, selected: Boolean, isChoice: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .clip(PillShape)
            .background(if (selected) Lime else Neo.colors.surface, PillShape)
            .border(BorderWidth, Neo.colors.outline, PillShape)
            .then(
                if (isChoice) Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                else Modifier.clickable(role = Role.Button, onClick = onClick)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontWeight = FontWeight.Bold, color = if (selected) Ink else Neo.colors.content)
    }
}

/** Makes the fingerprint key and asks for a fingerprint once, so it's only on if it really works. */
private fun turnOnFingerprint(context: Context) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return
    try {
        ParentFingerprint.createKey()
    } catch (e: Exception) {
        Toast.makeText(context, "Fingerprint unlock doesn't work on this phone.", Toast.LENGTH_LONG).show()
        return
    }
    ParentFingerprint.ask(context, "Fingerprint unlock", "Touch the sensor to turn it on", "Cancel") { result ->
        if (result == ParentFingerprint.Result.Right) {
            ParentLock.setFingerprint(true)
            Toast.makeText(context, "Fingerprint unlock is on", Toast.LENGTH_SHORT).show()
        } else {
            ParentFingerprint.forget()
            (result as? ParentFingerprint.Result.Problem)?.let { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
        }
    }
}

/** Android's "add a fingerprint" screen (or its security settings where that isn't available). */
private fun openFingerprintSettings(context: Context) {
    val enroll = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        Intent(android.provider.Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
            android.provider.Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
            android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
        )
    } else Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
    try {
        context.startActivity(enroll)
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS))
        } catch (e2: Exception) {
            Toast.makeText(context, "Open the phone's settings to add a fingerprint.", Toast.LENGTH_LONG).show()
        }
    }
}

/** The name an app shows on the phone, or its package name if it's not installed any more. */
private fun appLabel(context: Context, packageName: String): String = try {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
} catch (e: Exception) {
    packageName
}

/** The round search button next to the title (as big as the back button). */
@Composable
private fun SearchButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(ButtonShape)
            .background(Neo.colors.surface, ButtonShape)
            .border(BorderWidth, Neo.colors.outline, ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Search settings" },
        contentAlignment = Alignment.Center
    ) { PicIcon(Pic.SEARCH, size = 22.dp) }
}

/** The search field: opens with the keyboard up; "Close" leaves search. */
@Composable
private fun SearchBox(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = query,
        onValueChange = { onQuery(it.take(60)) },
        placeholder = { Text("Search settings") },
        leadingIcon = { PicIcon(Pic.SEARCH, size = 20.dp) },
        trailingIcon = {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(ButtonShape)
                    .clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = "Close search" },
                contentAlignment = Alignment.Center
            ) { PicIcon(Pic.CLOSE, size = 20.dp) }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Neo.colors.surface,
            unfocusedContainerColor = Neo.colors.surface,
            focusedBorderColor = Neo.colors.outline,
            unfocusedBorderColor = Neo.colors.outline
        )
    )
}

/** One search result: the setting's name and where it is. */
@Composable
private fun SearchResultRow(entry: SettingsSearch.SearchEntry, onClick: () -> Unit) {
    NeoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(entry.title, fontWeight = FontWeight.Bold)
        Text(entry.where, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The title of the row a search result opened (lit up for a moment), see [LitRow]. */
private val LocalLitRow = compositionLocalOf<String?> { null }

/**
 * A row that turns lime for a moment when a search result opened it. The lime is drawn a bit
 * around the row without moving anything; text on it is ink (design rule).
 */
@Composable
private fun LitRow(title: String, content: @Composable () -> Unit) {
    if (LocalLitRow.current != title) return content()
    Box(
        Modifier.drawBehind {
            val pad = 6.dp.toPx()
            drawRoundRect(
                Lime,
                topLeft = Offset(-pad, -pad),
                size = Size(size.width + 2 * pad, size.height + 2 * pad),
                cornerRadius = CornerRadius(12.dp.toPx())
            )
        }
    ) { CompositionLocalProvider(LocalContentColor provides Ink) { content() } }
}
