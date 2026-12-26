package com.vknxworks.immichctrl.data.api

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer

// ---------- JSON helpers ----------

internal fun toJson(v: Any?): JsonElement = when (v) {
    null -> JsonNull
    is JsonElement -> v
    is String -> JsonPrimitive(v)
    is Number -> JsonPrimitive(v)
    is Boolean -> JsonPrimitive(v)
    is Enum<*> -> JsonPrimitive(v.name)
    is Collection<*> -> JsonArray(v.map { toJson(it) })
    is Map<*, *> -> JsonObject(v.entries.associate { it.key.toString() to toJson(it.value) })
    else -> JsonPrimitive(v.toString())
}

/** A JSON object from pairs; null values are left out. */
fun obj(vararg pairs: Pair<String, Any?>): JsonObject =
    JsonObject(pairs.filter { it.second != null }.associate { it.first to toJson(it.second) })

/** Explicit JSON null, for fields that must be cleared. */
val Null: JsonElement = JsonNull

/** A text field that may be emptied: Immich 4 wants null for that and is dropping the empty text, before it wasn't always allowed. */
fun textOrNull(text: String, serverMajor: Int): Any = if (text.isEmpty() && serverMajor >= 4) Null else text

internal suspend inline fun <reified T> ImmichClient.get(path: String, vararg q: Pair<String, Any?>): T =
    call("GET", path, serializer<T>(), null, *q)

internal suspend inline fun <reified T> ImmichClient.send(method: String, path: String, body: JsonElement? = null, vararg q: Pair<String, Any?>): T =
    call(method, path, serializer<T>(), body, *q)

internal suspend fun ImmichClient.sendUnit(method: String, path: String, body: JsonElement? = null, vararg q: Pair<String, Any?>) {
    raw(method, path, body, *q)
}

// ---------- Server ----------

suspend fun ImmichClient.ping(): PingDto = get("/server/ping")
suspend fun ImmichClient.serverVersion(): ServerVersionDto = get("/server/version")
suspend fun ImmichClient.serverAbout(): ServerAboutDto = get("/server/about")
suspend fun ImmichClient.serverStorage(): ServerStorageDto = get("/server/storage")
suspend fun ImmichClient.serverStats(): ServerStatsDto = get("/server/statistics")

// ---------- Auth ----------

/** From Immich 4 on: the code from the server's passkey page, together with what it was asked with. */
suspend fun ImmichClient.passkeyLogin(code: String, verifier: String): LoginResponse =
    send("POST", "/auth/exchange", obj("code" to code, "codeVerifier" to verifier))

suspend fun ImmichClient.passkeys(): List<PasskeyDto> = get("/passkeys")
suspend fun ImmichClient.renamePasskey(id: String, name: String?) =
    sendUnit("PATCH", "/passkeys/$id", obj("name" to (name ?: Null)))
suspend fun ImmichClient.deletePasskey(id: String) = sendUnit("DELETE", "/passkeys/$id")

suspend fun ImmichClient.login(email: String, password: String): LoginResponse =
    send("POST", "/auth/login", obj("email" to email, "password" to password))

suspend fun ImmichClient.logout() = sendUnit("POST", "/auth/logout")
suspend fun ImmichClient.authStatus(): AuthStatusDto = get("/auth/status")
suspend fun ImmichClient.unlockSession(pin: String) = sendUnit("POST", "/auth/session/unlock", obj("pinCode" to pin))
suspend fun ImmichClient.lockSession() = sendUnit("POST", "/auth/session/lock")
suspend fun ImmichClient.setupPin(pin: String) = sendUnit("POST", "/auth/pin-code", obj("pinCode" to pin))
suspend fun ImmichClient.changePin(oldPin: String, newPin: String) =
    sendUnit("PUT", "/auth/pin-code", obj("pinCode" to oldPin, "newPinCode" to newPin))

suspend fun ImmichClient.changePassword(old: String, new: String) =
    sendUnit("POST", "/auth/change-password", obj("password" to old, "newPassword" to new))

suspend fun ImmichClient.oauthAuthorize(redirectUri: String, state: String, challenge: String): OAuthAuthorizeDto =
    send("POST", "/oauth/authorize", obj("redirectUri" to redirectUri, "state" to state, "codeChallenge" to challenge))

