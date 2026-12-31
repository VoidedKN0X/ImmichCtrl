package com.vknxworks.immichctrl.ui.photos

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import com.vknxworks.immichctrl.container
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The rows just outside the screen are made as well, so their pictures are asked for before they are scrolled to: those on
 * the screen first, then the ones in the direction of the scroll. Rows that fall out of the window give their pictures up.
 * Not on a slow line, where they would hold up the ones on the screen, and not with Android's data saver on mobile data.
 */
class RowsAhead : LazyLayoutCacheWindow {
    internal var soon by mutableStateOf(false)
    internal var saving by mutableStateOf(false)
    internal val on get() = soon && !saving

    override fun Density.calculateAheadWindow(viewport: Int): Int = if (on) (viewport * AHEAD).toInt() else 0

    override fun Density.calculateBehindWindow(viewport: Int): Int = if (on) (viewport * BEHIND).toInt() else 0

    private companion object {
        const val AHEAD = 1f
        const val BEHIND = 0.25f
    }
}

/** A list that makes the rows just outside the screen as well (see [RowsAhead]). */
@Composable
fun rememberListWithRowsAhead(): LazyListState {
    val rows = rememberRowsAhead()
    val state = rememberLazyListState(rows)
    LaunchedEffect(rows, state) {
        // The list looks at the window only while it moves: a pixel makes it begin, or the first swipe would find nothing there.
        snapshotFlow { rows.on }.collect { on -> if (on) state.dispatchRawDelta(1f) }
    }
    return state
}

@Composable
private fun rememberRowsAhead(): RowsAhead {
    val rows = remember { RowsAhead() }
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(rows) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                val pictures = context.container.pictures
                // Not known and nothing under way a second later: the pictures are in the cache.
                pictures.soon.collectLatest { known -> rows.soon = known ?: run { delay(1_000); !pictures.busy() } }
            }
            while (true) {
                rows.saving = withContext(Dispatchers.Default) { savesData(context) }
                delay(5_000)
            }
        }
    }
    return rows
}

private fun savesData(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    cm.isActiveNetworkMetered && cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
}.getOrDefault(false)
