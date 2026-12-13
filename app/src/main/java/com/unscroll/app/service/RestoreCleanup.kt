package com.unscroll.app.service

import android.content.Context
import com.unscroll.app.AppContainer
import com.unscroll.app.data.BeastGuard
import com.unscroll.app.data.NoteKind
import com.unscroll.app.data.ParentFingerprint
import com.unscroll.app.data.ParentLock
import kotlinx.coroutines.launch

/**
 * After Android restored ScrollNah from Google backup (a new phone, or the app reinstalled with the
 * same Google account; see [GoogleBackupAgent]): on the next start, forget what belonged to the old
 * phone and say hello in the bell.
 */
object RestoreCleanup {
    // Not in the backup rules, so this stays with this phone.
    private const val PREFS = "restore"

    fun markPending(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("pending", true).commit()
    }

    /** Called early in the app's start, after ParentLock and BeastGuard are ready and before the tamper watch. */
    fun runIfPending(context: Context, container: AppContainer) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("pending", false)) return
        prefs.edit().putBoolean("pending", false).commit()
        DebugLog.write(context, "Restore", "restored from Google backup")
        // Fingerprint unlock used a key kept only in the old phone's secure hardware. Turn it off
        // quietly here, or the tamper watch would report it as "a fingerprint was added or removed".
        ParentLock.setFingerprint(false)
        ParentFingerprint.forget()
        // Like after setup: an hour to fine-tune limits on the new phone, even in Beast mode.
        BeastGuard.startSettlingIn()
        container.appScope.launch {
            container.settings.forgetThisPhone() // e.g. "Autostart is on" was about the old phone
            Inbox.post(
                context, NoteKind.RESTORED, "Welcome back",
                "Your limits, history and garden came back from your Google backup. A few switches on this phone need turning on again."
            )
        }
    }
}
