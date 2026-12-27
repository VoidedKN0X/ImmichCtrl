package com.vknxworks.immichctrl.data.offline

import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.vknxworks.immichctrl.data.net.behindSignInPage
import com.vknxworks.immichctrl.data.net.anyNetwork
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.ApiJson
import com.vknxworks.immichctrl.data.api.Asset
import com.vknxworks.immichctrl.data.api.TimelineQuery
import com.vknxworks.immichctrl.data.api.album
import com.vknxworks.immichctrl.data.api.timeBucket
import com.vknxworks.immichctrl.data.api.timeBuckets
import com.vknxworks.immichctrl.data.crypto.DataKeyStore
import com.vknxworks.immichctrl.data.crypto.SealedFile
import com.vknxworks.immichctrl.data.crypto.openSealed
import com.vknxworks.immichctrl.data.crypto.sealNew
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl
import okio.buffer
import okio.sink
import java.io.File
import java.security.MessageDigest
import com.vknxworks.immichctrl.Strings

@Serializable
data class OfflineAsset(
    val id: String,
    val isImage: Boolean,
    val ratio: Float,
    val takenAtMs: Long,
    val localOffsetHours: Double,
    val durationMs: Long? = null,
    val thumbhash: String? = null,
    val isFavorite: Boolean = false,
    val ownerId: String = "",
    val file: String,
)

@Serializable
data class OfflineAlbum(
    val albumId: String,
    val name: String,
    val updatedAt: Long = 0,
    val assets: List<OfflineAsset> = emptyList(),
    val complete: Boolean = false,
) {
    val count: Int get() = assets.size
}

/**
 * Albums kept on the phone for viewing without a connection. Photos are stored at preview size
 * (sharp on a phone screen, a fraction of the original's size); videos as Immich's playback version.
 *
 * Each album's list (`album.json`: the album's name and which photos it holds) is encrypted at rest with the
 * app's data key ([SealedFile]); a list from before that is an ordinary file and is read as it is. A list is
 * never written unencrypted: when the phone's key storage gives no key, an album can't be made available offline or
 * updated (the app says so). A list that can't be opened stays as it is until its album is fetched from the server again. The
 * photo and video files themselves are ordinary files: the image loader and the video player open them by path.
 */
class OfflineStore(private val context: Context, private val keys: DataKeyStore) {
    private val _albums = MutableStateFlow<List<OfflineAlbum>>(emptyList())
    val albums: StateFlow<List<OfflineAlbum>> = _albums.asStateFlow()
    private val _shut = MutableStateFlow<List<String>>(emptyList())

    /** Ids of the offline albums whose list can't be opened now. Their files are still there. */
    val shut: StateFlow<List<String>> = _shut.asStateFlow()
    @Volatile private var account: String? = null

    /** Held while an album's list is replaced, so sealing an old list never overwrites a newer one. */
    private val manifestLock = Any()

    /** Each account keeps its own offline albums. Called on a background thread: it can ask the secure hardware for the data key. */
    fun setAccount(key: String?) {
        if (key != null) runCatching { keys.get(create = true) }
        account = key
        reload()
        if (key != null) runCatching { sealLists() }
    }

    /** Asks for the data key once more and reads the lists again. */
    fun tryAgain() {
        keys.reset()
        reload()
    }

    /** The key of these lists is lost: what they said is on the server, so it's fetched from there. Photos already here stay. */
    fun fetchLists() {
        if (keys.state == DataKeyStore.State.BUSY) return
        _shut.value.forEach(::enqueue)
    }

    /**
     * Encrypts the lists that are still ordinary files (saved by an earlier version).
     * Each one is only replaced by an encrypted copy that was written out, read back and compared first; if
     * that fails the ordinary file stays in use and is tried again the next time.
     */
    private fun sealLists() {
        val key = keys.get(create = false) ?: return
        val r = root() ?: return
        r.listFiles()?.forEach { d ->
            val f = File(d, MANIFEST)
            synchronized(manifestLock) {
                if (f.isFile && !SealedFile.isSealed(f)) SealedFile.sealInPlace(key, f, File(d, "$MANIFEST.seal"))
            }
        }
    }

    private fun root(): File? = account?.let { rootFor(it) }

    private fun rootFor(key: String): File {
        val hash = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
        return File(context.filesDir, "offline/$hash")
    }

    /** Signing out removes that account's offline albums from the phone. */
    fun deleteAccount(key: String) {
        rootFor(key).deleteRecursively()
        if (key == account) reload()
    }

