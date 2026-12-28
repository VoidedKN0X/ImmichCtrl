package com.vknxworks.immichctrl.ui.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.data.net.CleartextPolicy

/**
 * Shown once per start while a saved address is reached over plain HTTP at a public address. That only still
 * works for an address saved before ImmichCtrl started refusing it; say clearly what it means.
 */
@Composable
fun PublicHttpWarning() {
    val host by CleartextPolicy.publicHttpInUse.collectAsStateWithLifecycle()
    var seen by rememberSaveable { mutableStateOf(false) }
    val h = host ?: return
    if (seen) return
    CtrlAlertDialog(
        onDismissRequest = { seen = true },
        icon = { Icon(Icons.Outlined.LockOpen, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.http_public_title)) },
        text = { Text(stringResource(R.string.http_public_body, h), modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { seen = true }) { Text(stringResource(R.string.http_public_ok)) } },
    )
}
