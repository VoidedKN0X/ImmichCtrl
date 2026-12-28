package com.vknxworks.immichctrl.ui.nav
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.vknxworks.immichctrl.ui.components.runTask
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import com.vknxworks.immichctrl.ui.theme.islandSource
import com.vknxworks.immichctrl.ui.theme.glass

import com.vknxworks.immichctrl.ui.theme.pulseBackground
import com.vknxworks.immichctrl.ui.theme.PulseStatusBar
import com.vknxworks.immichctrl.ui.theme.pulseGlow
import com.vknxworks.immichctrl.ui.theme.LocalCtrlColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.vknxworks.immichctrl.container
import androidx.compose.runtime.saveable.rememberSaveable
import com.vknxworks.immichctrl.data.auth.ShutSignIn
import com.vknxworks.immichctrl.ui.auth.SavedSignInShut
import com.vknxworks.immichctrl.ui.auth.SignInScreen
import com.vknxworks.immichctrl.ui.backup.BackupScreen
import com.vknxworks.immichctrl.ui.components.LoadingView
import com.vknxworks.immichctrl.ui.components.LocalBottomClearance
import com.vknxworks.immichctrl.ui.components.LocalHazeState
import com.vknxworks.immichctrl.ui.library.AlbumScreen
import com.vknxworks.immichctrl.ui.library.AlbumsScreen
import com.vknxworks.immichctrl.ui.library.CollectionScreen
import com.vknxworks.immichctrl.ui.library.FoldersScreen
import com.vknxworks.immichctrl.ui.library.LibraryScreen
import com.vknxworks.immichctrl.ui.library.LockedScreen
import com.vknxworks.immichctrl.ui.library.MapScreen
import com.vknxworks.immichctrl.ui.library.PartnerScreen
import com.vknxworks.immichctrl.ui.library.PartnersScreen
import com.vknxworks.immichctrl.ui.library.PeopleScreen
import com.vknxworks.immichctrl.ui.library.PersonScreen
import com.vknxworks.immichctrl.ui.library.PickAssetsScreen
import com.vknxworks.immichctrl.ui.library.PlaceScreen
import com.vknxworks.immichctrl.ui.library.PlacesScreen
import com.vknxworks.immichctrl.ui.library.SharedLinksScreen
import com.vknxworks.immichctrl.ui.library.TagScreen
import com.vknxworks.immichctrl.ui.library.TagsScreen
import com.vknxworks.immichctrl.ui.photos.PhotosScreen
import com.vknxworks.immichctrl.ui.library.DuplicatesScreen
import com.vknxworks.immichctrl.ui.library.OfflineAlbumScreen
import com.vknxworks.immichctrl.ui.local.FreeUpSpaceScreen
import com.vknxworks.immichctrl.ui.local.LocalAlbumScreen
import com.vknxworks.immichctrl.ui.local.LocalAlbumsScreen
import com.vknxworks.immichctrl.ui.settings.NetworkingScreen
import com.vknxworks.immichctrl.ui.viewer.EditorScreen
import com.vknxworks.immichctrl.ui.viewer.ExternalViewScreen
import com.vknxworks.immichctrl.ui.viewer.MemoryScreen
import com.vknxworks.immichctrl.ui.viewer.SlideshowScreen
import com.vknxworks.immichctrl.ui.components.findActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.runtime.LaunchedEffect
import com.vknxworks.immichctrl.ui.components.PillButton
import com.vknxworks.immichctrl.ui.search.SearchScreen
import com.vknxworks.immichctrl.ui.settings.AccountsScreen
import com.vknxworks.immichctrl.ui.settings.AdminScreen
import com.vknxworks.immichctrl.ui.settings.SettingsScreen
import com.vknxworks.immichctrl.ui.settings.YouScreen
import com.vknxworks.immichctrl.ui.viewer.ViewerScreen
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.res.stringResource
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.R

