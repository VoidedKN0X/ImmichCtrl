package com.vknxworks.immichctrl.data.backup

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.exifinterface.media.ExifInterface
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.vknxworks.immichctrl.data.auth.RefusedNotice
import com.vknxworks.immichctrl.data.net.behindSignInPage
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.createStack
import com.vknxworks.immichctrl.data.api.asset
import com.vknxworks.immichctrl.data.api.ApiException
import com.vknxworks.immichctrl.data.api.ApiJson
import com.vknxworks.immichctrl.data.api.ImmichClient
import com.vknxworks.immichctrl.data.api.UploadResultDto
import com.vknxworks.immichctrl.data.api.addToAlbum
import com.vknxworks.immichctrl.data.api.albums
import com.vknxworks.immichctrl.data.api.createAlbum
import com.vknxworks.immichctrl.data.api.forUploads
import com.vknxworks.immichctrl.data.api.formatUploadDuration
import com.vknxworks.immichctrl.data.api.majorVersion
import com.vknxworks.immichctrl.data.api.serverVersion
import com.vknxworks.immichctrl.data.api.uploadCheck
import com.vknxworks.immichctrl.data.timeline.Sources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.vknxworks.immichctrl.Strings

/**
 * Uploads new photos and videos from the chosen phone albums, or files shared to the app.
 * Each batch is checked against the server first (by SHA-1), so nothing already in Immich is sent again.
 */
