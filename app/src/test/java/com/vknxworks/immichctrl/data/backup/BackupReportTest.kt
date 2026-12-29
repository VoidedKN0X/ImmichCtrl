package com.vknxworks.immichctrl.data.backup

import com.vknxworks.immichctrl.data.api.ApiException
import com.vknxworks.immichctrl.data.api.BulkIdResultDto
import com.vknxworks.immichctrl.data.api.WebPageException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException
import java.io.File
import java.io.IOException

/** A backup that left photos behind says so afterwards, with the reason, also after a restart. */
class BackupReportTest {
    @Test fun everyEndHasItsReason() {
        assertEquals(Why.REDIRECTED, Why.of(ApiException("sent on", redirected = true)))
        assertEquals(Why.SIGNED_OUT, Why.of(ApiException("Invalid user token", 401)))
        assertEquals(Why.NOT_ALLOWED, Why.of(ApiException("Missing required permission: asset.upload", 403)))
        assertEquals(Why.TOO_LARGE, Why.of(ApiException("", 413)))
        assertEquals(Why.SERVER_FULL, Why.of(ApiException("Quota has been exceeded!", 400)))
        assertEquals(Why.SERVER_FULL, Why.of(ApiException("ENOSPC: no space left on device, write", 500)))
        assertEquals(Why.SERVER_ERROR, Why.of(ApiException("Internal server error", 500)))
        assertEquals(Why.REFUSED, Why.of(ApiException("Unsupported file type", 400)))
        assertEquals(Why.WEB_PAGE, Why.of(WebPageException("page")))
        assertEquals(Why.NO_CONNECTION, Why.of(EOFException()))
        // The file on the phone, not the connection, also when OkHttp wrapped it.
        assertEquals(Why.UNREADABLE, Why.of(IOException("wrapped", LocalReadException("can't open a.jpg"))))
        assertEquals(Why.OTHER, Why.of(IllegalStateException()))
    }

    @Test fun theReportComesBackAsItWas() {
        val tally = BackupTally()
        tally.add(Why.REDIRECTED, 3)
        tally.add(Why.REDIRECTED)
        tally.add(Why.IN_TRASH)
        tally.add(Why.NO_CONNECTION)
        val report = tally.report(1_766_700_000_000)
        assertEquals(mapOf(Why.REDIRECTED to 4, Why.IN_TRASH to 1, Why.NO_CONNECTION to 1), report.why)
        assertEquals(report, BackupReport.decode(report.encode()))
        val none = BackupReport(5, emptyMap())
        assertEquals(none, BackupReport.decode(none.encode()))
    }

    @Test fun aDamagedOrNewerReportDoesNoHarm() {
        assertNull(BackupReport.decode(null))
        assertNull(BackupReport.decode(""))
        assertNull(BackupReport.decode("x;REFUSED=1"))
        assertEquals(mapOf(Why.REFUSED to 2), BackupReport.decode("7;SOMETHING_NEW=1,REFUSED=2,TOO_LARGE=x,UNREADABLE=-1")!!.why)
    }

    /** Five files, the second one ends in an error nobody thought of: it is said, and nothing ends. */
    @Test fun anUnexpectedErrorOnlyKeepsItsOwnFile() {
        val tally = BackupTally()
        tally.expected()
        assertFalse(tally.unexpected("a;b=ü,1.jpg", NumberFormatException("For input string: \"/storage/emulated/0/x\"")))
        repeat(3) { tally.expected() }
        assertNull(tally.ended)
        assertEquals(1, tally.failed)
        assertEquals(mapOf(Why.UNEXPECTED to 1), tally.news)
        val report = tally.report(7)
        assertEquals(Unexpected("a;b=ü,1.jpg", "NumberFormatException"), report.first)
        assertTrue(report.trouble)
        assertFalse(report.encode(), "storage" in report.encode())
        assertEquals(report, BackupReport.decode(report.encode()))
    }

    /** A few bad files side by side never end the run; ten without anything else in between do. */
    @Test fun onlyTenUnexpectedErrorsInARowEndTheRun() {
        val tally = BackupTally()
        for (n in 1..9) assertFalse(tally.unexpected("$n.jpg", IllegalStateException()))
        tally.expected()
        for (n in 10..18) assertFalse(tally.unexpected("$n.jpg", IllegalStateException()))
        assertNull(tally.ended)
        assertTrue(tally.unexpected("19.jpg", IllegalStateException()))
        tally.afterUploads(lost = Why.OTHER, check = null, unsure = 0)
        assertEquals(mapOf(Why.UNEXPECTED to 19, Why.OTHER to 1), tally.report(0).why)
        assertEquals("1.jpg", tally.report(0).first!!.name)
    }

    /** A class of the app's own has a shortened name in a release: Java's or Android's above it is told. */
    @Test fun theKindOfErrorIsOneThatCanBeLookedUp() {
        class Own : IllegalStateException()
        assertEquals("IllegalStateException", Unexpected.of("a.jpg", Own()).kind)
        assertEquals("NullPointerException", Unexpected.of("a.jpg", NullPointerException()).kind)
    }

