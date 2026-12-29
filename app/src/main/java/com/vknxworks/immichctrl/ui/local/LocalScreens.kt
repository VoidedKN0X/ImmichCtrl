package com.vknxworks.immichctrl.ui.local

import com.vknxworks.immichctrl.ui.components.CtrlProgress
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.backup.FreeUpOptions
import com.vknxworks.immichctrl.data.backup.FreeUpPlan
import com.vknxworks.immichctrl.data.backup.FreeUpSpace
import com.vknxworks.immichctrl.data.backup.PhoneCopies
import com.vknxworks.immichctrl.data.backup.Stays
import com.vknxworks.immichctrl.data.backup.LocalMedia
import com.vknxworks.immichctrl.data.timeline.Sources
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.ErrorView
import com.vknxworks.immichctrl.ui.components.Group
import com.vknxworks.immichctrl.ui.components.GroupSwitch
import com.vknxworks.immichctrl.ui.components.Load
import com.vknxworks.immichctrl.ui.components.LoadingView
import com.vknxworks.immichctrl.ui.components.MessageView
import com.vknxworks.immichctrl.ui.components.PillButton
import com.vknxworks.immichctrl.ui.components.RemoteImage
import com.vknxworks.immichctrl.ui.components.ScreenTopBar
import com.vknxworks.immichctrl.ui.components.countLabel
import com.vknxworks.immichctrl.ui.components.formatBytes
import com.vknxworks.immichctrl.ui.components.friendlyMessage
import com.vknxworks.immichctrl.ui.components.rememberLoader
import com.vknxworks.immichctrl.ui.nav.FreeUpSpaceRoute
import com.vknxworks.immichctrl.ui.nav.LocalAlbumRoute
import com.vknxworks.immichctrl.ui.nav.LocalNavigator
import com.vknxworks.immichctrl.ui.photos.SelectionContext
import com.vknxworks.immichctrl.ui.photos.SourceGrid
import com.vknxworks.immichctrl.ui.photos.rememberList
import com.vknxworks.immichctrl.ui.photos.upload
import com.vknxworks.immichctrl.ui.theme.Gutter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

