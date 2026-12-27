package com.vknxworks.immichctrl.ui.auth
import com.vknxworks.immichctrl.ui.components.runTask
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.autofill.ContentDataType

import com.vknxworks.immichctrl.ui.theme.pulseBackground
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.vknxworks.immichctrl.data.net.parseHeaders
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.auth.PageBrowser
import com.vknxworks.immichctrl.data.auth.PasskeyOffer
import com.vknxworks.immichctrl.data.auth.passkeyOffer
import com.vknxworks.immichctrl.data.auth.HttpFallbackNeeded
import com.vknxworks.immichctrl.data.auth.ServerProbe
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.PillButton
import com.vknxworks.immichctrl.ui.components.findActivity
import com.vknxworks.immichctrl.ui.components.friendlyMessage
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

/** [known]: signing in again to this one, so its address and name are filled in. */
@Composable
fun SignInScreen(onDone: () -> Unit, onCancel: (() -> Unit)?, known: com.vknxworks.immichctrl.data.auth.Account? = null) {
    // Passwords, API keys and proxy headers are typed here: never in screenshots, recordings or casting.
    com.vknxworks.immichctrl.data.security.SecureScreen()
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    var address by rememberSaveable { mutableStateOf(known?.serverUrl.orEmpty()) }
    var probe by remember { mutableStateOf<ServerProbe?>(null) }
    var headerText by remember { mutableStateOf("") } // may hold proxy secrets: not kept in saved state
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf(known?.email.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var useApiKey by rememberSaveable { mutableStateOf(known?.authType == com.vknxworks.immichctrl.data.api.AuthType.API_KEY) }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var offerHttp by remember { mutableStateOf<String?>(null) }
    var waitingForOAuth by remember { mutableStateOf(false) }
    /** A browser that can't keep the passkey page apart: asked about first. */
    var askBrowser by remember { mutableStateOf<PageBrowser?>(null) }
    val passkeyReplaces by c.sessions.passkeyReplaces.collectAsStateWithLifecycle()

    val active by c.sessions.active.collectAsStateWithLifecycle()
    val startClient = remember { c.sessions.active.value?.client }
    val oauthError by c.sessions.oauthError.collectAsStateWithLifecycle()

    // Really left, by Back, Cancel or signing in. Not when the lock page takes its place for a while, and not when
    // Android only takes the page apart while the browser is in front.
    androidx.compose.runtime.DisposableEffect(Unit) {
        val activity = context.findActivity()
        onDispose {
            val lockShows = c.appLock.enabled() && c.appLock.locked.value
            if (activity == null || activity.isFinishing || (!activity.isDestroyed && !lockShows)) c.sessions.leavePasskey()
        }
    }

    // OAuth finishes in the background when the browser hands back to the app.
    // By client, not by account: the same account may have been signed in again.
    LaunchedEffect(active?.client) {
        if (waitingForOAuth && active != null && active?.client !== startClient) {
            waitingForOAuth = false
            onDone()
        }
    }
    LaunchedEffect(oauthError) {
        if (oauthError != null) {
            waitingForOAuth = false
            error = oauthError
            c.sessions.clearOAuthError()
        }
    }

    /** A client certificate is only known for an account that is there already. */
    fun offerOf(p: ServerProbe): PasskeyOffer = passkeyOffer(
        p.baseUrl, p.version, p.passkeys, headers = p.headers.isNotEmpty(),
        clientCert = c.sessions.accounts.value.any { it.serverUrl == p.baseUrl && it.clientCert != null },
    )

    fun findServer(target: String) {
        busy = true
        error = null
        scope.launch {
            try {
                val p = c.sessions.probe(target, parseHeaders(headerText))
                probe = p
                address = p.baseUrl
                if (!p.features.passwordLogin && !p.features.oauth && offerOf(p) == PasskeyOffer.NO) useApiKey = true
            } catch (e: HttpFallbackNeeded) {
                offerHttp = e.httpUrl
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                busy = false
            }
        }
    }

    fun signIn() {
        val p = probe ?: return
        busy = true
        error = null
        scope.launch {
            try {
                if (useApiKey) c.sessions.signInWithApiKey(p, apiKey) else c.sessions.signInWithPassword(p, email, password)
                onDone()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                busy = false
            }
        }
    }

    fun oauth() {
        val p = probe ?: return
        busy = true
        error = null
        scope.launch {
            try {
                val url = c.sessions.startOAuth(p)
                waitingForOAuth = true
                com.vknxworks.immichctrl.data.security.expectAppReturn(context)
                CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                busy = false
            }
        }
    }

    fun openPasskeyPage(browser: PageBrowser) {
        val p = probe ?: return
        error = null
        val url = c.sessions.startPasskey(p)
        com.vknxworks.immichctrl.data.security.expectAppReturn(context)
        try {
            browser.open(context, url)
            waitingForOAuth = true
        } catch (_: android.content.ActivityNotFoundException) {
            c.sessions.stopPasskey()
            error = Strings.str(R.string.no_browser)
        }
    }

    fun passkey() {
        val browser = PageBrowser.find(context)
        if (browser.apart) openPasskeyPage(browser) else askBrowser = browser
    }

    askBrowser?.let { browser ->
        ConfirmDialog(
            stringResource(R.string.passkey_same_browser_title),
            stringResource(R.string.passkey_same_browser),
            stringResource(R.string.go_on),
            onDismiss = { askBrowser = null },
        ) {
            askBrowser = null
            openPasskeyPage(browser)
        }
    }

    passkeyReplaces?.let { r ->
        fun answer(yes: Boolean) {
            waitingForOAuth = false
            busy = true
            scope.launch {
                try {
                    c.sessions.replaceWithPasskey(yes)
                    if (yes) onDone()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    error = e.friendlyMessage()
                } finally {
                    busy = false
                }
            }
        }
        ConfirmDialog(
            stringResource(R.string.passkey_replace_title),
            stringResource(R.string.passkey_replace, r.account.email, r.account.serverName),
            stringResource(R.string.passkey_replace_yes),
            onDismiss = { answer(false) },
        ) { answer(true) }
    }

    offerHttp?.let { httpUrl ->
        ConfirmDialog(
            stringResource(R.string.use_an_unencrypted_connection),
            stringResource(R.string.offer_http_body),
            stringResource(R.string.use_http),
            onDismiss = {
                offerHttp = null
                error = Strings.str(R.string.couldn_t_connect_securely_https)
            },
        ) {
            offerHttp = null
            address = httpUrl
            findServer(httpUrl)
        }
    }

    /** Back to the server's address: an answer from the browser that comes after this no longer signs in with a passkey. */
    fun otherServer() {
        probe = null
        error = null
        waitingForOAuth = false
        c.sessions.stopPasskey()
    }

    fun back() = if (probe != null) otherServer() else onCancel?.invoke()

    BackHandler(enabled = probe != null || onCancel != null) { back() }

    Box(
        Modifier.fillMaxSize().pulseBackground().systemBarsPadding().imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onCancel != null || probe != null) {
                    com.vknxworks.immichctrl.ui.components.CtrlSquareButton(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        stringResource(R.string.back),
                        onClick = { back() },
                    )
                    Spacer(Modifier.width(14.dp))
                }
                com.vknxworks.immichctrl.ui.components.CtrlWordmark()
            }
            com.vknxworks.immichctrl.ui.components.CtrlLabel("VKNXWorks · Ctrl", Modifier.padding(top = 12.dp))
            Text(if (onCancel == null) stringResource(R.string.app_name) else stringResource(R.string.add_an_account), style = MaterialTheme.typography.headlineLarge)

            val p = probe
            if (p == null) {
                Text(
                    stringResource(R.string.sign_in_to_your_immich_server_with),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Field(
                    address, { address = it },
                    label = stringResource(R.string.server_address),
                    placeholder = "photos.example.com",
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                    actions = KeyboardActions(onGo = { if (address.isNotBlank()) findServer(address) }),
                    enabled = !busy,
                )
                HttpWarning(address)
                TextButton(onClick = { showAdvanced = !showAdvanced }) {
                    Text(if (showAdvanced) stringResource(R.string.hide_advanced) else if (headerText.isBlank()) stringResource(R.string.advanced_custom_headers_2) else stringResource(R.string.advanced_custom_headers, parseHeaders(headerText).size))
                }
                if (showAdvanced) {
                    OutlinedTextField(
                        value = headerText,
                        onValueChange = { headerText = it },
                        label = { Text(stringResource(R.string.headers_one_per_line)) },
                        placeholder = { Text(stringResource(R.string.cf_access_client_id)) },
                        minLines = 2,
                        enabled = !busy,
                        shape = com.vknxworks.immichctrl.ui.theme.CtrlShapes.Field,
                        colors = com.vknxworks.immichctrl.ui.components.ctrlFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        stringResource(R.string.sent_with_every_request_for_servers),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                if (busy) Spinner() else PillButton(stringResource(R.string.lock_next), onClick = { findServer(address) }, enabled = address.isNotBlank(), modifier = Modifier.fillMaxWidth())
                if (onCancel == null && !busy) {
                    // No server: the photos and videos on this phone, as a gallery. A server can be added later.
                    val photoAccess = androidx.activity.compose.rememberLauncherForActivityResult(
                        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
                    ) { c.runTask { c.settings.update { it.copy(phoneOnly = true) } } }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            com.vknxworks.immichctrl.data.security.expectAppReturn(context)
                            photoAccess.launch(arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO, android.Manifest.permission.ACCESS_MEDIA_LOCATION))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Outlined.PhoneAndroid, null)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.use_without_a_server))
                    }
                    Text(
                        stringResource(R.string.use_without_a_server_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Dns, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.baseUrl, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            listOfNotNull(Strings.str(R.string.immich), p.version).joinToString(" "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = ::otherServer) { Text(stringResource(R.string.change)) }
                }
                HttpWarning(p.baseUrl)
                if (p.config.loginPageMessage.isNotBlank()) {
                    Text(p.config.loginPageMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (useApiKey) {
                    Field(
                        apiKey, { apiKey = it },
                        label = stringResource(R.string.api_key),
                        // A key, not a login: other apps' autofill services shouldn't offer to save it.
                        modifier = Modifier.semantics { contentDataType = ContentDataType.None },
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, autoCorrectEnabled = false),
                        actions = KeyboardActions(onDone = { if (apiKey.isNotBlank()) signIn() }),
                        visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        enabled = !busy,
                        trailing = { ShowHide(showPassword) { showPassword = !showPassword } },
                    )
                    Text(
                        stringResource(R.string.create_one_in_immich_under_account),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (p.features.passwordLogin) {
                    Field(
                        email, { email = it },
                        label = stringResource(R.string.email),
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
                        enabled = !busy,
                    )
                    Field(
                        password, { password = it },
                        label = stringResource(R.string.password),
                        visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        actions = KeyboardActions(onDone = { if (email.isNotBlank() && password.isNotEmpty()) signIn() }),
                        enabled = !busy,
                        trailing = { ShowHide(showPassword) { showPassword = !showPassword } },
                    )
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                if (busy || waitingForOAuth) {
                    Spinner()
                    if (waitingForOAuth) {
                        Text(stringResource(R.string.finish_signing_in_in_your_browser), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { waitingForOAuth = false; c.sessions.stopPasskey() }) { Text(stringResource(R.string.lock_cancel)) }
                    }
                } else {
                    if (useApiKey || p.features.passwordLogin) {
                        PillButton(
                            stringResource(R.string.sign_in),
                            onClick = ::signIn,
                            enabled = if (useApiKey) apiKey.isNotBlank() else email.isNotBlank() && password.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (p.features.oauth && !useApiKey) {
                        OutlinedButton(
                            onClick = ::oauth,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Surface, contentColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Text),
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.vknxworks.immichctrl.ui.theme.CtrlColors.ControlBorder),
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(p.config.oauthButtonText.ifBlank { Strings.str(R.string.sign_in_with_oauth) }, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    when (if (useApiKey) PasskeyOffer.NO else offerOf(p)) {
                        PasskeyOffer.YES -> OutlinedButton(
                            onClick = ::passkey,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Surface, contentColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Text),
                            border = androidx.compose.foundation.BorderStroke(1.dp, com.vknxworks.immichctrl.ui.theme.CtrlColors.ControlBorder),
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Icon(Icons.Filled.Key, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.sign_in_with_a_passkey), style = MaterialTheme.typography.titleMedium)
                        }
                        PasskeyOffer.NEEDS_DIRECT_ACCESS -> Text(
                            stringResource(R.string.passkey_needs_direct_access),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PasskeyOffer.NO -> Unit
                    }
                    TextButton(onClick = { useApiKey = !useApiKey; error = null }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Icon(Icons.Filled.Key, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (useApiKey) stringResource(R.string.sign_in_with_your_account_instead) else stringResource(R.string.use_an_api_key_instead))
                    }
                }
                Text(
                    stringResource(R.string.your_sign_in_is_stored_encrypted_on),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Spinner() {
    Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
}

@Composable
private fun ShowHide(shown: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(if (shown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (shown) stringResource(R.string.hide) else stringResource(R.string.show))
    }
}

@Composable
private fun HttpWarning(address: String) {
    if (!address.trim().startsWith("http://", ignoreCase = true)) return
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.LockOpen, null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.not_encrypted_http_your_password_and),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    visual: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = if (placeholder != null) { { Text(placeholder) } } else null,
        singleLine = true,
        enabled = enabled,
        keyboardOptions = keyboard,
        keyboardActions = actions,
        visualTransformation = visual,
        trailingIcon = trailing,
        shape = com.vknxworks.immichctrl.ui.theme.CtrlShapes.Field,
        colors = com.vknxworks.immichctrl.ui.components.ctrlFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}
