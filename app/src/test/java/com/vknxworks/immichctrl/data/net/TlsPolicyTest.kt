package com.vknxworks.immichctrl.data.net

import okhttp3.TlsVersion
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TlsPolicyTest {
    @Test fun onlyTls12AndNewer() {
        val tls = TlsPolicy.SPECS.filter { it.isTls }
        assertEquals(1, tls.size)
        assertEquals(listOf(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2), tls.single().tlsVersions)
        // Still only the library's vetted cipher suites.
        assertTrue(tls.single().cipherSuites!!.isNotEmpty())
    }

    @Test fun oldProtocolsAreDroppedFromASocket() {
        val supported = arrayOf("SSLv3", "TLSv1", "TLSv1.1", "TLSv1.2", "TLSv1.3")
        assertArrayEquals(arrayOf("TLSv1.2", "TLSv1.3"), TlsPolicy.protocols(supported))
    }
}