suspend fun ImmichClient.oauthCallback(url: String, state: String, verifier: String): LoginResponse =
    send("POST", "/oauth/callback", obj("url" to url, "state" to state, "codeVerifier" to verifier))

// ---------- Users ----------

suspend fun ImmichClient.me(): UserMeDto = get("/users/me")
suspend fun ImmichClient.users(): List<UserDto> = get("/users")
suspend fun ImmichClient.updateMe(name: String) = sendUnit(UPDATE, "/users/me", obj("name" to name))

// ---------- Timeline ----------

/** Filters shared by the bucket list and each bucket's contents. */
data class TimelineQuery(
    val albumId: String? = null,
    val personId: String? = null,
    val tagId: String? = null,
    val userId: String? = null,
    val isFavorite: Boolean? = null,
    val isTrashed: Boolean? = null,
    val visibility: String? = null,
    val withPartners: Boolean? = null,
    val withStacked: Boolean? = null,
    val order: String? = null,
    /** "createdAt" sorts by upload date (Immich 3 and newer); null means date taken. */
    val orderBy: String? = null,
) {
    fun params(): Array<Pair<String, Any?>> = arrayOf(
        "albumId" to albumId,
        "personId" to personId,
        "tagId" to tagId,
        "userId" to userId,
        "isFavorite" to isFavorite,
        "isTrashed" to isTrashed,
        "visibility" to visibility,
        "withPartners" to withPartners,
        "withStacked" to withStacked,
        "order" to order,
        "orderBy" to orderBy,
    )
}

suspend fun ImmichClient.timeBuckets(q: TimelineQuery): List<TimeBucketDto> = get("/timeline/buckets", *q.params())

suspend fun ImmichClient.timeBucket(q: TimelineQuery, bucket: String): List<Asset> =
    get<TimeBucketAssetsDto>("/timeline/bucket", "timeBucket" to bucket, *q.params()).toAssets()

// ---------- Assets ----------

suspend fun ImmichClient.asset(id: String): AssetDto = get("/assets/$id")

/** Updates one asset. Fields: isFavorite, visibility, description, rating, dateTimeOriginal, latitude, longitude. */
suspend fun ImmichClient.updateAsset(id: String, vararg fields: Pair<String, Any?>): AssetDto =
    send(UPDATE, "/assets/$id", obj(*fields))

suspend fun ImmichClient.updateAssets(ids: Collection<String>, vararg fields: Pair<String, Any?>) =
    sendUnit(UPDATE, "/assets", obj("ids" to ids.toList(), *fields))

/** Moves to the trash, or deletes permanently when [force] (or when the server's trash is off). */
suspend fun ImmichClient.deleteAssets(ids: Collection<String>, force: Boolean = false) =
    sendUnit("DELETE", "/assets", obj("ids" to ids.toList(), "force" to force))

suspend fun ImmichClient.restoreAssets(ids: Collection<String>): TrashResultDto =
    send("POST", "/trash/restore/assets", obj("ids" to ids.toList()))

suspend fun ImmichClient.restoreAllTrash(): TrashResultDto = send("POST", "/trash/restore")
suspend fun ImmichClient.emptyTrash(): TrashResultDto = send("POST", "/trash/empty")

@kotlinx.serialization.Serializable
data class AssetStatsDto(val images: Long = 0, val videos: Long = 0, val total: Long = 0)

suspend fun ImmichClient.assetStats(visibility: String? = null, isFavorite: Boolean? = null, isTrashed: Boolean? = null): AssetStatsDto =
    get("/assets/statistics", "visibility" to visibility, "isFavorite" to isFavorite, "isTrashed" to isTrashed)

/** name: refresh-metadata, regenerate-thumbnail, transcode-video, refresh-faces */
suspend fun ImmichClient.runAssetJob(ids: Collection<String>, name: String) =
    sendUnit("POST", "/assets/jobs", obj("assetIds" to ids.toList(), "name" to name))

suspend fun ImmichClient.uploadCheck(items: List<Pair<String, String>>): UploadCheckDto =
    send("POST", "/assets/bulk-upload-check", obj("assets" to items.map { mapOf("id" to it.first, "checksum" to it.second) }))

/** The server can stop making parts of a video that isn't watched any more. */
suspend fun ImmichClient.endStream(assetId: String, session: String) = sendUnit("DELETE", "/assets/$assetId/video/stream/$session")

