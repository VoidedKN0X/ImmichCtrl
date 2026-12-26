package com.vknxworks.immichctrl.ui

import com.vknxworks.immichctrl.data.settings.VideoQuality
import com.vknxworks.immichctrl.ui.viewer.longSide
import com.vknxworks.immichctrl.ui.viewer.streamSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoQualityTest {
    @Test fun sizes() {
        assertEquals(listOf(null, null, 1920, 1280, 854), VideoQuality.entries.map { longSide(it) })
    }

    @Test fun session() {
        val id = "11111111-2222-4333-8444-555555555555"
        assertEquals(id, streamSession("https://photos.example.org/api/assets/99999999-2222-4333-8444-555555555555/video/stream/$id/3/playlist.m3u8"))
        assertNull(streamSession("https://photos.example.org/api/assets/x/video/stream/main.m3u8")); assertNull(streamSession(null))
    }
}