@Composable
fun AppRoot() {
    val c = LocalContext.current.container
    val ready by c.sessions.ready.collectAsStateWithLifecycle()
    val active by c.sessions.active.collectAsStateWithLifecycle()
    val shut by c.sessions.shut.collectAsStateWithLifecycle()
    // Keeps each account's screens (back stack, scroll positions) while the app is locked.
    val screens = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    Surface(Modifier.fillMaxSize().pulseBackground(), color = androidx.compose.ui.graphics.Color.Transparent, contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground) {
        val settings by c.settings.settings.collectAsStateWithLifecycle()
        val locked by c.appLock.locked.collectAsStateWithLifecycle()
        val lockOn = settings.appLock || c.vault.enabled
        // Updated from the old app lock (the phone's screen lock): no PIN chosen yet.
        val legacy = settings.appLock && !c.vault.enabled
        val unreadable by c.settings.safe.unreadable.collectAsStateWithLifecycle()
        val showLock = (ready || unreadable) && lockOn && locked
        val request = c.appLock.request
        // "Forgot PIN?" was confirmed: the servers are told, then the app starts again.
        if (c.vault.unfinishedReset != null) {
            LoadingView()
            return@Surface
        }
        when {
            // Without the accounts there is nothing to go on with: this stays until they can be read, or you start over.
            unreadable && !showLock -> com.vknxworks.immichctrl.ui.components.SettingsNotice({}, c.settings.safe::tryAgain) { c.settings.safe.startOver() }
            !ready -> LoadingView()
            // The lock comes before everything else: with the login sealed there may be no session yet.
            showLock -> Unit
            legacy -> Unit
            active == null && shut != null -> SavedSignIn(shut!!)
            active == null && settings.phoneOnly -> PhoneScaffold()
            active == null -> {
                SignInScreen(onDone = {}, onCancel = null)
                com.vknxworks.immichctrl.ui.lock.NotSignedOutNotice()
            }
            // While locked the app's screens aren't composed at all, not just covered: dialogs, menus and
            // sheets are windows of their own that would stay above (and usable over) the lock screen, and
            // covered screens would keep playing video and stay readable by accessibility services.
            // Their state is saved and comes back on unlock.
            else -> key(active!!.account.key) {
                screens.SaveableStateProvider(active!!.account.key) { MainScaffold() }
            }
        }
        // An address from before plain HTTP was limited to private addresses, reached at a public one: say so.
        if (ready && !showLock && !legacy && active != null) com.vknxworks.immichctrl.ui.components.PublicHttpWarning()
        when {
            showLock && legacy -> com.vknxworks.immichctrl.ui.lock.LegacyLockScreen()
            showLock -> com.vknxworks.immichctrl.ui.lock.PinLockScreen()
            ready && legacy -> com.vknxworks.immichctrl.ui.lock.MandatoryPinScreen()
            ready && request != null -> com.vknxworks.immichctrl.ui.lock.PinRequestScreen(request)
        }

        // Photos that stayed on the phone after "remove from this phone", and why.
        val stayed by c.device.notice.collectAsStateWithLifecycle()
        stayed?.takeIf { ready && !showLock && !legacy }?.let { text ->
            com.vknxworks.immichctrl.ui.components.CtrlAlertDialog(
                onDismissRequest = { c.device.notice.value = null },
                title = { androidx.compose.material3.Text(stringResource(R.string.stays_title)) },
                text = { androidx.compose.material3.Text(text, modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = { androidx.compose.material3.TextButton(onClick = { c.device.notice.value = null }) { androidx.compose.material3.Text(stringResource(android.R.string.ok)) } },
            )
        }

        // Photos another app shared to ImmichCtrl are only uploaded once the user says so.
        val pending by c.pendingUploads.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val uploads = pending
        if (ready && !showLock && !legacy && !uploads.isNullOrEmpty()) {
            val acc = active?.account
            if (acc == null) {
                LaunchedEffect(uploads) {
                    c.pendingUploads.value = null
                    android.widget.Toast.makeText(context, Strings.str(R.string.sign_in_to_an_immich_server_first), android.widget.Toast.LENGTH_LONG).show()
                }
            } else {
                com.vknxworks.immichctrl.ui.components.ConfirmDialog(
                    stringResource(R.string.upload_to_immich),
                    stringResource(R.string.shared_from_another_app_will_be, com.vknxworks.immichctrl.ui.components.countLabel(uploads.size, R.plurals.count_items), acc.name.ifBlank { acc.email }, acc.serverName),
                    stringResource(R.string.upload),
                    destructive = false,
                    // Another app asked for this upload: nothing may be drawn over the dialog to trick the tap.
                    guarded = true,
                    onDismiss = { c.pendingUploads.value = null },
                ) {
                    c.pendingUploads.value = null
                    (context.findActivity() as? com.vknxworks.immichctrl.MainActivity)?.uploadShared(uploads)
                }
            }
        }
    }
}

/** Screens read-only mode never shows: they change the account, its settings or what's on the server. */
private fun androidx.navigation.NavDestination.blockedInReadOnly(): Boolean =
    hasRoute(YouRoute::class) || hasRoute(SettingsRoute::class) || hasRoute(AccountsRoute::class) ||
        hasRoute(AddAccountRoute::class) || hasRoute(AdminRoute::class) || hasRoute(BackupRoute::class) ||
        hasRoute(NetworkingRoute::class) || hasRoute(LockedRoute::class) ||
        hasRoute(SharedLinksRoute::class) || hasRoute(FreeUpSpaceRoute::class) || hasRoute(PickAssetsRoute::class) ||
        hasRoute(EditorRoute::class) || hasRoute(DuplicatesRoute::class) || hasRoute(TrimRoute::class) ||
        hasRoute(SessionsRoute::class) || hasRoute(ApiKeysRoute::class) || hasRoute(PasskeysRoute::class) || hasRoute(NotificationsRoute::class)

private data class TopDest(val route: Any, val item: TabItem)

// Built when asked for, so the tab names follow the phone's language.
private val topDestinations: List<TopDest> get() = listOf(
    TopDest(PhotosRoute, TabItem(Strings.str(R.string.photos), Icons.Outlined.Photo, Icons.Outlined.Photo)),
    TopDest(SearchRoute, TabItem(Strings.str(R.string.search), Icons.Outlined.Search, Icons.Outlined.Search)),
    TopDest(LibraryRoute, TabItem(Strings.str(R.string.library), Icons.Outlined.PhotoLibrary, Icons.Outlined.PhotoLibrary)),
)

/** You were signed in, and the saved sign-in can't be opened: what happened, or signing in again. */
@Composable
private fun SavedSignIn(shut: ShutSignIn) {
    val c = LocalContext.current.container
    val accounts by c.sessions.accounts.collectAsStateWithLifecycle()
    var again by rememberSaveable(shut.account.key) { mutableStateOf(false) }
    if (again) {
        SignInScreen(onDone = {}, onCancel = { again = false }, known = shut.account)
        return
    }
    SavedSignInShut(
        server = shut.account.serverName,
        busy = shut.busy,
        others = accounts.filter { it.key != shut.account.key }.map { it.key to "${it.name.ifBlank { it.email }} (${it.serverName})" },
        onRetry = { c.sessions.retry() },
        onOpen = { key -> c.runTask { c.sessions.switchTo(key) } },
        onSignIn = { again = true },
    )
}

@Composable
private fun MainScaffold() {
    val navController = rememberNavController()
    val navigator = remember(navController) { Navigator(navController) }
    val backStack by navController.currentBackStackEntryAsState()
    val dest = backStack?.destination
    val selectedIndex = topDestinations.indexOfFirst { top -> dest?.hierarchy?.any { it.hasRoute(top.route::class) } == true }
    val inViewer = dest?.hasRoute(ViewerRoute::class) == true
    // Full-screen photos and videos keep a black status bar: no tinted strip over the picture.
    val fullScreenMedia = inViewer || dest?.let { d -> d.hasRoute(ExternalViewRoute::class) || d.hasRoute(TrimRoute::class) || d.hasRoute(MemoryRoute::class) || d.hasRoute(SlideshowRoute::class) } == true
    val hideTabs = remember { mutableStateOf(false) }

    val c = LocalContext.current.container
    val settings by c.settings.settings.collectAsStateWithLifecycle()
    val readOnly = settings.readOnly

    // Android 13's notification permission: asked once, by itself, when the main screens show and something
    // that notifies is on (automatic backup, or server alerts for admins, which are on from the start), or
    // the first time an upload or offline album starts. After that only Backup and Settings ask.
    val notify = com.vknxworks.immichctrl.ui.components.rememberNotifyPermission()
    val notifyWanted by com.vknxworks.immichctrl.data.NotifyPermission.wanted.collectAsStateWithLifecycle()
    LaunchedEffect(notifyWanted) {
        val st = c.settings.current()
        val admin = c.sessions.active.value?.account?.isAdmin == true
        if (notifyWanted > 0 || st.backupEnabled || (admin && st.adminAlerts)) notify.askOnce()
    }

    // Notifications and other apps ask for something to be opened.
    val openRequest by c.openRequests.collectAsStateWithLifecycle()
    LaunchedEffect(openRequest) {
        val req = openRequest ?: return@LaunchedEffect
        c.openRequests.value = null
        when {
            req.startsWith("memory:") -> navigator.navigate(MemoryRoute(req.removePrefix("memory:")))
            req.startsWith("asset:") -> req.removePrefix("asset:").let { id -> navigator.navigate(ViewerRoute("open:$id", 0, id)) }
            req == "admin" -> if (c.sessions.active.value?.account?.isAdmin == true && !readOnly) navigator.navigate(AdminRoute)
            req == "backup" -> if (!readOnly) navigator.navigate(BackupRoute)
        }
    }
    val external by c.externalUris.collectAsStateWithLifecycle()
    LaunchedEffect(external) {
        if (!external.isNullOrEmpty() && dest?.hasRoute(ExternalViewRoute::class) != true) navigator.navigate(ExternalViewRoute)
    }
    // Read-only mode keeps to the Photos tab: the other tabs, the You page (now opened from the
    // profile picture rather than a tab) and everything that changes the account or settings are left.
    val offLimits = selectedIndex > 0 || dest?.blockedInReadOnly() == true
    LaunchedEffect(readOnly, offLimits) { if (readOnly && offLimits) navController.navigate(PhotosRoute) { popUpTo(0) } }


    fun selectTab(i: Int) {
        // The tab that is already showing: back to the top of its page.
        if (i == selectedIndex) { TabReselect.fire(topDestinations[i].route); return }
        navController.navigate(topDestinations[i].route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // One navigation host for both layouts: it moves between the rail and the bar layout instead of being rebuilt,
    // so turning the phone keeps every page, its scroll position and what was typed.
    val host = remember(navController) { androidx.compose.runtime.movableContentOf { AppNavHost(navController) } }
    CompositionLocalProvider(LocalNavigator provides navigator, LocalHideTabs provides hideTabs) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pulseGlow(LocalCtrlColors.current.isDark).windowInsetsPadding(sideInsets())) {
            if (maxWidth >= 600.dp && !inViewer && !readOnly) {
                // Tablets and unfolded foldables: a side rail.
                Row(Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxHeight().statusBarsPadding(),
                    ) {
                        Spacer(Modifier.weight(1f))
                        topDestinations.forEachIndexed { i, top ->
                            val selected = i == selectedIndex
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(i) },
                                icon = { Icon(if (selected) top.item.selectedIcon else top.item.icon, contentDescription = top.item.label, modifier = Modifier.size(22.dp)) },
                                label = { Text(top.item.label) },
                                colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                                    selectedIconColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.OnAccent,
                                    selectedTextColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Text,
                                    indicatorColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Accent,
                                    unselectedIconColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Muted,
                                    unselectedTextColor = com.vknxworks.immichctrl.ui.theme.CtrlColors.Muted,
                                ),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) { host() }
                }
            } else {
                PhoneLayout(
                    navController = navController,
                    showTabs = selectedIndex >= 0 && !hideTabs.value && !readOnly,
                    selectedIndex = selectedIndex,
                    onSelect = ::selectTab,
                    host = { host() },
                )
            }
            // Above the tab bar and the viewer's buttons.
            com.vknxworks.immichctrl.ui.components.UndoBar(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 104.dp).widthIn(max = 560.dp))
            if (!fullScreenMedia) PulseStatusBar(LocalCtrlColors.current.isDark)
        }
    }
}

