package com.vknxworks.immichctrl.data.api

/**
 * What an Immich API key can be allowed to do. The names are the server's own (the `Permission` list in
 * Immich's OpenAPI description, the same in 3.4 and 4.0); "all" stands for everything. A server that doesn't know one of them
 * yet refuses the key with a message, which the screen shows.
 */
object ApiPermissions {
    const val ALL = "all"

    val names: List<String> = listOf(
        "activity.create", "activity.read", "activity.update", "activity.delete", "activity.statistics", "apiKey.create",
        "apiKey.read", "apiKey.update", "apiKey.delete", "apiKey.rotate", "asset.read", "asset.update", "asset.delete",
        "asset.statistics", "asset.share", "asset.view", "asset.download", "asset.upload", "asset.copy", "asset.derive",
        "assetFile.read", "assetFile.delete", "assetFile.download", "asset.edit.get", "asset.edit.create",
        "asset.edit.delete", "album.create", "album.read", "album.update", "album.delete", "album.statistics",
        "album.share", "album.download", "albumAsset.create", "albumAsset.delete", "albumUser.create", "albumUser.update",
        "albumUser.delete", "auth.changePassword", "authDevice.delete", "archive.read", "backup.list", "backup.download",
        "backup.upload", "backup.delete", "clusterGroup.read", "clusterGroup.leave", "clusterGroup.admin",
        "clusterGroupRequest.create", "clusterGroupRequest.read", "clusterGroupRequest.delete", "adminConfig.read",
        "adminConfig.update", "userConfig.read", "duplicate.read", "duplicate.delete", "face.create", "face.read",
        "face.update", "face.delete", "folder.read", "job.create", "job.read", "library.create", "library.read",
        "library.update", "library.delete", "library.statistics", "timeline.read", "timeline.download", "maintenance",
        "map.read", "map.search", "memory.create", "memory.read", "memory.update", "memory.delete", "memory.statistics",
        "memoryAsset.create", "memoryAsset.delete", "notification.create", "notification.read", "notification.update",
        "notification.delete", "partner.create", "partner.read", "partner.update", "partner.delete", "passkey.read",
        "passkey.update", "passkey.delete", "person.create", "person.read", "person.update", "person.delete",
        "person.statistics", "person.merge", "person.reassign", "pinCode.create", "pinCode.update", "pinCode.delete",
        "plugin.create", "plugin.read", "plugin.update", "plugin.delete", "server.about", "server.apkLinks",
        "server.storage", "server.statistics", "server.versionCheck", "serverLicense.read", "serverLicense.update",
        "serverLicense.delete", "session.create", "session.read", "session.update", "session.delete", "session.lock",
        "sharedLink.create", "sharedLink.read", "sharedLink.update", "sharedLink.delete", "stack.create", "stack.read",
        "stack.update", "stack.delete", "sync.stream", "syncCheckpoint.read", "syncCheckpoint.update",
        "syncCheckpoint.delete", "systemConfig.read", "systemConfig.update", "systemMetadata.read",
        "systemMetadata.update", "tag.create", "tag.read", "tag.update", "tag.delete", "tag.asset", "user.read",
        "user.update", "userLicense.create", "userLicense.read", "userLicense.update", "userLicense.delete",
        "userOnboarding.read", "userOnboarding.update", "userOnboarding.delete", "userPreference.read",
        "userPreference.update", "userProfileImage.create", "userProfileImage.read", "userProfileImage.update",
        "userProfileImage.delete", "queue.read", "queue.update", "queueJob.create", "queueJob.read", "queueJob.update",
        "queueJob.delete", "workflow.create", "workflow.read", "workflow.update", "workflow.delete", "workflow.logs",
        "adminUser.create", "adminUser.read", "adminUser.update", "adminUser.delete", "adminSession.read",
        "adminAuth.unlinkAll",
    )

    /** "asset.read" -> "asset": the part the list is grouped by. */
    fun groupOf(permission: String): String = permission.substringBefore('.')

    /** The permissions in the server's order, grouped by what they're about. */
    val grouped: List<Pair<String, List<String>>> =
        names.groupBy { groupOf(it) }.map { (group, list) -> group to list }

    /** True when the key may do everything. */
    fun isAll(permissions: Collection<String>): Boolean = ALL in permissions
}