    fun dir(albumId: String): File? = root()?.let { r ->
        // Album ids come from the server; never let one point outside this account's folder.
        File(r, albumId).takeIf { albumId.isNotBlank() && it.canonicalFile.parentFile == r.canonicalFile }
    }

    fun reload() {
        val lists = root()?.listFiles().orEmpty().filter { File(it, MANIFEST).isFile }.associate { it.name to read(File(it, MANIFEST)) }
        _albums.value = lists.values.filterNotNull().sortedBy { it.name.lowercase() }
        _shut.value = lists.filterValues { it == null }.keys.sorted()
    }

    /** One album's list, encrypted or ordinary. Null when it can't be read: damaged, or encrypted with a key that can't be had now. */
    private fun read(f: File): OfflineAlbum? = runCatching {
        val bytes = f.readBytes()
        val plain = if (SealedFile.isSealed(bytes)) keys.openSealed(bytes) ?: return null else bytes
        ApiJson.decodeFromString(OfflineAlbum.serializer(), String(plain, Charsets.UTF_8))
    }.getOrNull()

    fun get(albumId: String): OfflineAlbum? = _albums.value.firstOrNull { it.albumId == albumId }

    fun isOffline(albumId: String): Boolean = dir(albumId)?.let { File(it, MANIFEST).exists() } == true

    fun bytes(albumId: String): Long = dir(albumId)?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun totalBytes(): Long = root()?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    /** Saves an album's list. False when it wasn't saved: there is no data key to encrypt it with now. */
    internal fun write(album: OfflineAlbum): Boolean {
        val d = dir(album.albumId) ?: return false
        val sealed = keys.sealNew(ApiJson.encodeToString(OfflineAlbum.serializer(), album).toByteArray(Charsets.UTF_8)) ?: return false
        val saved = runCatching {
            synchronized(manifestLock) {
                d.mkdirs()
                SealedFile.writeAtomic(File(d, MANIFEST), File(d, "$MANIFEST.tmp"), sealed)
            }
        }.isSuccess
        reload()
        return saved
    }

    /**
     * Starts keeping an album offline (or brings an offline album up to date). False when it can't be kept:
     * the phone's key storage gives no key to encrypt its list with.
     */
    fun sync(albumId: String, name: String): Boolean {
        if (!isOffline(albumId) && !write(OfflineAlbum(albumId, name))) return false
        // Downloading shows its progress in a notification.
        com.vknxworks.immichctrl.data.NotifyPermission.want()
        enqueue(albumId)
        return true
    }

