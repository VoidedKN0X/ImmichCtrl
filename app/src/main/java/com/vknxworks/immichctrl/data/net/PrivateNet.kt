package com.vknxworks.immichctrl.data.net

import okhttp3.Dns
import java.io.IOException
import java.net.Inet6Address
import java.net.InetAddress

/** Plain HTTP to an address outside the user's own network: refused before anything is sent. */
class PublicHttpRefusedException(val host: String, message: String) : IOException(message)

/**
 * Where plain HTTP (no encryption) is allowed: only addresses that can only be on this phone, the user's own
 * network or their VPN. Anything else must be HTTPS, so a password or token never crosses the internet
 * unencrypted because of a typo or an old address.
 */
object PrivateNet {
    /**
     * Loopback, private and link-local IPv4 (127/8, 10/8, 172.16/12, 192.168/16, 169.254/16), the 100.64/10
     * range Tailscale and other VPNs hand out, and loopback, unique-local and link-local IPv6 (::1, fc00::/7,
     * fe80::/10).
     */
    fun isPrivateAddress(addr: InetAddress): Boolean {
        val b = addr.address
        if (addr is Inet6Address) {
            if (addr.isLoopbackAddress) return true
            val first = b[0].toInt() and 0xFF
            val second = b[1].toInt() and 0xFF
            return (first and 0xFE) == 0xFC || (first == 0xFE && (second and 0xC0) == 0x80)
        }
        if (b.size != 4) return false
        val a0 = b[0].toInt() and 0xFF
        val a1 = b[1].toInt() and 0xFF
        return a0 == 127 || a0 == 10 ||
            (a0 == 172 && a1 in 16..31) ||
            (a0 == 192 && a1 == 168) ||
            (a0 == 169 && a1 == 254) ||
            (a0 == 100 && a1 in 64..127)
    }

    private val IPV4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    /** An IP address written out, parsed without any DNS lookup; null for a host name. */
    fun ipLiteral(host: String): InetAddress? {
        val h = host.trim().trim('[', ']')
        return when {
            IPV4.matches(h) -> runCatching {
                InetAddress.getByAddress(h.split('.').map { it.toInt().also { n -> require(n in 0..255) }.toByte() }.toByteArray())
            }.getOrNull()
            h.contains(':') -> runCatching { InetAddress.getByName(h) }.getOrNull()
            else -> null
        }
    }

    /**
     * For an address written as numbers: whether it is private. Null for a host name, which is decided when it
     * is looked up ([PrivateOnlyDns]).
     */
    fun literalIsPrivate(host: String): Boolean? = ipLiteral(host)?.let(::isPrivateAddress)
}

/**
 * The DNS for plain-HTTP connections: a name is only ever connected to at its private addresses, and refused
 * with [refused]'s message when it has none. With [allowPublic] (a server that was set up before this rule
 * existed) public addresses still work, and [onPublic] is told so the app can warn.
 */
class PrivateOnlyDns(
    private val allowPublic: Boolean = false,
    private val onPublic: (String) -> Unit = {},
    private val system: Dns = Dns.SYSTEM,
    private val refused: (String) -> String = { "plain HTTP to $it refused: not a private address" },
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val all = system.lookup(hostname)
        val private = all.filter { PrivateNet.isPrivateAddress(it) }
        if (private.size == all.size) return all
        if (allowPublic) {
            onPublic(hostname)
            return all
        }
        if (private.isEmpty()) throw PublicHttpRefusedException(hostname, refused(hostname))
        return private
    }
}
