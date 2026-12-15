package com.unscroll.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.unscroll.app.MainActivity
import com.unscroll.app.PauseActivity
import com.unscroll.app.R
import com.unscroll.app.UnscrollApplication
import com.unscroll.app.data.Strictness
import com.unscroll.app.data.ParentLock
import com.unscroll.app.ui.components.duration

/** What hit its limit: a whole app, or a feature like YouTube Shorts. */
data class PauseTarget(
    val key: String,          // package name, or feature id for Reels/Shorts
    val name: String,         // shown to the user, e.g. "Instagram" or "YouTube Shorts"
    val packageName: String,  // the app it lives in
    val limitMinutes: Int,
    val openCount: Int?,      // times opened today (null for Reels/Shorts)
    val reason: PauseReason = PauseReason.LIMIT,
    val maxOpens: Int? = null, // the app's open limit (for PauseReason.OPENS), or the daily reels limit (REELS)
    val groupName: String? = null, // set when a shared budget ran out (limitMinutes is then the group's)
    val picksLeft: Int? = null,    // "Ask how long": picks left in its 2 hours
    val backAt: Long? = null       // "Ask how long": when the app opens again (all picks used)
)

/** Decides what happens at the limit, based on the strictness the user picked. */
object LimitActions {

    private const val CHANNEL_WATCHING = "watching"

    /**
     * Limit or bedtime: Chill = nudge, Firm = Pause screen with +5, Beast = locked.
     * Focus mode: always the locked Pause screen (the user chose to focus).
     */
    fun onLimitReached(context: Context, target: PauseTarget, strictness: Strictness) {
        val nudgeOnly = strictness == Strictness.CHILL && target.reason != PauseReason.FOCUS
        // The Pause screen is already on top: don't stack another one.
        if (!nudgeOnly && PauseActivity.isShowing) return
        // YouTube Premium / YouTube Music can keep playing in the background: pause it too.
        if (!nudgeOnly && target.packageName in MediaPauser.BACKGROUND_PLAYERS) MediaPauser.pausePlayback(context)
        when {
            nudgeOnly -> showNudge(context, target)
            target.reason == PauseReason.FOCUS || strictness == Strictness.BEAST ->
                PauseActivity.launch(context, target, locked = true)
            else -> PauseActivity.launch(context, target, locked = false)
        }
    }

