package com.vknxworks.immichctrl.data.backup

import android.content.Context
import androidx.annotation.StringRes
import com.vknxworks.immichctrl.R
import com.vknxworks.immichctrl.data.api.ApiException
import com.vknxworks.immichctrl.data.api.BulkIdResultDto
import com.vknxworks.immichctrl.data.api.WebPageException
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder

/** Why photos stayed behind. [whole]: it ended the run, instead of keeping back single files. */
enum class Why(@param:StringRes val text: Int, val whole: Boolean = false) {
    REFUSED(R.string.why_refused),
    TOO_LARGE(R.string.why_too_large),
    SERVER_FULL(R.string.why_server_full),
    NOT_ALLOWED(R.string.why_not_allowed),
    REDIRECTED(R.string.why_redirected),
    SERVER_ERROR(R.string.why_server_error),
    UNREADABLE(R.string.why_unreadable),
    UNEXPECTED(R.string.why_unexpected),
    IN_TRASH(R.string.why_in_trash),
    WAITS_FOR_WIFI(R.string.why_waits_for_wifi),
    NO_CONNECTION(R.string.why_no_connection, whole = true),
    WEB_PAGE(R.string.why_web_page, whole = true),
    SIGNED_OUT(R.string.why_signed_out, whole = true),
    NO_PHOTO_ACCESS(R.string.photo_access_is_off, whole = true),
    STOPPED(R.string.why_stopped, whole = true),
    CUT_OFF(R.string.why_cut_off, whole = true),
    OTHER(R.string.why_other, whole = true),
    ;

    companion object {
        /** What an upload, or asking the server about the files, ended in. */
        fun of(e: Throwable): Why = when {
            LocalReadException.isCause(e) -> UNREADABLE
            e is WebPageException -> WEB_PAGE
            e is ApiException -> ofAnswer(e.code, e.message.orEmpty(), e.redirected)
            e is IOException -> NO_CONNECTION
            else -> OTHER
        }

        fun ofAnswer(code: Int, message: String, redirected: Boolean): Why = when {
            redirected -> REDIRECTED
            code == 401 -> SIGNED_OUT
            code == 413 -> TOO_LARGE
            code == 507 || FULL.containsMatchIn(message) -> SERVER_FULL
            code == 403 -> NOT_ALLOWED
            code >= 500 -> SERVER_ERROR
            else -> REFUSED
        }

        /** Immich's "Quota has been exceeded!", and a full disk under it. */
        private val FULL = Regex("(?i)quota|ENOSPC|no space left")
    }
}

/**
 * How the last backup of the chosen albums ended: when, and what kept photos back ([why], with how many). Empty: nothing did.
 * [first]: the first file with an error nobody thought of, and what kind of error.
 */
data class BackupReport(val at: Long, val why: Map<Why, Int>, val first: Unexpected? = null) {
    /** Whether the cloud on Photos has to say so: photos in the server's trash and ones that wait for Wi-Fi are as they should be. */
    val trouble: Boolean get() = why.keys.any { it != Why.IN_TRASH && it != Why.WAITS_FOR_WIFI }

    fun encode(): String = "$at;" + why.entries.joinToString(",") { "${it.key.name}=${it.value}" } +
        first?.let { ";" + URLEncoder.encode(it.name, "UTF-8") + "=" + it.kind }.orEmpty()

    companion object {
        fun decode(text: String?): BackupReport? {
            val at = text?.substringBefore(';')?.toLongOrNull() ?: return null
            val why = LinkedHashMap<Why, Int>()
            val parts = text.split(';')
            parts.getOrElse(1) { "" }.split(',').forEach { part ->
                val w = Why.entries.firstOrNull { it.name == part.substringBefore('=') } ?: return@forEach
                part.substringAfter('=', "").toIntOrNull()?.takeIf { it > 0 }?.let { why[w] = it }
            }
            val first = parts.getOrNull(2)?.split('=')?.takeIf { it.size == 2 }?.let { (name, kind) ->
                runCatching { Unexpected(URLDecoder.decode(name, "UTF-8"), kind) }.getOrNull()
            }
            return BackupReport(at, why, first)
        }
    }
}

/**
 * The last report of each account, kept so the Backup page can still say it after a restart. Counts and reasons, and
 * the name of one file with an unexpected error: no paths and no addresses.
 */
class BackupReports(private val context: Context) {
    private val prefs get() = context.getSharedPreferences("backup_state", Context.MODE_PRIVATE)
    private fun key(account: String) = "report_$account"