    @Test fun theFirstReasonThatEndedTheRunCounts() {
        val tally = BackupTally()
        assertNull(tally.ended)
        tally.add(Why.SIGNED_OUT)
        tally.add(Why.CUT_OFF)
        assertEquals(Why.SIGNED_OUT, tally.ended)
        assertEquals(setOf(Why.SIGNED_OUT), tally.report(0).why.keys)
    }

    /** The uploads get a 401 halfway, and the question about the others after them does too. */
    @Test fun aSignInThatEndsHalfwayIsSaidAsThat() {
        val signedOut = Why.of(ApiException("Invalid user token", 401))
        for (check in listOf(signedOut, Why.NO_CONNECTION, null)) {
            val tally = BackupTally()
            assertEquals(Why.SIGNED_OUT, tally.afterUploads(lost = signedOut, check = check, unsure = 1))
            assertEquals(Why.SIGNED_OUT, tally.ended)
            assertEquals(setOf(Why.SIGNED_OUT), tally.report(0).why.keys)
            assertEquals(setOf(Why.SIGNED_OUT), tally.news.keys)
        }
        // Only the question gets the 401.
        val tally = BackupTally()
        assertEquals(Why.SIGNED_OUT, tally.afterUploads(lost = null, check = signedOut, unsure = 3))
        assertEquals(setOf(Why.SIGNED_OUT), tally.news.keys)
    }

    @Test fun aServerErrorOnTheQuestionIsNoLostConnection() {
        val tally = BackupTally()
        assertEquals(Why.SERVER_ERROR, tally.afterUploads(lost = null, check = Why.of(ApiException("Bad gateway", 502)), unsure = 3))
        assertEquals(mapOf(Why.SERVER_ERROR to 3), tally.report(0).why)
        assertEquals(mapOf(Why.SERVER_ERROR to 3), tally.news)
    }

    /** Five of many sent, then the connection went: told because five were sent, and as not complete. */
    @Test fun aRunThatLostTheConnectionIsNotComplete() {
        val tally = BackupTally()
        tally.afterUploads(lost = Why.NO_CONNECTION, check = null, unsure = 0)
        assertEquals(setOf(Why.NO_CONNECTION), tally.kept.keys)
        for (why in Why.entries) assertEquals(why.name, why != Why.WAITS_FOR_WIFI, BackupTally().apply { add(why) }.kept.isNotEmpty())
        val src = File("src/main/java/com/vknxworks/immichctrl/data/backup/BackupWorker.kt").readText()
        assertTrue(src.contains("if (kept.isEmpty()) R.string.backup_finished else R.string.backup_not_complete"))
    }

    @Test fun aRoundThatWentWellGoesOn() {
        val tally = BackupTally()
        assertNull(tally.afterUploads(lost = null, check = null, unsure = 0))
        assertTrue(tally.report(0).why.isEmpty())
    }

    @Test fun aLostConnectionIsNoNews() {
        val tally = BackupTally()
        tally.afterUploads(lost = Why.NO_CONNECTION, check = Why.NO_CONNECTION, unsure = 2)
        tally.add(Why.WAITS_FOR_WIFI, 4)
        assertTrue(tally.news.isEmpty())
        assertEquals(setOf(Why.NO_CONNECTION, Why.WAITS_FOR_WIFI), tally.report(0).why.keys)
    }

    @Test fun waitingAndTheServersTrashAreNoFailures() {
        val tally = BackupTally()
        tally.add(Why.WAITS_FOR_WIFI, 5)
        tally.add(Why.IN_TRASH, 2)
        tally.add(Why.REFUSED, 0)
        assertEquals(0, tally.failed)
        assertEquals(2, tally.inTrash)
        tally.add(Why.TOO_LARGE)
        tally.add(Why.UNREADABLE)
        assertEquals(2, tally.failed)
    }

    /** Immich says "no_permission" of a photo that was deleted on the server. */
    @Test fun photosThatDidntGetIntoTheirAlbum() {
        fun answer(vararg errors: String?) = errors.map { BulkIdResultDto("a", success = it == null, error = it) }
        assertTrue(allFiled(answer(null, "duplicate", "no_permission", "not_found")))
        assertFalse(allFiled(answer(null, "unknown")))
        assertFalse(allFiled(listOf(BulkIdResultDto("a", success = false))))
    }

    /** A failed run would take the one waiting behind it, for new photos, down with it. */
    @Test fun aRunNeverFailsForWorkManager() {
        val src = File("src/main/java/com/vknxworks/immichctrl/data/backup/BackupWorker.kt").readText()
        assertFalse(Regex("""return Result\.failure\(""").containsMatchIn(src))
        assertTrue(src.contains("Why.CUT_OFF to todo.size"))
    }

    @Test fun everyReasonIsThereInEveryLanguage() {
        val names = Regex("""R\.string\.(\w+)""").findAll(File("src/main/java/com/vknxworks/immichctrl/data/backup/BackupReport.kt").readText()).map { it.groupValues[1] }.toSet()
        assertTrue(names.size >= Why.entries.size)
        listOf("values", "values-nl", "values-de", "values-fr").forEach { dir ->
            val xml = File("src/main/res/$dir/strings.xml").readText()
            names.forEach { assertTrue("$it in $dir", xml.contains("name=\"$it\"")) }
        }
    }
}