class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val c = applicationContext.container
        if (behindSignInPage(applicationContext)) return Result.retry()
        // The settings can't be read, and the accounts with them: nothing is known of them now.
        if (!c.sessions.loadedOrNot()) return Result.retry()
        // The saved sign-in can't be opened (now): the backup waits for it.
        val session = c.sessions.active.value ?: return if (c.sessions.shut.value != null) Result.retry() else Result.success()
        val mode = inputData.getString(KEY_MODE) ?: MODE_AUTO
        // Queued for one account (e.g. photos the user agreed to upload to it): if another account is
        // active by now, or that one was signed out, upload nothing rather than send them elsewhere.
        val queuedFor = inputData.getString(KEY_ACCOUNT)
        if (queuedFor != null && queuedFor != session.account.key) {
            if (mode == MODE_SHARED) deleteSharedCopies()
            return Result.success()
        }
        return lock.withLock {
            try {
                // Refused before, and still the same sign-in: only a tap asks again. What was said about it stays.
                if ((mode == MODE_AUTO || mode == MODE_TRIGGER) && c.sessions.refusedSignIns.stands(session.client)) {
                    // Another check may have been refused first (the one for admins): then nobody has said yet that the backup waits.
                    val s = c.settings.current()
                    if (s.backupEnabled && (s.backupAccount ?: session.account.key) == session.account.key) RefusedNotice.tell(applicationContext, session.client, CHANNEL)
                    return@withLock Result.success()
                }
                runCatching {
                    val v = session.client.serverVersion().toString()
                    session.client.serverMajor = majorVersion(v) ?: session.client.serverMajor
                }
                when (mode) {
                    MODE_SHARED -> uploadShared(session.client)
                    MODE_SYNC_ALBUMS -> {
                        c.backupReports.saveAlbumsLeft(session.account.key, !syncAlbums(session.client, session.account.key, null))
                        Result.success()
                    }
                    else -> backup(session.client, session.account.key, mode)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Never Result.failure(): WorkManager then also drops the run that waits behind this one, the one for new
                // photos, and automatic backup would stop without a word.
                if (mode in OF_THE_ALBUMS) c.backupReports.save(session.account.key, BackupReport(System.currentTimeMillis(), mapOf(Why.of(e) to 1)))
                Result.success()
            } finally {
                if (mode == MODE_TRIGGER) c.backup.scheduleTrigger()
            }
        }
    }

    // ---------------- Phone albums ----------------

    private suspend fun backup(client: ImmichClient, accountKey: String, mode: String): Result {
        val c = applicationContext.container
        val settings = c.settings.current()
        if (mode != MODE_MANUAL && mode != MODE_ITEMS && !settings.backupEnabled) return Result.success()
        // Automatic backup belongs to the account it was turned on for: switching to (or signing in
        // to) another account or server must never start uploading the phone's photos there.
        if (mode == MODE_AUTO || mode == MODE_TRIGGER) {
            val owner = settings.backupAccount
            if (owner == null) {
                // Set up before backups remembered their account: it was the account in use then.
                c.settings.update { it.copy(backupAccount = accountKey) }
            } else if (owner != accountKey) {
                return Result.success()
            }
        }
        // What this run ends in is kept for the Backup page. Photos picked by hand are only told in the notification.
        val ofTheAlbums = mode in OF_THE_ALBUMS
        val tally = BackupTally()
        fun keepReport() {
            if (!ofTheAlbums) return
            val report = tally.report(System.currentTimeMillis())
            c.backupReports.save(accountKey, report)
            // Nothing stayed behind: when the same problem comes back later, it is news again.
            if (report.why.isEmpty()) recheckPrefs().edit().remove("last_problems").apply()
        }
        if (!LocalMedia.hasPermission(applicationContext)) {
            tally.add(Why.NO_PHOTO_ACCESS)
            keepReport()
            return Result.success()
        }

        // The backup rules (video size, "taken since", videos on Wi-Fi only) don't apply to photos picked by hand.
        val rules = BackupRules.of(settings)
        val metered = isMetered()
        val items = withContext(Dispatchers.IO) {
            if (mode == MODE_ITEMS) {
                // Specific photos picked in the app ("Upload" on phone-only photos).
                LocalMedia.itemsByIds(applicationContext, inputData.getLongArray(KEY_IDS)?.toList().orEmpty())
            } else {
                LocalMedia.items(
                    applicationContext,
                    if (settings.backupEverything) null else settings.backupAlbums,
                    settings.excludedAlbums,
                    settings.backupVideos,
                ).filter { rules.wants(it.isVideo, it.size, it.takenMs) }
            }
        }
        val done = withContext(Dispatchers.IO) { c.backupDb.uploaded(accountKey) }
        // Once after updating: everything noted as backed up by earlier versions is asked about again, because those
        // also noted files the server had refused or holds in its trash. Their checksums are kept, so this is quick.
        val recheck = mode != MODE_ITEMS && !recheckDone(accountKey)
        val pending = if (recheck) items else items.filterNot { c.backupDb.isDone(done, it) }
        // Videos that have to wait for Wi-Fi stay pending; the next run on Wi-Fi sends them.
        val todo = if (mode == MODE_ITEMS) pending else pending.filter { rules.allowedNow(it.isVideo, metered) }
        tally.add(Why.WAITS_FOR_WIFI, pending.size - todo.size)
        if (todo.isEmpty()) {
            keepReport()
            return Result.success(workDataOf(KEY_UPLOADED to 0))
        }
        c.backup.stoppedByYou = false
        // If Android ends the app half-way, nothing below is reached: until then the last run counts as cut off.
        if (ofTheAlbums) c.backupReports.save(accountKey, BackupReport(System.currentTimeMillis(), mapOf(Why.CUT_OFF to todo.size)))
        try {
            return backup(client, accountKey, settings, todo, tally, recheck, all = todo.size == pending.size, done)
        } catch (e: kotlinx.coroutines.CancellationException) {
            tally.add(whyStopped())
            throw e
        } finally {
            keepReport()
        }
    }

    private fun whyStopped() = if (applicationContext.container.backup.stoppedByYou) Why.STOPPED else Why.CUT_OFF

    /** Sends [todo] and counts in [tally] what stays behind. [all]: nothing was left out of [todo] to wait for Wi-Fi. */
    private suspend fun backup(
        client: ImmichClient, accountKey: String, settings: com.vknxworks.immichctrl.data.settings.AppSettings, todo: List<LocalItem>,
        tally: BackupTally, recheck: Boolean, all: Boolean, done: Map<Long, Pair<Long, Long>>,
    ): Result {
        val c = applicationContext.container

        startForeground(0, todo.size, null)
        val parallel = settings.backupParallel.coerceIn(1, BackupRules.MAX_PARALLEL)
        val synced = HashMap<String, MutableList<String>>() // phone album name -> server ids, for album sync
        // What each photo was on the server before this run, to put an edited one on top of it.
        val before = if (settings.stackEdited) withContext(Dispatchers.IO) { c.backupDb.remoteIds(accountKey) } else emptyMap()
        val edited = ArrayList<Triple<LocalItem, String, String>>()
        var uploaded = 0
        var skipped = 0
        /** Notes [item] as backed up only when the server has it safely; says what it was otherwise. */
        fun record(item: LocalItem, copy: ServerCopy, assetId: String?, fresh: Boolean) {
            when (copy) {
                ServerCopy.SAFE -> {
                    c.backupDb.markUploaded(accountKey, item, assetId)
                    assetId?.let { synced.getOrPut(item.bucketName) { ArrayList() } += it }
                    // Until they are in their albums: the run can be ended before that.
                    if (settings.albumSync && assetId != null) c.backupReports.saveAlbumsLeft(accountKey, true)
                    val old = before[item.id]
                    if (fresh && assetId != null && old != null && old != assetId) edited += Triple(item, assetId, old)
                    if (fresh) uploaded++ else if (!c.backupDb.isDone(done, item)) skipped++
                }
                ServerCopy.IN_TRASH -> { c.backupDb.forget(accountKey, listOf(item.id)); tally.add(Why.IN_TRASH) }
                else -> { c.backupDb.forget(accountKey, listOf(item.id)); tally.add(Why.REFUSED) }
            }
        }
        val processed = AtomicInteger(0)
        // Set by the first upload that loses the connection or the sign-in, so the ones still waiting don't each try too.
        val lost = AtomicBoolean(false)
        // What an earlier run left out of the albums stays left out, whatever comes of this one.
        val leftBefore = c.backupReports.albumsLeft(accountKey)
        /** Files this run's photos. False: they aren't all in their albums. */
        suspend fun file(): Boolean {
            if (!settings.albumSync || synced.isEmpty()) return true
            val filed = !client.refused && syncAlbums(client, accountKey, synced)
            c.backupReports.saveAlbumsLeft(accountKey, leftBefore || !filed)
            return filed
        }
        /** The run ends here because of [why]: later again by itself, except when only you can do something about it. */
        suspend fun end(why: Why): Result {
            val filed = file()
            // It says that the sign-in is refused: no second notification about that.
            if (finish(uploaded, skipped, tally, filed) && why == Why.SIGNED_OUT && c.sessions.refusedSignIns.stands(client)) c.sessions.refusedSignIns.told(client)
            return if (why == Why.NO_CONNECTION || why == Why.WEB_PAGE || why == Why.SERVER_ERROR) Result.retry() else Result.success()
        }
        /** The server couldn't be asked about the files, so none of the ones left is sent. */
        suspend fun endUnasked(why: Why): Result {
            tally.add(why, if (why.whole) 1 else todo.size - processed.get())
            return end(why)
        }
        val gate = Semaphore(parallel)
        val inParts = ResumableUpload(client, applicationContext.getSharedPreferences("upload_parts", Context.MODE_PRIVATE), accountKey)
        for (batch in todo.chunked(BATCH)) {
            if (isStopped) {
                tally.add(whyStopped())
                break
            }
            val hashes = withContext(Dispatchers.IO) {
                batch.associateWith { item -> c.backupDb.cachedHash(item) ?: LocalMedia.sha1(applicationContext, item.uri)?.also { c.backupDb.saveHash(item, it) } }
            }
            val known = hashes.filterValues { it != null }
            val check = try {
                client.uploadCheck(known.map { (item, sha) -> item.id.toString() to sha!! })
            } catch (e: IOException) {
                return endUnasked(Why.of(e))
            } catch (e: ApiException) {
                return endUnasked(Why.of(e))
            } catch (e: IllegalArgumentException) {
                // An answer that isn't Immich's.
                return endUnasked(Why.SERVER_ERROR)
            }
            val results = check.results.associateBy { it.id }
            val toUpload = ArrayList<Pair<LocalItem, String>>()
            for (item in batch) {
                val sha = hashes[item]
                if (sha == null) {
                    processed.incrementAndGet()
                    tally.add(Why.UNREADABLE)
                    continue
                }
                val r = results[item.id.toString()]
                val copy = ServerAnswers.ofCheck(r)
                if (copy != ServerCopy.WANTED) {
                    // Already on the server and safe there: noted. In its trash, or refused: not noted, so it is
                    // asked about again next time and never counts as backed up.
                    processed.incrementAndGet()
                    record(item, copy, r?.assetId, fresh = false)
                    continue
                }
                // The server doesn't have it, whatever was noted before. Without the note it is tried again until it's there,
                // also when this upload fails.
                if (c.backupDb.isDone(done, item)) c.backupDb.forget(accountKey, listOf(item.id))
                toUpload += item to sha
            }
            // Up to [parallel] uploads at once; each reports how it ended and the results are recorded afterwards.
            val outcomes: List<Outcome> = coroutineScope {
                toUpload.map { (item, sha) ->
                    async {
                        gate.withPermit {
                            if (isStopped || lost.get()) {
                                Outcome.NotTried
                            } else {
                                val n = processed.incrementAndGet()
                                setProgressAsync(workDataOf(KEY_DONE to n, KEY_TOTAL to todo.size, KEY_CURRENT to item.name))
                                notifyProgress(n, todo.size, item.name)
                                try {
                                    val result = inParts.send(item.name, item.size, item.takenMs, item.modifiedMs, item.isFavorite, sha) { LocalMedia.open(applicationContext, item.uri) }
                                        ?: upload(client, item.name, item.mime, item.size, item.takenMs, item.modifiedMs, item.isFavorite,
                                        item.durationMs, sha, deviceAssetId = "${item.id}-${item.size}") { LocalMedia.open(applicationContext, item.uri) }
                                    tally.expected()
                                    Outcome.Done(item, result.id, sha, ServerAnswers.ofUpload(result))
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    throw e
                                } catch (e: ApiException) {
                                    tally.expected()
                                    val why = Why.of(e)
                                    if (why.whole) {
                                        lost.set(true)
                                        Outcome.Lost(why)
                                    } else Outcome.Failed(why)
                                } catch (e: IOException) {
                                    tally.expected()
                                    if (LocalReadException.isCause(e)) {
                                        // The file on the phone couldn't be read (deleted, moved, changed size):
                                        // this one fails, the rest of the backup goes on.
                                        return@withPermit Outcome.Failed(Why.UNREADABLE)
                                    }
                                    // Lost the connection: try again later, keeping what's done.
                                    lost.set(true)
                                    Outcome.Lost(Why.of(e))
                                } catch (e: Exception) {
                                    // Nobody thought of this one. It must not keep all the files after it from being
                                    // backed up, at the same place every time.
                                    if (tally.unexpected(item.name, e)) {
                                        lost.set(true)
                                        Outcome.Lost(Why.OTHER)
                                    } else Outcome.Counted
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
            // "The server has this already" doesn't say whether that copy is in its trash: ask before noting anything.
            val unsure = outcomes.filterIsInstance<Outcome.Done>().filter { it.copy == ServerCopy.ASK }
            var unanswered: Why? = null
            val asked = if (unsure.isEmpty()) emptyMap() else try {
                client.uploadCheck(unsure.map { it.item.id.toString() to it.sha }).results.associateBy { it.id }
            } catch (e: IOException) {
                unanswered = Why.of(e)
                null
            } catch (e: ApiException) {
                unanswered = Why.of(e)
                null
            } catch (e: IllegalArgumentException) {
                unanswered = Why.SERVER_ERROR
                null
            }
            val ends = tally.afterUploads(outcomes.firstNotNullOfOrNull { (it as? Outcome.Lost)?.why }, unanswered, unsure.size)
            for (o in outcomes) {
                when (o) {
                    is Outcome.Done -> when (o.copy) {
                        ServerCopy.ASK -> {
                            // No answer: nothing is noted; the next run asks again.
                            val r = asked?.get(o.item.id.toString())
                            if (asked != null) record(o.item, if (r == null) ServerCopy.REFUSED else ServerAnswers.ofCheck(r), r?.assetId, fresh = false)
                        }
                        else -> record(o.item, o.copy, o.id, fresh = true)
                    }
                    is Outcome.Failed -> tally.add(o.why)
                    is Outcome.Lost, Outcome.Counted, Outcome.NotTried -> Unit
                }
            }
            // The edited photo itself is safe by now, whatever comes of this.
            edited.forEach { (item, new, old) -> stackOnOriginal(client, item, new, old) }
            edited.clear()
            if (ends != null) return end(ends)
        }
        // Everything was asked about (nothing skipped for Wi-Fi, not stopped half-way): the one-time check is done.
        if (recheck && !isStopped && all) markRecheckDone(accountKey)
        finish(uploaded, skipped, tally, file())
        return Result.success(workDataOf(KEY_UPLOADED to uploaded, KEY_FAILED to tally.failed))
    }

    /**
     * Puts the edited photo on top of the one backed up before. The phone's number for a photo can be given to another
     * one later, so the server's photo must have the same name and be from the same time.
     */
    private suspend fun stackOnOriginal(client: ImmichClient, item: LocalItem, new: String, old: String) {
        try {
            if (sameBeforeEdit(client.asset(old), item.name, item.takenMs)) client.createStack(listOf(new, old))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Both photos are on the server, only next to each other.
        }
    }

    /** How one upload ended. */
    private sealed interface Outcome {
        data class Done(val item: LocalItem, val id: String, val sha: String, val copy: ServerCopy) : Outcome
        data class Failed(val why: Why) : Outcome
        data class Lost(val why: Why) : Outcome
        /** Stays behind, and is counted already. */
        data object Counted : Outcome
        data object NotTried : Outcome
    }

    /** True on mobile data and other connections Android counts as metered. */
    private fun isMetered(): Boolean = runCatching {
        applicationContext.getSystemService(android.net.ConnectivityManager::class.java)?.isActiveNetworkMetered == true
    }.getOrDefault(false)

    // ---------------- Album sync ----------------

    /**
     * Puts backed-up photos into server albums named like the phone albums they came from, creating
     * the albums when needed. [only] limits it to this run's uploads; null re-files everything
     * backed up from this phone ("Reorganise into albums"). False: not all of them got into their album.
     */
    private suspend fun syncAlbums(client: ImmichClient, accountKey: String, only: Map<String, List<String>>?): Boolean {
        val c = applicationContext.container
        val byAlbum: Map<String, List<String>> = only ?: withContext(Dispatchers.IO) {
            val remote = c.backupDb.remoteIds(accountKey)
            LocalMedia.itemsByIds(applicationContext, remote.keys)
                .groupBy({ it.bucketName }, { remote[it.id] })
                .mapValues { (_, v) -> v.filterNotNull() }
        }
        if (byAlbum.values.all { it.isEmpty() }) return true
        return try {
            val me = c.sessions.active.value?.account?.userId
            val existing = client.albums().filter { it.ownerUserId == me }.associateBy { it.albumName }
            var all = true
            for ((name, ids) in byAlbum) {
                if (name.isBlank() || ids.isEmpty()) continue
                val album = existing[name] ?: client.createAlbum(name)
                ids.chunked(500).forEach { if (!allFiled(client.addToAlbum(album.id, it))) all = false }
            }
            all
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Album sync is a bonus: the photos themselves are already uploaded, so it is only said.
            false
        }
    }

    private fun recheckPrefs() = applicationContext.getSharedPreferences("backup_state", android.content.Context.MODE_PRIVATE)
    private fun recheckDone(account: String): Boolean = recheckPrefs().getBoolean("rechecked_v1_$account", false)
    private fun markRecheckDone(account: String) = recheckPrefs().edit().putBoolean("rechecked_v1_$account", true).apply()

    /** Tells how it went. False: there was nothing to tell, or notifications aren't allowed. */
    private suspend fun finish(uploaded: Int, skipped: Int, tally: BackupTally, filed: Boolean = true): Boolean {
        val failed = tally.failed
        val inTrash = tally.inTrash
        val news = tally.news
        val kept = tally.kept
        val c = applicationContext.container
        c.local.changed()
        if (uploaded > 0) withContext(Dispatchers.Main) { Sources.refreshAll() }
        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        nm.cancel(NOTIFICATION_ID)
        if (uploaded == 0 && news.isEmpty()) return false
        // The same files that can't be backed up are reported once, not after every automatic run.
        val problems = BackupReport(0, news).encode()
        if (uploaded == 0 && recheckPrefs().getString("last_problems", null) == problems) return false
        recheckPrefs().edit().putString("last_problems", problems).apply()
        val text = buildList {
            if (uploaded > 0) add(Strings.str(R.string.backed_up, uploaded))
            if (skipped > 0) add(Strings.str(R.string.already_on_the_server, skipped))
            if (failed > 0) add(Strings.str(R.string.couldn_t_be_uploaded, failed))
            if (inTrash > 0) add(Strings.str(R.string.in_the_servers_trash, inTrash))
        }.joinToString(", ") + kept.keys.filter { it != Why.IN_TRASH }.joinToString("") { "\n" + Strings.str(it.text) } +
            if (filed) "" else "\n" + Strings.str(R.string.not_all_in_album)
        nm.notify(
            DONE_ID,
            NotificationCompat.Builder(applicationContext, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(androidx.core.content.ContextCompat.getColor(applicationContext, R.color.accent_text))
                .setContentTitle(Strings.str(if (kept.isEmpty()) R.string.backup_finished else R.string.backup_not_complete))
                .setContentText(text.trim())
                .setStyle(NotificationCompat.BigTextStyle().bigText(text.trim()))
                .setAutoCancel(true)
                .build(),
        )
        return nm.areNotificationsEnabled()
    }

    // ---------------- Shared to the app ----------------

    /** Removes this job's copies of shared files (they were only kept to be uploaded). */
    private fun deleteSharedCopies() {
        val incoming = File(applicationContext.cacheDir, "incoming").canonicalFile
        inputData.getStringArray(KEY_FILES).orEmpty().forEach { path ->
            val f = File(path)
            if (!f.canonicalPath.startsWith(incoming.path + File.separator)) return@forEach
            f.delete()
            f.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
        }
    }

    private suspend fun uploadShared(client: ImmichClient): Result {
        val paths = inputData.getStringArray(KEY_FILES).orEmpty()
        val albumId = inputData.getString(KEY_ALBUM)
        if (paths.isEmpty()) return Result.success()
        startForeground(0, paths.size, null)
        val ids = ArrayList<String>()
        val tally = BackupTally()
        val incoming = File(applicationContext.cacheDir, "incoming").canonicalFile
        paths.forEachIndexed { i, path ->
            val f = File(path)
            // Only copies this app made of shared files, never any other file.
            if (!f.canonicalPath.startsWith(incoming.path + File.separator)) return@forEachIndexed
            if (!f.exists()) return@forEachIndexed
            notifyProgress(i + 1, paths.size, f.name)
            try {
                val sha = withContext(Dispatchers.IO) { sha1(f) }
                val mime = mimeFor(f.name)
                val taken = withContext(Dispatchers.IO) { exifTakenMs(f) } ?: f.lastModified()
                val res = upload(client, f.name, mime, f.length(), taken, f.lastModified(), false, 0, sha, deviceAssetId = "shared-$sha") { f.inputStream() }
                tally.expected()
                ids += res.id
                f.delete()
                f.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: ApiException) {
                tally.expected()
                // Won't be retried: don't leave the copy of the photo behind in the app's cache.
                f.delete()
                f.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
                tally.add(Why.of(e))
            } catch (e: IOException) {
                if (!LocalReadException.isCause(e)) return Result.retry()
                // The copy can't be read: retrying won't help, so it counts as failed and is removed.
                f.delete()
                f.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
                tally.expected()
                tally.add(Why.UNREADABLE)
            } catch (e: Exception) {
                // Nobody thought of this one: the others still go up. Like the others that fail, it isn't retried.
                f.delete()
                f.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
                if (tally.unexpected(f.name, e)) {
                    tally.add(Why.OTHER)
                    deleteSharedCopies() // Without them, the ones left are passed over.
                }
            }
        }
        val filed = try {
            albumId == null || ids.isEmpty() || allFiled(client.addToAlbum(albumId, ids))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        finish(ids.size, 0, tally, filed)
        return Result.success(workDataOf(KEY_UPLOADED to ids.size))
    }

    // ---------------- Upload ----------------

    private suspend fun upload(
        client: ImmichClient,
        name: String,
        mime: String,
        size: Long,
        takenMs: Long,
        modifiedMs: Long,
        favorite: Boolean,
        durationMs: Long,
        sha1: String,
        deviceAssetId: String,
        open: () -> InputStream?,
    ): UploadResultDto {
        val file = object : RequestBody() {
            override fun contentType(): MediaType? = mime.toMediaTypeOrNull()
            override fun contentLength(): Long = size
            override fun writeTo(sink: BufferedSink) = writeLocalFile(sink, size, name, open)
        }
        val form = MultipartBody.Builder().setType(MultipartBody.FORM)
        if (client.serverMajor < 3) {
            // Immich 2.x still requires these; 3.x dropped them.
            form.addFormDataPart("deviceAssetId", deviceAssetId)
            form.addFormDataPart("deviceId", deviceId())
        }
        form.addFormDataPart("fileCreatedAt", iso(takenMs))
        form.addFormDataPart("fileModifiedAt", iso(modifiedMs))
        form.addFormDataPart("filename", name)
        form.addFormDataPart("isFavorite", favorite.toString())
        if (durationMs > 0) form.addFormDataPart("duration", formatUploadDuration(durationMs, client.serverMajor))
        form.addFormDataPart("assetData", name, file)
        val req = client.request(client.url("/assets"))
            .header("x-immich-checksum", sha1)
            .post(form.build())
            .build()
        val text = client.executeText(req, client.http.forUploads())
        if (text.trimStart().startsWith("<")) throw com.vknxworks.immichctrl.data.api.WebPageException(Strings.str(R.string.page_answered))
        return try {
            ApiJson.decodeFromString(UploadResultDto.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // An answer that isn't Immich's: this file isn't known to be there.
            throw ApiException(Strings.str(R.string.server_error_2), 500)
        }
    }

    @SuppressLint("HardwareIds")
    private fun deviceId(): String =
        Settings.Secure.getString(applicationContext.contentResolver, Settings.Secure.ANDROID_ID) ?: "immichctrl"

    // ---------------- Notifications ----------------

    private suspend fun startForeground(done: Int, total: Int, name: String?) {
        runCatching { setForeground(foregroundInfo(done, total, name)) }
    }

    private fun notifyProgress(done: Int, total: Int, name: String?) {
        runCatching {
            applicationContext.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(done, total, name))
        }
    }

    private fun notification(done: Int, total: Int, name: String?) =
        NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(androidx.core.content.ContextCompat.getColor(applicationContext, R.color.accent_text))
            .setContentTitle(Strings.str(R.string.backing_up_of, done, total))
            .setContentText(name ?: Strings.str(R.string.checking_what_s_new))
            .setProgress(total, done, total == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            // On the lock screen: progress only, no file names.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(applicationContext, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setColor(androidx.core.content.ContextCompat.getColor(applicationContext, R.color.accent_text))
                    .setContentTitle(Strings.str(R.string.backing_up_photos))
                    .setProgress(total, done, total == 0)
                    .setSilent(true)
                    .build(),
            )
            .build()

    private fun foregroundInfo(done: Int, total: Int, name: String?) =
        ForegroundInfo(NOTIFICATION_ID, notification(done, total, name), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(0, 0, null)

    companion object {
        const val CHANNEL = "backup"
        const val NOTIFICATION_ID = 4101
        const val DONE_ID = 4102
        private const val BATCH = 30

        const val KEY_MODE = "mode"
        const val KEY_FILES = "files"
        const val KEY_ALBUM = "album"
        /** Key of the account a job was queued for; it never runs for any other. */
        const val KEY_ACCOUNT = "account"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
        const val KEY_CURRENT = "current"
        const val KEY_UPLOADED = "uploaded"
        const val KEY_FAILED = "failed"

        const val MODE_AUTO = "auto"
        const val MODE_TRIGGER = "trigger"
        const val MODE_MANUAL = "manual"
        const val MODE_SHARED = "shared"
        const val MODE_ITEMS = "items"
        const val MODE_SYNC_ALBUMS = "sync-albums"
        const val KEY_IDS = "ids"

        /** The runs over the chosen albums: what the Backup page is about. */
        private val OF_THE_ALBUMS = setOf(MODE_AUTO, MODE_TRIGGER, MODE_MANUAL)

        /** One backup at a time, whichever way it was started. */
        private val lock = Mutex()

        private fun iso(ms: Long): String = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(ms))

        fun mimeFor(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "heic", "heif" -> "image/heic"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "dng" -> "image/x-adobe-dng"
            "mp4", "m4v" -> "video/mp4"
            "mov" -> "video/quicktime"
            "webm" -> "video/webm"
            "3gp" -> "video/3gpp"
            "mkv" -> "video/x-matroska"
            else -> "application/octet-stream"
        }

        private fun sha1(f: File): String {
            val md = java.security.MessageDigest.getInstance("SHA-1")
            f.inputStream().use { input ->
                val buf = ByteArray(256 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    md.update(buf, 0, n)
                }
            }
            return android.util.Base64.encodeToString(md.digest(), android.util.Base64.NO_WRAP)
        }

        private fun exifTakenMs(f: File): Long? = runCatching {
            val exif = ExifInterface(f)
            val s = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: return null
            LocalDateTime.parse(s, DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss"))
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()
    }
}
