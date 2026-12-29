package com.vknxworks.immichctrl.ui.photos

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.data.api.asset
import com.vknxworks.immichctrl.data.api.isAtLeast
import com.vknxworks.immichctrl.data.api.tagsOf
import com.vknxworks.immichctrl.data.api.untagAssets
import com.vknxworks.immichctrl.ui.components.PillButton
import com.vknxworks.immichctrl.ui.components.UndoOffer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.ui.semantics.Role
import com.vknxworks.immichctrl.ui.theme.CtrlShapes
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vknxworks.immichctrl.AppContainer
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.AlbumDto
import com.vknxworks.immichctrl.data.api.Asset
import com.vknxworks.immichctrl.data.api.addToAlbum
import com.vknxworks.immichctrl.data.api.albums
import com.vknxworks.immichctrl.data.api.createAlbum
import com.vknxworks.immichctrl.data.api.createSharedLink
import com.vknxworks.immichctrl.data.api.createStack
import com.vknxworks.immichctrl.data.api.createTag
import com.vknxworks.immichctrl.data.api.deleteAssets
import com.vknxworks.immichctrl.data.api.forGood
import com.vknxworks.immichctrl.data.api.removeFromAlbum
import com.vknxworks.immichctrl.data.api.restoreAssets
import com.vknxworks.immichctrl.data.api.tagAssets
import com.vknxworks.immichctrl.data.api.tags
import com.vknxworks.immichctrl.data.api.updateAssets
import com.vknxworks.immichctrl.data.backup.LocalLibrary
import com.vknxworks.immichctrl.data.backup.LocalMedia
import com.vknxworks.immichctrl.data.backup.PhoneCopies
import com.vknxworks.immichctrl.data.backup.Stays
import com.vknxworks.immichctrl.data.settings.ShareSize
import com.vknxworks.immichctrl.data.share.Exporter
import com.vknxworks.immichctrl.data.timeline.Sources
import com.vknxworks.immichctrl.ui.components.ActionItem
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.Load
import com.vknxworks.immichctrl.ui.components.RemoteImage
import com.vknxworks.immichctrl.ui.components.SheetTitle
import com.vknxworks.immichctrl.ui.components.TextInputDialog
import com.vknxworks.immichctrl.ui.components.countLabel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.vknxworks.immichctrl.ui.components.friendlyMessage
import com.vknxworks.immichctrl.ui.components.glass
import com.vknxworks.immichctrl.ui.components.rememberFreshLoader
import com.vknxworks.immichctrl.ui.components.rememberLoader
import com.vknxworks.immichctrl.ui.components.runTask
import com.vknxworks.immichctrl.ui.components.toast
import java.time.LocalDateTime
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

// ---------------------------------------------------------------------------------------------
// Actions (shared by grids and the viewer). Each updates the server, then every open grid.
// ---------------------------------------------------------------------------------------------

/**
 * Server assets the signed-in user owns. Partner and shared-album photos are skipped with a note;
 * photos only on this phone are left out (they have their own actions).
 */
private fun AppContainer.own(assets: Collection<Asset>): Set<String> {
    val remote = assets.filter { it.isRemote }
    val mine = remote.filter { it.ownerId.isEmpty() || it.ownerId == me }.mapTo(HashSet()) { it.id }
    val skipped = remote.size - mine.size
    if (skipped > 0) toast(Strings.str(R.string.belong_to_someone_else_and_were_left, countLabel(skipped, R.plurals.count_items)))
    if (remote.size < assets.size && mine.isEmpty()) toast(Strings.str(R.string.photos_only_on_this_phone_need))
    return mine
}

/** content:// addresses of the phone's copies of these assets (phone-only or backed up from here). */
private fun phoneUris(assets: Collection<Asset>): List<Uri> = assets.mapNotNull { a ->
    if (a.isLocalOnly) a.localUri?.let(Uri::parse)
    else a.localId?.let { LocalMedia.contentUri(it, a.isVideo) }
}

