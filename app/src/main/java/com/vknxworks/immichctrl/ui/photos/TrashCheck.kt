package com.vknxworks.immichctrl.ui.photos

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vknxworks.immichctrl.AppContainer
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.ui.components.friendlyMessage
import com.vknxworks.immichctrl.ui.components.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The server's trash may have been switched off since the app last asked, and then what a question calls the trash is for
 * good. So the server is asked again before anything goes there. Without an answer nothing is asked or deleted.
 */
@Stable
class TrashCheck(private val c: AppContainer, private val scope: CoroutineScope) {
    var asking by mutableStateOf(false)
        private set

    /**
     * [then] runs once [AppContainer.features] is what the server says now. Not when [what] it is about has changed
     * meanwhile (another photo, another choice), or the app was locked; leaving the page ends it too.
     */
    fun ask(what: () -> Any?, then: () -> Unit) {
        if (asking) return
        asking = true
        val before = what()
        scope.launch {
            val lock = launch(start = CoroutineStart.UNDISPATCHED) { c.appLock.locked.dropWhile { it }.first { it } }
            fun still() = !lock.isCompleted && what() == before
            try {
                if (c.askServerSettings() && still()) then()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (still()) c.toast(e.friendlyMessage())
            } finally {
                lock.cancel()
                asking = false
            }
        }
    }
}

@Composable
fun rememberTrashCheck(): TrashCheck {
    val c = LocalContext.current.container
    val scope = rememberCoroutineScope()
    return remember(c, scope) { TrashCheck(c, scope) }
}

/** In a button's place while the server is asked. */
@Composable
fun AskingIcon(size: Dp) {
    val loading = stringResource(R.string.loading)
    CircularProgressIndicator(Modifier.size(size).semantics { contentDescription = loading }, strokeWidth = 2.dp)
}
