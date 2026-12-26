package com.vknxworks.immichctrl.ui.settings

import com.vknxworks.immichctrl.ui.theme.CtrlType
import com.vknxworks.immichctrl.ui.theme.CtrlColors
import com.vknxworks.immichctrl.ui.components.PillButton
import com.vknxworks.immichctrl.ui.components.CtrlHeroCard
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import com.vknxworks.immichctrl.ui.components.CtrlProgress
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import com.vknxworks.immichctrl.data.api.deleteProfileImage
import com.vknxworks.immichctrl.data.api.NEWEST_MAJOR
import com.vknxworks.immichctrl.data.api.majorVersion
import com.vknxworks.immichctrl.data.api.setProfileImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.BuildConfig
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.AuthType
import com.vknxworks.immichctrl.data.api.assetStats
import com.vknxworks.immichctrl.data.api.changePassword
import com.vknxworks.immichctrl.data.api.me
import com.vknxworks.immichctrl.data.api.serverStorage
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.Group
import com.vknxworks.immichctrl.ui.components.GroupRow
import com.vknxworks.immichctrl.ui.components.LocalBottomClearance
import com.vknxworks.immichctrl.ui.components.ScreenTopBar
import com.vknxworks.immichctrl.ui.components.TextInputDialog
import com.vknxworks.immichctrl.ui.components.UserAvatar
import com.vknxworks.immichctrl.ui.components.formatBytes
import com.vknxworks.immichctrl.ui.components.rememberLoader
import com.vknxworks.immichctrl.ui.components.runTask
import com.vknxworks.immichctrl.ui.components.toast
import com.vknxworks.immichctrl.ui.nav.AccountsRoute
import com.vknxworks.immichctrl.ui.nav.AdminRoute
import com.vknxworks.immichctrl.ui.nav.BackupRoute
import com.vknxworks.immichctrl.ui.nav.LocalNavigator
import com.vknxworks.immichctrl.ui.nav.SettingsRoute
import com.vknxworks.immichctrl.ui.theme.Gutter
import kotlinx.coroutines.launch
import com.vknxworks.immichctrl.Strings

private const val SPONSOR_URL = "https://github.com/sponsors/VoidedKN0X"
private const val REPO_URL = "https://github.com/VoidedKN0X/ImmichCtrl"
private const val ISSUES_URL = "$REPO_URL/issues"
private const val LICENCE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