fun AppContainer.setFavorite(assets: Collection<Asset>, favorite: Boolean) {
    val ids = own(assets).ifEmpty { return }
    Sources.updateEverywhere(ids) { it.copy(isFavorite = favorite) }
    runTask {
        api.updateAssets(ids, "isFavorite" to favorite)
        Sources.refreshAll()
    }
}

/** The photos that a move to [visibility] really changes, by where they were. */
internal fun changedBy(assets: Collection<Asset>, ids: Set<String>, visibility: String): Map<String, List<String>> =
    assets.filter { it.id in ids && it.visibility != visibility }.groupBy({ it.visibility }, { it.id })

/** visibility: timeline, archive, locked. Moving to the locked folder also removes the phone's copies. */
fun AppContainer.setVisibility(assets: Collection<Asset>, visibility: String, done: String) {
    val ids = own(assets).ifEmpty { return }
    undo.value = null
    // Photos that were archived already stay archived when this is taken back.
    val before = if (visibility != "archive") emptyMap() else changedBy(assets, ids, visibility)
    val client = api
    runTask(done.takeIf { before.isEmpty() }) {
        val account = sessions.active.value?.account?.key
        // Every phone photo noted as a copy of these, also one that was edited since: it stays, and that is said.
        val copies = if (visibility != "locked" || account == null) emptyMap() else withContext(Dispatchers.IO) { backupDb.remoteIds(account).filterValues { it in ids } }
        // Before the move, so without an answer from the server nothing has changed yet.
        val check = if (copies.isEmpty() || account == null) null else PhoneCopies.check(context, backupDb, api, account, copies)
        api.updateAssets(ids, "visibility" to visibility)
        Sources.removeEverywhere(ids)
        Sources.refreshAll()
        if (before.isNotEmpty() && account != null) {
            undo.value = UndoOffer(done, account) {
                before.forEach { (was, those) -> client.updateAssets(those, "visibility" to was) }
                Sources.refreshAll()
                toast(Strings.str(R.string.moved_back_to_photos))
            }
        }
        if (check == null) return@runTask
        if (check.safe.isNotEmpty() && device.trash(check.safe.map { it.item.uri })) local.changed()
        if (check.stays.isNotEmpty()) device.notice.value = Strings.str(R.string.stays_locked) + "\n\n" + PhoneCopies.describe(check.stays)
    }
}

/**
 * Server photos go to Immich's trash, or with [permanently] they are deleted; phone-only photos go to the phone's trash.
 * What the question said is what happens: whether the server has its trash off is looked at before asking, see [forGood].
 */
