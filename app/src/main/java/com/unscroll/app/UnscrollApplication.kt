package com.unscroll.app

import com.unscroll.app.data.MascotReward

import com.unscroll.app.data.BeastGuard
import com.unscroll.app.data.ParentLock
import com.unscroll.app.data.TamperLog
import com.unscroll.app.service.TamperWatch
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.unscroll.app.data.DemoMode
import com.unscroll.app.data.GrowthRepository
import com.unscroll.app.data.MascotTheme
import com.unscroll.app.data.SettingsRepository
import com.unscroll.app.data.StreakRepository
import com.unscroll.app.data.UsageRepository
import com.unscroll.app.data.db.UnscrollDatabase
import com.unscroll.app.service.Allowances
import com.unscroll.app.service.FocusRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Holds the one-per-app objects (database, repositories) so every screen
 * and the Accessibility service share the same instances.
 */
class AppContainer(context: Context) {
    /** The app's context (not a screen's), for quick checks like "is the tracker on?". */
    val appContext: Context = context.applicationContext
    val database = UnscrollDatabase.create(context)
    val settings = SettingsRepository(context)
    val usage = UsageRepository(context)
    val growth = GrowthRepository(database, settings)
    val streaks = StreakRepository(context, usage, database, growth)

    /** For small background saves that must finish even if the screen that started them closes. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * The chosen mascot and Bloomy's flowers, kept in memory so the service,
     * notifications and the bubble can read them instantly (DataStore is async).
     */
    @Volatile var mascot: MascotTheme = MascotTheme.BLOBBY
        private set
    @Volatile var flowers: Int = 0
        private set
    /** Good days toward Bloomy's next flower (drawn as a growing bud). */
    @Volatile var budDays: Int = 0
        private set
    /** The hat or pot colour the mascot wears (earned with streaks), or null. */
    @Volatile var reward: MascotReward? = null
        private set

    init {
        appScope.launch { settings.mascotTheme.collect { mascot = it } }
        appScope.launch { settings.activeReward.collect { reward = it } }
        appScope.launch { settings.sounds.collect { com.unscroll.app.service.SoundFx.enabled = it } }
        appScope.launch {
            settings.potProgress.collect {
                flowers = it.flowers
                budDays = it.daysTowardNext
            }
        }
    }
}

class UnscrollApplication : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        DemoMode.init(this) // debug builds only; see DemoMode
        if (DemoMode.active) container.appScope.launch { DemoMode.seed(container.database, container.settings) }
        Allowances.init(this)
        FocusRules.init(this)
        com.unscroll.app.service.SoundFx.init(this)
        BeastGuard.init(this)
        ParentLock.init(this)
        TamperLog.init(this)
        // Just restored from Google backup? Tidy up what belonged to the old phone (before the tamper watch looks).
        com.unscroll.app.service.RestoreCleanup.runIfPending(this, container)
        TamperWatch.ensureClockBaseline(this)
        TamperWatch.checkExits(this)
        // Parent lock locks again as soon as the screen turns off.
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = ParentLock.lock()
            },
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}

/** Shortcut for composables: `val container = appContainer()`. */
@Composable
fun appContainer(): AppContainer =
    (LocalContext.current.applicationContext as UnscrollApplication).container