    fun last(account: String): BackupReport? = BackupReport.decode(prefs.getString(key(account), null))
    fun save(account: String, report: BackupReport) = prefs.edit().putString(key(account), report.encode()).apply()
    fun forget(account: String) = prefs.edit().remove(key(account)).remove(albumsKey(account)).apply()

    /** Photos went up, but didn't (all) get into the albums they belong in: said until "Reorganise into albums" went through. */
    fun albumsLeft(account: String): Boolean = prefs.getBoolean(albumsKey(account), false)
    fun saveAlbumsLeft(account: String, left: Boolean) {
        if (albumsLeft(account) != left) prefs.edit().putBoolean(albumsKey(account), left).apply()
    }
    private fun albumsKey(account: String) = "albums_left_$account"
}

/**
 * Whether the server took all photos into the album. Ones that are in it already are fine, and so are ones that aren't
 * there for you: Immich says "no_permission" of a photo that was deleted or is in the locked folder.
 */
internal fun allFiled(answer: List<BulkIdResultDto>): Boolean =
    answer.all { it.success || it.error == "duplicate" || it.error == "no_permission" || it.error == "not_found" }

/** A file whose backup ended in an error nobody thought of: its name, and the [kind] of error without its message, which can hold paths and addresses. */
data class Unexpected(val name: String, val kind: String) {
    companion object {
        fun of(name: String, e: Throwable): Unexpected {
            // The app's own class names are shortened in a release, so the first one that is Android's or Java's.
            val known = generateSequence<Class<*>>(e.javaClass) { it.superclass }.firstOrNull { it.name.startsWith("java.") || it.name.startsWith("android.") }
            return Unexpected(name, (known ?: Exception::class.java).simpleName)
        }
    }
}

/** Counts, during one run, what keeps files back. */
class BackupTally {
    private val counts = LinkedHashMap<Why, Int>()
    private var first: Unexpected? = null
    private var inARow = 0

    /** What ended the run early, if anything did; the first reason counts. */
    val ended: Why? get() = counts.keys.firstOrNull { it.whole }

    @Synchronized
    fun add(why: Why, n: Int = 1) {
        if (n <= 0 || (why.whole && ended != null)) return
        counts[why] = (counts[why] ?: 0) + n
    }

    /**
     * The upload of [name] ended in an error nobody thought of. It is tried again next time, and the others go on. True:
     * the run has to end here, because it was the last of [IN_A_ROW] in a row, so it isn't the file.
     */
    @Synchronized
    fun unexpected(name: String, e: Throwable): Boolean {
        add(Why.UNEXPECTED)
        if (first == null) first = Unexpected.of(name, e)
        return ++inARow >= IN_A_ROW
    }

    /** The upload of a file ended in something else. */
    @Synchronized
    fun expected() { inARow = 0 }

    /**
     * After a round of uploads: [lost] ended the uploads, [check] is what asking the server about [unsure] files
     * afterwards ended in. The uploads' own reason goes first: a sign-in that ended also fails the question after it.
     * Returns what ends the run here, if anything does.
     */
    fun afterUploads(lost: Why?, check: Why?, unsure: Int): Why? {
        lost?.let { add(it) }
        check?.let { add(it, if (it.whole) 1 else unsure) }
        return lost ?: check
    }

    /**
     * What is worth a notification by itself. A connection that comes and goes is no news, and neither is waiting for Wi-Fi;
     * a run that waits for you to do something is.
     */
    @get:Synchronized
    val news: Map<Why, Int> get() = counts.filterKeys { if (it.whole) it == Why.SIGNED_OUT || it == Why.WEB_PAGE else it != Why.WAITS_FOR_WIFI }

    /** Everything that kept files back: with any of it the backup isn't "finished". */
    @get:Synchronized
    val kept: Map<Why, Int> get() = counts.filterKeys { it != Why.WAITS_FOR_WIFI }

    @Synchronized
    fun report(at: Long) = BackupReport(at, LinkedHashMap(counts), first)

    /** Files the server or the phone kept back, for the notification. In the server's trash and waiting for Wi-Fi aren't failures. */
    @get:Synchronized
    val failed: Int get() = counts.filterKeys { !it.whole && it != Why.IN_TRASH && it != Why.WAITS_FOR_WIFI }.values.sum()

    @get:Synchronized
    val inTrash: Int get() = counts[Why.IN_TRASH] ?: 0

    internal companion object {
        /** Enough that a few bad files side by side don't keep the ones after them from being backed up. */
        const val IN_A_ROW = 10
    }
}
