package com.vknxworks.immichctrl

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.vknxworks.immichctrl.data.admin.AdminAlertsWorker
import com.vknxworks.immichctrl.data.api.ImmichClient
import com.vknxworks.immichctrl.data.api.NoAuth
import com.vknxworks.immichctrl.data.api.majorVersion
import com.vknxworks.immichctrl.data.api.AuthType
import com.vknxworks.immichctrl.data.api.ServerConfigDto
import com.vknxworks.immichctrl.data.api.ServerFeaturesDto
import com.vknxworks.immichctrl.data.api.ServerSettings
import com.vknxworks.immichctrl.data.auth.ActiveSession
import com.vknxworks.immichctrl.data.api.serverSettings
import com.vknxworks.immichctrl.data.auth.SessionManager
import com.vknxworks.immichctrl.data.backup.BackupDb
import com.vknxworks.immichctrl.data.backup.BackupManager
import com.vknxworks.immichctrl.data.backup.BackupWorker
import com.vknxworks.immichctrl.data.backup.DeviceActions
import com.vknxworks.immichctrl.data.backup.LocalLibrary
import com.vknxworks.immichctrl.data.net.CleartextPolicy
import com.vknxworks.immichctrl.data.net.LiveUpdates
import com.vknxworks.immichctrl.data.net.NetworkRouter
import com.vknxworks.immichctrl.data.crypto.DataKeyStore
import com.vknxworks.immichctrl.data.crypto.KeystoreWrapper
import com.vknxworks.immichctrl.data.offline.OfflineStore
import com.vknxworks.immichctrl.data.offline.OfflineWorker
import com.vknxworks.immichctrl.data.security.AppLock
import com.vknxworks.immichctrl.data.lock.LockVault
import com.vknxworks.immichctrl.data.settings.SettingsRepository
import com.vknxworks.immichctrl.data.sync.SyncEngine
import com.vknxworks.immichctrl.data.timeline.Sources
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.SocketTimeoutException
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import com.vknxworks.immichctrl.data.net.Heard
import com.vknxworks.immichctrl.data.net.OldConnections
import com.vknxworks.immichctrl.data.net.PictureCalls

