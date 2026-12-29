package com.vknxworks.immichctrl.data.backup

import android.content.Context
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.Strings
import com.vknxworks.immichctrl.data.api.ImmichClient
import com.vknxworks.immichctrl.data.api.UploadCheckResultDto
import com.vknxworks.immichctrl.data.api.uploadCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Why a photo stays on the phone. */
enum class Stays(val text: Int) {
    /** Edited since its backup, or Android gave its number to another photo. */
    CHANGED(R.string.stays_changed),
    NOT_ON_SERVER(R.string.stays_not_on_server),
    SERVER_TRASH(R.string.stays_server_trash),
    UNREADABLE(R.string.stays_unreadable),
    /** Deleting a photo that isn't backed up: it's no longer the one that was on screen. */
    NOT_AS_SHOWN(R.string.stays_not_as_shown),
    ;

    /** The server itself said that it doesn't have the photo safely: the note that it is backed up goes, so the next backup looks at it again. */
    val notBackedUp: Boolean get() = this == NOT_ON_SERVER || this == SERVER_TRASH
}

/** A phone photo the server has, by the checksum of the file as it is now. */
class CheckedCopy(val item: LocalItem, val sha1: String)

class PhoneCheck(val safe: List<CheckedCopy>, val stays: List<Stays>)

/**
 * The one check before a photo that is backed up leaves the phone. A number in the phone's media library alone never
 * says which photo it is: the file may have been edited since, or the number may belong to another photo by now. So its
 * size and date must be the backed-up ones, and the server must have exactly this file, outside its trash. Anything else
 * stays. When the server can't be asked, the error goes to the caller and nothing is removed.
 */
object PhoneCopies {
    /** Checks the phone photos [wanted]: MediaStore id -> the server photo it should be a copy of (null: any). */
    suspend fun check(
        context: Context,
        db: BackupDb,
        client: ImmichClient,
        account: String,
        wanted: Map<Long, String?>,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): PhoneCheck = withContext(Dispatchers.IO) {
        val records = db.uploaded(account)
        val items = LocalMedia.itemsByIds(context, wanted.keys)
        val safe = ArrayList<CheckedCopy>()
        val stays = ArrayList<Stays>()
        items.chunked(100).forEachIndexed { i, batch ->
            onProgress(minOf((i + 1) * 100, items.size), items.size)
            // Read again now, not taken from an earlier run.
            val hashes = batch.filter { db.isDone(records, it) }.associateWith { LocalMedia.sha1(context, it.uri) }
            val asked = hashes.mapNotNull { (item, sha1) -> sha1?.let { item.id.toString() to it } }
            val answers = if (asked.isEmpty()) emptyMap() else client.uploadCheck(asked).results.associateBy { it.id }
            for (item in batch) {
                val sha1 = hashes[item]
                val why = judge(db.isDone(records, item), sha1, answers[item.id.toString()], wanted[item.id])
                if (why != null && why.notBackedUp) db.forget(account, listOf(item.id))
                if (why == null && sha1 != null) safe += CheckedCopy(item, sha1) else stays += why ?: Stays.UNREADABLE
            }
        }
        PhoneCheck(safe, stays)
    }

    /** What is still true of [copies] some time after [check]: unchanged on the phone, and still on the server. */
    suspend fun still(context: Context, db: BackupDb, client: ImmichClient, account: String, copies: List<CheckedCopy>): PhoneCheck = withContext(Dispatchers.IO) {
        val now = LocalMedia.itemsByIds(context, copies.map { it.item.id }).associateBy { it.id }
        val here = copies.filter { it.item.id in now }
        val (same, changed) = here.partition { now[it.item.id]!!.size == it.item.size && now[it.item.id]!!.modifiedMs == it.item.modifiedMs }
        val answers = same.chunked(100).flatMap { b -> client.uploadCheck(b.map { it.item.id.toString() to it.sha1 }).results }.associateBy { it.id }
        val safe = ArrayList<CheckedCopy>()
        val stays = changed.mapTo(ArrayList()) { Stays.CHANGED }
        for (c in same) {
            val why = judge(true, c.sha1, answers[c.item.id.toString()], null)
            if (why != null && why.notBackedUp) db.forget(account, listOf(c.item.id))
            if (why == null) safe += c else stays += why
        }
        PhoneCheck(safe, stays)
    }

    /** Null when the phone's copy may go. [unchanged]: size and date are the backed-up ones; [shown]: the server photo it should be. */
    fun judge(unchanged: Boolean, sha1: String?, answer: UploadCheckResultDto?, shown: String?): Stays? = when {
        !unchanged -> Stays.CHANGED
        sha1 == null -> Stays.UNREADABLE
        else -> when (ServerAnswers.ofCheck(answer)) {
            ServerCopy.SAFE -> if (shown == null || answer?.assetId == shown) null else Stays.CHANGED
            ServerCopy.IN_TRASH -> Stays.SERVER_TRASH
            else -> Stays.NOT_ON_SERVER
        }
    }

    /** Whether the photo with this number is still the one on screen: name, size and date. */
    fun sameAsShown(name: String, size: Long, takenMs: Long, shownName: String?, shownSize: Long?, shownTakenMs: Long): Boolean =
        name == shownName && size == shownSize && takenMs == shownTakenMs

    /** How many stay and why, one reason per line. */
    fun describe(stays: List<Stays>): String =
        stays.groupingBy { it }.eachCount().toSortedMap().entries.joinToString("\n") { (why, n) -> Strings.str(why.text, n) }
}

/** Whether [old], on the server, is the photo that is called [name] on the phone, from before it was edited there. */
internal fun sameBeforeEdit(old: com.vknxworks.immichctrl.data.api.AssetDto, name: String, takenMs: Long): Boolean =
    !old.isTrashed && old.visibility != "locked" && old.originalFileName == name && kotlin.math.abs(old.toAsset().takenAtMs - takenMs) < 86_400_000L
