package com.vknxworks.immichctrl.data.net

import com.vknxworks.immichctrl.data.api.ImmichClient
import com.vknxworks.immichctrl.data.api.AuthType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.junit.Assert.assertEquals
import org.junit.Test

/** When the live updates connect, with a refused sign-in in between. */
class LiveUpdatesTest {
    private val asked = mutableListOf<String>()

    private val http = object : OkHttpClient() {
        override fun newWebSocket(request: Request, listener: WebSocketListener): WebSocket {
            asked += request.url.host
            return object : WebSocket {
                override fun request() = request
                override fun queueSize() = 0L
                override fun send(text: String) = true
                override fun send(bytes: ByteString) = true
                override fun close(code: Int, reason: String?) = true
                override fun cancel() = Unit
            }
        }
    }
    private val live = LiveUpdates(http, CoroutineScope(Dispatchers.Unconfined))

    private fun client(host: String) = ImmichClient("http://$host", "key", AuthType.API_KEY, http)

    @Test fun aRefusedSignInIsNotSentAndStartsAgainOnceItGotThrough() {
        val c = client("a.example.org")
        c.refused = true
        live.setClient(c)
        live.setForeground(true)
        assertEquals(emptyList<String>(), asked)
        c.refused = false
        live.again(c)
        assertEquals(listOf("a.example.org"), asked)
    }

    @Test fun theNewClientOfTheSameAccountConnects() {
        live.setClient(client("a.example.org").also { it.refused = true })
        live.setForeground(true)
        live.setClient(client("a.example.org"))
        assertEquals(1, asked.size)
    }

    @Test fun anotherAccountGettingThroughChangesNothing() {
        live.setClient(client("a.example.org"))
        live.setForeground(true)
        live.again(client("b.example.org"))
        assertEquals(1, asked.size)
    }

    @Test fun inTheBackgroundItStaysOff() {
        val c = client("a.example.org")
        live.setClient(c)
        live.again(c)
        assertEquals(emptyList<String>(), asked)
    }
}
