package com.vknxworks.immichctrl.data.backup

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.vknxworks.immichctrl.data.net.anyNetwork
import com.vknxworks.immichctrl.data.auth.SessionManager
import com.vknxworks.immichctrl.data.settings.AppSettings
import com.vknxworks.immichctrl.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.util.UUID
import java.util.concurrent.TimeUnit

data class BackupCounts(val total: Int, val done: Int, val last: BackupReport? = null, val albumsLeft: Boolean = false) {
    val remaining: Int get() = (total - done).coerceAtLeast(0)
}

/** Schedules backups and answers "how much is backed up". */
class BackupManager(
    private val context: Context,
    private val settings: SettingsRepository,
    private val sessions: SessionManager,
    private val db: BackupDb,
    private val reports: BackupReports,
    private val scope: CoroutineScope,
) {
    private val wm get() = WorkManager.getInstance(context)

    /** Running and recent backup work, for the backup screen. */
    val work: Flow<List<WorkInfo>> get() = wm.getWorkInfosByTagFlow(TAG)

    init {
        // Keep the schedule in step with the backup settings.
        scope.launch {
            settings.settings
                .map { Triple(it.backupEnabled, it.backupWifiOnly, it.backupChargingOnly) }
                .distinctUntilChanged()
                .collect {
                    // While they can't be read the schedule stays as it is.
                    settings.real.first { it }
                    reschedule(settings.current())
                }
        }
        scope.launch {
            var missed = false
            combine(settings.unreadable, sessions.shut, sessions.ready) { not, shut, ready -> if (not || shut != null) false else if (ready) true else null }
                .distinctUntilChanged()
                .collect { good ->
                    if (good == false) missed = true
                    if (good == true && missed) {
                        missed = false
                        catchUp()
                    }
                }
        }
    }

    /**
     * "Try again" brought the settings or the sign-in back. A check that couldn't start without them waits for its next
     * try, which can take hours, and the one for new photos is armed again without the photos it had seen. So the regular
     * check goes out now, still only on Wi-Fi or while charging when that is chosen.
     */
    private suspend fun catchUp() {
        val s = settings.current()
        if (!s.backupEnabled) return
        wm.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, periodic(s))
    }

    private fun constraints(s: AppSettings) = Constraints.Builder()
        .setRequiredNetworkType(if (s.backupWifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
        .setRequiresCharging(s.backupChargingOnly)
        .setRequiresBatteryNotLow(true)
        .build()

    private fun reschedule(s: AppSettings) {
        if (!s.backupEnabled) {
            wm.cancelUniqueWork(PERIODIC)
            wm.cancelUniqueWork(TRIGGER)
            return
        }
        wm.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, periodic(s))
        enqueueTrigger(s, ExistingWorkPolicy.REPLACE)
    }

    /** The regular check. [later]: the first one after six hours instead of at once. */
    private fun periodic(s: AppSettings, later: Boolean = false) = PeriodicWorkRequestBuilder<BackupWorker>(6, TimeUnit.HOURS)
        .setConstraints(constraints(s))
        .setInputData(workDataOf(BackupWorker.KEY_MODE to BackupWorker.MODE_AUTO))
        .addTag(TAG)
        .apply { if (later) setInitialDelay(6, TimeUnit.HOURS) }
        .build()

    /** Runs a backup soon after new photos appear (re-armed after each run). */
    suspend fun scheduleTrigger() {
        val s = settings.current()
        if (s.backupEnabled) enqueueTrigger(s, ExistingWorkPolicy.APPEND_OR_REPLACE)
    }

    private fun enqueueTrigger(s: AppSettings, policy: ExistingWorkPolicy) {
        val base = constraints(s)
        val c = Constraints.Builder()
            .setRequiredNetworkType(base.requiredNetworkType)
            .setRequiresCharging(base.requiresCharging())
            .setRequiresBatteryNotLow(true)
            .addContentUriTrigger(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true)
            .addContentUriTrigger(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true)
            .setTriggerContentUpdateDelay(Duration.ofSeconds(20))
            .setTriggerContentMaxDelay(Duration.ofMinutes(2))
            .build()
        val req = OneTimeWorkRequestBuilder<BackupWorker>()
            .setConstraints(c)
            .setInputData(workDataOf(BackupWorker.KEY_MODE to BackupWorker.MODE_TRIGGER))
            .addTag(TAG)
            .build()
        wm.enqueueUniqueWork(TRIGGER, policy, req)
    }

    /** "Back up now": runs whatever the settings, as soon as there's a connection. */
    fun backupNow() {
        com.vknxworks.immichctrl.data.NotifyPermission.want()
        val req = OneTimeWorkRequestBuilder<BackupWorker>()
            .setConstraints(anyNetwork())
            .setInputData(workDataOf(BackupWorker.KEY_MODE to BackupWorker.MODE_MANUAL, BackupWorker.KEY_ACCOUNT to activeKey()))
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag(TAG)
            .build()
        scope.launch {
            // A run that waits for its next try, which can take hours, makes way for this one; only a running one stays.
            val running = wm.getWorkInfosForUniqueWorkFlow(MANUAL).first().any { it.state == WorkInfo.State.RUNNING }
            wm.enqueueUniqueWork(MANUAL, if (running) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.REPLACE, req)
        }
    }

    /** Uploads specific photos from this phone (picked in the app), whatever the backup settings. */
    fun uploadLocal(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        com.vknxworks.immichctrl.data.NotifyPermission.want()
        // WorkManager input is capped at 10 KB, so big selections go as several jobs.
        ids.chunked(500).forEach { chunk ->
            val req = OneTimeWorkRequestBuilder<BackupWorker>()
                .setConstraints(anyNetwork())
                .setInputData(
                    workDataOf(
                        BackupWorker.KEY_MODE to BackupWorker.MODE_ITEMS,
                        BackupWorker.KEY_IDS to chunk.toLongArray(),
                        BackupWorker.KEY_ACCOUNT to activeKey(),
                    ),
                )
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .addTag(TAG)
                .build()
            wm.enqueue(req)
        }
    }

    /** Files everything backed up from this phone into server albums named like the phone's albums. */
    fun syncAlbumsNow() {
        val req = OneTimeWorkRequestBuilder<BackupWorker>()
            .setConstraints(anyNetwork())
            .setInputData(workDataOf(BackupWorker.KEY_MODE to BackupWorker.MODE_SYNC_ALBUMS, BackupWorker.KEY_ACCOUNT to activeKey()))
            .addTag(TAG)
            .build()
        wm.enqueue(req)
    }

    /**
     * The account a job is queued for. Jobs can wait (e.g. for a connection) while the user switches
     * account or signs out; the worker then refuses to send them anywhere else.
     */
    private fun activeKey(): String? = sessions.active.value?.account?.key

    /** Set by "Stop" until the next run: Android only says from version 12 on why a run was ended, and a changed setting ends one too. */
    @Volatile
    var stoppedByYou = false

    /** "Stop": ends the run that is going on. Automatic backup stays on, for the next new photos and the next regular check. */
    fun cancel() {
        stoppedByYou = true
        wm.cancelUniqueWork(MANUAL)
        scope.launch {
            val s = settings.current()
            if (!s.backupEnabled) {
                wm.cancelUniqueWork(TRIGGER)
                return@launch
            }
            enqueueTrigger(s, ExistingWorkPolicy.REPLACE)
            if (wm.getWorkInfosForUniqueWorkFlow(PERIODIC).first().any { it.state == WorkInfo.State.RUNNING }) {
                wm.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, periodic(s, later = true))
            }
        }
    }

    /**
     * Uploads files another app shared to ImmichCtrl. They're copied into the app first (the share
     * grant doesn't outlast the screen that received it), then uploaded in the background.
     */
    suspend fun uploadShared(uris: List<Uri>, albumId: String? = null): Int = withContext(Dispatchers.IO) {
        val account = activeKey() ?: return@withContext 0
        com.vknxworks.immichctrl.data.NotifyPermission.want()
        val dir = File(context.cacheDir, "incoming/${UUID.randomUUID()}").apply { mkdirs() }
        val paths = uris.mapIndexedNotNull { i, uri ->
            runCatching {
                // The name comes from the other app: make it one safe path segment, and unique.
                val name = com.vknxworks.immichctrl.data.share.Exporter.safeFileName(displayName(uri), "shared-${System.currentTimeMillis()}")
                val target = File(File(dir, "$i").apply { mkdirs() }, name)
                context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { input.copyTo(it) } } ?: return@runCatching null
                target.absolutePath
            }.getOrNull()
        }
        if (paths.isEmpty()) return@withContext 0
        // WorkManager input is capped at 10 KB, so many files go as several jobs.
        paths.chunked(40).forEach { chunk ->
            val req = OneTimeWorkRequestBuilder<BackupWorker>()
                // (Not on a Wi-Fi without internet: what a page in between answered would count, and the copy of the file is gone then.)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(
                    workDataOf(
                        BackupWorker.KEY_MODE to BackupWorker.MODE_SHARED,
                        BackupWorker.KEY_FILES to chunk.toTypedArray(),
                        BackupWorker.KEY_ALBUM to albumId,
                        // Confirmed for this account: never uploaded to whichever account is active later.
                        BackupWorker.KEY_ACCOUNT to account,
                    ),
                )
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .addTag(TAG)
                .build()
            wm.enqueue(req)
        }
        paths.size
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment

    /** How much of the selected albums is on the server, for the active account. */
    suspend fun counts(): BackupCounts = withContext(Dispatchers.IO) {
        val s = settings.current()
        val account = sessions.active.value?.account?.key ?: return@withContext BackupCounts(0, 0)
        if (!LocalMedia.hasPermission(context)) return@withContext BackupCounts(0, 0)
        val rules = BackupRules.of(s)
        val items = LocalMedia.items(context, if (s.backupEverything) null else s.backupAlbums, s.excludedAlbums, s.backupVideos)
            .filter { rules.wants(it.isVideo, it.size, it.takenMs) }
        val done = db.uploaded(account)
        BackupCounts(items.size, items.count { db.isDone(done, it) }, reports.last(account), reports.albumsLeft(account))
    }

    /** The last backup of the albums kept something back that still isn't on the server. In the server's trash and waiting for Wi-Fi are no trouble. */
    suspend fun keptBack(): Boolean = withContext(Dispatchers.IO) {
        val account = sessions.active.value?.account?.key ?: return@withContext false
        val last = reports.last(account) ?: return@withContext false
        if (!last.trouble) return@withContext false
        Why.NO_PHOTO_ACCESS in last.why && !LocalMedia.hasPermission(context) || counts().remaining > 0
    }

    suspend fun resetRecord() = withContext(Dispatchers.IO) {
        sessions.active.value?.account?.key?.let { db.reset(it) }
    }

    companion object {
        const val TAG = "backup"
        private const val PERIODIC = "backup-periodic"
        private const val TRIGGER = "backup-trigger"
        private const val MANUAL = "backup-now"
    }
}