    /**
     * "Ask how long": the picked time is up, or all 3 picks in 2 hours are used. Always the locked
     * Pause screen (no "+5 minutes"), whatever the strictness: the person chose the time themselves.
     */
    fun onAskBlock(context: Context, target: PauseTarget) {
        if (PauseActivity.isShowing) return
        if (target.packageName in MediaPauser.BACKGROUND_PLAYERS) MediaPauser.pausePlayback(context)
        PauseActivity.launch(context, target, locked = true)
    }

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_WATCHING, "Keeping watch", NotificationManager.IMPORTANCE_MIN)
                .apply { description = "Shown while ScrollNah keeps an eye on your limits" }
        )
        // Nudges and break reminders get the mascot's sound: their channels are made when needed (SoundFx.channel).
    }

    /** "Blobby" or "Bloomy", whichever mascot the user picked. */
    internal fun mascotName(context: Context): String =
        (context.applicationContext as UnscrollApplication).container.mascot.mascotName

    /** The always-on notification a foreground service must show. */
    fun watchingNotification(context: Context, mascotName: String = mascotName(context)): Notification =
        NotificationCompat.Builder(context, CHANNEL_WATCHING)
            .setSmallIcon(R.drawable.ic_stat_blobby)
            .setContentTitle("$mascotName is keeping watch")
            .setContentText("I'll nudge you when you reach a limit.")
            .setContentIntent(openAppIntent(context))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

    /** Chill mode: a notification instead of blocking, with "+5 min" and "I'm done" buttons. */
    private fun showNudge(context: Context, target: PauseTarget) {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return

        val snooze = PendingIntent.getBroadcast(
            context,
            target.key.hashCode(),
            Intent(context, NudgeReceiver::class.java).putExtra(NudgeReceiver.EXTRA_KEY, target.key),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val goHome = PendingIntent.getActivity(
            context,
            0,
            homeIntent(),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, SoundFx.channel(context, SoundFx.Channel.NUDGES))
            .setSmallIcon(R.drawable.ic_stat_blobby)
            .setContentTitle(nudgeTitle(mascotName(context), target))
            .setContentText(nudgeText(target))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            // Parent lock: no "5 more min" from a notification (it can't ask for the PIN).
            .apply { if (!ParentLock.isOn) addAction(0, "5 more min", snooze) }
            .addAction(0, "I'm done", goHome)
            .build()
        try {
            notifications.notify(target.key.hashCode(), notification)
        } catch (e: SecurityException) {
            // Notification permission was revoked between the check and now. Nothing to do.
        }
    }

    /** The nudge's title, e.g. "Blobby: Instagram time's up" (also used when the Pause screen can't open). */
    internal fun nudgeTitle(mascot: String, target: PauseTarget): String = when (target.reason) {
        PauseReason.BEDTIME -> "$mascot: it's bedtime"
        PauseReason.WORK -> "$mascot: it's work time"
        PauseReason.OPENS -> "$mascot: ${target.name} again?"
        PauseReason.REELS -> "$mascot: that's ${target.maxOpens} reels"
        else -> "$mascot: ${target.groupName ?: target.name} time's up"
    }

    /** The nudge's text: what happened, in the mascot's words. */
    internal fun nudgeText(target: PauseTarget): String = when (target.reason) {
        PauseReason.BEDTIME ->
            "I'm sleepy. Maybe put ${target.name} down until ${FocusRules.formatTime(FocusRules.bedtime().endMinutes)}?"
        PauseReason.WORK ->
            "Maybe put ${target.name} down until ${FocusRules.formatTime(FocusRules.workHours().endMinutes)}? I'll keep it warm."
        PauseReason.OPENS ->
            "That's ${target.openCount ?: "a lot of"} opens today, and you said ${target.maxOpens} was plenty. Maybe leave it for now?"
        PauseReason.REELS ->
            "You said ${target.maxOpens} Reels and Shorts a day was plenty. Maybe stop here?"
        else -> if (target.groupName != null) {
            "${target.groupName} had ${duration(target.limitMinutes)} together today, and ${target.name} is part of it. I think it's a good moment to stop."
        } else {
            "That's your ${duration(target.limitMinutes)} of ${target.name} for today. I think it's a good moment to stop."
        }
    }

    /** Evening streak reminder (once a day, only if notifications are allowed). */
    fun showStreakNudge(context: Context, title: String, text: String) {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return
        val notification = NotificationCompat.Builder(context, SoundFx.channel(context, SoundFx.Channel.NUDGES))
            .setSmallIcon(R.drawable.ic_stat_blobby)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(MainActivity.openIntent(context, MainActivity.OPEN_STREAK, STREAK_NOTIFICATION_ID)) // opens the "My streak" card
            .build()
        try {
            notifications.notify(STREAK_NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permission revoked; skip.
        }
    }

    /** Sunday evening: "your week in review is ready". Tapping opens the review cards. */
    fun showWeekReady(context: Context, title: String, text: String) {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(
            context,
            WEEK_READY_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN, MainActivity.OPEN_WEEK_REVIEW)
                // Reuse the open app (onNewIntent) instead of stacking a second copy.
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, SoundFx.channel(context, SoundFx.Channel.NUDGES))
            .setSmallIcon(R.drawable.ic_stat_blobby)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            notifications.notify(WEEK_READY_NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permission revoked; skip.
        }
    }

    private const val STREAK_NOTIFICATION_ID = 2
    private const val WEEK_READY_NOTIFICATION_ID = 6
    private const val FLOATING_NOTIFICATION_ID = 5

    /**
     * Says why a floating (picture-in-picture) video just paused. The small window itself
     * stays on screen: Android only lets the user (or the app that owns it) close it.
     */
    fun showFloatingPaused(context: Context, appName: String, reason: PauseReason) {
        val notifications = NotificationManagerCompat.from(context)
        if (!notifications.areNotificationsEnabled()) return
        val text = when (reason) {
            PauseReason.FOCUS -> "Focus mode is on, so I paused $appName's little window. Swipe it away when you're ready."
            PauseReason.BEDTIME -> "It's bedtime, so I paused $appName's little window. Swipe it away when you're ready."
            PauseReason.WORK -> "It's work time, so I paused $appName's little window. Swipe it away when you're ready."
            PauseReason.LIMIT -> "Your $appName time is up for today, so I paused the little window. Swipe it away when you're ready."
            PauseReason.OPENS -> "That's enough $appName opens for today, so I paused the little window. Swipe it away when you're ready."
            PauseReason.REELS -> "That's your reels for today, so I paused the little window. Swipe it away when you're ready."
            PauseReason.ASK_TIME_UP, PauseReason.ASK_BLOCKED -> "Your $appName time is up, so I paused the little window. Swipe it away when you're ready."
        }
        val notification = NotificationCompat.Builder(context, SoundFx.channel(context, SoundFx.Channel.NUDGES))
            .setSmallIcon(R.drawable.ic_stat_blobby)
            .setContentTitle("${mascotName(context)}: $appName is paused")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setTimeoutAfter(2 * 60_000L) // old news after a couple of minutes
            .setContentIntent(openAppIntent(context))
            .build()
        try {
            notifications.notify(FLOATING_NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // Permission revoked; skip.
        }
    }

    fun cancelNudge(context: Context, key: String) {
        NotificationManagerCompat.from(context).cancel(key.hashCode())
    }

    /** Intent that shows the phone's home screen. */
    fun homeIntent(): Intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_HOME)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE
    )
}
