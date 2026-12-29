package com.vknxworks.immichctrl.data.auth

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.vknxworks.immichctrl.data.api.ApiException
import com.vknxworks.immichctrl.data.api.ApiJson
import com.vknxworks.immichctrl.data.api.AuthType
import com.vknxworks.immichctrl.data.api.ImmichClient
import com.vknxworks.immichctrl.data.api.LoginResponse
import com.vknxworks.immichctrl.data.api.ServerConfigDto
import com.vknxworks.immichctrl.data.api.ServerFeaturesDto
import com.vknxworks.immichctrl.data.api.login
import com.vknxworks.immichctrl.data.api.logout
import com.vknxworks.immichctrl.data.api.majorVersion
import com.vknxworks.immichctrl.data.api.me
import com.vknxworks.immichctrl.data.api.oauthAuthorize
import com.vknxworks.immichctrl.data.api.oauthCallback
import com.vknxworks.immichctrl.data.api.passkeyLogin
import com.vknxworks.immichctrl.data.api.ping
import com.vknxworks.immichctrl.data.api.serverSettings
import com.vknxworks.immichctrl.data.api.serverVersion
import com.vknxworks.immichctrl.data.net.CleartextPolicy
import com.vknxworks.immichctrl.data.lock.LockVault
import com.vknxworks.immichctrl.data.save
import com.vknxworks.immichctrl.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.security.MessageDigest
import java.security.SecureRandom
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

@Serializable
data class Account(
    val serverUrl: String,
    val userId: String,
    val email: String,
    val name: String,
    val authType: AuthType,
    /** Access token or API key, encrypted with the Keystore. */
    val secretEnc: String,
    val isAdmin: Boolean = false,
    val serverVersion: String? = null,
    /** The server's address on the home network (e.g. http://192.168.0.10:2283), used only while [useLocalUrl] is on. */
    val localUrl: String? = null,
    /**
     * The user picked [localUrl] as the address to use. Never changed by the app itself; accounts saved by
     * older versions (which switched automatically) start on the public address.
     */
    val useLocalUrl: Boolean = false,
    /** Extra headers sent with every request to this server (proxy tokens and the like). */
    val headers: Map<String, String> = emptyMap(),
    /** Alias of a client certificate in Android's certificate store, for servers that require one. */
    val clientCert: String? = null,
    /** [headers] as saved: Keystore-encrypted, since they often hold proxy secrets. Null when they still have to be. */
    val headersEnc: String? = null,
) {
    val key: String get() = "$serverUrl|$userId"
    val serverName: String get() = Uri.parse(serverUrl).host ?: serverUrl
    val isEncrypted: Boolean get() = serverUrl.startsWith("https://", ignoreCase = true)
}

/**
 * This new sign-in with the connection settings of [old], the same account as it was saved: home address, certificate, and
 * the headers unless others were typed. Headers that can't be read any more stay out, or the account could never be opened.
 */
internal fun Account.withConnectionOf(old: Account?): Account = if (old == null) this else copy(
    localUrl = old.localUrl,
    useLocalUrl = old.useLocalUrl,
    clientCert = old.clientCert,
    headers = headers.ifEmpty { old.headers },
    headersEnc = if (headers.isEmpty() && old.headers.isNotEmpty()) old.headersEnc else headersEnc,
)

/**
 * Thrown when HTTPS couldn't be reached for an address typed without a scheme. The UI asks the user
 * whether to try plain HTTP (which sends credentials unencrypted) and probes again with [httpUrl].
 */
class HttpFallbackNeeded(val httpUrl: String, cause: Throwable) :
    Exception(Strings.str(R.string.couldn_t_connect_securely_https_the), cause)

/** What the sign-in screen needs to know about a server before asking for credentials. */
data class ServerProbe(
    val baseUrl: String,
    val headers: Map<String, String> = emptyMap(),
    val features: ServerFeaturesDto,
    val config: ServerConfigDto,
    val version: String?,
    /** Passkeys are turned on at the server (only asked from Immich 4 on). */
    val passkeys: Boolean = false,
)

/** A passkey sign-in for an account that is signed in already: only replaced after a yes. */
class PasskeyReplaces(val account: Account, internal val probe: ServerProbe, internal val login: LoginResponse)

data class ActiveSession(val account: Account, val client: ImmichClient)

/** A saved sign-in that can't be opened. [busy]: the phone's secure storage only doesn't answer now; otherwise its key is lost. */
data class ShutSignIn(val account: Account, val busy: Boolean)

