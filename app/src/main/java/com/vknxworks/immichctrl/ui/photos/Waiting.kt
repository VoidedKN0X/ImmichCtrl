package com.vknxworks.immichctrl.ui.photos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.data.timeline.AssetSource
import com.vknxworks.immichctrl.data.timeline.SourceState
import com.vknxworks.immichctrl.ui.components.LocalBottomClearance
import com.vknxworks.immichctrl.ui.theme.CtrlColors
import com.vknxworks.immichctrl.ui.theme.Gutter
import kotlinx.coroutines.delay

/** How long the circle alone is enough. */
private const val SLOW_AFTER_MS = 5_000L

/** Whether [source] has been waiting for its list for a while; from the start again after "Try again". */
@Composable
private fun rememberSlow(source: AssetSource, tries: Int): Boolean {
    val waiting = source.state is SourceState.Loading
    var slow by remember(source, tries, waiting) { mutableStateOf(false) }
    LaunchedEffect(source, tries, waiting) {
        if (!waiting) return@LaunchedEffect
        delay(SLOW_AFTER_MS)
        slow = true
    }
    return slow
}

/** The whole page while there is nothing to show yet: a circle, and after a while what it waits for. */
@Composable
internal fun WaitingView(source: AssetSource, modifier: Modifier = Modifier) {
    var tries by remember(source) { mutableIntStateOf(0) }
    val slow = rememberSlow(source, tries)
    Box(modifier.fillMaxSize().padding(bottom = LocalBottomClearance.current), contentAlignment = Alignment.Center) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(Gutter), horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            if (slow) {
                Text(stringResource(R.string.waiting_for_list), Modifier.padding(top = 20.dp), color = CtrlColors.Muted, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { tries++; source.refresh() }) { Text(stringResource(R.string.try_again)) }
            }
        }
    }
}

/** Above photos that are only on this phone, while the server's list is missing: what it waits for, or why it didn't come. */
@Composable
internal fun WaitingLine(source: AssetSource, modifier: Modifier = Modifier) {
    if (source.buckets.isEmpty()) return
    var tries by remember(source) { mutableIntStateOf(0) }
    val slow = rememberSlow(source, tries)
    val words = when (val s = source.state) {
        is SourceState.Ready -> null
        is SourceState.Loading -> if (slow) stringResource(R.string.waiting_only_phone) else null
        is SourceState.Failed -> stringResource(R.string.failed_only_phone, s.message)
    } ?: return
    Column(modifier) {
        Text(words, color = CtrlColors.Muted, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { tries++; source.refresh() }) { Text(stringResource(R.string.try_again)) }
    }
}
