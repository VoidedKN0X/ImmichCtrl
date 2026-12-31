package com.vknxworks.immichctrl.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vknxworks.immichctrl.AppContainer
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.container
import com.vknxworks.immichctrl.data.api.GroupRequestDto
import com.vknxworks.immichctrl.data.api.PersonDto
import com.vknxworks.immichctrl.data.api.UserDto
import com.vknxworks.immichctrl.data.api.dropInvite
import com.vknxworks.immichctrl.data.api.groupUsers
import com.vknxworks.immichctrl.data.api.inviteToGroup
import com.vknxworks.immichctrl.data.api.invitesFrom
import com.vknxworks.immichctrl.data.api.invitesToMe
import com.vknxworks.immichctrl.data.api.isAtLeast
import com.vknxworks.immichctrl.data.api.joinGroup
import com.vknxworks.immichctrl.data.api.leaveGroup
import com.vknxworks.immichctrl.data.api.me
import com.vknxworks.immichctrl.data.api.recogniseAgain
import com.vknxworks.immichctrl.data.api.sharePeople
import com.vknxworks.immichctrl.data.api.unsharePerson
import com.vknxworks.immichctrl.data.api.users
import com.vknxworks.immichctrl.data.timeline.Sources
import com.vknxworks.immichctrl.ui.components.ConfirmDialog
import com.vknxworks.immichctrl.ui.components.ErrorView
import com.vknxworks.immichctrl.ui.components.Group
import com.vknxworks.immichctrl.ui.components.GroupRow
import com.vknxworks.immichctrl.ui.components.Load
import com.vknxworks.immichctrl.ui.components.LoadingView
import com.vknxworks.immichctrl.ui.components.ScreenTopBar
import com.vknxworks.immichctrl.ui.components.SheetTitle
import com.vknxworks.immichctrl.ui.components.UserAvatar
import com.vknxworks.immichctrl.ui.components.rememberFreshLoader
import com.vknxworks.immichctrl.ui.components.runTask
import com.vknxworks.immichctrl.ui.theme.CtrlShapes

/** The server can share people between users. */
val AppContainer.sharesPeople: Boolean get() = isAtLeast(api.version, 4, 0)

/** What somebody may do with a person you share. */
enum class PersonRole(val key: String, @androidx.annotation.StringRes val labelRes: Int) {
    READ("read", R.string.role_see), WRITE("write", R.string.role_change), ADMIN("admin", R.string.role_all);

    companion object {
        fun of(key: String?): PersonRole? = entries.firstOrNull { it.key == key }
    }
}

/** [id] is the group you're in; [invites] with the people already in each group that asks you. */
private class PeopleGroup(val id: String, val members: List<UserDto>, val sent: List<Pair<GroupRequestDto, UserDto?>>, val invites: List<Pair<GroupRequestDto, List<UserDto>>>)