// ---------- Albums ----------

suspend fun ImmichClient.albums(assetId: String? = null): List<AlbumDto> = get("/albums", "assetId" to assetId)
suspend fun ImmichClient.album(id: String): AlbumDto = get("/albums/$id", "withoutAssets" to true)

suspend fun ImmichClient.createAlbum(name: String, assetIds: Collection<String> = emptyList(), description: String? = null): AlbumDto =
    send("POST", "/albums", obj("albumName" to name, "assetIds" to assetIds.toList().ifEmpty { null }, "description" to description))

/** Fields: albumName, description, albumThumbnailAssetId, isActivityEnabled, order */
suspend fun ImmichClient.updateAlbum(id: String, vararg fields: Pair<String, Any?>): AlbumDto =
    send("PATCH", "/albums/$id", obj(*fields))

suspend fun ImmichClient.deleteAlbum(id: String) = sendUnit("DELETE", "/albums/$id")

suspend fun ImmichClient.addToAlbum(id: String, assetIds: Collection<String>): List<BulkIdResultDto> =
    send("PUT", "/albums/$id/assets", obj("ids" to assetIds.toList()))

suspend fun ImmichClient.removeFromAlbum(id: String, assetIds: Collection<String>): List<BulkIdResultDto> =
    send("DELETE", "/albums/$id/assets", obj("ids" to assetIds.toList()))

suspend fun ImmichClient.addAlbumUsers(id: String, userIds: Collection<String>, role: String = "editor"): AlbumDto =
    send("PUT", "/albums/$id/users", obj("albumUsers" to userIds.map { mapOf("userId" to it, "role" to role) }))

/** Your own [userId] leaves an album shared with you ("me" only worked until Immich 3). */
suspend fun ImmichClient.removeAlbumUser(id: String, userId: String) = sendUnit("DELETE", "/albums/$id/user/$userId")

suspend fun ImmichClient.setAlbumUserRole(id: String, userId: String, role: String) =
    sendUnit("PUT", "/albums/$id/user/$userId", obj("role" to role))

// ---------- Search ----------

suspend fun ImmichClient.explore(): List<ExploreDto> = get("/search/explore")
suspend fun ImmichClient.searchPeople(name: String): List<PersonDto> = get("/search/person", "name" to name, "withHidden" to false)
suspend fun ImmichClient.searchPlaces(name: String): List<PlaceDto> = get("/search/places", "name" to name)

/** type: country, state, city, camera-make, camera-model */
suspend fun ImmichClient.searchSuggestions(type: String): List<String> =
    call("GET", "/search/suggestions", ListSerializer(String.serializer()), null, "type" to type)

// ---------- People ----------

suspend fun ImmichClient.people(withHidden: Boolean = true, page: Int = 1, size: Int = 500): PeopleDto =
    get("/people", "withHidden" to withHidden, "page" to page, "size" to size)

suspend fun ImmichClient.person(id: String): PersonDto = get("/people/$id")
suspend fun ImmichClient.personStats(id: String): PersonStatsDto = get("/people/$id/statistics")

/** Fields: name, isHidden, isFavorite, birthDate, featureFaceAssetId */
suspend fun ImmichClient.updatePerson(id: String, vararg fields: Pair<String, Any?>): PersonDto =
    send(UPDATE, "/people/$id", obj(*fields))

/** Folds [ids] into [into]: their faces become that person's. */
suspend fun ImmichClient.mergePeople(into: String, ids: Collection<String>): List<BulkIdResultDto> =
    try {
        // From Immich 3.2.1 on; the first id is the one that stays.
        send("POST", "/people/merge", obj("ids" to (listOf(into) + ids)))
    } catch (e: ApiException) {
        // Not there yet: nothing was done. The older address is to go in a next version.
        if (!e.noSuchRoute) throw e
        send("POST", "/people/$into/merge", obj("ids" to ids.toList()))
    }

/** Hides or shows several people in one request. */
suspend fun ImmichClient.setPeopleHidden(ids: Collection<String>, hidden: Boolean): List<BulkIdResultDto> =
    send("PUT", "/people", obj("people" to ids.map { mapOf("id" to it, "isHidden" to hidden) }))

// ---------- Memories, map, places ----------

