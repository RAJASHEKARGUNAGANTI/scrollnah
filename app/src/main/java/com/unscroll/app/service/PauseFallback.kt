package com.unscroll.app.service

import android.app.ActivityManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unscroll.app.PauseActivity
import com.unscroll.app.R
import com.unscroll.app.data.AskHowLong
import java.time.Instant
import java.time.ZoneId

/** Setup and Limits say this under Firm and Beast on phones without "Display over other apps". */
const val NO_OVERLAY_NOTE =
    "This phone can't show the Pause screen over other apps, so I'll send a notification instead. It can't stop the app on its own."

/**
 * A notification in place of the Pause screen, when the screen can't open.
 *
 * Android only lets ScrollNah open a screen over another app with "Display over other apps".
 * Some phones don't have that switch at all (Android Go phones say "This feature has been turned
 * off because it slows down your phone"), and some block it another way (Xiaomi's pop-up switch).
 * So each time the Pause screen or the "Ask how long" question is opened, we look again 2 seconds
 * later: if it still isn't on screen, a notification says the same thing. Tapping it opens the
 * screen (Android always lets a tap open one). A notification can't stop the app the way the
 * screen does; Limits says so on phones without the switch.
 */
object PauseFallback {

    private const val CHECK_AFTER_MS = 2_000L
    /** While the person stays in the app, the note comes back at most this often. */
    private const val REPEAT_MS = 2 * 60_000L

    private val main = Handler(Looper.getMainLooper())
    // Only used on the main thread (inside the posted checks and [onForeground]).
    private val lastShown = HashMap<String, Long>()   // key -> when its note was last shown
    private val showingFor = HashMap<String, String>() // key -> the app its note is about