/**
 * Phones: content runs edge to edge and scrolls under a floating glass island.
 * The island shows on the main tabs; pushed screens get the full height.
 */
@Composable
private fun PhoneLayout(
    navController: NavHostController,
    showTabs: Boolean,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tabs: List<TopDest> = topDestinations,
    host: @Composable (NavHostController) -> Unit = { AppNavHost(it) },
) {
    val hazeState = rememberHazeState()
    val density = LocalDensity.current
    var overlayHeight by remember { mutableStateOf(0.dp) }

    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalBottomClearance provides if (selectedIndex >= 0) overlayHeight else 0.dp,
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
                host(navController)
            }
            AnimatedVisibility(
                visible = showTabs,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { if (it.height > 0) overlayHeight = with(density) { it.height.toDp() } }
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = com.vknxworks.immichctrl.ui.components.CtrlBottomBarMargin),
            ) {
                com.vknxworks.immichctrl.ui.components.CtrlBottomBar(
                    items = tabs.map { it.item },
                    selectedIndex = selectedIndex,
                    onSelect = onSelect,
                )
            }
        }
    }
}

private val phoneDestinations: List<TopDest> get() = listOf(
    TopDest(PhonePhotosRoute, TabItem(Strings.str(R.string.photos), Icons.Outlined.Photo, Icons.Outlined.Photo)),
    TopDest(PhoneAlbumsRoute, TabItem(Strings.str(R.string.albums), Icons.Outlined.PhotoLibrary, Icons.Outlined.PhotoLibrary)),
)