/** The phone's own albums (Camera, Screenshots, WhatsApp Images...). */
@Composable
fun LocalAlbumsScreen() {
    val context = LocalContext.current
    val c = context.container
    val nav = LocalNavigator.current
    var tick by remember { mutableStateOf(0) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val hasAccess = remember(tick) { LocalMedia.hasPermission(context) }
    val albums = rememberLoader("local-albums-$tick") { withContext(Dispatchers.IO) { if (hasAccess) LocalMedia.albums(context) else emptyList() } }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(stringResource(R.string.on_this_device)) {
            IconButton(onClick = { nav.navigate(FreeUpSpaceRoute) }) { Icon(Icons.Outlined.CleaningServices, stringResource(R.string.free_up_space)) }
        }
        if (!hasAccess) {
            MessageView(
                Icons.Outlined.PhoneAndroid,
                stringResource(R.string.allow_access_to_your_photos),
                stringResource(R.string.immichctrl_needs_to_see_the_photos),
                actionLabel = stringResource(R.string.allow),
                onAction = { com.vknxworks.immichctrl.data.security.expectAppReturn(context); permission.launch(arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.ACCESS_MEDIA_LOCATION)) },
            )
            return@Column
        }
        when (val s = albums.state) {
            is Load.Loading -> LoadingView()
            is Load.Err -> ErrorView(s.message) { albums.reload() }
            is Load.Ok -> LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.navigationBarsPadding(),
            ) {
                items(s.value, key = { it.id }) { a ->
                    Column(Modifier.clip(MaterialTheme.shapes.medium).clickable { nav.navigate(LocalAlbumRoute(a.id, a.name)) }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium)) {
                            RemoteImage(a.coverUri?.toString(), Modifier.fillMaxSize(), placeholderIcon = Icons.Outlined.PhotoLibrary)
                        }
                        Text(a.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp, start = 2.dp))
                        Text(
                            if (a.id in settings.backupAlbums || settings.backupEverything) stringResource(R.string.count_backed_up, countLabel(a.count, R.plurals.count_items)) else countLabel(a.count, R.plurals.count_items),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** One phone album: what's backed up (cloud icon) and what isn't, with Upload for the rest. */
@Composable
fun LocalAlbumScreen(bucketId: String, name: String) {
    val c = LocalContext.current.container
    val source = rememberList("local:$bucketId") { c.local.album(bucketId) }
    val version by c.local.version.collectAsStateWithLifecycle()
    LaunchedEffect(version) { source.refresh(silent = true) }
    val notBackedUp = source.buckets.firstOrNull()?.assets?.filter { it.isLocalOnly }.orEmpty()
    SourceGrid(
        source,
        SelectionContext.LOCAL,
        topBar = {
            ScreenTopBar(name) {
                val signedIn = c.sessions.active.collectAsStateWithLifecycle().value != null
                if (notBackedUp.isNotEmpty() && !c.settings.settings.collectAsStateWithLifecycle().value.readOnly && signedIn) {
                    IconButton(onClick = { c.upload(notBackedUp) }) { Icon(Icons.Outlined.CloudUpload, stringResource(R.string.upload_all_not_backed_up, notBackedUp.size)) }
                }
            }
        },
        header = {
            item(key = "local-header") {
                Text(
                    if (notBackedUp.isEmpty()) stringResource(R.string.everything_here_is_backed_up) else stringResource(R.string.not_backed_up_yet_no_cloud_icon, countLabel(notBackedUp.size, R.plurals.count_items)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Gutter, vertical = 8.dp),
                )
            }
        },
    )
}

/**
 * Free Up Space: removes the phone's copies of photos that are safely on the server (checked with the
 * server right before), into the phone's trash.
 */
@Composable
fun FreeUpSpaceScreen() {
    val context = LocalContext.current
    val c = context.container
    val scope = rememberCoroutineScope()
    val nav = LocalNavigator.current
    var olderThan by remember { mutableStateOf<Int?>(30) }
    var keepFavorites by remember { mutableStateOf(true) }
    var keepPhotos by remember { mutableStateOf(false) }
    var keepVideos by remember { mutableStateOf(false) }
    var keepAlbums by remember { mutableStateOf(emptySet<String>()) }
    var plan by remember { mutableStateOf<FreeUpPlan?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val albums = rememberLoader("freeup-albums") { withContext(Dispatchers.IO) { LocalMedia.albums(context) } }

    fun review() {
        val session = c.sessions.active.value ?: return
        plan = null
        error = null
        progress = Strings.str(R.string.looking_for_backed_up_photos)
        scope.launch {
            try {
                plan = FreeUpSpace.plan(
                    context, c.backupDb, session.client, session.account.key,
                    FreeUpOptions(FreeUpSpace.cutoff(olderThan), keepFavorites, keepAlbums, keepPhotos, keepVideos),
                ) { progress = it }
                if (plan?.stays.orEmpty().any { it.notBackedUp }) c.local.changed()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = e.friendlyMessage()
            } finally {
                progress = null
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(stringResource(R.string.free_up_space))
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.free_up_space_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Gutter, vertical = 4.dp),
            )
            Group(stringResource(R.string.only_items_taken)) {
                FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to Strings.str(R.string.over_a_month_ago), 90 to Strings.str(R.string.over_3_months_ago), 365 to Strings.str(R.string.over_a_year_ago), null to Strings.str(R.string.any_time)).forEach { (d, label) ->
                        FilterChip(olderThan == d, onClick = { olderThan = d; plan = null }, label = { Text(label) })
                    }
                }
            }
            Group(stringResource(R.string.keep_on_this_phone)) {
                GroupSwitch(stringResource(R.string.favourites), null, keepFavorites) { keepFavorites = it; plan = null }
                GroupSwitch(stringResource(R.string.all_photos), null, keepPhotos) { keepPhotos = it; plan = null }
                GroupSwitch(stringResource(R.string.all_videos), null, keepVideos) { keepVideos = it; plan = null }
            }
            Group(stringResource(R.string.keep_these_albums)) {
                albums.value.orEmpty().forEach { a ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            keepAlbums = if (a.id in keepAlbums) keepAlbums - a.id else keepAlbums + a.id
                            plan = null
                        }.padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(a.id in keepAlbums, onCheckedChange = { on ->
                            keepAlbums = if (on) keepAlbums + a.id else keepAlbums - a.id
                            plan = null
                        })
                        Text(a.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(countLabel(a.count, R.plurals.count_items), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Surface(
                shape = com.vknxworks.immichctrl.ui.theme.CtrlShapes.Card,
                color = com.vknxworks.immichctrl.ui.theme.CtrlColors.Surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, com.vknxworks.immichctrl.ui.theme.CtrlColors.CardBorder),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val p = plan
                    when {
                        progress != null -> {
                            Text(progress.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                            CtrlProgress(Modifier.fillMaxWidth())
                        }
                        error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        p == null -> Text(stringResource(R.string.review_what_would_be_removed_before), style = MaterialTheme.typography.bodyMedium)
                        p.items.isEmpty() -> Text(stringResource(R.string.nothing_to_remove_with_these_options), style = MaterialTheme.typography.titleMedium)
                        else -> {
                            Text("${countLabel(p.items.size, R.plurals.count_items)}  ·  ${formatBytes(p.bytes)}", style = MaterialTheme.typography.titleLarge)
                            Text(
                                stringResource(R.string.photos_and_videos_all_confirmed_on, p.items.count { !it.isVideo }, p.items.count { it.isVideo }),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (p != null && p.stays.isNotEmpty() && progress == null) {
                        Text(
                            stringResource(R.string.stays_title) + "\n" + PhoneCopies.describe(p.stays),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (p != null && p.items.isNotEmpty() && progress == null) {
                        PillButton(stringResource(R.string.remove_from_this_phone), onClick = { confirm = true }, modifier = Modifier.fillMaxWidth())
                    } else if (progress == null) {
                        PillButton(stringResource(R.string.review), onClick = ::review, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val p = plan
    if (confirm && p != null) {
        ConfirmDialog(
            stringResource(R.string.remove_from_this_phone_2, countLabel(p.items.size, R.plurals.count_items)),
            stringResource(R.string.they_stay_in_immich_android_will_ask),
            stringResource(R.string.remove_2),
            onDismiss = { confirm = false },
        ) {
            confirm = false
            scope.launch {
                var removed = 0
                var bytes = 0L
                val stays = ArrayList<Stays>()
                // Android's confirmation can't take thousands at once; go in batches.
                val session = c.sessions.active.value ?: return@launch
                for (batch in p.copies.chunked(500)) {
                    // The review may be a while ago: asked again just before they go.
                    val check = try {
                        PhoneCopies.still(context, c.backupDb, session.client, session.account.key, batch)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        c.device.notice.value = Strings.str(R.string.stays_no_answer, e.friendlyMessage())
                        break
                    }
                    stays += check.stays
                    if (check.safe.isEmpty()) continue
                    if (!c.device.trash(check.safe.map { it.item.uri })) break
                    removed += check.safe.size
                    bytes += check.safe.sumOf { it.item.size }
                }
                if (stays.isNotEmpty()) c.device.notice.value = PhoneCopies.describe(stays)
                c.local.changed()
                Sources.refreshAll()
                plan = null
                if (removed > 0) {
                    android.widget.Toast.makeText(context, Strings.str(R.string.removed, countLabel(removed, R.plurals.count_items), formatBytes(bytes)), android.widget.Toast.LENGTH_LONG).show()
                    nav.back()
                }
            }
        }
    }
}
