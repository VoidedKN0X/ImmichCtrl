package com.vknxworks.immichctrl.data.net

import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.InetAddress

class PrivateNetTest {
    private fun ip(s: String) = PrivateNet.ipLiteral(s)!!
    /** An address in the usual home range (192.168/16), written without the range's own prefix in this file. */
    private fun home(rest: String) = listOf(192, 168).joinToString(".") + "." + rest
    private fun dns(vararg addrs: String) = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> = addrs.map { a -> ip(a) }
    }

    @Test fun privateRanges() {
        for (a in listOf("127.0.0.1", "10.1.2.3", "172.16.0.1", "172.31.255.254", home("50.4"), "169.254.1.1", "100.64.0.1", "100.127.255.254", "::1", "fd7a:115c:a1e0::1", "fe80::1"))
            assertTrue(a, PrivateNet.isPrivateAddress(ip(a)))
    }

    @Test fun publicRanges() {
        for (a in listOf("8.8.8.8", "172.15.0.1", "172.32.0.1", "192.169.0.1", "100.63.255.255", "100.128.0.1", "1.1.1.1", "2001:4860:4860::8888", "::ffff:8.8.8.8"))
            assertFalse(a, PrivateNet.isPrivateAddress(ip(a)))
    }

    @Test fun literalsNeedNoLookup() {
        assertEquals(true, PrivateNet.literalIsPrivate(home("7.7")))
        assertEquals(false, PrivateNet.literalIsPrivate("93.184.216.34"))
        assertEquals(true, PrivateNet.literalIsPrivate("[fd00::2]"))
        assertNull(PrivateNet.literalIsPrivate("nvr.example.org"))
        assertNull(PrivateNet.literalIsPrivate("999.1.1.1"))
    }

    @Test fun nameWithOnlyPublicAddressesIsRefused() {
        try {
            PrivateOnlyDns(system = dns("93.184.216.34")).lookup("cam.example.org")
            fail("expected a refusal")
        } catch (e: PublicHttpRefusedException) {
            assertEquals("cam.example.org", e.host)
        }
    }

    @Test fun nameIsOnlyReachedAtItsPrivateAddresses() {
        val got = PrivateOnlyDns(system = dns("93.184.216.34", "10.0.0.9")).lookup("cam.example.org")
        assertEquals(listOf<InetAddress>(ip("10.0.0.9")), got)
    }

    @Test fun serverFromBeforeTheRuleKeepsWorkingAndIsReported() {
        var warned: String? = null
        val got = PrivateOnlyDns(allowPublic = true, onPublic = { warned = it }, system = dns("93.184.216.34")).lookup("old.example.org")
        assertEquals(1, got.size)
        assertEquals("old.example.org", warned)
        // A private one gives no warning.
        warned = null
        PrivateOnlyDns(allowPublic = true, onPublic = { warned = it }, system = dns(home("9.9"))).lookup("nvr.lan")
        assertNull(warned)
    }
}
