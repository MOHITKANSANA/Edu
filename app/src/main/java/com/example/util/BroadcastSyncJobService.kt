package com.example.util

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.cloud.CloudNotification
import com.example.data.local.ThemePreferences
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Built-in Android JobScheduler service that periodically polls published
 * cms_notifications in the background (even when the app is closed) and shows
 * rich system alerts with image (BigPictureStyle) and clickable target link.
 */
class BroadcastSyncJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        scope.launch {
            try {
                if (FirebaseApp.getApps(applicationContext).isEmpty()) {
                    FirebaseApp.initializeApp(applicationContext)
                }
                val dbId = getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val snapshot = db.collection("cms_notifications")
                    .whereEqualTo("published", true)
                    .get()
                    .await()

                val prefs = ThemePreferences(applicationContext)
                val lastSeenInstant = prefs.lastNotifiedCloudId.first()
                val seenWelcomeIds = prefs.seenWelcomeNotificationIds.first()

                val docs = snapshot.toObjects(
                    CloudNotification::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filter { it.id.isNotBlank() }
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }

                // Show any unseen welcome/evergreen alert (for fresh downloads/installs)
                val welcomeNotes = docs.filter { it.notifType == "welcome" && it.id !in seenWelcomeIds }
                if (welcomeNotes.isNotEmpty()) {
                    val newestWelcome = welcomeNotes.last()
                    AppNotificationHelper.showBroadcastNotification(
                        context = applicationContext,
                        notificationId = (newestWelcome.id.hashCode()).takeIf { it != 0 } ?: 9001,
                        title = newestWelcome.title,
                        body = newestWelcome.message,
                        imageUrl = newestWelcome.imageUrl,
                        linkUrl = newestWelcome.linkUrl,
                        isWelcome = true
                    )
                    prefs.markWelcomeNotificationsSeen(welcomeNotes.map { it.id })
                }

                // Show newest unseen instant live broadcast even while app is closed
                val latestInstant = docs.lastOrNull { it.notifType != "welcome" }
                if (latestInstant != null && latestInstant.id != lastSeenInstant) {
                    AppNotificationHelper.showBroadcastNotification(
                        context = applicationContext,
                        notificationId = (latestInstant.id.hashCode()).takeIf { it != 0 } ?: 9002,
                        title = latestInstant.title,
                        body = latestInstant.message,
                        imageUrl = latestInstant.imageUrl,
                        linkUrl = latestInstant.linkUrl,
                        isWelcome = false
                    )
                    prefs.setLastNotifiedCloudId(latestInstant.id)
                }
            } catch (e: Exception) {
                Log.w("BroadcastSyncJob", "Background notification poll skipped", e)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        scope.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 7401
        private const val INTERVAL_MS = 15L * 60L * 1000L

        fun schedule(context: Context) {
            runCatching {
                val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
                val existing = scheduler.allPendingJobs.any { it.id == JOB_ID }
                if (existing) return
                val component = ComponentName(context, BroadcastSyncJobService::class.java)
                val info = JobInfo.Builder(JOB_ID, component)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(INTERVAL_MS)
                    .build()
                scheduler.schedule(info)
            }
        }
    }
}