/** The You page, opened from your profile picture: who you're signed in as, your storage, backup, and where the settings live. */
@Composable
fun YouScreen() {
    val context = LocalContext.current
    val c = context.container
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val session by c.sessions.active.collectAsStateWithLifecycle()
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val acc = session?.account ?: return
    val me = rememberLoader("you-me") { c.api.me() }
    val stats = rememberLoader("you-stats") { c.api.assetStats(visibility = "timeline") }
    val storage = rememberLoader("you-storage") { c.api.serverStorage() }
    // The server's inbox; null on Immich versions without one (the row is left out then).
    val passkeys by c.passkeys.collectAsStateWithLifecycle()
    val inbox = rememberLoader("you-notifications") { loadNotifications(c) }
    // Coming back from the inbox: the unread count may have changed.
    androidx.compose.runtime.LaunchedEffect(Unit) { inbox.reload(silent = true) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var changingPassword by remember { mutableStateOf(false) }
    var newPassword by remember { mutableStateOf<String?>(null) }
    var avatarMenu by remember { mutableStateOf(false) }
    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) c.runTask(Strings.str(R.string.profile_picture_updated)) {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } } ?: error(Strings.str(R.string.couldn_t_read_that_picture))
            c.api.setProfileImage(bytes, mime, if (mime.endsWith("png")) "profile.png" else "profile.jpg")
            me.reload(silent = true)
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(stringResource(R.string.you))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp + LocalBottomClearance.current)) {
            Row(Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 8.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                val m = me.value
                Box {
                    val shape = RoundedCornerShape(22.dp)
                    Box(Modifier.size(68.dp).clip(shape).background(CtrlColors.Accent).clickable { avatarMenu = true }, contentAlignment = Alignment.Center) {
                        Text(acc.name.ifBlank { acc.email }.trim().take(2).uppercase(), style = MaterialTheme.typography.headlineSmall, color = CtrlColors.OnAccent)
                        if (!m?.profileImagePath.isNullOrBlank()) {
                            UserAvatar(acc.userId, acc.name, true, m?.profileChangedAt, m?.avatarColor, Modifier.fillMaxSize())
                        }
                    }
                    Icon(
                        Icons.Outlined.PhotoCamera, stringResource(R.string.change_profile_picture),
                        Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(24.dp).clip(RoundedCornerShape(8.dp))
                            .background(CtrlColors.Surface).border(1.dp, CtrlColors.ControlBorder, RoundedCornerShape(8.dp)).padding(4.dp),
                        tint = CtrlColors.Text,
                    )
                    com.vknxworks.immichctrl.ui.components.CtrlDropdownMenu(avatarMenu, onDismissRequest = { avatarMenu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.choose_a_new_picture)) }, colors = com.vknxworks.immichctrl.ui.components.ctrlMenuItemColors(), onClick = {
                            avatarMenu = false
                            com.vknxworks.immichctrl.data.security.expectAppReturn(context)
                            pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        })
                        if (!m?.profileImagePath.isNullOrBlank()) DropdownMenuItem(text = { Text(stringResource(R.string.remove_picture)) }, colors = com.vknxworks.immichctrl.ui.components.ctrlMenuItemColors(), onClick = {
                            avatarMenu = false
                            c.runTask(Strings.str(R.string.profile_picture_removed)) { c.api.deleteProfileImage(); me.reload(silent = true) }
                        })
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        acc.name.ifBlank { acc.email },
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        acc.serverUrl.removePrefix("https://").removePrefix("http://"),
                        style = CtrlType.Mono,
                        color = CtrlColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = listOfNotNull(acc.email.takeIf { it.isNotBlank() && it != acc.name }, if (acc.isAdmin) Strings.str(R.string.admin) else null)
                    if (sub.isNotEmpty()) {
                        Text(sub.joinToString(Strings.str(R.string.list_separator_wide)), style = MaterialTheme.typography.bodySmall, color = CtrlColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            // The hero: how much is in your library.
            stats.value?.let {
                CtrlHeroCard(
                    label = stringResource(R.string.photos),
                    trailingLabel = "%,d %s".format(it.videos, stringResource(R.string.videos)),
                    value = "%,d".format(it.images),
                    modifier = Modifier.padding(horizontal = Gutter, vertical = 8.dp),
                )
            }

            // Storage: your quota if you have one, else the server's disk.
            val m = me.value
            val quota = m?.quotaSizeInBytes
            val used = m?.quotaUsageInBytes
            val disk = storage.value
            if ((quota != null && used != null) || disk != null) {
                Group(stringResource(R.string.storage)) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                        val (label, fraction) = if (quota != null && quota > 0 && used != null) {
                            Strings.str(R.string.of_used, formatBytes(used), formatBytes(quota)) to (used.toFloat() / quota)
                        } else if (disk != null) {
                            Strings.str(R.string.of_used_on_the_server, disk.diskUse, disk.diskSize) to (disk.diskUsagePercentage.toFloat() / 100f)
                        } else {
                            Strings.str(R.string.used, formatBytes(used ?: 0)) to 0f
                        }
                        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
                        Spacer(Modifier.height(10.dp))
                        CtrlProgress(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), accent = true)
                    }
                }
            }

            // Immich changes its API between major versions: say so when this server is outside what the app was tested with.
            val major = majorVersion(acc.serverVersion)
            if (major != null && major !in 2..NEWEST_MAJOR) {
                Group {
                    GroupRow(
                        stringResource(if (major > NEWEST_MAJOR) R.string.server_newer else R.string.server_version_not_supported),
                        stringResource(if (major > NEWEST_MAJOR) R.string.server_too_new else R.string.server_too_old, acc.serverVersion.orEmpty()),
                        icon = if (major > NEWEST_MAJOR) Icons.Outlined.Info else Icons.Outlined.Warning,
                        iconTint = if (major > NEWEST_MAJOR) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                        subtitleMaxLines = 8,
                    )
                }
            }

            Group {
                GroupRow(
                    stringResource(R.string.backup),
                    if (settings.backupEnabled) stringResource(if (settings.backupWifiOnly) R.string.backup_on_wifi else R.string.backup_on_wifi_mobile) else stringResource(R.string.off),
                    icon = Icons.Outlined.CloudUpload,
                    showChevron = true,
                    onClick = { nav.navigate(BackupRoute) },
                )
            }

            // Hidden only when the server is known not to have an inbox.
            if (inbox.state !is com.vknxworks.immichctrl.ui.components.Load.Ok || inbox.value != null) {
                Group {
                    val unread = inbox.value?.count { it.unread }
                    GroupRow(
                        stringResource(R.string.notifications),
                        when {
                            unread == null -> null
                            unread == 0 -> stringResource(R.string.notifications_subtitle_none)
                            else -> androidx.compose.ui.res.pluralStringResource(R.plurals.notifications_unread, unread, unread)
                        },
                        icon = androidx.compose.material.icons.Icons.Outlined.Notifications,
                        iconTint = if ((unread ?: 0) > 0) CtrlColors.AccentText else CtrlColors.Muted,
                        showChevron = true,
                        onClick = { nav.navigate(com.vknxworks.immichctrl.ui.nav.NotificationsRoute) },
                    )
                }
            }

            Group(stringResource(R.string.server)) {
                GroupRow(
                    acc.serverUrl,
                    listOfNotNull(
                        acc.serverVersion?.let { Strings.str(R.string.immich_2, it) },
                        if (acc.isEncrypted) null else Strings.str(R.string.not_encrypted_http_2),
                        when (acc.authType) {
                            AuthType.API_KEY -> Strings.str(R.string.signed_in_with_an_api_key)
                            AuthType.OAUTH -> Strings.str(R.string.signed_in_with_oauth)
                            AuthType.PASSKEY -> Strings.str(R.string.signed_in_with_a_passkey)
                            AuthType.PASSWORD -> null
                        },
                    ).joinToString(Strings.str(R.string.list_separator_wide)).ifEmpty { null },
                    icon = Icons.Outlined.Dns,
                )
                // Two saved addresses: switching is always the user's choice, never automatic.
                val home = acc.localUrl
                if (home != null) {
                    val onHome = acc.useLocalUrl
                    GroupRow(
                        if (onHome) stringResource(R.string.use_public_address) else stringResource(R.string.use_home_address),
                        stringResource(if (onHome) R.string.now_using_home else R.string.now_using_public, if (onHome) home else acc.serverUrl),
                        icon = if (onHome) Icons.Outlined.Public else Icons.Outlined.Home,
                        onClick = {
                            scope.launch {
                                c.useAddress(!onHome)
                                c.toast(if (onHome) Strings.str(R.string.using_the_public_address) else Strings.str(R.string.using_the_home_address))
                            }
                        },
                    )
                }
                GroupRow(stringResource(R.string.open_in_browser), icon = Icons.Outlined.OpenInBrowser, onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(acc.serverUrl))) }
                })
                if (acc.isAdmin) {
                    GroupRow(stringResource(R.string.server_administration), stringResource(R.string.storage_users_and_background_jobs), icon = Icons.Outlined.AdminPanelSettings, showChevron = true, onClick = { nav.navigate(AdminRoute) })
                }
                if (storage.value != null && acc.isAdmin) {
                    GroupRow(stringResource(R.string.server_disk), stringResource(R.string.free_of, storage.value!!.diskAvailable, storage.value!!.diskSize), icon = Icons.Outlined.Storage)
                }
            }

            Group {
                GroupRow(stringResource(R.string.settings), icon = Icons.Outlined.Settings, showChevron = true, onClick = { nav.navigate(SettingsRoute) })
                GroupRow(stringResource(R.string.servers_and_accounts), icon = Icons.Outlined.SwapHoriz, showChevron = true, onClick = { nav.navigate(AccountsRoute) })
                GroupRow(stringResource(R.string.signed_in_devices), stringResource(R.string.signed_in_devices_subtitle), icon = androidx.compose.material.icons.Icons.Outlined.Devices, showChevron = true, onClick = { nav.navigate(com.vknxworks.immichctrl.ui.nav.SessionsRoute) })
                GroupRow(stringResource(R.string.api_keys), stringResource(R.string.api_keys_subtitle), icon = androidx.compose.material.icons.Icons.Outlined.Key, showChevron = true, onClick = { nav.navigate(com.vknxworks.immichctrl.ui.nav.ApiKeysRoute) })
                if (passkeys) {
                    GroupRow(stringResource(R.string.passkeys), stringResource(R.string.passkeys_subtitle), icon = androidx.compose.material.icons.Icons.Outlined.Key, showChevron = true, onClick = { nav.navigate(com.vknxworks.immichctrl.ui.nav.PasskeysRoute) })
                }
                if (acc.authType == AuthType.PASSWORD) {
                    GroupRow(stringResource(R.string.change_password), icon = Icons.Outlined.Password, onClick = { changingPassword = true })
                }
                GroupRow(
                    stringResource(R.string.sign_out),
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { confirmSignOut = true },
                )
            }

            Group(stringResource(R.string.group_about)) {
                GroupRow(
                    stringResource(R.string.bugs_title),
                    stringResource(R.string.bugs_subtitle),
                    icon = Icons.Outlined.BugReport,
                    showChevron = true,
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ISSUES_URL))) } },
                )
                GroupRow(
                    stringResource(R.string.source_title),
                    stringResource(R.string.source_subtitle),
                    icon = Icons.Outlined.Code,
                    showChevron = true,
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))) } },
                )
                GroupRow(
                    stringResource(R.string.licence_title),
                    stringResource(R.string.licence_subtitle),
                    icon = Icons.Outlined.Gavel,
                    showChevron = true,
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LICENCE_URL))) } },
                )
            }
            PillButton(
                stringResource(R.string.support_title),
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SPONSOR_URL))) } },
                icon = Icons.Outlined.FavoriteBorder,
                modifier = Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 16.dp),
            )
            Text(
                stringResource(R.string.support_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = CtrlColors.Muted,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.about_footer, BuildConfig.VERSION_NAME).uppercase(),
                style = CtrlType.Label.copy(letterSpacing = 0.12.em),
                color = CtrlColors.Muted,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
            Text(
                "GOOGLE-FREE · TELEMETRY-FREE · ARM64",
                style = CtrlType.Label.copy(letterSpacing = 0.12.em),
                color = CtrlColors.Muted,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 4.dp),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (confirmSignOut) {
        ConfirmDialog(
            stringResource(R.string.sign_out_of, acc.serverName),
            stringResource(R.string.backup_stops_for_this_account_your),
            stringResource(R.string.sign_out),
            onDismiss = { confirmSignOut = false },
        ) {
            confirmSignOut = false
            // App-wide: signing out of the account on screen replaces this screen, which would stop the clean-up halfway.
            c.runTask { c.sessions.signOut(acc.key) }
        }
    }
    if (changingPassword) {
        TextInputDialog(stringResource(R.string.current_password), stringResource(R.string.current_password), stringResource(R.string.lock_next), secret = true, onDismiss = { changingPassword = false }) { old ->
            changingPassword = false
            newPassword = old
        }
    }
    newPassword?.let { old ->
        TextInputDialog(stringResource(R.string.new_password), stringResource(R.string.new_password), stringResource(R.string.change), secret = true, onDismiss = { newPassword = null }) { new ->
            newPassword = null
            c.runTask(Strings.str(R.string.password_changed)) { c.api.changePassword(old, new) }
        }
    }
}
