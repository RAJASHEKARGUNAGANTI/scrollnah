package com.unscroll.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.unscroll.app.data.HomeNumbers
import com.unscroll.app.service.BlockerService
import com.unscroll.app.service.SetupReturn
import com.unscroll.app.service.TamperWatch
import com.unscroll.app.ui.navigation.UnscrollApp
import com.unscroll.app.ui.screens.OnboardingScreen
import com.unscroll.app.ui.theme.AppTheme
import com.unscroll.app.ui.theme.Neo
import com.unscroll.app.widget.MascotWidgets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {

    /** True once we know whether to show onboarding or the app; the opening screen stays until then. */
    @Volatile private var ready = false

    /** A screen a notification asked to open (e.g. [OPEN_WEEK_REVIEW]); cleared once shown. */
    private val openRequest = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // The opening screen (Blobby on lilac). Must come before super.onCreate.
        installSplashScreen().setKeepOnScreenCondition { !ready }
        super.onCreate(savedInstanceState)
        // Not after a rotation: the screen it asked for is already open.
        if (savedInstanceState == null) openRequest.value = intent.getStringExtra(EXTRA_OPEN)
        setContent {
            AppTheme {
                AppRoot(
                    onReady = { ready = true },
                    openRequest = openRequest.value,
                    onOpened = { openRequest.value = null }
                )
            }
        }
    }

    // A notification tapped while ScrollNah is already open.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN)?.let { openRequest.value = it }
    }

    companion object {
        const val EXTRA_OPEN = "open"
        const val OPEN_WEEK_REVIEW = "week_review"
        const val OPEN_STREAK = "streak"

        /** Opens ScrollNah on a screen ([OPEN_WEEK_REVIEW], [OPEN_STREAK]), reusing the open app if there is one. */
        fun openIntent(context: android.content.Context, open: String, requestCode: Int): android.app.PendingIntent =
            android.app.PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_OPEN, open)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
            )
    }

    // Back in ScrollNah from another screen: no need to keep waiting on a Settings switch.
    // (Not in onResume: a permission popup closing also resumes us, right as a watch starts.)
    override fun onRestart() {
        super.onRestart()
        SetupReturn.stop()
    }

    override fun onResume() {
        super.onResume()
        // Parent lock's report: notice a switch that was turned off while ScrollNah wasn't watching.
        TamperWatch.checkSwitches(this)
        // Make sure the blocker is running (e.g. right after usage access was granted).
        BlockerService.startIfNeeded(this)
        // Keep the home-screen widget in sync with what the app shows.
        val container = (application as UnscrollApplication).container
        container.appScope.launch { MascotWidgets.refresh(this@MainActivity) }
    }
}

/** Shows the first-run walkthrough once, then the normal app. */
@Composable
private fun AppRoot(onReady: () -> Unit, openRequest: String?, onOpened: () -> Unit) {
    val container = appContainer()
    // null = still checking, true = show onboarding, false = show the app
    val needsOnboarding by produceState<Boolean?>(initialValue = null) {
        val done = container.settings.onboarded.first()
        value = when (done) {
            true -> false
            false -> true
            null -> {
                // Fresh flag. People who set up ScrollNah before onboarding existed skip it.
                val hasApps = container.database.trackedAppDao().getAll().isNotEmpty()
                if (hasApps) container.settings.setOnboarded(true)
                !hasApps
            }
        }
    }
    var showApp by remember { mutableStateOf(false) }
    // The opening screen can go once we know what to show. Before Home, it also waits until Home
    // has today's numbers (at most 1.5 s), so Home never appears with stand-in zeros.
    LaunchedEffect(needsOnboarding) {
        if (needsOnboarding == null) return@LaunchedEffect
        if (needsOnboarding == false && openRequest == null) {
            withTimeoutOrNull(1_500) { HomeNumbers.homeReady.first { it } }
        }
        onReady()
    }

    when {
        needsOnboarding == null -> Box(Modifier.fillMaxSize().background(Neo.colors.background)) // hidden by the opening screen
        needsOnboarding == true && !showApp -> OnboardingScreen(onFinished = { showApp = true })
        else -> UnscrollApp(openRequest = openRequest, onOpened = onOpened)
    }
}