/**
 * What there is for this day. Up to Immich 3.0 the server wants the moment, from 3.1 on only the date, and each refuses
 * the other with a 400. Only the major version is known here, so after a 400 the other form is asked for once.
 */
suspend fun ImmichClient.memories(now: java.time.OffsetDateTime = java.time.OffsetDateTime.now()): List<MemoryDto> {
    val forms = listOf(now.toLocalDate().toString(), now.format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME))
        .let { if (serverMajor >= 3) it else it.reversed() }
    return try {
        get("/memories", "for" to forms[0])
    } catch (e: ApiException) {
        if (e.code != 400) throw e
        get("/memories", "for" to forms[1])
    }
}

suspend fun ImmichClient.mapMarkers(withPartners: Boolean, withSharedAlbums: Boolean, isFavorite: Boolean? = null): List<MapMarkerDto> =
    get("/map/markers", "withPartners" to withPartners, "withSharedAlbums" to withSharedAlbums, "isFavorite" to isFavorite)

// ---------- Shared links ----------

suspend fun ImmichClient.sharedLinks(): List<SharedLinkDto> = get("/shared-links")

suspend fun ImmichClient.createSharedLink(
    albumId: String? = null,
    assetIds: Collection<String>? = null,
    description: String? = null,
    expiresAt: String? = null,
    allowDownload: Boolean = true,
    allowUpload: Boolean = false,
    showMetadata: Boolean = true,
    password: String? = null,
): SharedLinkDto = send(
    "POST", "/shared-links",
    sharedLinkCreateBody(albumId, assetIds, description, expiresAt, allowDownload, allowUpload, showMetadata, password),
)

/** Body of POST /api/shared-links: an album link, or a link to individual photos. Unset fields are left out. */
fun sharedLinkCreateBody(
    albumId: String?,
    assetIds: Collection<String>?,
    description: String?,
    expiresAt: String?,
    allowDownload: Boolean,
    allowUpload: Boolean,
    showMetadata: Boolean,
    password: String?,
): JsonObject = obj(
    "type" to if (albumId != null) "ALBUM" else "INDIVIDUAL",
    "albumId" to albumId,
    "assetIds" to assetIds?.toList(),
    "description" to description,
    "expiresAt" to expiresAt,
    "allowDownload" to allowDownload,
    // Only album links can take uploads.
    "allowUpload" to (allowUpload && albumId != null),
    "showMetadata" to showMetadata,
    "password" to password?.ifBlank { null },
)

suspend fun ImmichClient.deleteSharedLink(id: String) = sendUnit("DELETE", "/shared-links/$id")

// ---------- Sharing people (Immich 4) ----------

suspend fun ImmichClient.groupUsers(group: String): List<UserDto> = get("/cluster-groups/$group/users")
suspend fun ImmichClient.invitesFrom(group: String): List<GroupRequestDto> = get("/cluster-groups/$group/requests")
suspend fun ImmichClient.invitesToMe(): List<GroupRequestDto> = get("/cluster-groups/requests")
suspend fun ImmichClient.inviteToGroup(group: String, userId: String) = sendUnit("PUT", "/cluster-groups/$group/requests", obj("userId" to userId))
suspend fun ImmichClient.joinGroup(request: String) = sendUnit("POST", "/cluster-groups/requests/$request/accept")

/** Declines an invitation, or takes back one that was sent. */
suspend fun ImmichClient.dropInvite(request: String) = sendUnit("DELETE", "/cluster-groups/requests/$request")
suspend fun ImmichClient.leaveGroup(group: String) = sendUnit("POST", "/cluster-groups/$group/leave")

/** Forgets the people of everybody in the group and looks for faces again. */
suspend fun ImmichClient.recogniseAgain(group: String) = sendUnit("POST", "/cluster-groups/$group/regenerate-people")

/** [people] null: everybody. role: read, write or admin. */
suspend fun ImmichClient.sharePeople(people: List<String>?, userId: String, role: String) =
    sendUnit("PUT", "/people/users", shareBody(people, userId, role))

internal fun shareBody(people: List<String>?, userId: String, role: String): JsonObject =
    obj("personIds" to people, "type" to if (people == null) "everyone" else null, "sharedWithIds" to listOf(userId), "role" to role)

suspend fun ImmichClient.unsharePerson(person: String, userId: String) =
    sendUnit("DELETE", "/people/users", JsonArray(listOf(obj("personId" to person, "sharedWithId" to userId))))

