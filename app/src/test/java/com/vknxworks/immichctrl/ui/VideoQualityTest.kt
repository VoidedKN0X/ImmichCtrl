package com.vknxworks.immichctrl.ui

import com.vknxworks.immichctrl.data.settings.VideoQuality
import androidx.media3.common.PlaybackException
import com.vknxworks.immichctrl.ui.viewer.longSide
import com.vknxworks.immichctrl.ui.viewer.serverCant
import com.vknxworks.immichctrl.ui.viewer.streamSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test fun aLostConnectionIsNotTheServersFault() {
        val lost = java.net.SocketException("Connection reset")
        for (code in listOf(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT, PlaybackException.ERROR_CODE_IO_UNSPECIFIED, PlaybackException.ERROR_CODE_TIMEOUT)) {
            assertFalse("$code", serverCant(code, lost))
            assertFalse("$code", serverCant(code, null))
        }
        for (code in listOf(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED, PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED, PlaybackException.ERROR_CODE_DECODING_FAILED, PlaybackException.ERROR_CODE_DECODER_INIT_FAILED)) assertTrue("$code", serverCant(code, null))
    }
}
