package com.unscroll.app.ui.navigation

import com.unscroll.app.data.HomeNumbers
import com.unscroll.app.MainActivity
import com.unscroll.app.ui.screens.WeekReviewScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.appContainer
import com.unscroll.app.data.AskSettings
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.unscroll.app.ui.components.ParentLockGate
import com.unscroll.app.ui.screens.AddAppScreen
import com.unscroll.app.ui.screens.IdeaAppScreen
import com.unscroll.app.ui.screens.BreakRemindersScreen
import com.unscroll.app.ui.screens.GardenScreen
import com.unscroll.app.ui.screens.InboxScreen
import com.unscroll.app.ui.screens.HomeScreen
import com.unscroll.app.ui.screens.LimitsScreen
import com.unscroll.app.ui.screens.PauseRoute
import com.unscroll.app.ui.screens.SettingsScreen
import com.unscroll.app.ui.screens.WeeklyReportScreen

@Composable
fun UnscrollApp(openRequest: String? = null, onOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // Pages that aren't tabs highlight the tab they were opened from.
    val currentDestination = when (currentRoute) {
        ADD_APP_ROUTE, BREAKS_ROUTE, PAUSE_PREVIEW_ROUTE -> Destination.LIMITS
        WEEK_REVIEW_ROUTE -> Destination.STATS
        GARDEN_ROUTE, ASK_ADD_APP_ROUTE, IDEA_APP_ROUTE -> Destination.SETTINGS
        else -> Destination.entries.find { it.route == currentRoute } ?: Destination.HOME
    }

    // While Limits has unsaved changes, switching tabs asks first (the prompt lives in LimitsScreen).
    var limitsUnsaved by remember { mutableStateOf(false) }
    var pendingLeave by remember { mutableStateOf<(() -> Unit)?>(null) }
    // Home's "Count your Reels & Shorts" card opens Limits on its Reels & Shorts tab.
    var limitsOpenReels by remember { mutableStateOf(false) }
    // Tapping a streak anywhere opens the week in review on the "My streak" card.
    var reviewOpenStreak by remember { mutableStateOf(false) }
    fun openStreakCard() {
        reviewOpenStreak = true
        navController.navigate(WEEK_REVIEW_ROUTE) { launchSingleTop = true }
    }

    /**
     * Opens a tab the way the tab bar does: one copy of each tab, its scroll position kept.
     * Home's buttons use it too: Limits pushed on top of Home the plain way came straight back
     * when the Home tab was tapped (its saved state was restored on top of Home).
     */
    fun openTab(destination: Destination) {
        navController.navigate(destination.route) {
            popUpTo(Destination.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            // The Pause preview and the week-in-review cards are full screen.
            if (currentRoute != PAUSE_PREVIEW_ROUTE && currentRoute != WEEK_REVIEW_ROUTE) {
                UnscrollBottomNav(current = currentDestination) { destination ->
                    val go = {
                        pendingLeave = null
                        openTab(destination)
                    }
                    if (currentRoute == Destination.LIMITS.route && limitsUnsaved && destination != Destination.LIMITS) {
                        pendingLeave = go
                    } else {
                        go()
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.HOME.route,
            // consumeWindowInsets: screens that pad for the system bars themselves (Pause)
            // don't add the same space twice.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Destination.HOME.route) {
                ReadableWidth {
                    HomeScreen(
                        onEditLimits = { openTab(Destination.LIMITS) },
                        onOpenGarden = { navController.navigate(GARDEN_ROUTE) },
                        onCountReels = {
                            limitsOpenReels = true
                            openTab(Destination.LIMITS)
                        },
                        onOpenInbox = { navController.navigate(INBOX_ROUTE) },
                        onOpenStreak = { openStreakCard() }
                    )
                }
            }
            // Parent lock: Limits, Settings and the pages opened from them need the PIN first.
            composable(Destination.LIMITS.route) {
                ReadableWidth { ParentLockGate {
                    LimitsScreen(
                        onBack = { navController.popBackStack() },
                        onAddApp = { navController.navigate(ADD_APP_ROUTE) },
                        onOpenBreaks = { navController.navigate(BREAKS_ROUTE) },
                        onPreviewPause = { navController.navigate(PAUSE_PREVIEW_ROUTE) },
                        onSaved = { navController.popBackStack() },
                        onUnsavedChanges = { limitsUnsaved = it },
                        pendingLeave = pendingLeave,
                        onLeaveCancelled = { pendingLeave = null },
                        openReels = limitsOpenReels,
                        onReelsOpened = { limitsOpenReels = false }
                    )
                } }
            }
            composable(Destination.SETTINGS.route) {
                ReadableWidth { ParentLockGate {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenGarden = { navController.navigate(GARDEN_ROUTE) },
                        onAddAskApp = { navController.navigate(ASK_ADD_APP_ROUTE) },
                        onPickIdeaApp = { idea -> navController.navigate(ideaAppRoute(idea)) },
                        onOpenLimits = { reels ->
                            limitsOpenReels = reels
                            openTab(Destination.LIMITS)
                        },
                        onOpenBreaks = { navController.navigate(BREAKS_ROUTE) },
                        onOpenInbox = { navController.navigate(INBOX_ROUTE) },
                        onPreviewPause = { navController.navigate(PAUSE_PREVIEW_ROUTE) }
                    )
                } }
            }
            composable(ASK_ADD_APP_ROUTE) {
                ReadableWidth { ParentLockGate {
                    val container = appContainer()
                    val ask by container.settings.askHowLong.collectAsStateWithLifecycle(AskSettings())
                    AddAppScreen(
                        onBack = { navController.popBackStack() },
                        title = "Before an app opens",
                        hide = ask.apps.toSet(),
                        onPick = { app -> container.appScope.launch { container.settings.addAskApp(app.packageName) } }
                    )
                } }
            }
            composable(
                IDEA_APP_ROUTE,
                arguments = listOf(navArgument("idea") { type = NavType.StringType; defaultValue = "" })
            ) { entry ->
                ReadableWidth { ParentLockGate {
                    IdeaAppScreen(
                        idea = entry.arguments?.getString("idea").orEmpty(),
                        onBack = { navController.popBackStack() }
                    )
                } }
            }
            composable(INBOX_ROUTE) {
                ReadableWidth {
                    InboxScreen(onBack = { navController.popBackStack() })
                }
            }
            composable(GARDEN_ROUTE) {
                ReadableWidth {
                    GardenScreen(onBack = { navController.popBackStack() })
                }
            }
            composable(BREAKS_ROUTE) {
                ReadableWidth { ParentLockGate {
                    BreakRemindersScreen(onBack = { navController.popBackStack() })
                } }
            }
            composable(ADD_APP_ROUTE) {
                ReadableWidth { ParentLockGate {
                    AddAppScreen(onBack = { navController.popBackStack() })
                } }
            }
            composable(Destination.STATS.route) {
                ReadableWidth {
                    WeeklyReportScreen(
                        onBack = { navController.popBackStack() },
                        onOpenReview = { navController.navigate(WEEK_REVIEW_ROUTE) },
                        onOpenStreak = { openStreakCard() }
                    )
                }
            }
            composable(WEEK_REVIEW_ROUTE) {
                WeekReviewScreen(
                    onClose = { navController.popBackStack() },
                    openStreak = reviewOpenStreak,
                    onStreakShown = { reviewOpenStreak = false }
                )
            }
            composable(PAUSE_PREVIEW_ROUTE) {
                PauseRoute(
                    onDone = { navController.popBackStack() }, // back to Limits or Settings
                    onGoToLimits = { navController.popBackStack() }
                )
            }
        }
    }

    // A notification asked for a screen (the Sunday "week in review is ready" note).
    // The opening screen waits for Home's numbers (MainActivity). If ScrollNah comes back on
    // another screen (e.g. after Android closed it in the background), there's nothing to wait for.
    LaunchedEffect(currentRoute) {
        if (currentRoute != null && currentRoute != Destination.HOME.route) HomeNumbers.homeReady.value = true
    }

    LaunchedEffect(openRequest) {
        if (openRequest == MainActivity.OPEN_WEEK_REVIEW) {
            // Stats first, so Back from the cards lands on Stats.
            navController.navigate(Destination.STATS.route) {
                popUpTo(Destination.HOME.route) { saveState = true }
                launchSingleTop = true
            }
            navController.navigate(WEEK_REVIEW_ROUTE) { launchSingleTop = true }
        }
        // The widget's streak line and the evening streak note open the "My streak" card.
        if (openRequest == MainActivity.OPEN_STREAK) openStreakCard()
        if (openRequest != null) onOpened()
    }
}

/**
 * On wide screens (a sideways phone, a tablet) content stays a comfortable reading
 * width in the middle instead of stretching edge to edge. On a normal phone it fills the width.
 */
@Composable
private fun ReadableWidth(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
        ) { content() }
    }
}