private data class PendingOAuth(val probe: ServerProbe, val state: String, val verifier: String)

/** The list as it is saved. Throws when it is damaged. */
internal fun savedAccounts(text: String): List<Account> = ApiJson.decodeFromString(ListSerializer(Account.serializer()), text)

/** Saved Immich accounts and the active one. Tokens and keys never leave the Keystore-encrypted store. */
class SessionManager(
    private val context: Context,
    private val settings: SettingsRepository,
    private val http: OkHttpClient,
    private val scope: CoroutineScope,
    private val vault: LockVault,
) {
    /**
     * Whether an account's login must stay usable while the app is locked: set by the app for the
     * account automatic backup (or admin alerts) runs for. Every other login is sealed by the app lock.
     */
    var backgroundUse: (Account) -> Boolean = { false }

    /** What the background work must not send again. */
    val refusedSignIns = RefusedSignIn(context.getSharedPreferences("refused_sign_in", Context.MODE_PRIVATE)) { RefusedNotice.cancel(context) }

    private val accountsKey = stringPreferencesKey("accounts")
    private val activeKey = stringPreferencesKey("active_account")
    private val safe = settings.safe
    private val last = settings.lastAccounts

    /** The setting of the lock from before the PIN. See [LastList.find]. */
    private val oldLockKey = booleanPreferencesKey("app_lock")
    private fun mayKeep(prefs: Preferences) = vault.enabled || prefs[oldLockKey] != true

    /** A saved list of accounts that couldn't be read. */
    @Volatile private var damaged: String? = null

    /** The list came from the copy, and couldn't be saved in the settings yet. */
    private var rescued = false

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _active = MutableStateFlow<ActiveSession?>(null)
    val active: StateFlow<ActiveSession?> = _active.asStateFlow()

    private val _shut = MutableStateFlow<ShutSignIn?>(null)

    /** The chosen account's sign-in can't be opened, and so there is no session. It stays saved until you sign in again. */
    val shut: StateFlow<ShutSignIn?> = _shut.asStateFlow()

    private val texts = SavedTexts(
        KeystoreCrypto,
        object : Sealer {
            override val isOpen get() = vault.isOpen
            override fun isSealed(plain: String) = LockVault.isSealed(plain)
            override fun seal(plain: String) = vault.seal(plain)
            override fun open(sealed: String) = vault.open(sealed)
        },
    )

    /** Held while the saved accounts are read, changed or written, so no change gets lost. */
    private val mutex = Mutex()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** Called after an account is signed out, to remove what the app kept for it on the phone. */
    var onSignedOut: (suspend (Account) -> Unit)? = null

    /** Set while the browser is open for an OAuth sign-in. */
    @Volatile private var pendingOAuth: PendingOAuth? = null

    /** Result of an OAuth sign-in that finished in the browser, for the sign-in screen to show. */
    private val _oauthError = MutableStateFlow<String?>(null)
    val oauthError: StateFlow<String?> = _oauthError.asStateFlow()

    @Volatile private var pendingPasskey: PasskeyAsk? = null
    /** Another number once a passkey sign-in doesn't count any more, also while the server is answering it. */
    private val passkeyRun = java.util.concurrent.atomic.AtomicInteger()
    private val _passkeyReplaces = MutableStateFlow<PasskeyReplaces?>(null)
    val passkeyReplaces: StateFlow<PasskeyReplaces?> = _passkeyReplaces.asStateFlow()

    private val httpRule = com.vknxworks.immichctrl.data.net.HttpRule(context)

    init {
        scope.launch { load() }
    }

    private suspend fun load() {
        // Not with the mutex: this waits while the settings can't be read, and unlocking has to work then too.
        // And for the settings themselves: they say which account works in the background.
        settings.real.first { it }
        mutex.withLock {
            loadAccounts()
            runCatching { sealAll() }
        }
        _ready.value = true
    }

    /** Waits until the saved accounts have been read. False: they can't be now, and nothing is known of them. */
    suspend fun loadedOrNot(): Boolean = combine(_ready, safe.unreadable) { ready, not -> if (ready) true else if (not) false else null }.filterNotNull().first()

    /** The saved accounts, or their copy. A list that can't be read is kept under another name, or the next change would take its place. */
    private suspend fun stored(): List<Account> {
        val prefs = safe.data.first()
        val found = last.find(prefs[accountsKey], mayKeep(prefs), ::savedAccounts)
        damaged = found.damaged
        found.damaged?.let { saved -> runCatching { safe.save { it.keepAside(ASIDE, saved, System.currentTimeMillis()) } } }
        rescued = found.fromCopy && runCatching { write(found.list, prefs[activeKey]) }.isFailure
        return found.list
    }

    /** Reads the accounts and opens the chosen one. Call with [mutex] held. */
    private suspend fun loadAccounts() {
        val stored = stored()
        val list = stored.map { it.opened() }
        // Before anything connects: which plain-HTTP addresses were saved before they had to be private.
        httpRule.start(list.flatMap { listOfNotNull(it.serverUrl, it.localUrl) })
        _accounts.value = list
        val chosen = safe.data.first()[activeKey]
        // Accounts saved by older versions kept their headers in plain text: re-save them encrypted.
        if (stored.any { it.headers.isNotEmpty() }) runCatching { persist(list, chosen) }
        val acc = _accounts.value.firstOrNull { it.key == chosen } ?: _accounts.value.firstOrNull()
        if (acc != null) activate(acc) else none()
    }

    private fun none() {
        _active.value = null
        _shut.value = null
    }

    /** "Try again": opens the chosen account once more. */
    suspend fun retry() = mutex.withLock { if (_shut.value != null) loadAccounts() }

    /** The phone's secure storage was busy: asked again by itself, further and further apart. */
    private var asking: Job? = null

    private fun askAgain() {
        if (asking?.isActive == true) return
        asking = scope.launch {
            for (pause in PAUSES) {
                delay(pause)
                mutex.withLock { if (_shut.value?.busy == true) loadAccounts() }
                if (_shut.value?.busy != true) break
            }
        }
    }

    // ---------------- App lock ----------------

    /** The app lock seals this account's login (it isn't needed in the background). */
    private fun sealed(acc: Account): Boolean = vault.enabled && !backgroundUse(acc)

    /**
     * The app lock is being turned off (while unlocked): go back to Keystore-only encryption. Throws when that can't be
     * done now; the lock has to stay on then, or the logins would be lost with it.
     */
    suspend fun unsealAll() = mutex.withLock { save(_accounts.value.map { it.saved(seal = false) }) }

    /**
     * Encrypts something new for saving: with the Keystore, and also with the app lock's key when it seals [acc]. When the
     * app locked in the meantime (a sign-in that finished in the browser), the next unlock seals it.
     */
    private fun storeSecret(acc: Account, plain: String): String = try {
        texts.write(plain, seal = sealed(acc) && vault.isOpen).orEmpty()
    } catch (e: LockedException) {
        texts.write(plain, seal = false).orEmpty()
    }

    /** What the saved secret of [acc] says; the session in memory still has it when the phone's secure storage is busy. */
    private fun secretOf(acc: Account): Secret {
        val saved = texts.read(acc.secretEnc)
        if (saved !is Secret.Unreadable) return saved
        return _active.value?.takeIf { it.account.key == acc.key }?.client?.secret?.let(Secret::Text) ?: saved
    }

    /**
     * The app locked: logins sealed by the app lock are dropped from memory. The account automatic
     * backup runs for stays signed in, so backups keep working.
     */
    suspend fun onLocked() = mutex.withLock {
        // Not read yet: load() still does that, and waiting for it here would hold everything up.
        if (!_ready.value) return@withLock
        // Opened again before this ran: the session stays.
        if (!vault.enabled || vault.isOpen) return@withLock
        // Re-read from disk: what was decrypted for the screens (proxy headers) is forgotten again.
        _accounts.value = stored().map { it.opened() }
        val account = _active.value?.account ?: return@withLock
        when (texts.read(account.secretEnc)) {
            is Secret.Text -> Unit
            Secret.Locked -> _active.value = null
            is Secret.Unreadable -> if (sealed(account)) _active.value = null
        }
    }

    /** The app unlocked: decrypt the logins again and seal or unseal them for what's needed now. */
    suspend fun onUnlocked() = mutex.withLock {
        if (!_ready.value) return@withLock
        // The backup account stayed signed in while locked: keep its session, refresh the list.
        if (_active.value == null) loadAccounts() else _accounts.value = stored().map { it.opened() }
        sealAll()
    }

    /**
     * Brings every saved login in line with the lock: sealed unless it's needed in the background,
     * Keystore-only when the lock is off. Only while unlocked.
     */
    suspend fun reseal() = mutex.withLock { sealAll() }

    /**
     * Saves every login the way it should be now, and with a key of today. One that can't be opened or sealed now stays as
     * it is and doesn't keep the others from it. Call with [mutex] held.
     */
    private suspend fun sealAll() {
        if (_accounts.value.isEmpty() || (vault.enabled && !vault.isOpen)) return
        save(_accounts.value.map { acc -> runCatching { acc.saved(sealed(acc)) }.getOrDefault(acc) })
    }

    /** Throws rather than losing something. */
    private fun Account.saved(seal: Boolean): Account =
        copy(secretEnc = texts.again(secretEnc, seal).orEmpty(), headersEnc = texts.again(headersEnc, seal))

    /** The same accounts with their logins saved another way. */
    private suspend fun save(list: List<Account>) {
        if (list == _accounts.value) return
        persist(list, safe.data.first()[activeKey])
        _active.value?.let { s -> _accounts.value.firstOrNull { it.key == s.account.key }?.let { _active.value = ActiveSession(it.keepHeadersOf(s.account), s.client) } }
    }

    /**
     * "Forgot PIN?": ends the session of every account on its server. True when every server knows; the app lock can
     * have sealed the sign-in, and then there is nothing to tell it with. What's on the phone is erased right after.
     */
    suspend fun endSessions(): Boolean {
        _ready.first { it }
        return _accounts.value.map { acc ->
            // An API key has no session on the server.
            acc.authType == AuthType.API_KEY || runCatching { clientFor(acc)?.logout() ?: error("sealed") }.isSuccess
        }.all { it }
    }

    /**
     * Finds the server and what sign-in methods it offers. An address without a scheme is tried over
     * HTTPS only; if that fails with a connection error (not a TLS/certificate error),
     * [HttpFallbackNeeded] is thrown so the UI can ask before using plain HTTP.
     */
    suspend fun probe(address: String, headers: Map<String, String> = emptyMap()): ServerProbe {
        val raw = address.trim().trimEnd('/')
        val explicit = raw.startsWith("http://", true) || raw.startsWith("https://", true)
        val url = if (explicit) raw else "https://$raw"
        // Plain HTTP to a public address written as numbers: refused right away, with the reason.
        url.toHttpUrlOrNull()?.let { u ->
            if (!u.isHttps && CleartextPolicy.refusesPublic(u, null)) throw ApiException(Strings.str(R.string.http_public_refused, u.host))
        }
        val client = ImmichClient(url, "", AuthType.PASSWORD, http)
        client.extraHeaders = headers
        CleartextPolicy.allowServer(client.baseUrl)
        try {
            val pong = client.ping()
            if (!pong.res.equals("pong", ignoreCase = true)) throw ApiException(Strings.str(R.string.this_doesn_t_look_like_an_immich))
        } catch (e: ApiException) {
            if (e.code == 404) throw ApiException(Strings.str(R.string.no_immich_server_found_at_that))
            throw e
        } catch (e: kotlinx.serialization.SerializationException) {
            throw ApiException(Strings.str(R.string.no_immich_server_found_at_that))
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: java.net.UnknownHostException) {
            throw e
        } catch (e: java.io.IOException) {
            // TLS and certificate failures never lead to HTTP: something answered on the HTTPS port.
            if (explicit) throw e
            if (e.isTlsProblem()) {
                throw ApiException(
                    Strings.str(R.string.tls_failed_try_http, e.message ?: "TLS"),
                )
            }
            // Plain HTTP is no way out for an address on the internet.
            val fallback = "http://$raw".toHttpUrlOrNull()
            if (fallback != null && CleartextPolicy.refusesPublic(fallback, null)) throw e
            throw HttpFallbackNeeded("http://$raw", e)
        }
        val version = runCatching { client.serverVersion().toString() }.getOrNull()
        val major = majorVersion(version)
        val settings = runCatching { client.serverSettings(major, signedIn = false) }.getOrNull()
        return ServerProbe(client.baseUrl, headers, settings?.features ?: ServerFeaturesDto(), settings?.config ?: ServerConfigDto(), version, (major ?: 0) >= 4 && settings?.passkeys == true)
    }

    suspend fun signInWithPassword(probe: ServerProbe, email: String, password: String): Account {
        val anon = ImmichClient(probe.baseUrl, "", AuthType.PASSWORD, http).also { it.extraHeaders = probe.headers }
        val login = anon.login(email.trim(), password)
        return finishLogin(probe, login, AuthType.PASSWORD)
    }

    suspend fun signInWithApiKey(probe: ServerProbe, apiKey: String): Account {
        val client = ImmichClient(probe.baseUrl, apiKey.trim(), AuthType.API_KEY, http).also { it.extraHeaders = probe.headers }
        val me = try {
            client.me()
        } catch (e: ApiException) {
            if (e.code == 401) throw ApiException(Strings.str(R.string.that_api_key_wasn_t_accepted_it)) else throw e
        }
        val draft = Account(
            serverUrl = client.baseUrl,
            userId = me.id,
            email = me.email,
            name = me.name,
            authType = AuthType.API_KEY,
            secretEnc = "",
            isAdmin = me.isAdmin,
            serverVersion = probe.version,
            headers = probe.headers,
        )
        val account = draft.copy(secretEnc = storeSecret(draft, apiKey.trim()))
        add(account, client)
        return account
    }

    /** Starts an OAuth sign-in; returns the URL to open in the browser. */
    suspend fun startOAuth(probe: ServerProbe): String {
        val verifier = randomToken(48)
        val state = randomToken(24)
        val challenge = challengeOf(verifier)
        val anon = ImmichClient(probe.baseUrl, "", AuthType.OAUTH, http).also { it.extraHeaders = probe.headers }
        val url = anon.oauthAuthorize(OAUTH_REDIRECT, state, challenge).url
        // Only ever open a web page in the browser, whatever the server sends.
        val scheme = Uri.parse(url).scheme?.lowercase()
        if (scheme != "https" && scheme != "http") throw ApiException(Strings.str(R.string.the_server_sent_an_invalid_sign_in))
        pendingOAuth = PendingOAuth(probe, state, verifier)
        pendingPasskey = null
        _oauthError.value = null
        return url
    }

    /** Called with the redirect the browser sent back to the app. */
    fun completeOAuth(callback: Uri) {
        val pending = pendingOAuth ?: return
        // Must answer the sign-in this app started (another app could send a made-up redirect).
        if (callback.getQueryParameter("state") != pending.state) return
        pendingOAuth = null
        scope.launch {
            try {
                val anon = ImmichClient(pending.probe.baseUrl, "", AuthType.OAUTH, http).also { it.extraHeaders = pending.probe.headers }
                val login = anon.oauthCallback(callback.toString(), pending.state, pending.verifier)
                finishLogin(pending.probe, login, AuthType.OAUTH)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                _oauthError.value = e.message ?: Strings.str(R.string.oauth_sign_in_failed)
            }
        }
    }

    fun clearOAuthError() {
        _oauthError.value = null
    }

    private fun challengeOf(verifier: String): String = Base64.encodeToString(
        MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
    )

    /** Starts a passkey sign-in; returns the server's page for it, to open in the browser. */
    fun startPasskey(probe: ServerProbe): String {
        val verifier = randomToken(48)
        leavePasskey()
        pendingPasskey = PasskeyAsk(probe, verifier, SystemClock.elapsedRealtime())
        pendingOAuth = null
        _oauthError.value = null
        return passkeyPage(probe.baseUrl, challengeOf(verifier))
    }

    /** The user doesn't wait for the browser any more: what still comes from it doesn't count. */
    fun stopPasskey() {
        pendingPasskey = null
        passkeyRun.incrementAndGet()
    }

    /** The sign-in page is gone: nothing is waited for, and an open question whether to replace a sign-in counts as No. */
    fun leavePasskey() {
        stopPasskey()
        _passkeyReplaces.getAndUpdate { null }?.let { endUnused(it.probe, it.login) }
    }

    /** Ends a sign-in at the server that nobody uses. Without an answer it stays there, in the account's list of devices. */
    private fun endUnused(probe: ServerProbe, login: LoginResponse) {
        scope.launch { runCatching { ImmichClient(probe.baseUrl, login.accessToken, AuthType.PASSKEY, http).logout() } }
    }

    /** Called with the link the server's page ends in. Counts once, and only for the sign-in that was just started here. */
    fun completePasskey(callback: Uri) {
        val asked = pendingPasskey ?: run {
            // Android may have ended the app while the browser was in front. Said only where someone is signing in.
            if (_active.value == null) sayPasskey(R.string.passkey_not_waiting)
            return
        }
        pendingPasskey = null
        val answer = asked.read(
            runCatching { callback.getQueryParameter("code") }.getOrNull(),
            runCatching { callback.getQueryParameter("error") }.getOrNull(),
            SystemClock.elapsedRealtime(),
        )
        val code = when (answer) {
            is PasskeyAnswer.Code -> answer.code
            PasskeyAnswer.Cancelled -> return sayPasskey(R.string.passkey_cancelled)
            PasskeyAnswer.Failed -> return sayPasskey(R.string.passkey_failed)
            PasskeyAnswer.TooLate -> return sayPasskey(R.string.passkey_too_late)
        }
        val run = passkeyRun.get()
        scope.launch {
            try {
                val anon = ImmichClient(asked.probe.baseUrl, "", AuthType.PASSKEY, http)
                val login = anon.passkeyLogin(code, asked.verifier)
                // The page was left while the server answered.
                if (passkeyRun.get() != run) return@launch endUnused(asked.probe, login)
                val there = _accounts.value.firstOrNull { it.key == "${anon.baseUrl}|${login.userId}" }
                // A sign-in that doesn't work any more may be replaced: that is what the user came for.
                if (there != null && _shut.value?.account?.key != there.key) {
                    _passkeyReplaces.value = PasskeyReplaces(there, asked.probe, login)
                } else {
                    finishLogin(asked.probe, login, AuthType.PASSKEY)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: ApiException) {
                // "Invalid code": it ends after a minute.
                _oauthError.value = if (e.code == 401) Strings.str(R.string.passkey_too_late) else e.message
            } catch (e: Throwable) {
                _oauthError.value = Strings.str(R.string.passkey_failed)
            }
        }
    }

    private fun sayPasskey(text: Int) {
        _oauthError.value = Strings.str(text)
    }

    /** The answer to [passkeyReplaces]: use the new sign-in, or end it at the server and keep the one there is. */
    suspend fun replaceWithPasskey(yes: Boolean) {
        val r = _passkeyReplaces.getAndUpdate { null } ?: return
        if (!yes) return endUnused(r.probe, r.login)
        // To its end, also when the page goes away meanwhile.
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { finishLogin(r.probe, r.login, AuthType.PASSKEY) }
    }

    private suspend fun finishLogin(probe: ServerProbe, login: LoginResponse, type: AuthType): Account {
        val client = ImmichClient(probe.baseUrl, login.accessToken, type, http).also { it.extraHeaders = probe.headers }
        val me = runCatching { client.me() }.getOrNull()
        val draft = Account(
            serverUrl = client.baseUrl,
            userId = login.userId,
            email = me?.email ?: login.userEmail,
            name = me?.name ?: login.name,
            authType = type,
            secretEnc = "",
            isAdmin = me?.isAdmin ?: login.isAdmin,
            serverVersion = probe.version,
            headers = probe.headers,
        )
        val account = draft.copy(secretEnc = storeSecret(draft, login.accessToken))
        add(account, client)
        return account
    }

    private suspend fun add(account: Account, client: ImmichClient) = mutex.withLock {
        client.serverMajor = majorVersion(account.serverVersion) ?: com.vknxworks.immichctrl.data.api.NEWEST_MAJOR
        client.version = account.serverVersion
        client.onRefused = refusedSignIns::note
        // Also when it's the same API key as before: the server has just taken it.
        refusedSignIns.forget(client)
        val before = _accounts.value.firstOrNull { it.key == account.key }
        persist(_accounts.value.filterNot { it.key == account.key } + account.withConnectionOf(before), account.key)
        _active.value = ActiveSession(_accounts.value.last(), client)
        _shut.value = null
    }

    suspend fun switchTo(key: String) = mutex.withLock {
        val acc = _accounts.value.firstOrNull { it.key == key } ?: return@withLock
        safe.save { it[activeKey] = key }
        activate(acc)
    }

    suspend fun signOut(key: String) {
        val acc = _accounts.value.firstOrNull { it.key == key }
        if (acc != null && acc.authType != AuthType.API_KEY) {
            // End the session on the server too; ignore failures (offline, already expired).
            clientFor(acc)?.let { c -> runCatching { c.logout() } }
        }
        mutex.withLock {
            val remaining = _accounts.value.filterNot { it.key == key }
            val chosen = _active.value?.account?.key ?: _shut.value?.account?.key
            val nextActive = remaining.firstOrNull { it.key == chosen } ?: remaining.firstOrNull()
            persist(remaining, nextActive?.key, signedOut = true)
            httpRule.keepOnly(remaining.flatMap { listOfNotNull(it.serverUrl, it.localUrl) })
            if (nextActive != null) activate(nextActive) else none()
        }
        if (acc != null) runCatching { onSignedOut?.invoke(acc) }
    }

    /** Saves connection settings for an account (home address, headers, client certificate). */
    suspend fun updateNetworking(key: String, localUrl: String?, headers: Map<String, String>, clientCert: String?) = mutex.withLock {
        val acc = _accounts.value.firstOrNull { it.key == key } ?: return@withLock
        val home = localUrl?.trim()?.ifBlank { null }
        // Removing the home address goes back to the public one; otherwise the user's choice stays.
        val updated = acc.copy(
            localUrl = home,
            useLocalUrl = acc.useLocalUrl && home != null,
            headers = headers,
            // Changed: encrypted again when it's saved.
            headersEnc = acc.headersEnc.takeIf { headers == acc.headers },
            clientCert = clientCert,
        )
        replace(updated)
        httpRule.keepOnly(_accounts.value.flatMap { listOfNotNull(it.serverUrl, it.localUrl) })
    }

    /** Which saved address the account uses: the home address ([useLocal]) or the public one. Only the user changes it. */
    suspend fun useLocalAddress(key: String, useLocal: Boolean) = mutex.withLock {
        val acc = _accounts.value.firstOrNull { it.key == key } ?: return@withLock
        val updated = acc.copy(useLocalUrl = useLocal && acc.localUrl != null)
        if (updated != acc) replace(updated)
    }

    private suspend fun replace(updated: Account) {
        val chosen = _active.value?.account?.key ?: _shut.value?.account?.key
        persist(_accounts.value.map { if (it.key == updated.key) updated else it }, chosen)
        val s = _active.value
        if (s != null && s.account.key == updated.key) {
            _active.value = ActiveSession(_accounts.value.first { it.key == updated.key }.keepHeadersOf(s.account), s.client)
        }
    }

    /** Refreshes name, admin flag and server version for the active account. */
    suspend fun refreshActive() {
        val asked = _active.value ?: return
        val me = runCatching { asked.client.me() }.getOrNull() ?: return
        refusedSignIns.forget(asked.client)
        val version = runCatching { asked.client.serverVersion().toString() }.getOrNull() ?: asked.account.serverVersion
        asked.client.serverMajor = majorVersion(version) ?: asked.client.serverMajor
        asked.client.version = version
        mutex.withLock {
            // Meanwhile locked, signed out or another account: nothing to say it about.
            val s = _active.value?.takeIf { it.client === asked.client } ?: return@withLock
            val updated = s.account.copy(name = me.name, email = me.email, isAdmin = me.isAdmin, serverVersion = version)
            if (updated != s.account) replace(updated)
        }
    }

    /** A client for [acc], or null when its login can't be opened now: sealed by the app lock, or see [shut]. */
    private fun clientFor(acc: Account): ImmichClient? = (secretOf(acc) as? Secret.Text)?.let { clientFor(acc, it.value) }

    private fun clientFor(acc: Account, secret: String): ImmichClient {
        // Reconnects always use the saved address and scheme; never switch an https account to http.
        CleartextPolicy.allowServer(acc.serverUrl)
        return ImmichClient(acc.serverUrl, secret, acc.authType, http).also {
            it.serverMajor = majorVersion(acc.serverVersion) ?: com.vknxworks.immichctrl.data.api.NEWEST_MAJOR
            it.version = acc.serverVersion
            it.onRefused = refusedSignIns::note
        }
    }

    /**
     * Opens [saved]; [shut] says so when that can't be done now. Headers that can't be opened count too: without them the
     * login would go to a server that expects them. Call with [mutex] held.
     */
    private suspend fun activate(saved: Account) {
        val (secret, headers) = withContext(Dispatchers.IO) {
            texts.read(saved.secretEnc, wait = true) to texts.read(saved.headersEnc, wait = true)
        }
        val unreadable = (secret as? Secret.Unreadable) ?: (headers as? Secret.Unreadable)
        val shut = unreadable?.let { ShutSignIn(saved, it.busy) }
        // This one first, or the page for a first sign-in would show for a moment.
        if (shut != null) _shut.value = shut
        val client = if (secret is Secret.Text && headers is Secret.Text) clientFor(saved, secret.value) else null
        // The headers just read, not read once more: without them the login would go to the server all the same.
        _active.value = client?.let { ActiveSession(saved.opened(headers), it) }
        _shut.value = shut
        if (shut?.busy == true) askAgain()
        if (client != null) {
            scope.launch {
                refusedSignIns.untilWorthAsking(client)
                runCatching { refreshActive() }
            }
        }
    }

    /**
     * Headers that are new or changed are encrypted here; what is saved already stays exactly as it is. [signedOut]: you signed
     * out yourself. With the last one what was set aside goes too: no other sign-in can be in it any more.
     */
    private suspend fun persist(list: List<Account>, activeKeyValue: String?, signedOut: Boolean = false) {
        val saved = list.map { acc ->
            if (acc.headersEnc != null || acc.headers.isEmpty()) acc
            else acc.copy(headersEnc = storeSecret(acc, ApiJson.encodeToString(HEADERS, acc.headers)))
        }
        val bare = saved.map { it.copy(headers = emptyMap()) }
        // Not cut off halfway when the screen that asked for it is closed.
        withContext(NonCancellable) {
            val none = signedOut && saved.isEmpty()
            if (none) withContext(Dispatchers.IO) { settings.dropAsides() }
            // Saved before the copy goes, or a stop in between would lose it.
            if (rescued) last.read()?.let { write(savedAccounts(it), activeKeyValue) }
            rescued = false
            last.change(encode(bare)) { write(bare, activeKeyValue, dropAsides = none) }
            damaged = null
            _accounts.value = saved
        }
    }

    private fun encode(list: List<Account>) = ApiJson.encodeToString(ListSerializer(Account.serializer()), list)

    /** Into the settings only. When that fails, everything stays as it was. True: there may be a copy, see [LastList.find]. */
    private suspend fun write(list: List<Account>, activeKeyValue: String?, dropAsides: Boolean = false): Boolean {
        var mayKeep = false
        safe.save { prefs ->
            if (dropAsides) prefs.dropAsides(ASIDE) else damaged?.let { prefs.keepAside(ASIDE, it, System.currentTimeMillis()) }
            prefs[accountsKey] = encode(list)
            mayKeep = mayKeep(prefs)
            if (activeKeyValue != null) prefs[activeKey] = activeKeyValue else prefs.remove(activeKey)
        }
        return mayKeep
    }

    /** With the extra headers decrypted, when that can be done now; what is saved ([Account.headersEnc]) stays with it either way. */
    private fun Account.opened(read: Secret? = null): Account {
        val enc = headersEnc ?: return this
        val plain = ((read ?: texts.read(enc)) as? Secret.Text)?.value ?: return copy(headers = emptyMap())
        return copy(headers = runCatching { ApiJson.decodeFromString(HEADERS, plain) }.getOrDefault(emptyMap()))
    }

    /** Saved headers that couldn't be read for the list just now: the session keeps the ones it has. */
    private fun Account.keepHeadersOf(session: Account): Account =
        if (headers.isEmpty() && headersEnc != null) copy(headers = session.headers) else this

    private fun Throwable.isTlsProblem(): Boolean {
        var t: Throwable? = this
        while (t != null) {
            if (t is javax.net.ssl.SSLException ||
                t is java.security.cert.CertificateException ||
                t is java.security.cert.CertPathValidatorException
            ) return true
            t = t.cause
        }
        return false
    }

    private fun randomToken(bytes: Int): String {
        val b = ByteArray(bytes).also { SecureRandom().nextBytes(it) }
        return Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    companion object {
        private val HEADERS = MapSerializer(String.serializer(), String.serializer())

        /** A list of accounts that couldn't be read is kept under this name and the time. */
        private const val ASIDE = "accounts_unreadable_"
        private val PAUSES = listOf(1_000L, 4_000L, 15_000L, 60_000L, 300_000L)

        /**
         * The redirect Immich's own mobile app uses. Servers set up for the official app already allow it,
         * and Immich's /api/oauth/mobile-redirect forwards to it when "mobile redirect override" is on.
         */
        const val OAUTH_REDIRECT = "app.immich:///oauth-callback"
    }
}

/** Keeps a list that can't be read under a name of its own. Once: it is found again at every start until another list is saved. */
internal fun androidx.datastore.preferences.core.MutablePreferences.keepAside(name: String, saved: String, now: Long) {
    if (asMap().none { (key, text) -> key.name.startsWith(name) && text == saved }) this[stringPreferencesKey(name + now)] = saved
}

internal fun androidx.datastore.preferences.core.MutablePreferences.dropAsides(name: String) {
    asMap().keys.filter { it.name.startsWith(name) }.forEach { remove(it) }
}
