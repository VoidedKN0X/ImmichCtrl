package com.vknxworks.immichctrl.data.backup

import com.vknxworks.immichctrl.data.api.UploadCheckResultDto
import com.vknxworks.immichctrl.data.api.UploadResultDto

/** What the server's answer about one file means for the backup. */
enum class ServerCopy {
    /** The server has this file, outside its trash: it counts as backed up. */
    SAFE,
    /** The server has it, but in its trash, where it is deleted for good after a while: not backed up. */
    IN_TRASH,
    /** The server doesn't take this file (a format it doesn't know, or an answer this app doesn't know): not backed up. */
    REFUSED,
    /** The server doesn't have it yet: upload it. */
    WANTED,
    /** The server only said "I have this already", not where: ask it (the check says whether that copy is in the trash). */
    ASK,
}

/**
 * Reading the server's answers. A file is only ever noted as backed up for [ServerCopy.SAFE]: the server made it
 * just now, or already has it under an id and not in its trash. Everything else leaves the file as "not backed
 * up", so it is looked at again next time and never offered for removal from the phone.
 */
object ServerAnswers {
    /** One result of `POST /assets/bulk-upload-check`: accept, or reject with a reason ("duplicate", "unsupported-format"). */
    fun ofCheck(r: UploadCheckResultDto?): ServerCopy = when {
        r == null -> ServerCopy.WANTED
        r.action == "accept" -> ServerCopy.WANTED
        r.action != "reject" -> ServerCopy.REFUSED
        r.reason != "duplicate" || r.assetId.isNullOrBlank() -> ServerCopy.REFUSED
        r.isTrashed == true -> ServerCopy.IN_TRASH
        else -> ServerCopy.SAFE
    }

    /** The answer to an upload (`POST /assets`): "created" (or "replaced") with the new id, or "duplicate" with the id of the copy it has. */
    fun ofUpload(r: UploadResultDto): ServerCopy = when {
        r.id.isBlank() -> ServerCopy.REFUSED
        r.status == "created" || r.status == "replaced" -> ServerCopy.SAFE
        r.status == "duplicate" -> ServerCopy.ASK
        else -> ServerCopy.REFUSED
    }
}
