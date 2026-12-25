package com.vknxworks.immichctrl.data.backup

import com.vknxworks.immichctrl.data.api.ApiJson
import com.vknxworks.immichctrl.data.api.UploadCheckDto
import com.vknxworks.immichctrl.data.api.UploadResultDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Only a file the server made, or already has outside its trash, counts as backed up. The answers are the server's own shapes. */
class ServerAnswersTest {
    private fun check(json: String) = ApiJson.decodeFromString(UploadCheckDto.serializer(), json).results.map { ServerAnswers.ofCheck(it) }
    private fun upload(json: String) = ServerAnswers.ofUpload(ApiJson.decodeFromString(UploadResultDto.serializer(), json))

    @Test fun bulkUploadCheck() {
        val answers = check(
            """{"results":[
                {"id":"1","action":"accept"},
                {"id":"2","action":"reject","reason":"duplicate","assetId":"3fa85f64-5717-4562-b3fc-2c963f66afa6","isTrashed":false},
                {"id":"3","action":"reject","reason":"duplicate","assetId":"3fa85f64-5717-4562-b3fc-2c963f66afa7","isTrashed":true},
                {"id":"4","action":"reject","reason":"unsupported-format"},
                {"id":"5","action":"reject","reason":"duplicate"},
                {"id":"6","action":"reject"},
                {"id":"7","action":"reject","reason":"duplicate","assetId":"3fa85f64-5717-4562-b3fc-2c963f66afa8"},
                {"id":"8","action":"something-new","assetId":"x"}
            ]}""",
        )
        assertEquals(
            listOf(
                ServerCopy.WANTED,   // not there yet
                ServerCopy.SAFE,     // there, not in the trash
                ServerCopy.IN_TRASH, // there, but about to be deleted
                ServerCopy.REFUSED,  // a format the server doesn't take
                ServerCopy.REFUSED,  // "duplicate" without saying of what
                ServerCopy.REFUSED,  // refused without a reason
                ServerCopy.SAFE,     // an older server that doesn't say whether it is trashed
                ServerCopy.REFUSED,  // an answer this version doesn't know
            ),
            answers,
        )
        // No answer for a file at all: it is uploaded, never assumed to be there.
        assertEquals(ServerCopy.WANTED, ServerAnswers.ofCheck(null))
    }

    @Test fun uploadAnswer() {
        assertEquals(ServerCopy.SAFE, upload("""{"id":"3fa85f64-5717-4562-b3fc-2c963f66afa6","status":"created"}"""))
        assertEquals(ServerCopy.SAFE, upload("""{"id":"3fa85f64-5717-4562-b3fc-2c963f66afa6","status":"replaced"}"""))
        // "duplicate" doesn't say whether the copy is in the trash: the check is asked before anything is noted.
        assertEquals(ServerCopy.ASK, upload("""{"id":"3fa85f64-5717-4562-b3fc-2c963f66afa6","status":"duplicate"}"""))
        assertEquals(ServerCopy.REFUSED, upload("""{"id":"","status":"created"}"""))
        assertEquals(ServerCopy.REFUSED, upload("""{"id":"x","status":"failed"}"""))
    }

    /** The backup notes a file as backed up in one place only, and only for SAFE. */
    @Test fun theWorkerNotesOnlySafeFiles() {
        val src = File("src/main/java/com/vknxworks/immichctrl/data/backup/BackupWorker.kt").readText()
        val marks = Regex("""backupDb\.markUploaded\(""").findAll(src).count()
        assertEquals(1, marks)
        val record = src.substringAfter("fun record(").substringBefore("val processed")
        assertTrue(record.contains("ServerCopy.SAFE ->") && record.contains("markUploaded"))
        assertFalse(src.contains("""r.action == "reject""""))
    }

    /** Free up space asks the server again and only offers what is there outside the trash, unchanged on the phone. */
    @Test fun freeUpSpaceUsesTheSameRule() {
        val src = File("src/main/java/com/vknxworks/immichctrl/data/backup/DeviceActions.kt").readText()
        val plan = src.substringAfter("suspend fun plan(")
        assertTrue(plan.contains("db.isDone(done, item)"))
        assertTrue(plan.contains("PhoneCopies.check("))
        // No photo is handed to Android's trash by its number alone: every call gets what the check let through.
        val calls = File("src/main/java").walk().filter { it.extension == "kt" }.flatMap { Regex("""device\.(?:trash|delete)\([^\n]*""").findAll(it.readText()).map { m -> m.value } }.toList()
        assertEquals(4, calls.size)
        assertTrue(calls.toString(), calls.all { it.startsWith("device.trash(check.safe.map") || it.startsWith("device.trash(same.map") })
    }
}