/**
 * "Use without a server": the phone's own photos and videos, with no Immich account. Signing in to a server from
 * here switches to the full app (AppRoot shows it as soon as there is an account).
 */
@Composable
private fun PhoneScaffold() {
    val c = LocalContext.current.container
    val navController = rememberNavController()
    val navigator = remember(navController) { Navigator(navController) }
    val backStack by navController.currentBackStackEntryAsState()
    val dest = backStack?.destination
    val selectedIndex = phoneDestinations.indexOfFirst { top -> dest?.hierarchy?.any { it.hasRoute(top.route::class) } == true }
    val hideTabs = remember { mutableStateOf(false) }

    // Photos and videos other apps open in ImmichCtrl.
    val external by c.externalUris.collectAsStateWithLifecycle()
    LaunchedEffect(external) {
        if (!external.isNullOrEmpty() && dest?.hasRoute(ExternalViewRoute::class) != true) {
            navController.currentBackStackEntryFlow.first()
            navigator.navigate(ExternalViewRoute)
        }
    }
    // Server-only requests (memories, server photos, admin, backup) have nothing to open here.
    val openRequest by c.openRequests.collectAsStateWithLifecycle()
    LaunchedEffect(openRequest) { if (openRequest != null) c.openRequests.value = null }

    fun selectTab(i: Int) {
        if (i == selectedIndex) { TabReselect.fire(phoneDestinations[i].route); return }
        navController.navigate(phoneDestinations[i].route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalNavigator provides navigator, LocalHideTabs provides hideTabs) {
        Box(Modifier.fillMaxSize().pulseBackground()) {
            PhoneLayout(
                navController = navController,
                showTabs = selectedIndex >= 0 && !hideTabs.value,
                selectedIndex = selectedIndex,
                onSelect = ::selectTab,
                tabs = phoneDestinations,
                host = { PhoneNavHost(it) },
            )
        }
    }
}

@Composable
private fun PhoneNavHost(navController: NavHostController) {
    NavHost(navController, startDestination = PhonePhotosRoute, modifier = Modifier.islandSource()) {
        composable<PhonePhotosRoute> { com.vknxworks.immichctrl.ui.local.PhonePhotosScreen() }
        composable<PhoneAlbumsRoute> { com.vknxworks.immichctrl.ui.local.PhoneAlbumsScreen() }
        composable<LocalAlbumRoute> {
            val r = it.toRoute<LocalAlbumRoute>()
            LocalAlbumScreen(r.bucketId, r.name)
        }
        composable<ViewerRoute> {
            val r = it.toRoute<ViewerRoute>()
            DarkScreen { ViewerScreen(r.source, r.index, r.assetId) }
        }
        composable<ExternalViewRoute> { DarkScreen { ExternalViewScreen() } }
        composable<TrimRoute> {
            val r = it.toRoute<TrimRoute>()
            DarkScreen { com.vknxworks.immichctrl.ui.viewer.TrimScreen(r.assetId, r.localUri, r.name, r.takenMs) }
        }
        composable<SettingsRoute> { SettingsScreen() }
        composable<AddAccountRoute> {
            SignInScreen(onDone = {}, onCancel = { if (navController.previousBackStackEntry != null) navController.popBackStack() })
        }
    }
}

@Composable
private fun AppNavHost(navController: NavHostController) {
    NavHost(navController, startDestination = PhotosRoute, modifier = Modifier.islandSource()) {
        composable<PhotosRoute> { PhotosScreen() }
        composable<SearchRoute> { SearchScreen() }
        composable<LibraryRoute> { LibraryScreen() }
        composable<YouRoute> { YouScreen() }

        composable<ViewerRoute> {
            val r = it.toRoute<ViewerRoute>()
            DarkScreen { ViewerScreen(r.source, r.index, r.assetId) }
        }
        composable<AlbumsRoute> { AlbumsScreen(it.toRoute<AlbumsRoute>().shared) }
        composable<AlbumRoute> { AlbumScreen(it.toRoute<AlbumRoute>().id) }
        composable<PickAssetsRoute> { PickAssetsScreen(it.toRoute<PickAssetsRoute>().albumId) }
        composable<PeopleRoute> { PeopleScreen() }
        composable<PersonRoute> { PersonScreen(it.toRoute<PersonRoute>().id) }
        composable<PlacesRoute> { PlacesScreen() }
        composable<MapRoute> { MapScreen() }
        composable<AlbumMapRoute> { val r = it.toRoute<AlbumMapRoute>(); MapScreen(r.id, r.name) }
        composable<SharedPeopleRoute> { com.vknxworks.immichctrl.ui.library.SharedPeopleScreen() }
        composable<KeptMemoriesRoute> { com.vknxworks.immichctrl.ui.library.KeptMemoriesScreen() }
        composable<PlaceRoute> { PlaceScreen(it.toRoute<PlaceRoute>().city) }
        composable<CollectionRoute> { CollectionScreen(it.toRoute<CollectionRoute>().kind) }
        composable<LockedRoute> { LockedScreen() }
        composable<SharedLinksRoute> { SharedLinksScreen() }
        composable<PartnersRoute> { PartnersScreen() }
        composable<PartnerRoute> {
            val r = it.toRoute<PartnerRoute>()
            PartnerScreen(r.userId, r.name)
        }
        composable<TagsRoute> { TagsScreen() }
        composable<SimilarRoute> { com.vknxworks.immichctrl.ui.library.SimilarScreen(it.toRoute<SimilarRoute>().id) }
        composable<TagRoute> {
            val r = it.toRoute<TagRoute>()
            TagScreen(r.id, r.name)
        }
        composable<FoldersRoute> { FoldersScreen(it.toRoute<FoldersRoute>().path) }
        composable<MemoryRoute> { DarkScreen { val r = it.toRoute<MemoryRoute>(); MemoryScreen(r.id, r.alone) } }
        composable<BackupRoute> { BackupScreen() }
        composable<SettingsRoute> { SettingsScreen() }
        composable<AccountsRoute> { AccountsScreen() }
        composable<AdminRoute> { AdminScreen() }
        composable<LocalAlbumsRoute> { LocalAlbumsScreen() }
        composable<LocalAlbumRoute> {
            val r = it.toRoute<LocalAlbumRoute>()
            LocalAlbumScreen(r.bucketId, r.name)
        }
        composable<FreeUpSpaceRoute> { FreeUpSpaceScreen() }
        composable<ExternalViewRoute> { DarkScreen { ExternalViewScreen() } }
        composable<EditorRoute> { DarkScreen { EditorScreen(it.toRoute<EditorRoute>().assetId) } }
        composable<TrimRoute> {
            val r = it.toRoute<TrimRoute>()
            DarkScreen { com.vknxworks.immichctrl.ui.viewer.TrimScreen(r.assetId, r.localUri, r.name, r.takenMs) }
        }
        composable<SlideshowRoute> {
            val r = it.toRoute<SlideshowRoute>()
            DarkScreen { SlideshowScreen(r.source, r.index) }
        }
        composable<DuplicatesRoute> { DuplicatesScreen() }
        composable<OfflineAlbumRoute> { OfflineAlbumScreen(it.toRoute<OfflineAlbumRoute>().albumId) }
        composable<NetworkingRoute> { NetworkingScreen() }
        composable<SessionsRoute> { com.vknxworks.immichctrl.ui.settings.SessionsScreen() }
        composable<ApiKeysRoute> { com.vknxworks.immichctrl.ui.settings.ApiKeysScreen() }
        composable<PasskeysRoute> { com.vknxworks.immichctrl.ui.settings.PasskeysScreen() }
        composable<NotificationsRoute> { com.vknxworks.immichctrl.ui.settings.NotificationsScreen() }
        composable<AddAccountRoute> {
            SignInScreen(onDone = { navController.popBackStack(PhotosRoute, false) }, onCancel = { if (navController.previousBackStackEntry != null) navController.popBackStack() })
        }
    }
}

/**
 * The photo viewer, slideshows, memories and the editor stay dark in light mode too (photos first): the dark
 * Signal palette, with light status and navigation bar icons while they're open.
 */
@Composable
private fun DarkScreen(content: @Composable () -> Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    androidx.compose.runtime.DisposableEffect(view, systemDark) {
        val window = (view.context.findActivity())?.window
        val ctl = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        ctl?.isAppearanceLightStatusBars = false
        ctl?.isAppearanceLightNavigationBars = false
        onDispose {
            ctl?.isAppearanceLightStatusBars = !systemDark
            ctl?.isAppearanceLightNavigationBars = !systemDark
        }
    }
    com.vknxworks.immichctrl.ui.theme.CtrlDarkTheme {
        Box(Modifier.fillMaxSize().pulseBackground()) { content() }
    }
}

/**
 * Sideways, the navigation buttons and the camera cutout sit at the left or right edge: the screens keep clear of
 * them (the background still runs edge to edge).
 */
@Composable
private fun sideInsets(): androidx.compose.foundation.layout.WindowInsets =
    androidx.compose.foundation.layout.WindowInsets.navigationBars.union(androidx.compose.foundation.layout.WindowInsets.displayCutout)
        .only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal)