fun AppContainer.trash(assets: Collection<Asset>, permanently: Boolean) {
    val localOnly = assets.filter { it.isLocalOnly }
    val ids = if (localOnly.size == assets.size) emptySet() else own(assets)
    undo.value = null
    val client = api
    val account = sessions.active.value?.account?.key
    val toTrash = !permanently
    // Photos that were only on this phone: "Undo" is about the server's trash.
    var inPhoneTrash = 0
    runTask {
        if (ids.isNotEmpty()) {
            client.deleteAssets(ids, force = !toTrash)
            Sources.removeEverywhere(ids)
            Sources.refreshAll()
            if (toTrash && account != null) undo.value = UndoOffer(Strings.str(R.string.moved_to_the_trash, countLabel(ids.size, R.plurals.count_items)), account) {
                client.restoreAssets(ids)
                // The server says yes to photos that are gone as well, when the trash was emptied meanwhile: look at one.
                val back = try {
                    !client.asset(ids.first()).isTrashed
                } catch (e: com.vknxworks.immichctrl.data.api.ApiException) {
                    if (e.code != 400 && e.code != 404) throw e
                    false
                }
                Sources.refreshAll()
                val restored = Strings.str(R.string.restored_2, countLabel(ids.size, R.plurals.count_items))
                toast(
                    if (!back) Strings.str(R.string.undo_gone)
                    else if (inPhoneTrash > 0) Strings.str(R.string.restored_not_from_phone, restored, inPhoneTrash)
                    else restored,
                )
            } else toast(if (permanently) Strings.str(R.string.deleted, countLabel(ids.size, R.plurals.count_items)) else Strings.str(R.string.moved_to_the_trash, countLabel(ids.size, R.plurals.count_items)))
        }
        if (localOnly.isNotEmpty()) {
            // The number alone doesn't say it's still this photo: only what matches the screen goes.
            val now = withContext(Dispatchers.IO) { LocalMedia.itemsByIds(context, localOnly.mapNotNull { LocalLibrary.localIdOf(it) }) }.associateBy { it.id }
            val here = localOnly.filter { LocalLibrary.localIdOf(it) in now }
            val (same, other) = here.partition { a ->
                val i = now.getValue(LocalLibrary.localIdOf(a)!!)
                PhoneCopies.sameAsShown(i.name, i.size, i.takenMs, a.fileName, a.fileSize, a.takenAtMs)
            }
            // Not backed up: always the phone's trash, even from "Delete permanently" (which is about the server).
            if (same.isNotEmpty() && device.trash(same.map { now.getValue(LocalLibrary.localIdOf(it)!!).uri })) {
                inPhoneTrash = same.size
                Sources.removeEverywhere(same.mapTo(HashSet()) { it.id })
                local.changed()
            }
            if (other.isNotEmpty()) {
                device.notice.value = PhoneCopies.describe(other.map { Stays.NOT_AS_SHOWN })
                local.changed()
            }
        }
    }
}

/** Removes the phone's copy of photos that are backed up (Free Up Space for a few photos). */
fun AppContainer.deleteFromPhone(assets: Collection<Asset>) {
    val backedUp = assets.filter { it.onDevice && it.localId != null }
    if (backedUp.isEmpty()) {
        toast(Strings.str(R.string.these_aren_t_backed_up_from_this))
        return
    }
    runTask {
        val account = sessions.active.value?.account?.key ?: return@runTask
        val check = try {
            PhoneCopies.check(context, backupDb, api, account, backedUp.associate { it.localId!! to it.id })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            device.notice.value = Strings.str(R.string.stays_no_answer, e.friendlyMessage())
            return@runTask
        }
        if (check.safe.isNotEmpty() && device.trash(check.safe.map { it.item.uri })) {
            toast(Strings.str(R.string.removed_from_this_phone, countLabel(check.safe.size, R.plurals.count_items)))
        }
        if (check.stays.isNotEmpty()) device.notice.value = PhoneCopies.describe(check.stays)
        local.changed()
        Sources.refreshAll()
    }
}

/** Uploads photos that are only on this phone. */
fun AppContainer.upload(assets: Collection<Asset>) {
    val ids = assets.filter { it.isLocalOnly }.mapNotNull { LocalLibrary.localIdOf(it) }
    if (ids.isEmpty()) return
    backup.uploadLocal(ids)
    toast(Strings.str(R.string.uploading, countLabel(ids.size, R.plurals.count_items)))
}

fun AppContainer.restore(assets: Collection<Asset>) {
    val ids = assets.mapTo(HashSet()) { it.id }
    runTask(Strings.str(R.string.restored_2, countLabel(ids.size, R.plurals.count_items))) {
        api.restoreAssets(ids)
        Sources.removeEverywhere(ids)
        Sources.refreshAll()
    }
}