    /**
     * True on phones where "Display over other apps" can't be turned on at all: Android Go
     * (low-memory) phones from Android 10 on. Their Settings page is a dead end, so setup skips it.
     */
    fun overlayUnavailable(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            context.getSystemService(ActivityManager::class.java).isLowRamDevice &&
            !Settings.canDrawOverlays(context)

    /** The Pause screen for [target] was just asked for at [launchedAt]: stand in for it if it didn't open. */
    fun checkPause(context: Context, target: PauseTarget, locked: Boolean, launchedAt: Long) {
        later(target.key, launchedAt) { showPause(context.applicationContext, target, locked) }
    }

    /** The "Ask how long" question was just asked for: if it didn't open, ask in a notification. */
    fun checkAsk(
        context: Context, packageName: String, appName: String, choices: List<Int>, picksLeft: Int, minutesLeftToday: Int?,
        withIdea: Boolean, launchedAt: Long
    ) {
        later(packageName, launchedAt) {
            showAsk(context.applicationContext, packageName, appName, choices, picksLeft, minutesLeftToday, withIdea)
        }
    }

    /**
     * "Show an idea first" was just asked for: if it didn't open, a notification offers the page.
     * It isn't a block and the app is already open, so this counts as shown: one note per visit.
     */
    fun checkIdeaFirst(context: Context, packageName: String, appName: String, launchedAt: Long) {
        later(packageName, launchedAt) {
            showIdeaFirst(context.applicationContext, packageName, appName)
            IdeaFirstPasses.seen(packageName)
        }
    }

    private fun later(key: String, launchedAt: Long, show: () -> Unit) {
        main.postDelayed({
            // The screen came up (maybe slowly): nothing to do.
            if (PauseActivity.startedSince(launchedAt)) return@postDelayed
            val now = System.currentTimeMillis()
            if (now - (lastShown[key] ?: 0L) < REPEAT_MS) return@postDelayed
            lastShown[key] = now
            show()
        }, CHECK_AFTER_MS)
    }

    /**
     * The person moved to [app] (null = home screen or ScrollNah): notes about other apps are old
     * news. Coming back to one of those apps later shows its note again straight away.
     */
    fun onForeground(context: Context, app: String?) {
        main.post {
            val stale = showingFor.filterValues { it != app }.keys.toList()
            stale.forEach { key ->
                NotificationManagerCompat.from(context).cancel(id(key))
                showingFor.remove(key)
                lastShown.remove(key)
            }
        }
    }

    /**
     * Removes the note for [key]: the screen opened, or the question was answered. The person dealt
     * with it, so the next time it's needed it shows again straight away.
     */
    fun cancel(context: Context, key: String) {
        NotificationManagerCompat.from(context).cancel(id(key))
        main.post {
            showingFor.remove(key)
            lastShown.remove(key)
        }
    }

    private fun id(key: String) = "pause:$key".hashCode()

    /** The Pause screen as a notification. Tapping it opens the Pause screen itself. */
    private fun showPause(context: Context, target: PauseTarget, locked: Boolean) {
        val mascot = LimitActions.mascotName(context)
        val name = target.name
        val title = when {
            target.reason == PauseReason.FOCUS -> "$mascot: focus mode is on"
            target.reason == PauseReason.ASK_TIME_UP -> "$mascot: time's up for $name"
            target.reason == PauseReason.ASK_BLOCKED -> "$mascot: that's 3 times in ${AskHowLong.WINDOW_TEXT}"
            locked && target.reason == PauseReason.LIMIT -> "$mascot: that's it for ${target.groupName ?: name} today"
            else -> LimitActions.nudgeTitle(mascot, target)
        }
        val backAt = clock(target.backAt)
        val text = when (target.reason) {
            PauseReason.FOCUS -> {
                val left = ((FocusRules.focusRemainingMs() + 59_999L) / 60_000L).toInt()
                "$left more ${if (left == 1) "minute" else "minutes"} of focus. Maybe put $name down until then?"
            }
            PauseReason.ASK_TIME_UP -> {
                val picked = "That was your ${target.limitMinutes} ${if (target.limitMinutes == 1) "minute" else "minutes"}. Time to close $name."
                val picks = target.picksLeft ?: 0
                if (picks > 0) "$picked You can open it $picks more ${if (picks == 1) "time" else "times"} before $backAt."
                else "$picked That was your last time until $backAt."
            }
            PauseReason.ASK_BLOCKED -> "Let's leave $name until $backAt and do something else till then."
            else -> LimitActions.nudgeText(target)
        }
        val open = PendingIntent.getActivity(
            context, id(target.key), PauseActivity.pauseIntent(context, target, locked),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = base(context, title, text, open)
            .addAction(0, "I'm done", home(context))
        // Firm: more time only through the Pause screen (a breath first), never straight from here.
        if (!locked) builder.addAction(0, "Need more time?", open)
        post(context, target.key, target.packageName, builder)
    }

    /** "Ask how long" as a notification: a button per time, picked right here. */
    private fun showAsk(
        context: Context, packageName: String, appName: String, choices: List<Int>, picksLeft: Int, minutesLeftToday: Int?, withIdea: Boolean
    ) {
        if (choices.isEmpty()) return
        val open = PendingIntent.getActivity(
            context, id(packageName), PauseActivity.askIntent(context, packageName, appName, choices, picksLeft, minutesLeftToday, withIdea),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = base(
            context,
            "${LimitActions.mascotName(context)}: how long do you need $appName?",
            "Pick a time and I'll tell you when it's up.",
            open
        )
        choices.take(3).forEach { minutes ->
            val pick = PendingIntent.getBroadcast(
                context,
                "$packageName:$minutes".hashCode(),
                Intent(context, AskPickReceiver::class.java)
                    .putExtra(AskPickReceiver.EXTRA_PACKAGE, packageName)
                    .putExtra(AskPickReceiver.EXTRA_MINUTES, minutes),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, "$minutes min", pick)
        }
        // Notifications show at most 3 buttons.
        if (choices.size < 3) builder.addAction(0, "Not now", home(context))
        post(context, packageName, packageName, builder)
    }

    /** "Show an idea first" as a notification. Tapping it opens the page. */
    private fun showIdeaFirst(context: Context, packageName: String, appName: String) {
        val open = PendingIntent.getActivity(
            context, id(packageName), PauseActivity.ideaFirstIntent(context, packageName, appName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = base(
            context,
            "${LimitActions.mascotName(context)}: before you dive into $appName",
            "I have an idea for something else. Want to see it?",
            open
        )
            .addAction(0, "Show me", open)
            .addAction(0, "Take me home", home(context))
        post(context, packageName, packageName, builder)
    }

    private fun base(context: Context, title: String, text: String, open: PendingIntent) =
        NotificationCompat.Builder(context, SoundFx.channel(context, SoundFx.Channel.NUDGES))
            .setSmallIcon(R.drawable.ic_stat_blobby)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Its own group, so Android doesn't fold it under "keeping watch" (that hides the buttons).
            .setGroup("pause_note")
            .setAutoCancel(true)
            .setTimeoutAfter(10 * 60_000L) // old news after a while
            .setContentIntent(open)

    private fun post(context: Context, key: String, app: String, builder: NotificationCompat.Builder) {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return
        try {
            notifications.notify(id(key), builder.build())
            showingFor[key] = app // already on the main thread
        } catch (e: SecurityException) {
            // Notification permission was revoked just now. Nothing to do.
        }
    }

    private fun home(context: Context): PendingIntent =
        PendingIntent.getActivity(context, 0, LimitActions.homeIntent(), PendingIntent.FLAG_IMMUTABLE)

    /** "4:35 PM" for a time in milliseconds ("later" if unknown). */
    private fun clock(ms: Long?): String {
        if (ms == null) return "later"
        val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime()
        return FocusRules.formatTime(t.hour * 60 + t.minute)
    }
}
