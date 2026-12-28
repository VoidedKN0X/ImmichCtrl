package com.vknxworks.immichctrl.ui.library

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vknxworks.immichctrl.ui.theme.CtrlShapes
import com.vknxworks.immichctrl.data.api.peopleShared
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import com.vknxworks.immichctrl.data.api.setPeopleHidden
import com.vknxworks.immichctrl.ui.components.toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.Null
import com.vknxworks.immichctrl.data.api.PersonDto
import com.vknxworks.immichctrl.data.api.TimelineQuery
import com.vknxworks.immichctrl.data.api.mergePeople
import com.vknxworks.immichctrl.data.api.textOrNull
import com.vknxworks.immichctrl.data.api.people
import com.vknxworks.immichctrl.data.api.person
import com.vknxworks.immichctrl.data.api.personStats
import com.vknxworks.immichctrl.data.api.updatePerson
import com.vknxworks.immichctrl.data.timeline.Sources
import com.vknxworks.immichctrl.ui.components.ActionItem
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.ErrorView
import com.vknxworks.immichctrl.ui.components.Load
import com.vknxworks.immichctrl.ui.components.LoadingView
import com.vknxworks.immichctrl.ui.components.MessageView
import com.vknxworks.immichctrl.ui.components.PersonFace
import com.vknxworks.immichctrl.ui.components.ScreenTopBar
import com.vknxworks.immichctrl.ui.components.SheetTitle
import com.vknxworks.immichctrl.ui.components.TextInputDialog
import com.vknxworks.immichctrl.ui.components.countLabel
import com.vknxworks.immichctrl.ui.components.rememberLoader
import com.vknxworks.immichctrl.ui.components.runTask
import com.vknxworks.immichctrl.ui.components.shortDate
import com.vknxworks.immichctrl.ui.nav.LocalNavigator
import com.vknxworks.immichctrl.ui.photos.SelectionContext
import com.vknxworks.immichctrl.ui.photos.SourceGrid
import com.vknxworks.immichctrl.ui.photos.rememberTimeline
import com.vknxworks.immichctrl.ui.theme.Gutter
import java.time.LocalDate
import java.time.Period
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

