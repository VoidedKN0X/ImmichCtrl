package com.vknxworks.immichctrl.data.offline

import android.content.ContextWrapper
import com.vknxworks.immichctrl.data.crypto.DataKeyStore
import com.vknxworks.immichctrl.data.crypto.KeyWrapper
import com.vknxworks.immichctrl.data.crypto.SealedFile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** An album's list is never newly written unencrypted; a list that already is an ordinary file keeps working. */
class OfflineStoreNoPlainTest {
    private lateinit var dir: File

    private object Broken : KeyWrapper {
        override fun wrap(plain: ByteArray): ByteArray = throw IllegalStateException("no keystore")
        override fun unwrap(wrapped: ByteArray): ByteArray = throw IllegalStateException("no keystore")
    }

    private object Working : KeyWrapper {
        override fun wrap(plain: ByteArray): ByteArray = plain.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
        override fun unwrap(wrapped: ByteArray): ByteArray = wrap(wrapped)
    }

    @Before fun setUp() { dir = Files.createTempDirectory("immich-offline").toFile() }
    @After fun tearDown() { dir.deleteRecursively() }

    /** Only the files folder is used by what these tests call. */
    private fun store(wrapper: KeyWrapper): OfflineStore {
        val context = object : ContextWrapper(null) {
            override fun getFilesDir(): File = dir
        }
        return OfflineStore(context, DataKeyStore(dir, wrapper)).also { it.setAccount("account-1") }
    }

    @Test fun noKey_newAlbumIsNotWritten() {
        val s = store(Broken)
        assertFalse(s.write(OfflineAlbum("album-1", "Holiday")))
        assertFalse(s.isOffline("album-1"))
        assertTrue("no list file anywhere", dir.walkTopDown().none { it.name == OfflineStore.MANIFEST })
        assertTrue(s.albums.value.isEmpty())
    }

    @Test fun noKey_listFromAnOlderVersionKeepsWorking() {
        // An ordinary list, as versions before encryption wrote it.
        val first = store(Working)
        val albumDir = first.dir("album-1")!!
        albumDir.mkdirs()
        File(albumDir, OfflineStore.MANIFEST).writeText("""{"albumId":"album-1","name":"Old album"}""")
        val s = store(Broken)
        assertEquals("Old album", s.albums.value.single().name)
        assertTrue(s.write(OfflineAlbum("album-1", "Old album, renamed")))
        val f = File(albumDir, OfflineStore.MANIFEST)
        assertFalse(SealedFile.isSealed(f))
        assertTrue(f.readText().contains("renamed"))
    }

    @Test fun withKey_listsAreSealed() {
        val s = store(Working)
        assertTrue(s.write(OfflineAlbum("album-1", "Holiday")))
        val f = File(s.dir("album-1")!!, OfflineStore.MANIFEST)
        assertTrue(SealedFile.isSealed(f))
        assertFalse(f.readBytes().toString(Charsets.ISO_8859_1).contains("Holiday"))
        assertEquals("Holiday", store(Working).albums.value.single().name)
    }
}