/** Manual dependency container; one per process. */
class AppContainer(val context: Context) {
    /**
     * Work that outlives screens (sync, live updates, sign-out clean-up). A failure in one job is ignored
     * instead of taking the whole app down, which would otherwise happen on the way out or in the background.
     */
    val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, _ -> },
    )

    /** Address in use (public or home), extra headers and client certificate for the signed-in account. */
    val router = NetworkRouter(context)

    private val heard = Heard()

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        // Room for all places of the pictures over HTTP/1.1. Kept for a minute: mobile networks forget quiet ones without saying so.
        .connectionPool(okhttp3.ConnectionPool(PictureCalls.PLACES_SMALL, 1, TimeUnit.MINUTES))
        // TLS 1.2 or newer only.
        .connectionSpecs(com.vknxworks.immichctrl.data.net.TlsPolicy.SPECS)
        .sslSocketFactory(router.sslContext.socketFactory, router.trustManager)
        .addInterceptor(router.interceptor)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "ImmichCtrl/${BuildConfig.VERSION_NAME} (Android)")
                    .build(),
            )
        }
        // Images, video and downloads go through this client too: give requests to the signed-in
        // server its credentials, so URLs stay clean (and cacheable) and nothing else ever sees them.
        .addInterceptor { chain ->
            val req = chain.request()
            val client = sessions.active.value?.client
            val needsAuth = client != null &&
                req.tag(NoAuth::class.java) == null &&
                req.header("Authorization") == null &&
                req.header("x-api-key") == null &&
                router.isServer(req.url)
            if (needsAuth) {
                val (h, v) = client!!.authHeader
                chain.proceed(req.newBuilder().header(h, v).build())
            } else {
                chain.proceed(req)
            }
        }
        // Plain HTTP only to the user's own server (after they chose it), never via a redirect from HTTPS.
        .addNetworkInterceptor(CleartextPolicy.interceptor)
        .addNetworkInterceptor(heard)
        // Credentials and proxy headers never follow a redirect to another host.
        .addNetworkInterceptor(router.credentialScope)
        .build()

    /** The way of the pictures: their own places, in the order they are needed. */
    val pictures = PictureCalls(http, heard)
    private val oldConnections = OldConnections(http, pictures)

    val settings = SettingsRepository(context, appScope)

    /** The app lock's PIN, fingerprint key and the key that seals logins while the app is locked. */
    val vault = LockVault(context, "immichctrl")
    val sessions = SessionManager(context, settings, http, appScope, vault)
    val backupDb = BackupDb(context)
    val backupReports = com.vknxworks.immichctrl.data.backup.BackupReports(context)
    val backup = BackupManager(context, settings, sessions, backupDb, backupReports, appScope)
    val local = LocalLibrary(context, backupDb, sessions, settings)
    val device = DeviceActions(context)
    /**
     * The key that encrypts the offline albums' lists at rest. Separate from the keys for logins and the app
     * lock; it's first asked for on a background thread, when the account's offline albums are loaded.
     */
    val dataKey = DataKeyStore(context.filesDir, keyWrapper())

    /**
     * The Keystore wrapper. Debug builds only: a file named `debug-no-keystore` in the app's files folder makes
     * it fail, to test what the app does on a phone whose key storage is broken. Not in release builds.
     */
    private fun keyWrapper(): com.vknxworks.immichctrl.data.crypto.KeyWrapper {
        if (BuildConfig.DEBUG && java.io.File(context.filesDir, "debug-no-keystore").exists()) {
            return object : com.vknxworks.immichctrl.data.crypto.KeyWrapper {
                override fun wrap(plain: ByteArray): ByteArray = throw IllegalStateException("no keystore (debug)")
                override fun unwrap(wrapped: ByteArray): ByteArray = throw IllegalStateException("no keystore (debug)")
            }
        }
        return KeystoreWrapper("immichctrl_data_at_rest")
    }
    val offline = OfflineStore(context, dataKey)
    val appLock = AppLock(context, settings, vault)

    /** Turns the app lock on: the PIN seals the logins from now on (except the one backups need). */
    suspend fun enableLock(pin: String) {
        withContext(Dispatchers.Default) { vault.setUp(pin) }
        settings.update { it.copy(appLock = true) }
        // The PIN counts from here on; what fails now is done at the next unlock.
        runCatching { sessions.reseal() }
        appLock.unlocked()
    }

    /** Turns the app lock off (after the PIN was confirmed): logins go back to Keystore-only encryption. Throws, with the lock still on, when they can't now or the app locked. */
    suspend fun disableLock() {
        vault.turnOff(
            // Still on: sealed again at once. What can't be saved now either is sealed at the next unlock.
            sealAgain = {
                withContext(NonCancellable) {
                    runCatching { settings.update { it.copy(appLock = true) } }
                    runCatching { sessions.reseal() }
                }
            },
        ) {
            sessions.unsealAll()
            settings.update { it.copy(appLock = false) }
        }
    }

    /**
     * The key behind the PIN can't be used any more and the fingerprint doesn't open the lock either. Unlike "Forgot
     * PIN?" everything stays but the saved logins: those were sealed with the lost lock, so ImmichCtrl asks you to sign in
     * again ([SessionManager.shut]). The old lock stays until [pin] is saved, so cut off before that, this can be done again.
     */
    suspend fun replaceLostLock(pin: String): Unit = withContext(Dispatchers.Default) { vault.setUp(pin) }

    /**
     * "Forgot PIN?": the sealed logins can't be decrypted any more, so everything ImmichCtrl keeps goes and it starts over.
     * Started here, finished by the next start of the app ([LockReset]).
     */
    fun forgetEverything() = com.vknxworks.immichctrl.data.lock.LockReset.start(appScope, context, vault) { sessions.endSessions() }
    val live = LiveUpdates(http, appScope)

    /** The phone's copy of the timeline, kept up to date with Immich's sync stream. */
    val sync = SyncEngine(context, appScope) { pictures.goFirst(5_000) }

    /** Server capabilities for the active account (smart search, map, OAuth...). */
    private val _features = MutableStateFlow(ServerFeaturesDto())
    val features: StateFlow<ServerFeaturesDto> = _features.asStateFlow()
    private val _serverConfig = MutableStateFlow(ServerConfigDto())
    val serverConfig: StateFlow<ServerConfigDto> = _serverConfig.asStateFlow()

    /** The server lets apps sign in with a passkey: Immich 4 or newer, and turned on there. */
    private val _passkeys = MutableStateFlow(false)
    val passkeys: StateFlow<Boolean> = _passkeys.asStateFlow()

    /** Something to open, from a notification or another app ("memory:<id>", "asset:<id>", "admin"). */
    val openRequests = MutableStateFlow<String?>(null)

    /** Archiving or moving to the trash can be taken back for a few seconds. */
    val undo = MutableStateFlow<com.vknxworks.immichctrl.ui.components.UndoOffer?>(null)

    /** Photos another app shared to us, waiting for the user to confirm the upload. */
    val pendingUploads = MutableStateFlow<List<Uri>?>(null)

    /** Photos another app asked us to open ("Open with ImmichCtrl"). */
    val externalUris = MutableStateFlow<List<Uri>?>(null)

    init {
        createChannels()
        // The login automatic backup (and admin alerts) use stays usable while the app is locked;
        // every other one is sealed by the app lock.
        sessions.backgroundUse = { acc ->
            val s = settings.settings.value
            (s.backupEnabled && (s.backupAccount == null || s.backupAccount == acc.key)) || (s.adminAlerts && acc.isAdmin)
        }
        appLock.onLocked = { appScope.launch { sessions.onLocked() } }
        appLock.onUnlocking = { sessions.onUnlocked() }
        // The home screen widgets are gone: stop the refresh jobs an earlier version scheduled and delete
        // the small copy of the "On this day" photo it kept for them.
        appScope.launch(Dispatchers.IO) {
            runCatching {
                val work = androidx.work.WorkManager.getInstance(context)
                for (kind in listOf("memories", "random")) {
                    work.cancelUniqueWork("widget-$kind")
                    work.cancelUniqueWork("widget-periodic-$kind")
                }
                work.cancelAllWorkByTag("widget-midnight")
            }
            runCatching { java.io.File(context.cacheDir, "widget").deleteRecursively() }
        }
        appScope.launch {
            settings.settings.map { Triple(it.backupEnabled, it.backupAccount, it.adminAlerts) }
                .distinctUntilChanged()
                .collect {
                    // Not for the careful ones: they know no backup account, and its login would be sealed.
                    settings.real.first { it }
                    runCatching { sessions.reseal() }
                }
        }
        // Share and upload copies of photos never stay in the app's cache for long.
        appScope.launch(Dispatchers.IO) { runCatching { com.vknxworks.immichctrl.data.share.Exporter.cleanUp(context) } }
        // The synced timeline copy changed: open timelines redraw from it. Live updates and edits ask for a sync.
        sync.onChanged = { Sources.reloadAll() }
        Sources.syncHook = {
            if (sync.active) {
                sync.requestSync()
                true
            } else {
                false
            }
        }
        // Signing out leaves nothing of that account's photos on the phone.
        sessions.onSignedOut = { acc ->
            runCatching { sync.forget(acc.key) }
            withContext(Dispatchers.IO) {
                // Each step on its own, so one failing doesn't leave the rest behind.
                runCatching { offline.deleteAccount(acc.key) }
                runCatching { backupDb.reset(acc.key) }
                runCatching { backupReports.forget(acc.key) }
                // Shared by all accounts, so it goes with the last one.
                if (sessions.accounts.value.isEmpty()) runCatching { backupDb.forgetHashes() }
                runCatching { appLock.forgetPin(acc.key) }
                // Automatic backup was for this account: it stops, and doesn't quietly resume if the
                // account (or someone else with the same server address and user id) is added again.
                runCatching {
                    if (settings.current().backupAccount == acc.key) {
                        settings.update { it.copy(backupEnabled = false, backupAccount = null) }
                    }
                }
                runCatching { java.io.File(context.cacheDir, "shared").deleteRecursively() }
                runCatching {
                    val loader = coil3.SingletonImageLoader.get(context)
                    loader.memoryCache?.clear()
                    loader.diskCache?.clear()
                }
                // Map tiles cached by the photo's mini map and the Map screen show where photos were taken.
                withContext(Dispatchers.Main) {
                    runCatching {
                        com.vknxworks.immichctrl.data.net.MapNet.init(context)
                        org.maplibre.android.offline.OfflineManager.getInstance(context).clearAmbientCache(
                            object : org.maplibre.android.offline.OfflineManager.FileSourceCallback {
                                override fun onSuccess() = Unit
                                override fun onError(message: String) = Unit
                            },
                        )
                    }
                }
            }
        }
        local.watchGallery()
        appScope.launch {
            sessions.active.distinctUntilChangedBy { it?.account }.collect { s ->
                val acc = s?.account
                val wasLocal = router.usingLocal.value
                router.configure(acc?.serverUrl, acc?.localUrl, acc?.useLocalUrl == true, acc?.headers.orEmpty(), acc?.clientCert)
                // Same account, other address: live updates move over too.
                if (wasLocal != router.usingLocal.value) live.reconnect()
                s?.client?.extraHeaders = acc?.headers.orEmpty()
            }
        }
        appScope.launch {
            sessions.active.distinctUntilChangedBy { it?.account?.key }.collect { s ->
                Sources.clear()
                offline.setAccount(s?.account?.key)
                local.changed()
                // Never another server's settings (its map provider, external domain for shared links...).
                _features.value = ServerFeaturesDto()
                _serverConfig.value = ServerConfigDto()
                _passkeys.value = false
                if (s == null) return@collect
                sessions.refusedSignIns.untilWorthAsking(s.client)
                val major = majorVersion(s.account.serverVersion)
                runCatching { s.client.serverSettings(major, signedIn = true) }.onSuccess { learn(s, major, it) }
            }
        }
        // By client, not by account: after signing in again it is the same account, but the old client stays refused.
        sessions.refusedSignIns.onAgain = live::again
        appScope.launch {
            var before: String? = null
            sessions.active.distinctUntilChangedBy { it?.client }.collect { s ->
                live.setClient(s?.client)
                // The same account signed in again: what is open may still show what the refused sign-in got.
                if (s != null && s.account.key == before) withContext(Dispatchers.Main) { Sources.refreshAll() }
                before = s?.account?.key
            }
        }
        // Offline albums whose list can't be opened: asked again, and with the key lost, their lists are fetched again.
        appScope.launch(Dispatchers.IO) {
            offline.shut.map { it.isNotEmpty() }.distinctUntilChanged().collectLatest { some ->
                if (!some) return@collectLatest
                for (pause in listOf(1_000L, 4_000L, 15_000L, 60_000L)) {
                    delay(pause)
                    offline.tryAgain()
                }
                offline.fetchLists()
            }
        }
        // A new login for the same account (signed in again) gets its own sync session on the server too.
        appScope.launch {
            sessions.active.distinctUntilChangedBy { it?.account?.key to it?.client }.collectLatest { s ->
                if (s != null) sessions.refusedSignIns.untilWorthAsking(s.client)
                sync.setSession(s)
            }
        }
        // Admin alerts run only while an admin account is signed in and they're turned on.
        appScope.launch {
            // Only once the accounts and settings were read: before that nobody seems signed in, and the check that
            // just started this process would stop itself. With the sign-in only locked, the schedule stays as it is.
            sessions.ready.first { it }
            combine(sessions.active, sessions.accounts, settings.stored) { s, all, st ->
                if (s == null && all.isNotEmpty() && st.adminAlerts) null else s?.account?.isAdmin == true && st.adminAlerts
            }
                .filterNotNull()
                .distinctUntilChanged()
                .catch { }
                .collect { AdminAlertsWorker.schedule(context, it) }
        }
        appScope.launch(Dispatchers.Main) {
            oldConnections.watch(context, appScope)
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                private var inFront = false

                override fun onStart(owner: LifecycleOwner) {
                    inFront = true
                    sessions.refusedSignIns.appOpened()
                    appScope.launch(Dispatchers.Main) {
                        // By itself: closing a dead connection can take long, and the rest doesn't wait for it more than a second.
                        val drop = appScope.launch(Dispatchers.IO) { runCatching { oldConnections.drop() } }
                        withTimeoutOrNull(1_000) { drop.join() }
                        if (!inFront) return@launch
                        live.setForeground(true)
                        // Catch up on what changed while the app was away.
                        sync.requestSync()
                    }
                    appScope.launch { appLock.onForeground() }
                }

                override fun onStop(owner: LifecycleOwner) {
                    inFront = false
                    live.setForeground(false)
                    appLock.onBackground()
                }
            })
        }
    }

    private fun learn(s: ActiveSession, major: Int?, said: ServerSettings) {
        _features.value = said.features
        _serverConfig.value = said.config
        _passkeys.value = (major ?: 0) >= 4 && s.account.authType != AuthType.API_KEY && said.passkeys == true
    }

    /**
     * Asks the server now what it has turned on: [features] is as old as the start of the app. Throws when no answer about
     * the trash comes in 10 s; false when another account is in use meanwhile.
     */
    suspend fun askServerSettings(): Boolean {
        val s = sessions.active.value ?: return false
        val major = majorVersion(s.account.serverVersion)
        val said = withTimeoutOrNull(10_000) { s.client.serverSettings(major, signedIn = true, forTrash = true) } ?: throw SocketTimeoutException()
        if (sessions.active.value?.client !== s.client) return false
        learn(s, major, said)
        return true
    }

    /**
     * Switches the signed-in account to its home address ([useLocal]) or its public address, because the
     * user asked to, and waits until requests go there. The app never calls this on its own.
     */
    suspend fun useAddress(useLocal: Boolean) {
        val acc = sessions.active.value?.account ?: return
        val target = useLocal && acc.localUrl != null
        sessions.useLocalAddress(acc.key, target)
        withTimeoutOrNull(3_000) { router.usingLocal.first { it == target } }
    }

    /** Client for the signed-in account. Screens are only shown while signed in. */
    val api: ImmichClient
        get() = sessions.active.value?.client ?: error(Strings.str(R.string.not_signed_in))

    val me: String
        get() = sessions.active.value?.account?.userId.orEmpty()

    /** The phone's language changed: give the notification channels their names in the new language. */
    fun languageChanged() = createChannels()

    private fun createChannels() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(BackupWorker.CHANNEL, Strings.str(R.string.backup), NotificationManager.IMPORTANCE_LOW).apply {
                description = Strings.str(R.string.progress_while_photos_and_videos_are)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(OfflineWorker.CHANNEL, Strings.str(R.string.offline_albums), NotificationManager.IMPORTANCE_LOW).apply {
                description = Strings.str(R.string.progress_while_albums_are_saved_for)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(AdminAlertsWorker.CHANNEL, Strings.str(R.string.server_alerts), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = Strings.str(R.string.for_admins_failed_jobs_low_disk)
            },
        )
    }
}

val Context.container: AppContainer
    get() = (applicationContext as ImmichCtrlApp).container
