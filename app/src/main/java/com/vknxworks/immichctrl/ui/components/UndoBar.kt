package com.vknxworks.immichctrl.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.ui.theme.CtrlColors
import com.vknxworks.immichctrl.ui.theme.CtrlShapes
import kotlinx.coroutines.delay

/** What was just done, and how to take back exactly that. Only for the account it was done with. */
class UndoOffer(val text: String, val account: String, val undo: suspend () -> Unit)

/** Shows for a few seconds after photos were archived or moved to the trash. */
@Composable
fun UndoBar(modifier: Modifier = Modifier) {
    val c = LocalContext.current.container
    val offer by c.undo.collectAsStateWithLifecycle()
    val session by c.sessions.active.collectAsStateWithLifecycle()
    val o = offer ?: return
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(o) {
        // Longer when Android's setting for the time to act asks for it.
        delay(accessibility?.calculateRecommendedTimeoutMillis(SHOWN_MS, containsText = true, containsControls = true) ?: SHOWN_MS)
        c.undo.compareAndSet(o, null)
    }
    if (session?.account?.key != o.account) return
    Surface(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, shape = CtrlShapes.Card, color = CtrlColors.Surface, border = androidx.compose.foundation.BorderStroke(1.dp, CtrlColors.ControlBorder)) {
        Row(Modifier.heightIn(min = 52.dp).padding(start = 18.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(o.text, style = MaterialTheme.typography.bodyMedium, color = CtrlColors.Text, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
            TextButton(onClick = { if (c.undo.compareAndSet(o, null)) c.runTask { o.undo() } }) { Text(stringResource(R.string.undo), color = CtrlColors.AccentText) }
        }
    }
}

private const val SHOWN_MS = 8_000L
