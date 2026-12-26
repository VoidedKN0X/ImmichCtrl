package com.vknxworks.immichctrl.ui.components
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T) : Load<T>
    data class Err(val message: String) : Load<Nothing>
}

internal val OKHTTP_WORDS = Regex("(?i)^unexpected end of stream|^stream was reset|^canceled$|^timeout$|^(socket )?closed$| on https?://")

fun Throwable.friendlyMessage(): String = when (this) {
    is ApiException -> message ?: Strings.str(R.string.server_error_2)
    is UnknownHostException -> Strings.str(R.string.can_t_reach_the_server_check_the)
    // Saving something encrypted failed: nothing to do with the server or the network.
    is java.security.GeneralSecurityException, is java.security.ProviderException, is com.vknxworks.immichctrl.data.auth.StorageBusyException -> Strings.str(R.string.storage_no_save)
    is com.vknxworks.immichctrl.data.NotSavedException -> Strings.str(R.string.save_failed_storage)
    is java.net.ConnectException -> Strings.str(R.string.connection_refused_is_the_server)
    is java.net.SocketTimeoutException -> Strings.str(R.string.the_server_took_too_long_to_respond)
    is javax.net.ssl.SSLException -> Strings.str(R.string.secure_connection_failed_2, message ?: Strings.str(R.string.certificate_problem))
    is java.net.SocketException, is java.io.EOFException, is java.net.ProtocolException, is okhttp3.internal.http2.StreamResetException -> Strings.str(R.string.network_error)
    // OkHttp's own words, in English and with the server's address ("unexpected end of stream on http://...").
    is IOException -> message?.takeUnless { OKHTTP_WORDS.containsMatchIn(it) } ?: Strings.str(R.string.network_error)
    else -> message ?: this::class.simpleName ?: Strings.str(R.string.something_went_wrong)
}

/** Loads a value once and keeps it for the life of the screen's back stack entry. */
class Loader<T>(private val scope: CoroutineScope, private val block: suspend () -> T) {
    var state by mutableStateOf<Load<T>>(Load.Loading)
        private set
    var refreshing by mutableStateOf(false)
        private set
    private var job: Job? = null

    val value: T? get() = (state as? Load.Ok<T>)?.value

    init {
        reload()
    }

    /** Re-fetch. A silent reload keeps the current content on screen while it runs. */
    fun reload(silent: Boolean = false) {
        job?.cancel()
        if (!silent || state !is Load.Ok) state = Load.Loading
        refreshing = silent
        job = scope.launch {
            try {
                state = Load.Ok(block())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (!silent || state !is Load.Ok) state = Load.Err(e.friendlyMessage())
            } finally {
                refreshing = false
            }
        }
    }

    fun set(value: T) {
        state = Load.Ok(value)
    }
}

/** Incrementally loaded list for big libraries. */
class PagedLoader<T>(
    private val scope: CoroutineScope,
    private val pageSize: Int = 100,
    private val fetch: suspend (start: Int, limit: Int) -> Pair<List<T>, Int>,
) {
    val items = mutableStateListOf<T>()
    var total by mutableStateOf(-1)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null

    val endReached: Boolean get() = total >= 0 && items.size >= total

    init {
        loadMore()
    }

    fun loadMore() {
        if (loading || endReached) return
        loading = true
        job = scope.launch {
            try {
                val (page, count) = fetch(items.size, pageSize)
                items.addAll(page)
                total = if (page.isEmpty()) items.size else count
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                loading = false
            }
        }
    }

    fun refresh() {
        job?.cancel()
        loading = false
        items.clear()
        total = -1
        error = null
        loadMore()
    }
}

class LoaderStore : ViewModel() {
    val map = mutableMapOf<String, Any>()

    // The screen is gone for good: stop offering its sources to the viewer and to refreshAll().
    override fun onCleared() {
        map.values.forEach { if (it is com.vknxworks.immichctrl.data.timeline.AssetSource) com.vknxworks.immichctrl.data.timeline.Sources.unregister(it) }
    }
}