@Composable
fun PeopleScreen() {
    val c = LocalContext.current.container
    val nav = LocalNavigator.current
    val people = rememberLoader("people") { c.api.people(withHidden = true) }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    // Immich 3 lets people be shared between users; mark the ones someone else shared with us.
    val sharedBy = rememberLoader("people-shared") {
        if (c.api.serverMajor < 3) emptyMap()
        else runCatching { c.api.peopleShared().associate { p -> p.id to p.sharedBy.orEmpty().map { it.name } } }.getOrDefault(emptyMap())
    }
    val sharers = (sharedBy.state as? Load.Ok)?.value.orEmpty()
    // Picking several people (long-press, or the tick button) to hide, show or merge them together.
    var selecting by rememberSaveable { mutableStateOf(false) }
    val picked = remember { mutableStateListOf<String>() }
    var mergingPicked by remember { mutableStateOf(false) }
    fun stopSelecting() {
        selecting = false
        picked.clear()
    }
    BackHandler(enabled = selecting) { stopSelecting() }
    val all = (people.state as? Load.Ok)?.value?.people.orEmpty()

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(
            if (selecting) pluralStringResource(R.plurals.people_selected, picked.size, picked.size) else stringResource(R.string.people),
            showBack = !selecting,
        ) {
            if (selecting) {
                IconButton(
                    enabled = picked.isNotEmpty(),
                    onClick = {
                        val ids = picked.toList()
                        val hide = !showHidden
                        stopSelecting()
                        c.runTask {
                            val failed = c.api.setPeopleHidden(ids, hide).count { !it.success }
                            people.reload(silent = true)
                            Sources.refreshAll()
                            c.toast(
                                if (failed > 0) Strings.plural(R.plurals.people_couldnt_change, failed, failed)
                                else Strings.plural(if (hide) R.plurals.people_hidden_done else R.plurals.people_shown_done, ids.size, ids.size),
                            )
                        }
                    },
                ) {
                    Icon(
                        if (showHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        stringResource(if (showHidden) R.string.people_show_selected else R.string.people_hide_selected),
                    )
                }
                IconButton(enabled = picked.size >= 2, onClick = { mergingPicked = true }) {
                    Icon(Icons.AutoMirrored.Outlined.CallMerge, stringResource(R.string.people_merge_selected))
                }
                IconButton(onClick = { stopSelecting() }) { Icon(Icons.Outlined.Close, stringResource(R.string.close)) }
            } else if (!c.settings.settings.collectAsStateWithLifecycle().value.readOnly) {
                if (c.sharesPeople) IconButton(onClick = { nav.navigate(com.vknxworks.immichctrl.ui.nav.SharedPeopleRoute) }) { Icon(Icons.Outlined.GroupAdd, stringResource(R.string.share_people)) }
                if (all.isNotEmpty()) IconButton(onClick = { selecting = true }) { Icon(Icons.Outlined.Checklist, stringResource(R.string.people_select)) }
            }
        }
        when (val s = people.state) {
            is Load.Loading -> LoadingView()
            is Load.Err -> ErrorView(s.message) { people.reload() }
            is Load.Ok -> {
                val shown = all.filter { it.isHidden == showHidden }
                    .sortedWith(compareByDescending<PersonDto> { it.isFavorite }.thenBy { it.name.isBlank() }.thenBy { it.name.lowercase() })
                if (all.isEmpty()) {
                    MessageView(Icons.Outlined.People, stringResource(R.string.no_people_yet), stringResource(R.string.immich_finds_faces_once_facial))
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(96.dp),
                        contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // A selection belongs to the list it was made in.
                                    FilterChip(!showHidden, onClick = { showHidden = false; picked.clear() }, label = { Text(stringResource(R.string.shown)) })
                                    FilterChip(showHidden, onClick = { showHidden = true; picked.clear() }, label = { Text(stringResource(R.string.hidden, s.value.hidden)) })
                                }
                                if (selecting) {
                                    Text(
                                        stringResource(if (showHidden) R.string.people_select_hint_hidden else R.string.people_select_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        items(shown, key = { it.id }) { p ->
                            val isPicked = p.id in picked
                            Column(
                                Modifier.clip(MaterialTheme.shapes.medium).combinedClickable(
                                    onClick = {
                                        if (selecting) { if (isPicked) picked.remove(p.id) else picked.add(p.id) } else nav.person(p.id)
                                    },
                                    onLongClick = {
                                        if (!c.settings.settings.value.readOnly) {
                                            selecting = true
                                            if (!isPicked) picked.add(p.id)
                                        }
                                    },
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box {
                                    PersonFace(p.id, p.updatedAt, Modifier.fillMaxWidth().aspectRatio(1f).alpha(if (selecting && !isPicked) 0.55f else 1f))
                                    if (p.isFavorite) Icon(Icons.Filled.Favorite, stringResource(R.string.favourite), Modifier.align(Alignment.BottomEnd).size(18.dp), tint = MaterialTheme.colorScheme.error)
                                    if (isPicked) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            stringResource(R.string.selected),
                                            Modifier.align(Alignment.TopEnd).size(22.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Text(
                                    p.name.ifBlank { Strings.str(R.string.add_a_name) },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (p.name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                                sharers[p.id]?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.let { names ->
                                    Text(
                                        stringResource(R.string.from_names, names.joinToString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mergingPicked) {
        val chosen = all.filter { it.id in picked }
        KeepWhichSheet(chosen, onDismiss = { mergingPicked = false }) { keep ->
            mergingPicked = false
            val others = chosen.filter { it.id != keep.id }.map { it.id }
            stopSelecting()
            c.runTask {
                val failed = c.api.mergePeople(keep.id, others).count { !it.success }
                people.reload(silent = true)
                Sources.refreshAll()
                c.toast(if (failed > 0) Strings.plural(R.plurals.people_couldnt_change, failed, failed) else Strings.str(R.string.merged))
            }
        }
    }
}

/** Several people picked to become one: choose whose name, birthday and cover face stay. */
@Composable
private fun KeepWhichSheet(people: List<PersonDto>, onDismiss: () -> Unit, onPick: (PersonDto) -> Unit) {
    var confirm by remember { mutableStateOf<PersonDto?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(pluralStringResource(R.plurals.people_merge_title, people.size, people.size), stringResource(R.string.people_merge_keep_hint))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(80.dp),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.navigationBarsPadding(),
        ) {
            items(people, key = { it.id }) { p ->
                Column(Modifier.clickable { confirm = p }, horizontalAlignment = Alignment.CenterHorizontally) {
                    PersonFace(p.id, p.updatedAt, Modifier.size(64.dp))
                    Text(p.name.ifBlank { Strings.str(R.string.unnamed) }, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    confirm?.let { keep ->
        ConfirmDialog(
            pluralStringResource(R.plurals.people_merge_title, people.size, people.size),
            stringResource(R.string.people_merge_confirm_body, keep.name.ifBlank { Strings.str(R.string.this_person) }),
            stringResource(R.string.merge_2),
            destructive = false,
            onDismiss = { confirm = null },
        ) {
            confirm = null
            onPick(keep)
        }
    }
}

@Composable
fun PersonScreen(id: String) {
    val c = LocalContext.current.container
    val nav = LocalNavigator.current
    val person = rememberLoader("person:$id") { c.api.person(id) }
    val stats = rememberLoader("person-stats:$id") { c.api.personStats(id) }
    val source = rememberTimeline("person:$id", TimelineQuery(personId = id, visibility = "timeline", withStacked = true))
    val readOnly = c.settings.settings.collectAsStateWithLifecycle().value.readOnly
    var menu by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var birthday by remember { mutableStateOf(false) }
    var merging by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    val p = person.value

    fun changed() {
        person.reload(silent = true)
        Sources.refreshAll()
    }

    SourceGrid(
        source = source,
        context = SelectionContext.TIMELINE,
        topBar = {
            ScreenTopBar(p?.name?.ifBlank { Strings.str(R.string.unnamed_person) } ?: "") {
                if (!readOnly) IconButton(onClick = { menu = true }, enabled = p != null) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
            }
        },
        header = {
            item(key = "person-header") {
                Row(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PersonFace(id, p?.updatedAt, Modifier.size(72.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            p?.name?.ifBlank { null } ?: stringResource(if (readOnly) R.string.unnamed_person else R.string.add_a_name),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.clickable(enabled = !readOnly) { naming = true },
                        )
                        val age = p?.birthDate?.let { runCatching { Period.between(LocalDate.parse(it.take(10)), LocalDate.now()).years }.getOrNull() }
                        Text(
                            listOfNotNull(
                                stats.value?.let { countLabel(it.assets, R.plurals.count_photos) },
                                age?.let { Strings.str(R.string.age, it) },
                                if (p?.isHidden == true) Strings.str(R.string.hidden_2) else null,
                            ).joinToString(Strings.str(R.string.list_separator_wide)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        listOf(R.string.person_shared_by to p?.sharedBy.orEmpty(), R.string.person_shared_with to p?.sharedWith.orEmpty()).forEach { (text, users) ->
                            if (users.isNotEmpty()) Text(
                                stringResource(text, users.joinToString(Strings.str(R.string.list_separator_wide)) { it.shown }),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    )

    if (menu && p != null) {
        ModalBottomSheet(
            onDismissRequest = { menu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = CtrlShapes.Sheet,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 8.dp)) {
                SheetTitle(p.name.ifBlank { Strings.str(R.string.unnamed_person) })
                ActionItem(Icons.Outlined.Edit, if (p.name.isBlank()) stringResource(R.string.add_a_name) else stringResource(R.string.rename)) { menu = false; naming = true }
                ActionItem(Icons.Outlined.Cake, if (p.birthDate == null) stringResource(R.string.add_birthday) else stringResource(R.string.change_birthday, shortDate(p.birthDate).orEmpty())) { menu = false; birthday = true }
                ActionItem(if (p.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, if (p.isFavorite) stringResource(R.string.remove_from_favourites) else stringResource(R.string.add_to_favourites)) {
                    menu = false
                    c.runTask { c.api.updatePerson(p.id, "isFavorite" to !p.isFavorite); changed() }
                }
                ActionItem(if (p.isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, if (p.isHidden) stringResource(R.string.show_this_person) else stringResource(R.string.hide_this_person)) {
                    menu = false
                    c.runTask { c.api.updatePerson(p.id, "isHidden" to !p.isHidden); changed() }
                }
                ActionItem(Icons.AutoMirrored.Outlined.CallMerge, stringResource(R.string.merge_with_another_person)) { menu = false; merging = true }
                if (c.sharesPeople) ActionItem(Icons.Outlined.GroupAdd, stringResource(R.string.share_person)) { menu = false; sharing = true }
            }
        }
    }
    if (naming && p != null) {
        TextInputDialog(stringResource(R.string.name), stringResource(R.string.name), stringResource(R.string.save), initial = p.name, allowEmpty = true, onDismiss = { naming = false }) { name ->
            naming = false
            c.runTask { c.api.updatePerson(p.id, "name" to textOrNull(name, c.api.serverMajor)); changed() }
        }
    }
    if (birthday && p != null) {
        TextInputDialog(
            stringResource(R.string.birthday), stringResource(R.string.yyyy_mm_dd_leave_empty_to_clear), stringResource(R.string.save),
            initial = p.birthDate?.take(10).orEmpty(), allowEmpty = true,
            onDismiss = { birthday = false },
        ) { text ->
            birthday = false
            val date = text.trim().ifEmpty { null }
            if (date != null && runCatching { LocalDate.parse(date) }.isFailure) {
                c.runTask { throw IllegalArgumentException(Strings.str(R.string.use_the_format_yyyy_mm_dd_e_g_1990)) }
            } else {
                c.runTask { c.api.updatePerson(p.id, "birthDate" to (date ?: Null)); changed() }
            }
        }
    }
    if (sharing && p != null) SharePersonSheet(p, onDismiss = { sharing = false }, onChanged = { person.reload(silent = true) })
    if (merging && p != null) MergeSheet(p, onDismiss = { merging = false }) { other ->
        merging = false
        c.runTask(Strings.str(R.string.merged)) {
            c.api.mergePeople(p.id, listOf(other.id))
            changed()
            source.refresh(silent = true)
        }
    }
}

/** Pick a person to fold into [into]: their faces become this person's. */
@Composable
private fun MergeSheet(into: PersonDto, onDismiss: () -> Unit, onPick: (PersonDto) -> Unit) {
    val c = LocalContext.current.container
    val people = rememberLoader("people-merge") { c.api.people(withHidden = false) }
    var confirm by remember { mutableStateOf<PersonDto?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(stringResource(R.string.merge_into, into.name.ifBlank { Strings.str(R.string.this_person) }), stringResource(R.string.pick_who_else_these_photos_show))
        when (val s = people.state) {
            is Load.Loading -> Box(Modifier.fillMaxWidth().padding(32.dp)) { LoadingView() }
            is Load.Err -> Text(s.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            is Load.Ok -> LazyVerticalGrid(
                columns = GridCells.Adaptive(80.dp),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.navigationBarsPadding(),
            ) {
                items(s.value.people.filter { it.id != into.id }, key = { it.id }) { p ->
                    Column(Modifier.clickable { confirm = p }, horizontalAlignment = Alignment.CenterHorizontally) {
                        PersonFace(p.id, p.updatedAt, Modifier.size(64.dp))
                        Text(p.name.ifBlank { Strings.str(R.string.unnamed) }, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    confirm?.let { other ->
        ConfirmDialog(
            stringResource(R.string.merge, other.name.ifBlank { Strings.str(R.string.this_person) }),
            stringResource(R.string.their_faces_will_belong_to_this_can, into.name.ifBlank { Strings.str(R.string.this_person) }),
            stringResource(R.string.merge_2),
            destructive = false,
            onDismiss = { confirm = null },
        ) {
            confirm = null
            onPick(other)
        }
    }
}
