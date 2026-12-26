package com.vknxworks.immichctrl.data.api

import com.vknxworks.immichctrl.data.backup.BackupReport
import com.vknxworks.immichctrl.data.backup.Why
import com.vknxworks.immichctrl.data.offline.startsLikePage
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageAsPhotoTest {
    @Test fun aPageIsNoPhoto() {
        for (t in listOf("text/html", "text/html; charset=utf-8", "Text/HTML ;x=1", "application/xhtml+xml")) assertTrue(t, isPage(t))
        for (t in listOf(null, "", "image/jpeg", "video/mp4", "application/octet-stream", "image/svg+xml")) assertFalse(t.toString(), isPage(t))
    }

    @Test fun aPageSavedEarlierIsFetchedAgain() {
        fun starts(b: ByteArray): Boolean {
            val f = File.createTempFile("page", ".bin")
            return try { f.writeBytes(b); startsLikePage(f) } finally { f.delete() }
        }
        assertTrue(starts("<!DOCTYPE html><html>".toByteArray()))
        assertTrue(starts("\uFEFF\n <html lang=\"en\">".toByteArray()))
        assertFalse(starts(byteArrayOf(-1, -40, -1, -32)))
        assertFalse(starts(ByteArray(0)))
        assertFalse(starts("<svg xmlns=\"x\">".toByteArray()))
        assertFalse(startsLikePage(File("/nowhere/at/all")))
    }

    @Test fun whatTheCloudOnPhotosHasToSay() {
        fun of(vararg w: Why) = BackupReport(1, w.associateWith { 1 }).trouble
        assertFalse(of())
        assertFalse(of(Why.IN_TRASH, Why.WAITS_FOR_WIFI))
        assertTrue(of(Why.IN_TRASH, Why.TOO_LARGE))
        assertTrue(of(Why.NO_CONNECTION))
    }
}
