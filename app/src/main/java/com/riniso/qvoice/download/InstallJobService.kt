package com.riniso.qvoice.download

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.app.job.JobWorkItem
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.riniso.qvoice.AppGraph
import com.riniso.qvoice.QVoiceApp
import java.util.concurrent.Executors

/**
 * Installs finished downloads. Unpacking a large voice takes a minute or two
 * on a phone — far longer than a broadcast receiver may run — and must
 * survive the user leaving the app, so it runs as a JobScheduler job (no
 * foreground service needed).
 *
 * One job id, many work items: each finished download is enqueued as a
 * JobWorkItem, so a second download finishing mid-install queues behind the
 * first instead of cancelling it (which re-scheduling the same job id would
 * do). Work that is interrupted (Android stops the job) is not completed, so
 * JobScheduler hands it back when the job runs again; the download file is
 * kept until an install succeeds or fails for good.
 */
class InstallJobService : JobService() {

    private val sessions = InstallJobSessions()
    // A replacement waits for the old worker to leave the installer, rather
    // than treating its still-owned work item as already completed.
    private val worker = Executors.newSingleThreadExecutor { task -> Thread(task, "qvoice-install") }

    override fun onStartJob(params: JobParameters): Boolean {
        val session = sessions.start()
        val library = (application as QVoiceApp).graph.library
        worker.execute { work(library, params, session) }
        return true
    }

    private fun work(library: VoiceLibrary, params: JobParameters, session: InstallJobSessions.Session) {
        try {
            while (sessions.isCurrent(session)) {
                val item = sessions.whileCurrent(session) { params.dequeueWork() }
                if (item == null) {
                    // A current empty queue is finished by Android itself.
                    sessions.finish(session)
                    return
                }
                if (!sessions.isCurrent(session)) return
                val voiceId = item.intent.getStringExtra(EXTRA_VOICE_ID)
                val downloadId = item.intent.getLongExtra(EXTRA_DOWNLOAD_ID, -1L)
                val started = SystemClock.elapsedRealtime()
                val outcome = if (voiceId == null || downloadId < 0) {
                    VoiceLibrary.InstallOutcome.NOTHING_TO_DO
                } else {
                    library.installDownloaded(voiceId, downloadId) { !sessions.isCurrent(session) }
                }
                Log.i(AppGraph.TAG, "Install $voiceId: $outcome in ${SystemClock.elapsedRealtime() - started} ms")
                if (outcome == VoiceLibrary.InstallOutcome.RETRY_LATER) {
                    // Do not acknowledge this work item. Android redelivers it.
                    sessions.finish(session) { jobFinished(params, true) }
                    return
                }
                // Stop/start and completion are mutually ordered. In particular
                // a successful install that crossed its commit point may finish
                // locally but must not acknowledge work on stopped parameters.
                sessions.whileCurrent(session) { params.completeWork(item) } ?: return
            }
        } catch (e: Exception) {
            Log.w(AppGraph.TAG, "Installation worker interrupted or failed", e)
            // Unexpected failure is not a successful acknowledgement. Retry if
            // still current; if stopped, onStopJob already requested retry.
            try {
                sessions.finish(session) { jobFinished(params, true) }
            } catch (finishError: Exception) {
                Log.w(AppGraph.TAG, "Unable to request installation retry", finishError)
            }
        }
    }

    override fun onStopJob(params: JobParameters): Boolean {
        // This service uses one fixed job ID; stop callbacks need not carry the
        // same JobParameters object as start. Android orders lifecycle callbacks
        // on the main thread. Invalidate the current token, never revive it.
        sessions.stop()
        return true
    }

    override fun onDestroy() {
        sessions.stop()
        worker.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val JOB_ID = 0x51564F // "QVO"
        private const val EXTRA_VOICE_ID = "com.riniso.qvoice.VOICE_ID"
        private const val EXTRA_DOWNLOAD_ID = "com.riniso.qvoice.DOWNLOAD_ID"

        fun schedule(context: Context, voiceId: String, downloadId: Long): Boolean {
            return try {
                val scheduler = context.getSystemService(JobScheduler::class.java)
                if (scheduler == null) {
                    Log.w(AppGraph.TAG, "Install scheduler unavailable for $voiceId")
                    false
                } else {
                    val job = JobInfo.Builder(JOB_ID, ComponentName(context, InstallJobService::class.java))
                        // No network needed; run as soon as allowed.
                        .setOverrideDeadline(0)
                        .build()
                    val result = scheduler.enqueue(job, JobWorkItem(Intent().putExtra(EXTRA_VOICE_ID, voiceId).putExtra(EXTRA_DOWNLOAD_ID, downloadId)))
                    if (result != JobScheduler.RESULT_SUCCESS) Log.w(AppGraph.TAG, "Could not schedule install of $voiceId")
                    result == JobScheduler.RESULT_SUCCESS
                }
            } catch (e: Exception) {
                Log.w(AppGraph.TAG, "Could not schedule install of $voiceId", e)
                false
            }
        }
    }
}
