package com.unscroll.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unscroll.app.data.ParentLock
import com.unscroll.app.data.db.PauseLog
import com.unscroll.app.ui.components.UnlockDialog
import com.unscroll.app.data.AskHowLong
import com.unscroll.app.service.Allowances
import com.unscroll.app.service.AskSessions
import com.unscroll.app.service.IdeaFirstPasses
import com.unscroll.app.service.LimitActions
import com.unscroll.app.service.PauseFallback
import com.unscroll.app.service.PauseReason
import com.unscroll.app.service.PauseTarget
import com.unscroll.app.ui.screens.AskHowLongScreen
import com.unscroll.app.ui.screens.AskTimes
import com.unscroll.app.ui.screens.IdeaFirstScreen
import com.unscroll.app.ui.screens.PauseScreen
import com.unscroll.app.ui.screens.openIdeaApp
import com.unscroll.app.ui.screens.rememberIdeaApps
import com.unscroll.app.ui.theme.AppTheme
import com.unscroll.app.ui.theme.Lime
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Full-screen Pause screen shown on top of an app that's over its limit.
 * Runs in its own task (see the manifest) so it sits above the blocked app.
 */
class PauseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = intent.getStringExtra(EXTRA_KEY)
        if (key == null) {
            finish()
            return
        }
        val name = intent.getStringExtra(EXTRA_NAME).orEmpty()
        val packageToLog = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
        val locked = intent.getBooleanExtra(EXTRA_LOCKED, false)
        val limit = intent.getIntExtra(EXTRA_LIMIT, 0)
        val opens = intent.getIntExtra(EXTRA_OPENS, -1).takeIf { it >= 0 }
        val maxOpens = intent.getIntExtra(EXTRA_MAX_OPENS, -1).takeIf { it >= 0 }
        val groupName = intent.getStringExtra(EXTRA_GROUP)
        val reason = PauseReason.entries.getOrElse(intent.getIntExtra(EXTRA_REASON, 0)) { PauseReason.LIMIT }
        val picksLeft = intent.getIntExtra(EXTRA_PICKS_LEFT, -1).takeIf { it >= 0 }
        val backAt = intent.getLongExtra(EXTRA_BACK_AT, 0L).takeIf { it > 0L }

        // Back must not sneak the user into the app; treat it like "Nah, I'm good".
        onBackPressedDispatcher.addCallback(this) { goHome() }

        // The lime pages before an app opens (not a block): "Show an idea first", "Ask how long", or both.
        val choices = intent.getIntArrayExtra(EXTRA_ASK_CHOICES)
        if (intent.getBooleanExtra(EXTRA_IDEA_FIRST, false)) {
            showIdeaFirst(packageToLog, name, choices?.let { AskTimes(it.toList(), picksLeft ?: AskHowLong.PICKS) })
            return
        }
        if (choices != null) {
            setContent {
                AppTheme {
                    AskHowLongScreen(
                        appName = name,
                        choices = choices.toList(),
                        picksLeft = picksLeft ?: AskHowLong.PICKS,
                        minutesLeftToday = intent.getIntExtra(EXTRA_LIMIT, -1).takeIf { it >= 0 },
                        onPick = { minutes ->
                            AskSessions.pick(this, packageToLog, minutes)
                            finish() // the app underneath shows again, with its time running
                        },
                        onNotNow = { goHome() }
                    )
                }
            }
            return
        }

        setContent {
            AppTheme {
                // Parent lock: "Open for 5 minutes" needs the parent PIN first.
                var askParentFor by remember { mutableStateOf<String?>(null) }
                var askingParent by remember { mutableStateOf(false) }
                fun allowFiveMinutes(reason: String?) {
                    log(packageToLog, reason, openedAnyway = true)
                    Allowances.grant(key)
                    finish() // the app underneath shows again
                }
                PauseScreen(
                    appName = name,
                    openCount = opens,
                    limitMinutes = limit,
                    maxOpens = maxOpens,
                    groupName = groupName,
                    locked = locked,
                    reason = reason,
                    picksLeft = picksLeft,
                    backAt = backAt,
                    appPackage = packageToLog,
                    onDecline = { why, idea, open ->
                        // "Ask how long" blocks aren't Pause answers, so Stats don't count them.
                        if (!reason.isAsk) log(packageToLog, why, openedAnyway = false, idea = idea)
                        // An idea with an app ("Call someone" -> Phone, or the user's Duolingo) opens it;
                        // otherwise (or if it won't open) the home screen, as before.
                        if (open != null && openIdeaApp(this, open)) finish() else goHome()
                    },
                    // Beast mode: no "+5 minutes" button at all.
                    onAllowFiveMinutes = if (locked) null else { reason ->
                        if (ParentLock.isLocked) {
                            askParentFor = reason
                            askingParent = true
                        } else {
                            allowFiveMinutes(reason)
                        }
                    }
                )
                if (askingParent) {
                    UnlockDialog(
                        subtitle = "5 more minutes of $name needs the parent PIN or pattern.",
                        onUnlocked = {
                            askingParent = false
                            ParentLock.lock() // just this once
                            allowFiveMinutes(askParentFor)
                        },
                        onDismiss = { askingParent = false }
                    )
                }
            }
        }
    }

    /** "Show an idea first" before [name] opens; [times] = "Ask how long" is on too. */
    private fun showIdeaFirst(packageName: String, name: String, times: AskTimes?) {
        val settings = (application as UnscrollApplication).container.settings
        setContent {
            AppTheme {
                val ideas by settings.insteadIdeas.collectAsStateWithLifecycle<List<String>?>(null)
                val list = ideas
                if (list == null) {
                    Box(Modifier.fillMaxSize().background(Lime)) // for a moment, while the ideas load
                } else {
                    IdeaFirstScreen(
                        appName = name,
                        ideas = list,
                        ideaApps = rememberIdeaApps(list, paused = packageName),
                        times = times,
                        onIdea = { idea, open ->
                            log(packageName, null, openedAnyway = false, idea = idea, beforeOpen = true)
                            if (open != null && openIdeaApp(this, open)) finish() else goHome()
                        },
                        onHome = {
                            log(packageName, null, openedAnyway = false, beforeOpen = true)
                            goHome()
                        },
                        onOpen = {
                            log(packageName, null, openedAnyway = true, beforeOpen = true)
                            IdeaFirstPasses.seen(packageName)
                            finish() // the app underneath shows again
                        },
                        onPick = { minutes ->
                            log(packageName, null, openedAnyway = true, beforeOpen = true)
                            AskSessions.pick(this, packageName, minutes)
                            finish()
                        }
                    )
                }
            }
        }
    }

    // Remember the newest Pause screen, so the blocker can ask whether it's visible.
    override fun onStart() {
        super.onStart()
        current = WeakReference(this)
        lastStartedAt = System.currentTimeMillis()
        // On screen after all (or opened from its notification): the stand-in note isn't needed.
        intent.getStringExtra(EXTRA_KEY)?.let { PauseFallback.cancel(this, it) }
    }

    private fun goHome() {
        startActivity(LimitActions.homeIntent())
        finish()
    }

    private fun log(packageName: String, reason: String?, openedAnyway: Boolean, idea: String? = null, beforeOpen: Boolean = false) {
        val container = (application as UnscrollApplication).container
        // App-wide scope so the save finishes even though this screen closes right away.
        container.appScope.launch {
            container.database.pauseLogDao().insert(
                PauseLog(packageName = packageName, reason = reason, openedAnyway = openedAnyway, idea = idea, beforeOpen = beforeOpen)
            )
        }
    }

    companion object {
        @Volatile private var current: WeakReference<PauseActivity>? = null

        /**
         * True while a Pause screen is on screen, so the blocker doesn't stack another.
         * Asks the screen's own lifecycle instead of keeping a flag, so it can't get stuck.
         */
        val isShowing: Boolean
            get() = current?.get()?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true ||
                System.currentTimeMillis() - lastLaunchAt < 5_000L // still opening (slow phones)

        @Volatile private var lastLaunchAt = 0L
        @Volatile private var lastStartedAt = 0L

        private const val EXTRA_KEY = "key"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_PACKAGE = "package"
        private const val EXTRA_LOCKED = "locked"
        private const val EXTRA_LIMIT = "limit"
        private const val EXTRA_OPENS = "opens"
        private const val EXTRA_REASON = "reason"
        private const val EXTRA_MAX_OPENS = "max_opens"
        private const val EXTRA_GROUP = "group"
        private const val EXTRA_PICKS_LEFT = "picks_left"
        private const val EXTRA_BACK_AT = "back_at"
        private const val EXTRA_ASK_CHOICES = "ask_choices"
        private const val EXTRA_IDEA_FIRST = "idea_first"

        /**
         * The "Ask how long" question for [appName] ([choices] in minutes; [minutesLeftToday] null = no daily limit).
         * [withIdea] = "Show an idea first" is on too: one page with both.
         */
        fun askIntent(
            context: Context, packageName: String, appName: String, choices: List<Int>, picksLeft: Int, minutesLeftToday: Int?,
            withIdea: Boolean = false
        ): Intent =
            Intent(context, PauseActivity::class.java)
                .putExtra(EXTRA_KEY, packageName)
                .putExtra(EXTRA_NAME, appName)
                .putExtra(EXTRA_PACKAGE, packageName)
                .putExtra(EXTRA_ASK_CHOICES, choices.toIntArray())
                .putExtra(EXTRA_PICKS_LEFT, picksLeft)
                .putExtra(EXTRA_LIMIT, minutesLeftToday ?: -1)
                .putExtra(EXTRA_IDEA_FIRST, withIdea)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        /** "Show an idea first" on its own, before [appName] opens. */
        fun ideaFirstIntent(context: Context, packageName: String, appName: String): Intent =
            Intent(context, PauseActivity::class.java)
                .putExtra(EXTRA_KEY, packageName)
                .putExtra(EXTRA_NAME, appName)
                .putExtra(EXTRA_PACKAGE, packageName)
                .putExtra(EXTRA_IDEA_FIRST, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        /** The Pause screen for [target] ([locked] = no "Open for 5 minutes"). */
        fun pauseIntent(context: Context, target: PauseTarget, locked: Boolean): Intent =
            Intent(context, PauseActivity::class.java)
                .putExtra(EXTRA_KEY, target.key)
                .putExtra(EXTRA_NAME, target.name)
                .putExtra(EXTRA_PACKAGE, target.packageName)
                .putExtra(EXTRA_LOCKED, locked)
                .putExtra(EXTRA_LIMIT, target.limitMinutes)
                .putExtra(EXTRA_OPENS, target.openCount ?: -1)
                .putExtra(EXTRA_REASON, target.reason.ordinal)
                .putExtra(EXTRA_MAX_OPENS, target.maxOpens ?: -1)
                .putExtra(EXTRA_GROUP, target.groupName)
                .putExtra(EXTRA_PICKS_LEFT, target.picksLeft ?: -1)
                .putExtra(EXTRA_BACK_AT, target.backAt ?: 0L)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        /** "Ask how long": asks how long [appName] is needed before it opens. */
        fun launchAsk(
            context: Context, packageName: String, appName: String, choices: List<Int>, picksLeft: Int, minutesLeftToday: Int?,
            withIdea: Boolean
        ) {
            val now = System.currentTimeMillis()
            lastLaunchAt = now
            context.startActivity(askIntent(context, packageName, appName, choices, picksLeft, minutesLeftToday, withIdea))
            // Some phones don't let the screen open from the background: then a notification asks instead.
            PauseFallback.checkAsk(context, packageName, appName, choices, picksLeft, minutesLeftToday, withIdea, now)
        }

        /** "Show an idea first": suggests something else before [appName] opens. */
        fun launchIdeaFirst(context: Context, packageName: String, appName: String) {
            val now = System.currentTimeMillis()
            lastLaunchAt = now
            context.startActivity(ideaFirstIntent(context, packageName, appName))
            PauseFallback.checkIdeaFirst(context, packageName, appName, now)
        }

        fun launch(context: Context, target: PauseTarget, locked: Boolean) {
            val now = System.currentTimeMillis()
            lastLaunchAt = now
            context.startActivity(pauseIntent(context, target, locked))
            // Some phones don't let the screen open from the background: then a notification stands in.
            PauseFallback.checkPause(context, target, locked, now)
        }

        /** Has a Pause screen (or the question) come on screen since [time]? */
        fun startedSince(time: Long): Boolean = lastStartedAt >= time
    }
}