    private fun enqueue(albumId: String) {
        val req = OneTimeWorkRequestBuilder<OfflineWorker>()
            .setConstraints(anyNetwork())
            .setInputData(workDataOf(OfflineWorker.KEY_ALBUM to albumId))
            .addTag(OfflineWorker.TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("offline-$albumId", ExistingWorkPolicy.REPLACE, req)
    }

    fun syncAll() { _albums.value.forEach { sync(it.albumId, it.name) } }

    fun remove(albumId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("offline-$albumId")
        dir(albumId)?.deleteRecursively()
        reload()
    }

    /** Offline assets as grid/viewer assets, pointing at their files. */
    fun assets(albumId: String): List<Asset> {
        val a = get(albumId) ?: return emptyList()
        val d = dir(albumId) ?: return emptyList()
        return a.assets.mapNotNull { o ->
            val f = File(d, o.file)
            if (!f.exists()) return@mapNotNull null
            Asset(
                id = o.id,
                isImage = o.isImage,
                ratio = o.ratio,
                isFavorite = o.isFavorite,
                isTrashed = false,
                visibility = "timeline",
                durationMs = o.durationMs,
                thumbhash = o.thumbhash,
                takenAtMs = o.takenAtMs,
                localOffsetHours = o.localOffsetHours,
                livePhotoVideoId = null,
                stackCount = 0,
                ownerId = o.ownerId,
                localUri = Uri.fromFile(f).toString(),
            )
        }
    }

    companion object {
        const val MANIFEST = "album.json"
    }
}

/** Downloads (and tidies up) an offline album's files. */
class OfflineWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext.container
        if (behindSignInPage(applicationContext)) return Result.retry()
        // The settings can't be read, and the accounts with them: nothing is known of them now.
        if (!c.sessions.loadedOrNot()) return Result.retry()
        // Locked, or the saved sign-in can't be opened now: later again.
        val client = c.sessions.active.value?.client ?: return if (c.sessions.accounts.value.isEmpty()) Result.success() else Result.retry()
        val albumId = inputData.getString(KEY_ALBUM) ?: return Result.success()
        val store = c.offline
        val dir = store.dir(albumId) ?: return Result.success()
        if (!store.isOffline(albumId)) return Result.success()
        // The first run is what you tapped; the ones after that come by themselves.
        if (runAttemptCount > 0 && c.sessions.refusedSignIns.stands(client)) return Result.failure()
        return try {
            val album = client.album(albumId)
            val q = TimelineQuery(albumId = albumId)
            val assets = client.timeBuckets(q).flatMap { client.timeBucket(q, it.timeBucket) }
            runCatching { setForeground(info(0, assets.size, album.albumName)) }
            val kept = ArrayList<OfflineAsset>()
            assets.forEachIndexed { i, a ->
                if (isStopped) return Result.retry()
                // The id comes from the server and becomes a file name: never let it point outside the album's folder.
                if (a.id.isEmpty() || !a.id.all { it.isLetterOrDigit() || it == '-' }) return@forEachIndexed
                val file = if (a.isImage) "${a.id}.jpg" else "${a.id}.mp4"
                val target = File(dir, file)
                if (!target.exists() || target.length() == 0L || startsLikePage(target)) {
                    notify(i + 1, assets.size, album.albumName)
                    val url = if (a.isImage) client.thumbnailUrl(a.id, "preview") else client.videoUrl(a.id)
                    val req = client.request(url.toHttpUrl()).build()
                    try {
                        withContext(Dispatchers.IO) {
                            client.executeFile(req).use { resp ->
                                val tmp = File(dir, "$file.part")
                                tmp.sink().buffer().use { it.writeAll(resp.body!!.source()) }
                                tmp.renameTo(target)
                            }
                        }
                    } catch (e: com.vknxworks.immichctrl.data.api.ApiException) {
                        if (client.refused) throw e
                        // One item the server can't give (e.g. a video not transcoded yet) shouldn't stop the album.
                        return@forEachIndexed
                    }
                }
                kept += OfflineAsset(a.id, a.isImage, a.ratio, a.takenAtMs, a.localOffsetHours, a.durationMs, a.thumbhash, a.isFavorite, a.ownerId, file)
            }
            // Remove files for photos no longer in the album.
            val keep = kept.mapTo(HashSet()) { it.file } + OfflineStore.MANIFEST
            dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
            val saved = store.write(OfflineAlbum(albumId, album.albumName, System.currentTimeMillis(), kept, complete = true))
            done()
            if (saved) Result.success() else Result.failure()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            done()
            if (client.refused) Result.failure() else Result.retry()
        }
    }

    private fun notification(done: Int, total: Int, name: String) =
        NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(androidx.core.content.ContextCompat.getColor(applicationContext, R.color.accent_text))
            .setContentTitle(Strings.str(R.string.saving_for_offline, name))
            .setContentText(Strings.str(R.string.of, done, total))
            .setProgress(total, done, total == 0)
            .setOngoing(true)
            .setSilent(true)
            // On the lock screen: no album name.
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(applicationContext, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setColor(androidx.core.content.ContextCompat.getColor(applicationContext, R.color.accent_text))
                    .setContentTitle(Strings.str(R.string.saving_an_album_for_offline))
                    .setProgress(total, done, total == 0)
                    .setSilent(true)
                    .build(),
            )
            .build()

    private fun info(done: Int, total: Int, name: String) =
        ForegroundInfo(NOTIFICATION_ID, notification(done, total, name), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

    private fun notify(done: Int, total: Int, name: String) {
        runCatching { applicationContext.getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(done, total, name)) }
    }

    private fun done() {
        applicationContext.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    override suspend fun getForegroundInfo(): ForegroundInfo = info(0, 0, "album")

    companion object {
        const val TAG = "offline"
        const val KEY_ALBUM = "album"
        const val CHANNEL = "offline"
        private const val NOTIFICATION_ID = 4201
    }
}

/** A web page that an older version saved as a photo or video: fetched again. */
internal fun startsLikePage(file: File): Boolean = runCatching {
    val start = file.inputStream().use { input -> ByteArray(64).let { b -> String(b, 0, input.read(b).coerceAtLeast(0), Charsets.ISO_8859_1) } }
    start.removePrefix("\u00ef\u00bb\u00bf").trimStart().lowercase().let { it.startsWith("<!doctype html") || it.startsWith("<html") }
}.getOrDefault(false)