/**
 * The group of users whose photos are looked through for the same faces, who can then share people with each other.
 * Joining and leaving keep your people and their names. Recognising again doesn't, for everybody in the group.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedPeopleScreen() {
    val c = LocalContext.current.container
    val group = rememberFreshLoader(Unit) {
        val id = c.api.me().clusterGroupId ?: error(Strings.str(R.string.server_error_2))
        val sent = c.api.invitesFrom(id)
        val all = if (sent.isEmpty()) emptyMap() else c.api.users().associateBy { it.id }
        PeopleGroup(id, c.api.groupUsers(id), sent.map { it to all[it.userId] }, c.api.invitesToMe().map { it to c.api.groupUsers(it.clusterGroupId) })
    }
    var inviting by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf<UserDto?>(null) }
    var joining by remember { mutableStateOf<Pair<GroupRequestDto, String>?>(null) }
    var leaving by remember { mutableStateOf(false) }
    var again by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar(stringResource(R.string.share_people))
        when (val s = group.state) {
            is Load.Loading -> LoadingView()
            is Load.Err -> ErrorView(s.message) { group.reload() }
            is Load.Ok -> Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                val g = s.value
                val others = g.members.filter { it.id != c.me }
                Text(
                    stringResource(R.string.share_people_about),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                if (g.invites.isNotEmpty()) Group(stringResource(R.string.group_invites)) {
                    g.invites.forEach { (request, members) ->
                        val names = members.joinToString(Strings.str(R.string.list_separator_wide)) { it.name.ifBlank { it.email } }
                        GroupRow(names.ifBlank { stringResource(R.string.group_of_people) }, trailing = {
                            Row {
                                TextButton(onClick = { c.runTask(Strings.str(R.string.group_declined)) { c.api.dropInvite(request.id); group.reload(silent = true) } }) { Text(stringResource(R.string.decline)) }
                                TextButton(onClick = { joining = request to names }) { Text(stringResource(R.string.join)) }
                            }
                        })
                    }
                }
                Group(stringResource(R.string.group_members), footer = stringResource(if (others.isEmpty()) R.string.group_alone else R.string.group_members_sub)) {
                    others.forEach { u -> GroupRow(u.name.ifBlank { u.email }, u.email, showChevron = true, onClick = { sharing = u }) }
                    g.sent.forEach { (request, user) ->
                        val name = user?.let { it.name.ifBlank { it.email } } ?: stringResource(R.string.unnamed_person)
                        GroupRow(name, stringResource(R.string.group_invited), trailing = {
                            IconButton(onClick = { c.runTask(Strings.str(R.string.group_uninvited)) { c.api.dropInvite(request.id); group.reload(silent = true) } }) { Icon(Icons.Outlined.Close, stringResource(R.string.group_uninvite, name)) }
                        })
                    }
                    GroupRow(stringResource(R.string.group_invite), icon = Icons.Outlined.PersonAdd, onClick = { inviting = true })
                }
                if (others.isNotEmpty()) Group(null) {
                    GroupRow(stringResource(R.string.group_leave), icon = Icons.AutoMirrored.Outlined.Logout, onClick = { leaving = true })
                    GroupRow(stringResource(R.string.group_again), stringResource(R.string.group_again_sub), icon = Icons.Outlined.Face, onClick = { again = true })
                }
                Spacer(Modifier.height(32.dp))

                if (inviting) UserSheet(stringResource(R.string.group_invite), except = (g.members.map { it.id } + g.sent.map { it.first.userId } + listOfNotNull(c.me)).toSet(), onDismiss = { inviting = false }) { u ->
                    inviting = false
                    c.runTask(Strings.str(R.string.group_invite_sent, u.name.ifBlank { u.email })) { c.api.inviteToGroup(g.id, u.id); group.reload(silent = true) }
                }
                if (leaving) ConfirmDialog(stringResource(R.string.group_leave_q), stringResource(R.string.group_leave_text), stringResource(R.string.group_leave), onDismiss = { leaving = false }) {
                    leaving = false
                    c.runTask(Strings.str(R.string.group_left)) { c.api.leaveGroup(g.id); group.reload(silent = true); Sources.refreshAll() }
                }
                if (again) ConfirmDialog(stringResource(R.string.group_again_q), stringResource(R.string.group_again_text), stringResource(R.string.group_again_yes), onDismiss = { again = false }) {
                    again = false
                    c.runTask(Strings.str(R.string.group_again_started)) { c.api.recogniseAgain(g.id); Sources.refreshAll() }
                }
            }
        }
    }
    joining?.let { (request, names) ->
        ConfirmDialog(stringResource(R.string.group_join_q), stringResource(R.string.group_join_text, names), stringResource(R.string.join), onDismiss = { joining = null }) {
            joining = null
            c.runTask(Strings.str(R.string.group_joined)) { c.api.joinGroup(request.id); group.reload(silent = true); Sources.refreshAll() }
        }
    }
    sharing?.let { u ->
        val name = u.name.ifBlank { u.email }
        RoleSheet(stringResource(R.string.share_all_people_with, name), now = null, onDismiss = { sharing = null }, onStop = null) { role ->
            sharing = null
            c.runTask(Strings.str(R.string.share_all_people_done, name)) { c.api.sharePeople(null, u.id, role.key) }
        }
    }
}

/** Whom [person] is shared with; a tap changes it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePersonSheet(person: PersonDto, onDismiss: () -> Unit, onChanged: () -> Unit) {
    val c = LocalContext.current.container
    val members = rememberFreshLoader(person.id) { c.api.me().clusterGroupId?.let { c.api.groupUsers(it) }.orEmpty().filter { it.id != c.me } }
    var picked by remember { mutableStateOf<UserDto?>(null) }
    val u = picked
    if (u == null) ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(stringResource(R.string.share_person))
        when (val s = members.state) {
            is Load.Loading -> LoadingView(Modifier.height(160.dp))
            is Load.Err -> Text(s.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            is Load.Ok -> Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
                if (s.value.isEmpty()) Text(stringResource(R.string.share_person_nobody), modifier = Modifier.padding(horizontal = 24.dp))
                s.value.forEach { m ->
                    UserRow(m, person.sharedWith.firstOrNull { it.id == m.id }?.let { stringResource(PersonRole.of(it.role)?.labelRes ?: R.string.role_see) } ?: stringResource(R.string.not_shared)) { picked = m }
                }
            }
        }
    } else {
        val name = u.name.ifBlank { u.email }
        val now = person.sharedWith.firstOrNull { it.id == u.id }
        RoleSheet(name, PersonRole.of(now?.role), onDismiss = onDismiss, onStop = if (now == null) null else ({
            onDismiss()
            c.runTask(Strings.str(R.string.share_person_stopped, name)) { c.api.unsharePerson(person.id, u.id); onChanged() }
        })) { role ->
            onDismiss()
            c.runTask(Strings.str(R.string.share_person_done, name)) { c.api.sharePeople(listOf(person.id), u.id, role.key); onChanged() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoleSheet(title: String, now: PersonRole?, onDismiss: () -> Unit, onStop: (() -> Unit)?, onPick: (PersonRole) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(title)
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            PersonRole.entries.forEach { r ->
                Text(
                    stringResource(r.labelRes),
                    color = if (r == now) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().clickable { onPick(r) }.padding(horizontal = 24.dp, vertical = 14.dp),
                )
            }
            onStop?.let { Text(stringResource(R.string.stop_sharing), color = MaterialTheme.colorScheme.error, modifier = Modifier.fillMaxWidth().clickable(onClick = it).padding(horizontal = 24.dp, vertical = 14.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserSheet(title: String, except: Set<String>, onDismiss: () -> Unit, onPick: (UserDto) -> Unit) {
    val c = LocalContext.current.container
    val users = rememberFreshLoader(Unit) { c.api.users().filter { it.id !in except } }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainer, shape = CtrlShapes.Sheet) {
        SheetTitle(title)
        when (val s = users.state) {
            is Load.Loading -> LoadingView(Modifier.height(160.dp))
            is Load.Err -> Text(s.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
            is Load.Ok -> Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
                if (s.value.isEmpty()) Text(stringResource(R.string.group_nobody_left), modifier = Modifier.padding(horizontal = 24.dp))
                s.value.forEach { u -> UserRow(u, u.email) { onPick(u) } }
            }
        }
    }
}

@Composable
private fun UserRow(u: UserDto, below: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        UserAvatar(u.id, u.name, u.profileImagePath.isNotBlank(), u.profileChangedAt, u.avatarColor, Modifier.size(40.dp))
        Column(Modifier.padding(start = 14.dp)) {
            Text(u.name.ifBlank { u.email }, style = MaterialTheme.typography.bodyLarge)
            Text(below, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