// ---------- Partners ----------

/** direction: shared-by (you share with them) or shared-with (they share with you). */
suspend fun ImmichClient.partners(direction: String): List<PartnerDto> = get("/partners", "direction" to direction)
suspend fun ImmichClient.addPartner(userId: String): PartnerDto = send("POST", "/partners", obj("sharedWithId" to userId))
suspend fun ImmichClient.updatePartner(id: String, inTimeline: Boolean): PartnerDto =
    send("PUT", "/partners/$id", obj("inTimeline" to inTimeline))
suspend fun ImmichClient.removePartner(id: String) = sendUnit("DELETE", "/partners/$id")

// ---------- Activity (shared album comments and likes) ----------

suspend fun ImmichClient.activities(albumId: String, assetId: String? = null): List<ActivityDto> =
    get("/activities", "albumId" to albumId, "assetId" to assetId)

suspend fun ImmichClient.addActivity(albumId: String, assetId: String?, comment: String?): ActivityDto =
    send("POST", "/activities", obj("albumId" to albumId, "assetId" to assetId, "type" to if (comment == null) "like" else "comment", "comment" to comment))

suspend fun ImmichClient.deleteActivity(id: String) = sendUnit("DELETE", "/activities/$id")

// ---------- Tags and folders ----------

suspend fun ImmichClient.tags(): List<TagDto> = get("/tags")
suspend fun ImmichClient.createTag(name: String): TagDto = send("POST", "/tags", obj("name" to name))
suspend fun ImmichClient.tagAssets(tagIds: Collection<String>, assetIds: Collection<String>) =
    sendUnit("PUT", "/tags/assets", obj("tagIds" to tagIds.toList(), "assetIds" to assetIds.toList()))
/** A photo that didn't have the tag comes back as "not_found". */
suspend fun ImmichClient.untagAssets(tagId: String, assetIds: Collection<String>): List<BulkIdResultDto> =
    send("DELETE", "/tags/$tagId/assets", obj("ids" to assetIds.toList()))

/** From Immich 3.2 on; only the last part of a nested tag's name. */
suspend fun ImmichClient.renameTag(id: String, name: String) = sendUnit(UPDATE, "/tags/$id", obj("name" to name))

@kotlinx.serialization.Serializable
data class TagOnAssetsDto(val tagId: String, val assetIds: List<String> = emptyList())

/** From Immich 4 on: the tags of several photos. */
suspend fun ImmichClient.tagsOf(assetIds: Collection<String>): List<TagOnAssetsDto> =
    send("POST", "/tags/assets/search", obj("assetIds" to assetIds.toList()))
suspend fun ImmichClient.deleteTag(id: String) = sendUnit("DELETE", "/tags/$id")

suspend fun ImmichClient.folderPaths(): List<String> =
    call("GET", "/view/folder/unique-paths", ListSerializer(String.serializer()))

suspend fun ImmichClient.folderAssets(path: String): List<AssetDto> = get("/view/folder", "path" to path)

// ---------- Admin: job queues ----------

suspend fun ImmichClient.queues(): List<QueueDto> = get("/queues")

suspend fun ImmichClient.setQueuePaused(name: String, paused: Boolean): QueueDto =
    send("PUT", "/queues/$name", obj("isPaused" to paused))

/** command: start (force = all, not only missing), clear-failed, empty */
suspend fun ImmichClient.queueCommand(name: String, command: String, force: Boolean = false) =
    sendUnit("PUT", "/jobs/$name", obj("command" to command, "force" to force))

suspend fun ImmichClient.memory(id: String): MemoryDto = get("/memories/$id")

/** The ones that were kept, newest first; the server deletes the others after a while. */
suspend fun ImmichClient.keptMemories(): List<MemoryDto> = get<List<MemoryDto>>("/memories", "isSaved" to true).filter { it.assets.isNotEmpty() }.sortedByDescending { it.memoryAt }
suspend fun ImmichClient.keepMemory(id: String, keep: Boolean) = sendUnit(UPDATE, "/memories/$id", obj("isSaved" to keep))

/** From Immich 3 on. */
suspend fun ImmichClient.albumMapMarkers(id: String): List<MapMarkerDto> = get("/albums/$id/map-markers")