/** Server photos are added; photos only on this phone are uploaded straight into the album. */
fun AppContainer.addToAlbum(albumId: String, albumName: String, assets: Collection<Asset>) {
    val remote = assets.filter { it.isRemote }.map { it.id }
    val phone = phoneUris(assets.filter { it.isLocalOnly })
    runTask {
        if (remote.isNotEmpty()) {
            val res = api.addToAlbum(albumId, remote)
            val added = res.count { it.success }
            val refused = res.count { !it.success && it.error != "duplicate" }
            toast(if (refused > 0) Strings.str(R.string.not_added_to, countLabel(refused, R.plurals.count_items), albumName) else if (added == 0) Strings.str(R.string.already_in, albumName) else Strings.str(R.string.added_to, countLabel(added, R.plurals.count_items), albumName))
        }
        if (phone.isNotEmpty()) {
            val n = backup.uploadShared(phone, albumId)
            toast(Strings.str(R.string.uploading_to, countLabel(n, R.plurals.count_items), albumName))
        }
        Sources.refreshAll()
    }
}

fun AppContainer.removeFromAlbum(albumId: String, assets: Collection<Asset>) {
    val ids = assets.mapTo(HashSet()) { it.id }
    runTask(Strings.str(R.string.removed_from_the_album)) {
        api.removeFromAlbum(albumId, ids)
        Sources["album:$albumId"]?.removeIds(ids)
    }
}

fun AppContainer.share(assets: Collection<Asset>, large: Boolean) {
    val remote = assets.filter { it.isRemote }.map { it.id }
    val phone = phoneUris(assets.filter { it.isLocalOnly })
    if (remote.isNotEmpty()) toast(if (assets.size == 1) Strings.str(R.string.preparing_to_share) else Strings.str(R.string.preparing_items_to_share, assets.size))
    val strip = settings.settings.value.shareStripLocation
    runTask { Exporter.shareFiles(context, api, remote, large, phone, stripLocation = strip) }
}

fun AppContainer.download(assets: Collection<Asset>) {
    val remote = assets.filter { it.isRemote }
    if (remote.isEmpty()) return
    toast(Strings.str(R.string.saving_to_pictures_immichctrl, countLabel(remote.size, R.plurals.count_items)))
    runTask {
        val n = Exporter.download(context, api, remote.map { it.id })
        toast(if (n == 0) Strings.str(R.string.couldn_t_save_to_the_phone) else Strings.str(R.string.saved_to_pictures_immichctrl, countLabel(n, R.plurals.count_items)))
    }
}

fun AppContainer.shareLink(assets: Collection<Asset>, options: LinkOptions = LinkOptions()) {
    val remote = assets.filter { it.isRemote }
    if (remote.isEmpty()) return
    runTask {
        val link = api.createSharedLink(
            assetIds = remote.map { it.id },
            description = options.description.ifBlank { null },
            expiresAt = options.expiresAt(),
            allowDownload = options.allowDownload,
            showMetadata = options.showMetadata,
            password = options.password,
        )
        Exporter.shareText(context, Exporter.sharedLinkUrl(api, serverConfig.value.externalDomain, link.key, link.slug))
    }
}

/** Groups photos into a stack; the first one shows on top. */
fun AppContainer.stack(assets: List<Asset>) {
    val ids = own(assets)
    if (ids.size < 2) {
        toast(Strings.str(R.string.pick_at_least_two_of_your_photos_to))
        return
    }
    runTask(Strings.str(R.string.stacked, countLabel(ids.size, R.plurals.count_photos))) {
        api.createStack(assets.map { it.id }.filter { it in ids })
        Sources.refreshAll()
    }
}

fun AppContainer.setDate(assets: Collection<Asset>, iso: String) {
    val ids = own(assets).ifEmpty { return }
    runTask(Strings.str(R.string.date_changed)) {
        api.updateAssets(ids, "dateTimeOriginal" to iso)
        Sources.refreshAll()
    }
}

fun AppContainer.setLocation(assets: Collection<Asset>, lat: Double, lon: Double) {
    val ids = own(assets).ifEmpty { return }
    runTask(Strings.str(R.string.location_changed)) {
        api.updateAssets(ids, "latitude" to lat, "longitude" to lon)
        Sources.refreshAll()
    }
}

/** Sharing, asking original-or-smaller first when that's the setting. Show [Dialog] in composition. */
class ShareFlow {
    var pending by mutableStateOf<List<Asset>?>(null)

