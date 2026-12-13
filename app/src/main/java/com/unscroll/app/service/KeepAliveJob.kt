package com.unscroll.app.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.unscroll.app.UnscrollApplication
import kotlinx.coroutines.launch

/**
 * A safety net: about every 15 minutes (Android's shortest repeat) Android runs this, and it starts
 * the blocker again if the phone stopped it. Android remembers the job across restarts of the phone.
 * It does almost nothing when the blocker is already running, and Android groups it with other
 * apps' jobs, so it costs next to no battery. (After a "Force stop" Android runs nothing for
 * ScrollNah until it's opened again; no app can change that.)
 */
class KeepAliveJob : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        DebugLog.write(this, "KeepAliveJob", if (BlockerService.isRunning) "blocker running" else "blocker not running, starting it")
        if (!BlockerService.isRunning) BlockerService.startIfNeeded(this)
        // "Auto-save my backup": once a day, and soon after limits change (see AutoSave).
        if (!AutoSave.isDue(this)) return false // done, nothing left running
        val container = (applicationContext as UnscrollApplication).container
        container.appScope.launch {
            AutoSave.saveNow(this@KeepAliveJob, container)
            jobFinished(params, false)
        }
        return true // still saving; jobFinished says when it's done
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    companion object {
        private const val JOB_ID = 4_101
        private const val EVERY_MS = 15 * 60_000L

        /** Sets up the repeating check (once; calling it again changes nothing). */
        fun schedule(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java) ?: return
            if (jobs.getPendingJob(JOB_ID) != null) return
            try {
                jobs.schedule(
                    JobInfo.Builder(JOB_ID, ComponentName(context, KeepAliveJob::class.java))
                        .setPeriodic(EVERY_MS)
                        .setPersisted(true) // still there after the phone restarts
                        .build()
                )
            } catch (e: Exception) {
                DebugLog.write(context, "KeepAliveJob", "could not schedule: $e")
            }
        }
    }
}
