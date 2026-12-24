package com.vknxworks.immichctrl.data.offline

import android.content.ContextWrapper
import com.vknxworks.immichctrl.data.crypto.DataKeyStore
import com.vknxworks.immichctrl.data.crypto.KeyWrapper
import com.vknxworks.immichctrl.data.crypto.SealedFile
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** An album's list is never written unencrypted; one that can't be opened stays as it is until it is fetched again. */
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

    /** Its key opens nothing that [Working] made. */
    private object OtherPhone : KeyWrapper {
        override fun wrap(plain: ByteArray): ByteArray = byteArrayOf(1) + plain
        override fun unwrap(wrapped: ByteArray): ByteArray {
            check(wrapped.size == 33 && wrapped[0] == 1.toByte()) { "another key" }
            return wrapped.copyOfRange(1, 33)
        }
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
        assertFalse("no key: not updated, and not unencrypted", s.write(OfflineAlbum("album-1", "Old album, renamed")))
        assertFalse(File(albumDir, OfflineStore.MANIFEST).readText().contains("renamed"))
        assertEquals("Old album", store(Working).albums.value.single().name)
        assertTrue(SealedFile.isSealed(File(albumDir, OfflineStore.MANIFEST)))
    }

    /** The key can't be had: the album is named as shut, nothing on disk changes, and it opens again with the key. */
    @Test fun keyGone_nothingChangesAndItComesBack() {
        val first = store(Working)
        assertTrue(first.write(OfflineAlbum("album-1", "Holiday")))
        val f = File(first.dir("album-1")!!, OfflineStore.MANIFEST)
        val before = f.readBytes()
        val s = store(Broken)
        assertEquals(listOf("album-1"), s.shut.value)
        assertTrue(s.albums.value.isEmpty())
        assertArrayEquals(before, f.readBytes())
        val back = store(Working)
        assertEquals("Holiday", back.albums.value.single().name)
        assertTrue(back.shut.value.isEmpty())
    }

    /** The key is lost for good: the list from the server gets a new key, and the other one is still kept. */
    @Test fun keyLost_theFetchedListIsSealedWithANewKey() {
        val first = store(Working)
        first.write(OfflineAlbum("album-1", "Holiday"))
        first.write(OfflineAlbum("album-2", "Garden"))
        val other = File(first.dir("album-2")!!, OfflineStore.MANIFEST).readBytes()
        val s = store(OtherPhone)
        assertEquals(listOf("album-1", "album-2"), s.shut.value)
        assertTrue(s.write(OfflineAlbum("album-1", "Holiday")))
        assertEquals("Holiday", s.albums.value.single().name)
        assertArrayEquals(other, File(s.dir("album-2")!!, OfflineStore.MANIFEST).readBytes())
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
