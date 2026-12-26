package com.vknxworks.immichctrl.ui.nav

import kotlinx.serialization.Serializable

// Tabs
@Serializable data object PhotosRoute
@Serializable data object SearchRoute
@Serializable data object LibraryRoute
@Serializable data object YouRoute

/** Full-screen viewer, paging through the grid it was opened from ([source] key, see Sources). */
@Serializable data class ViewerRoute(val source: String, val index: Int, val assetId: String)

@Serializable data class AlbumsRoute(val shared: Boolean)
@Serializable data class AlbumRoute(val id: String)
@Serializable data class PickAssetsRoute(val albumId: String)
@Serializable data object PeopleRoute
@Serializable data class PersonRoute(val id: String)
@Serializable data object PlacesRoute
@Serializable data object MapRoute
@Serializable data class PlaceRoute(val city: String)

/** kind: favorites, archive, trash, videos, recent */
@Serializable data class CollectionRoute(val kind: String)
@Serializable data object LockedRoute
@Serializable data object SharedLinksRoute
@Serializable data object PartnersRoute
@Serializable data class PartnerRoute(val userId: String, val name: String)
@Serializable data object TagsRoute
@Serializable data class SimilarRoute(val id: String)
@Serializable data class TagRoute(val id: String, val name: String)
@Serializable data class FoldersRoute(val path: String = "")
@Serializable data class MemoryRoute(val id: String, val alone: Boolean = false)
@Serializable data object KeptMemoriesRoute
@Serializable data object SharedPeopleRoute
@Serializable data class AlbumMapRoute(val id: String, val name: String)

@Serializable data object BackupRoute
@Serializable data object SettingsRoute
@Serializable data object AccountsRoute
@Serializable data object AddAccountRoute
@Serializable data object AdminRoute

// Photos on this phone
@Serializable data object LocalAlbumsRoute

// Without a server (photos on this phone only)
@Serializable data object PhonePhotosRoute
@Serializable data object PhoneAlbumsRoute
@Serializable data class LocalAlbumRoute(val bucketId: String, val name: String)
@Serializable data object FreeUpSpaceRoute
/** A photo or video another app opened with ImmichCtrl. */
@Serializable data object ExternalViewRoute

// Viewer extras
@Serializable data class EditorRoute(val assetId: String)
/** Cut a piece out of a video: [assetId] on the server (empty when it's only on the phone), [localUri] a copy on the phone. */
@Serializable data class TrimRoute(val assetId: String = "", val localUri: String? = null, val name: String? = null, val takenMs: Long = 0L)
@Serializable data class SlideshowRoute(val source: String, val index: Int)

// Library extras
@Serializable data object DuplicatesRoute
@Serializable data class OfflineAlbumRoute(val albumId: String)

// Settings
@Serializable data object NetworkingRoute

// Account
@Serializable data object SessionsRoute
@Serializable data object ApiKeysRoute
@Serializable data object PasskeysRoute
@Serializable data object NotificationsRoute