// ---------- Editing (crop, rotate, mirror; Immich keeps the original) ----------

suspend fun ImmichClient.edits(id: String): EditsDto = get("/assets/$id/edits")

suspend fun ImmichClient.setEdits(id: String, edits: List<JsonObject>): EditsDto =
    send("PUT", "/assets/$id/edits", obj("edits" to edits))

suspend fun ImmichClient.revertEdits(id: String) = sendUnit("DELETE", "/assets/$id/edits")

// ---------- OCR ----------

suspend fun ImmichClient.ocr(id: String): List<OcrDto> = get("/assets/$id/ocr")

// ---------- Stacks ----------

suspend fun ImmichClient.stack(id: String): StackDto = get("/stacks/$id")
suspend fun ImmichClient.createStack(assetIds: List<String>): StackDto = send("POST", "/stacks", obj("assetIds" to assetIds))
suspend fun ImmichClient.setStackPrimary(id: String, assetId: String): StackDto =
    send(UPDATE, "/stacks/$id", obj("primaryAssetId" to assetId))
suspend fun ImmichClient.deleteStack(id: String) = sendUnit("DELETE", "/stacks/$id")
suspend fun ImmichClient.removeFromStack(id: String, assetId: String) = sendUnit("DELETE", "/stacks/$id/assets/$assetId")

// ---------- Faces ----------

suspend fun ImmichClient.faces(assetId: String): List<FaceDto> = get("/faces", "id" to assetId)

/** Moves one face to another person. */
suspend fun ImmichClient.reassignFace(faceId: String, personId: String): PersonDto =
    send("PUT", "/faces/$faceId", obj("id" to personId))

suspend fun ImmichClient.deleteFace(faceId: String) = sendUnit("DELETE", "/faces/$faceId", obj("force" to false))

suspend fun ImmichClient.createPerson(name: String): PersonDto = send("POST", "/people", obj("name" to name))

suspend fun ImmichClient.peopleShared(withHidden: Boolean = true): List<PersonFullDto> =
    get<PeopleFullDto>("/people", "withHidden" to withHidden, "page" to 1, "size" to 500).people

@kotlinx.serialization.Serializable
data class PeopleFullDto(val people: List<PersonFullDto> = emptyList())

// ---------- Duplicates ----------

suspend fun ImmichClient.duplicates(): List<DuplicateGroupDto> = get("/duplicates")

suspend fun ImmichClient.resolveDuplicates(groups: List<Triple<String, List<String>, List<String>>>): List<BulkIdResultDto> =
    try {
        send(
            "POST", "/duplicates/resolve",
            obj("groups" to groups.map { (id, keep, trash) -> mapOf("duplicateId" to id, "keepAssetIds" to keep, "trashAssetIds" to trash) }),
        )
    } catch (e: ApiException) {
        // Immich before 2.6 has no resolve endpoint: trash the others and clear the group on the kept ones.
        if (e.code != 404) throw e
        val trash = groups.flatMap { it.third }
        if (trash.isNotEmpty()) deleteAssets(trash)
        val keep = groups.flatMap { it.second }
        if (keep.isNotEmpty()) updateAssets(keep, "duplicateId" to Null)
        emptyList()
    }

suspend fun ImmichClient.dismissDuplicate(id: String) = sendUnit("DELETE", "/duplicates/$id")

// ---------- Sessions, profile, version ----------

suspend fun ImmichClient.versionCheck(): VersionCheckDto = get("/server/version-check")

suspend fun ImmichClient.deleteProfileImage() = sendUnit("DELETE", "/users/profile-image")

suspend fun ImmichClient.updateSharedLink(id: String, vararg fields: Pair<String, Any?>): SharedLinkDto =
    send("PATCH", "/shared-links/$id", obj(*fields))

suspend fun ImmichClient.mapMarkersBetween(
    withPartners: Boolean,
    isFavorite: Boolean?,
    after: String?,
    before: String?,
    archived: Boolean?,
): List<MapMarkerDto> = get(
    "/map/markers",
    "withPartners" to withPartners,
    "withSharedAlbums" to true,
    "isFavorite" to isFavorite,
    "fileCreatedAfter" to after,
    "fileCreatedBefore" to before,
    "isArchived" to archived,
)