@Composable
fun <T> rememberLoader(key: String, block: suspend () -> T): Loader<T> {
    val store: LoaderStore = viewModel()
    @Suppress("UNCHECKED_CAST")
    return remember(key) { store.map.getOrPut("L:$key") { Loader(store.viewModelScope, block) } as Loader<T> }
}

/** Loads anew each time it comes on screen, for sheets that must not show what was true the last time. */
@Composable
fun <T> rememberFreshLoader(key: Any?, block: suspend () -> T): Loader<T> {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember(key) { Loader(scope, block) }
}

@Composable
fun <T> rememberPagedLoader(key: String, pageSize: Int = 100, fetch: suspend (Int, Int) -> Pair<List<T>, Int>): PagedLoader<T> {
    val store: LoaderStore = viewModel()
    @Suppress("UNCHECKED_CAST")
    return remember(key) { store.map.getOrPut("P:$key") { PagedLoader(store.viewModelScope, pageSize, fetch) } as PagedLoader<T> }
}

@Composable
fun <T> LoadContent(
    loader: Loader<T>,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (val s = loader.state) {
        is Load.Loading -> LoadingView(modifier)
        is Load.Err -> ErrorView(s.message, modifier) { loader.reload() }
        is Load.Ok -> content(s.value)
    }
}

@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/**
 * A failed load, with Retry. When the account has a home address saved, it also offers to switch to the
 * other address (the app never switches by itself) and retries once the switch is done.
 */
@Composable
fun ErrorView(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val c = LocalContext.current.container
    val session by c.sessions.active.collectAsStateWithLifecycle()
    val usingLocal by c.router.usingLocal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val acc = session?.account
    if (acc?.localUrl == null) {
        MessageView(Icons.Outlined.ErrorOutline, stringResource(R.string.couldn_t_load_this), message, modifier, actionLabel = onRetry?.let { Strings.str(R.string.retry) }, onAction = onRetry)
        return
    }
    MessageView(
        Icons.Outlined.ErrorOutline,
        stringResource(R.string.couldn_t_load_this),
        stringResource(if (usingLocal) R.string.error_via_home else R.string.error_via_public, message),
        modifier,
        actionLabel = onRetry?.let { Strings.str(R.string.retry) },
        onAction = onRetry,
        secondaryLabel = if (usingLocal) stringResource(R.string.use_public_address) else stringResource(R.string.use_home_address),
        onSecondary = {
            scope.launch {
                c.useAddress(!usingLocal)
                onRetry?.invoke()
            }
        },
    )
}

@Composable
fun MessageView(
    icon: ImageVector,
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    // Clear of the floating bottom bar, and scrolling when large text or a short window doesn't fit it all.
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxSize().padding(bottom = LocalBottomClearance.current)) {
        // Inside a parent that already scrolls (unbounded height), no scrolling of its own: nested scrolling crashes.
        val minHeight = maxHeight
        val scroll = if (constraints.hasBoundedHeight) {
            Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState()).heightIn(min = minHeight)
        } else {
            Modifier
        }
    Box(Modifier.fillMaxWidth().then(scroll).padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(72.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(com.vknxworks.immichctrl.ui.theme.CtrlColors.Surface)
                    .border(1.dp, com.vknxworks.immichctrl.ui.theme.CtrlColors.CardBorder, androidx.compose.foundation.shape.RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, Modifier.size(30.dp), tint = com.vknxworks.immichctrl.ui.theme.CtrlColors.AccentText)
            }
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            if (body != null) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (actionLabel != null && onAction != null) {
                PillButton(actionLabel, onClick = onAction)
            }
            if (secondaryLabel != null && onSecondary != null) {
                TextButton(onClick = onSecondary) { Text(secondaryLabel) }
            }
        }
    }
    }
}