    fun start(c: AppContainer, assets: List<Asset>) {
        when (c.settings.settings.value.shareSize) {
            ShareSize.ASK -> if (assets.any { it.isRemote && it.isImage }) pending = assets else c.share(assets, false)
            ShareSize.ORIGINAL -> c.share(assets, false)
            ShareSize.LARGE -> c.share(assets, true)
        }
    }

    @Composable
    fun Dialog(onDone: () -> Unit = {}) {
        val c = LocalContext.current.container
        val list = pending ?: return
        ShareSizeDialog(onDismiss = { pending = null }) { large, keep ->
            pending = null
            if (keep) c.runTask { c.settings.update { it.copy(shareSize = if (large) ShareSize.LARGE else ShareSize.ORIGINAL) } }
            c.share(list, large)
            onDone()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Selection bar
// ---------------------------------------------------------------------------------------------

/** Where a selection was made, which decides the actions offered. */
enum class SelectionContext { TIMELINE, ARCHIVE, TRASH, LOCKED, ALBUM, SHARED, LOCAL }

/** Floating glass bar shown while photos are selected. */
@Composable
fun SelectionBar(
    selection: Selection,
    context: SelectionContext,
    modifier: Modifier = Modifier,
    albumId: String? = null,
    canEditAlbum: Boolean = false,
) {
    val c = LocalContext.current.container
    var more by remember { mutableStateOf(false) }
    var pickAlbum by remember { mutableStateOf(false) }
    var pickTag by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickPlace by remember { mutableStateOf(false) }
    var linkOptions by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<Boolean?>(null) }
    val shareFlow = remember { ShareFlow() }
    val assets = selection.assets
    val anyLocal = assets.any { it.isLocalOnly }
    val anyRemote = assets.any { it.isRemote }
    val anyOnPhone = assets.any { it.onDevice }
    val features by c.features.collectAsStateWithLifecycle()
    fun done() = selection.clear()
    val trashCheck = rememberTrashCheck()
    fun askDelete() {
        fun now() {
            if (c.settings.settings.value.confirmDelete || anyLocal || forGood(false, anyRemote, c.features.value.trash)) confirmDelete = false
            else {
                c.trash(assets, false)
                done()
            }
        }
        if (anyRemote) trashCheck.ask({ selection.assets.map { it.id } }, ::now) else now()
    }

    Column(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .glass(com.vknxworks.immichctrl.ui.theme.CtrlShapes.Card)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::done) { Icon(Icons.Filled.Close, stringResource(R.string.clear_selection)) }
            Text(
                stringResource(R.string.selected_2, selection.size),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            when (context) {
                SelectionContext.TRASH -> {
                    BarAction(Icons.Outlined.RestoreFromTrash, stringResource(R.string.restore)) { c.restore(assets); done() }
                    BarAction(Icons.Outlined.DeleteForever, stringResource(R.string.lock_delete)) { confirmDelete = true }
                }
                SelectionContext.LOCKED -> {
                    BarAction(Icons.Outlined.LockOpen, stringResource(R.string.lock_unlock)) { c.setVisibility(assets, "timeline", Strings.str(R.string.moved_out_of_the_locked_folder)); done() }
                    BarAction(Icons.Outlined.Download, stringResource(R.string.save)) { c.download(assets); done() }
                    BarAction(Icons.Outlined.Delete, stringResource(R.string.lock_delete), trashCheck.asking) { askDelete() }
                }
                else -> {
                    if (anyLocal) BarAction(Icons.Outlined.CloudUpload, stringResource(R.string.upload)) { c.upload(assets); done() }
                    BarAction(Icons.Outlined.Share, stringResource(R.string.share)) { shareFlow.start(c, assets) }
                    if (anyRemote) {
                        val allFav = assets.all { it.isFavorite }
                        BarAction(if (allFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, if (allFav) stringResource(R.string.unfavourite) else stringResource(R.string.favourite)) {
                            c.setFavorite(assets, !allFav); done()
                        }
                    }
                    BarAction(Icons.Outlined.LibraryAdd, stringResource(R.string.add_to_album)) { pickAlbum = true }
                    BarAction(Icons.Outlined.Delete, stringResource(R.string.lock_delete), trashCheck.asking) { askDelete() }
                    if (anyRemote || anyOnPhone) IconButton(onClick = { more = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                }
            }
        }
    }

    shareFlow.Dialog(onDone = ::done)

    if (more) {
        ModalBottomSheet(
            onDismissRequest = { more = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = CtrlShapes.Sheet,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 8.dp)) {
                SheetTitle(stringResource(R.string.count_selected, countLabel(assets.size, R.plurals.count_items)))
                fun act(block: () -> Unit) { block(); more = false; done() }
                if (anyRemote) {
                    if (context == SelectionContext.ARCHIVE) {
                        ActionItem(Icons.Outlined.Unarchive, stringResource(R.string.unarchive)) { act { c.setVisibility(assets, "timeline", Strings.str(R.string.moved_back_to_photos)) } }
                    } else {
                        ActionItem(Icons.Outlined.Archive, stringResource(R.string.archive)) { act { c.setVisibility(assets, "archive", Strings.str(R.string.archived, countLabel(assets.size, R.plurals.count_items))) } }
                    }
                    ActionItem(Icons.Outlined.Download, stringResource(R.string.save_to_phone)) { act { c.download(assets) } }
                    ActionItem(Icons.Outlined.Link, stringResource(R.string.share_a_link)) { more = false; linkOptions = true }
                    ActionItem(Icons.Outlined.Sell, stringResource(R.string.tag)) { more = false; pickTag = true }
                    ActionItem(Icons.Outlined.Collections, stringResource(R.string.stack)) { act { c.stack(assets) } }
                    ActionItem(Icons.Outlined.CalendarMonth, stringResource(R.string.change_date_and_time)) { more = false; pickDate = true }
                    ActionItem(Icons.Outlined.Place, stringResource(R.string.change_location)) { more = false; pickPlace = true }
                    ActionItem(Icons.Outlined.Lock, stringResource(R.string.move_to_locked_folder)) {
                        act { c.setVisibility(assets, "locked", Strings.str(R.string.moved_to_the_locked_folder)) }
                    }
                }
                if (anyOnPhone) {
                    ActionItem(Icons.Outlined.PhoneAndroid, stringResource(R.string.delete_from_this_phone_only)) { act { c.deleteFromPhone(assets) } }
                }
                if (context == SelectionContext.ALBUM && albumId != null && canEditAlbum) {
                    ActionItem(Icons.Outlined.RemoveCircleOutline, stringResource(R.string.remove_from_album)) { act { c.removeFromAlbum(albumId, assets) } }
                }
                if (anyRemote) {
                    ActionItem(Icons.Outlined.DeleteForever, stringResource(R.string.delete_permanently), tint = MaterialTheme.colorScheme.error) {
                        more = false
                        confirmDelete = true
                    }
                }
            }
        }
    }

    if (pickAlbum) {
        AlbumPickerSheet(onDismiss = { pickAlbum = false }) { id, name ->
            pickAlbum = false
            val list = assets
            if (id == null) {
                c.runTask {
                    val remote = list.filter { it.isRemote }.map { it.id }
                    val album = c.api.createAlbum(name, remote)
                    c.toast(Strings.str(R.string.created, name))
                    if (list.any { it.isLocalOnly }) c.addToAlbum(album.id, name, list.filter { it.isLocalOnly })
                    Sources.refreshAll()
                }
            } else {
                c.addToAlbum(id, name, list)
            }
            done()
        }
    }

    if (pickTag) TagPickerSheet(assets.filter { it.isRemote }, onDismiss = { pickTag = false; done() })

    if (pickDate) {
        val first = assets.firstOrNull()?.localDateTime ?: LocalDateTime.now()
        DateTimeDialog(first, onDismiss = { pickDate = false }) { iso ->
            pickDate = false
            c.setDate(assets, iso)
            done()
        }
    }
    if (pickPlace) {
        LocationDialog(onDismiss = { pickPlace = false }) { lat, lon, _ ->
            pickPlace = false
            c.setLocation(assets, lat, lon)
            done()
        }
    }
    if (linkOptions) {
        SharedLinkDialog(stringResource(R.string.share_a_link), allowUploadOption = false, onDismiss = { linkOptions = false }) { o ->
            linkOptions = false
            c.shareLink(assets, o)
            done()
        }
    }

    confirmDelete?.let { asked ->
        val n = countLabel(assets.size, R.plurals.count_items)
        val permanent = forGood(asked, anyRemote, features.trash)
        if (permanent) {
            ConfirmDialog(
                stringResource(R.string.delete_permanently_2, n),
                stringResource(R.string.they_ll_be_removed_from_the_server),
                stringResource(R.string.lock_delete),
                onDismiss = { confirmDelete = null },
            ) { c.trash(assets, true); confirmDelete = null; done() }
        } else {
            val onlyPhone = anyLocal && !anyRemote
            ConfirmDialog(
                if (onlyPhone) stringResource(R.string.delete_from_this_phone, n) else stringResource(R.string.move_to_the_trash, n),
                if (onlyPhone) stringResource(R.string.they_aren_t_backed_up_so_this)
                else stringResource(if (anyLocal) R.string.trash_restore_days_local else R.string.trash_restore_days, c.serverConfig.collectAsStateWithLifecycle().value.trashDays),
                if (onlyPhone) stringResource(R.string.lock_delete) else stringResource(R.string.move_to_trash),
                onDismiss = { confirmDelete = null },
            ) { c.trash(assets, false); confirmDelete = null; done() }
        }
    }
}

@Composable
private fun BarAction(icon: ImageVector, label: String, busy: Boolean = false, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = !busy) {
        if (busy) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) else Icon(icon, label)
    }
}

// ---------------------------------------------------------------------------------------------
// Album and tag pickers
// ---------------------------------------------------------------------------------------------

/** Pick an album you can add to, or make a new one (album id null, the typed name). */
@Composable
fun AlbumPickerSheet(onDismiss: () -> Unit, onPick: (id: String?, name: String) -> Unit) {
    val c = LocalContext.current.container
    val albums = rememberLoader("album-picker") {
        c.api.albums().filter { a -> a.ownerUserId == c.me || a.albumUsers.any { it.user.id == c.me && it.role == "editor" } }
            .sortedByDescending { it.lastModifiedAssetTimestamp ?: it.updatedAt }
    }
    var naming by remember { mutableStateOf(false) }
    if (naming) {
        TextInputDialog(stringResource(R.string.new_album), stringResource(R.string.album_name), stringResource(R.string.create), onDismiss = { naming = false }) { name ->
            naming = false
            onPick(null, name)
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(stringResource(R.string.add_to_album))
        ActionItem(Icons.Filled.Add, stringResource(R.string.new_album)) { naming = true }
        when (val s = albums.state) {
            is Load.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is Load.Err -> Text(s.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            is Load.Ok -> LazyColumn(Modifier.navigationBarsPadding(), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(s.value, key = { it.id }) { a -> AlbumPickRow(a) { onPick(a.id, a.albumName) } }
            }
        }
    }
}

@Composable
private fun AlbumPickRow(a: AlbumDto, onClick: () -> Unit) {
    val c = LocalContext.current.container
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(MaterialTheme.shapes.small)) {
            RemoteImage(a.albumThumbnailAssetId?.let { c.api.thumbnailUrl(it) }, Modifier.fillMaxSize(), placeholderIcon = Icons.Outlined.PhotoAlbum)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(a.albumName.ifBlank { Strings.str(R.string.untitled) }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (a.shared) stringResource(R.string.count_shared, countLabel(a.assetCount, R.plurals.count_items)) else countLabel(a.assetCount, R.plurals.count_items),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TagPickerSheet(assets: List<Asset>, onDismiss: () -> Unit) {
    val c = LocalContext.current.container
    val tags = rememberFreshLoader(Unit) { c.api.tags().sortedBy { it.value.lowercase() } }
    var naming by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var ticked by remember { mutableStateOf(emptySet<String>()) }
    val ids = assets.map { it.id }
    // How many of these photos have a tag. Null: an older server can't tell for several photos at once.
    val on = rememberFreshLoader(ids) {
        when {
            ids.size == 1 -> c.api.asset(ids.first()).tags.orEmpty().associate { it.id to 1 }
            isAtLeast(c.api.version, 4, 0) -> c.api.tagsOf(ids).associate { it.tagId to it.assetIds.size }
            else -> null
        }
    }

    fun apply(tagIds: Set<String>, newName: String? = null) {
        val mine = c.own(assets)
        onDismiss()
        if (mine.isEmpty()) return
        c.runTask {
            if (removing) {
                val refused = tagIds.map { t -> c.api.untagAssets(t, mine).any { !it.success && it.error != "not_found" } }.any { it }
                c.toast(if (refused) Strings.str(R.string.tags_not_all_removed) else countLabel(tagIds.size, R.plurals.tags_removed))
            } else {
                val all = if (newName == null) tagIds else tagIds + c.api.createTag(newName).id
                c.api.tagAssets(all, mine)
                c.toast(countLabel(all.size, R.plurals.tags_added))
            }
            Sources.refreshAll()
        }
    }

    if (naming) {
        TextInputDialog(stringResource(R.string.new_tag), stringResource(R.string.tag_use_for_nested_tags), stringResource(R.string.create), onDismiss = { naming = false }) { name ->
            naming = false
            apply(ticked, name)
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(stringResource(R.string.tag_2, countLabel(ids.size, R.plurals.count_items)))
        Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!removing, onClick = { removing = false; ticked = emptySet() }, label = { Text(stringResource(R.string.tags_add)) })
            FilterChip(removing, onClick = { removing = true; ticked = emptySet() }, label = { Text(stringResource(R.string.tags_remove)) })
        }
        if (!removing) ActionItem(Icons.Filled.Add, stringResource(R.string.new_tag)) { naming = true }
        val s = tags.state
        val have = on.state
        when {
            s is Load.Err -> Text(s.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            removing && have is Load.Err -> Text(have.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            s is Load.Ok && (!removing || have is Load.Ok) -> {
                val known = (have as? Load.Ok)?.value
                val shown = if (removing && known != null) s.value.filter { it.id in known } else s.value
                if (removing) {
                    val note = if (known == null) R.string.tags_unknown else if (shown.isEmpty()) R.string.tags_none_here else null
                    if (note != null) Text(stringResource(note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                }
                LazyColumn(Modifier.weight(1f, fill = false), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(shown, key = { it.id }) { t ->
                        val checked = t.id in ticked
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                .toggleable(checked, role = Role.Checkbox) { ticked = if (it) ticked + t.id else ticked - t.id }
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked, onCheckedChange = null)
                            Spacer(Modifier.width(16.dp))
                            Text(t.value.ifBlank { t.name }, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            // On how many of the chosen photos it is.
                            known?.get(t.id)?.let { n -> Text(if (ids.size == 1) stringResource(R.string.tag_on_it) else stringResource(R.string.tag_on_some, n, ids.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
                PillButton(
                    stringResource(if (removing) R.string.tags_remove else R.string.tags_add),
                    onClick = { apply(ticked) },
                    enabled = ticked.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                )
            }
            else -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        Spacer(Modifier.navigationBarsPadding().height(16.dp))
    }
}