/** Suggestions narrowed by other fields, e.g. cities in a country ("country" to "Norway"). */
suspend fun ImmichClient.searchSuggestionsFor(type: String, vararg filters: Pair<String, Any?>): List<String> =
    call("GET", "/search/suggestions", ListSerializer(String.serializer()), null, "type" to type, *filters)

/** Replaces the signed-in user's profile picture. */
suspend fun ImmichClient.setProfileImage(bytes: ByteArray, mime: String, fileName: String = "profile.jpg") {
    val body = okhttp3.MultipartBody.Builder().setType(okhttp3.MultipartBody.FORM)
        .addFormDataPart("file", fileName, bytes.toRequestBody(mime.toMediaTypeOrNull()))
        .build()
    execute(request(url("/users/profile-image")).post(body).build(), http.forChanges()).close()
}

// ---------- Signed-in devices ----------

suspend fun ImmichClient.sessions(): List<SessionDto> = get("/sessions")
suspend fun ImmichClient.deleteSession(id: String) = sendUnit("DELETE", "/sessions/$id")

/** Signs out every device except the one making the request. */
suspend fun ImmichClient.deleteOtherSessions() = sendUnit("DELETE", "/sessions")

// ---------- API keys ----------

suspend fun ImmichClient.apiKeys(): List<ApiKeyDto> = get("/api-keys")

/** The key this request was signed with; only works when signed in with an API key. */
suspend fun ImmichClient.currentApiKey(): ApiKeyDto = get("/api-keys/me")

suspend fun ImmichClient.createApiKey(name: String, permissions: Collection<String>): ApiKeyCreatedDto =
    send("POST", "/api-keys", obj("name" to name, "permissions" to permissions.toList()))

/** Changes the name, the permissions, or both; null leaves a field as it is. */
suspend fun ImmichClient.updateApiKey(id: String, name: String? = null, permissions: Collection<String>? = null): ApiKeyDto =
    send(UPDATE, "/api-keys/$id", obj("name" to name, "permissions" to permissions?.toList()))

suspend fun ImmichClient.deleteApiKey(id: String) = sendUnit("DELETE", "/api-keys/$id")

// ---------- Notifications (the server's inbox) ----------

suspend fun ImmichClient.notifications(): List<NotificationDto> = get("/notifications")

/** Marks as read (or, with [read] false, as unread again). */
suspend fun ImmichClient.markNotifications(ids: Collection<String>, read: Boolean = true) =
    sendUnit("PUT", "/notifications", obj("ids" to ids.toList(), "readAt" to if (read) java.time.Instant.now().toString() else Null))

suspend fun ImmichClient.deleteNotifications(ids: Collection<String>) =
    sendUnit("DELETE", "/notifications", obj("ids" to ids.toList()))

// ---------- Upload one file (outside the backup worker) ----------

/**
 * Uploads [file] as a new asset, the same request the backup worker sends (POST /assets). [sha1] is the
 * file's base64 SHA-1; the server answers "duplicate" instead of storing a file it already has.
 */
suspend fun ImmichClient.uploadFile(
    file: java.io.File,
    name: String,
    mime: String,
    createdMs: Long,
    durationMs: Long,
    sha1: String,
): UploadResultDto {
    val iso = java.time.format.DateTimeFormatter.ISO_INSTANT.format(java.time.Instant.ofEpochMilli(createdMs))
    val form = okhttp3.MultipartBody.Builder().setType(okhttp3.MultipartBody.FORM)
    if (serverMajor < 3) {
        // Immich 2.x still requires these; 3.x dropped them.
        form.addFormDataPart("deviceAssetId", "immichctrl-$sha1")
        form.addFormDataPart("deviceId", "immichctrl")
    }
    form.addFormDataPart("fileCreatedAt", iso)
    form.addFormDataPart("fileModifiedAt", iso)
    form.addFormDataPart("filename", name)
    form.addFormDataPart("isFavorite", "false")
    if (durationMs > 0) form.addFormDataPart("duration", formatUploadDuration(durationMs, serverMajor))
    form.addFormDataPart("assetData", name, file.asRequestBody(mime.toMediaTypeOrNull()))
    val req = request(url("/assets")).header("x-immich-checksum", sha1).post(form.build()).build()
    val text = executeText(req, http.forChanges())
    return ApiJson.decodeFromString(UploadResultDto.serializer(), text)
}
