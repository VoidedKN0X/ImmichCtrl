package com.vknxworks.immichctrl.data

import com.vknxworks.immichctrl.data.sync.SyncProto
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncProtoTest {
    @Test fun whatTheServerSaysCounts() {
        assertEquals(4, SyncProto.major(told = 4, copy = 1, saved = 2, otherwise = 3))
        assertEquals(1, SyncProto.major(told = 1, copy = 2, saved = 4, otherwise = 4))
    }

    @Test fun aServerThatDoesntAnswerNeverStartsTheCopyOver() {
        for (saved in listOf(null, 2, 3, 4)) for (copy in 1..2) {
            assertEquals(copy, SyncProto.of(SyncProto.major(told = null, copy = copy, saved = saved, otherwise = 4)))
        }
    }

    @Test fun withoutACopyTheSavedVersionCounts() {
        assertEquals(2, SyncProto.major(null, null, 2, 4))
        assertEquals(1, SyncProto.major(null, null, 1, 4))
        assertEquals(4, SyncProto.major(null, null, null, 4))
    }

    @Test fun streamTypesByVersion() {
        assertEquals(1, SyncProto.of(2))
        assertEquals(2, SyncProto.of(3))
        assertEquals(2, SyncProto.of(9))
    }
}
