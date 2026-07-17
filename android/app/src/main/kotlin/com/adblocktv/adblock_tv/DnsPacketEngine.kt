package com.adblocktv.adblock_tv

import android.util.Log
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

data class DnsStats(
    var received: Long = 0,
    var parsed: Long = 0,
    var blocked: Long = 0,
    var forwarded: Long = 0,
    var upstreamTimeouts: Long = 0,
    var protectionFailures: Long = 0,
    var malformed: Long = 0,
    var lastError: String? = null,
)

class DnsPacketEngine(
    private val matcher: DomainMatcher,
    private val upstreams: List<String>,
    private val protectSocket: (DatagramSocket) -> Boolean,
) {
    val stats = DnsStats()

    fun process(packet: ByteArray, length: Int): ByteArray? {
        stats.received++
        if (length < 1) return malformed("empty-packet")
        return when (packet[0].toInt() ushr 4) {
            4 -> processIpv4(packet, length)
            6 -> processIpv6(packet, length)
            else -> malformed("unsupported-ip-version")
        }
    }

    private fun processIpv4(packet: ByteArray, length: Int): ByteArray? {
        if (length < 28) return malformed("short-ipv4")
        val ipHeader = (packet[0].toInt() and 0x0f) * 4
        if (ipHeader < 20 || length < ipHeader + 8 || packet[ipHeader + 9].toInt() and 0xff != 17) return malformed("unsupported-packet")
        val sourcePort = u16(packet, ipHeader)
        val destinationPort = u16(packet, ipHeader + 2)
        if (destinationPort != 53) return null
        val dnsStart = ipHeader + 8
        if (length < dnsStart + 12) return malformed("truncated-dns")
        val name = readName(packet, dnsStart + 12) ?: return malformed("invalid-name")
        val query = packet.copyOfRange(dnsStart, length)
        stats.parsed++
        val blocked = matcher.isBlocked(name)
        val response = if (blocked) {
            stats.blocked++
            blockedResponse(query)
        } else {
            forward(query)
        } ?: return null
        return wrapIpv4Response(packet, ipHeader, destinationPort, sourcePort, response)
    }

    private fun processIpv6(packet: ByteArray, length: Int): ByteArray? {
        if (length < 48) return malformed("short-ipv6")
        var nextHeader = packet[6].toInt() and 0xff
        var udp = 40
        repeat(8) {
            if (nextHeader !in setOf(0, 43, 60)) return@repeat
            if (udp + 2 > length) return malformed("truncated-ipv6-extension")
            val extensionLength = ((packet[udp + 1].toInt() and 0xff) + 1) * 8
            nextHeader = packet[udp].toInt() and 0xff
            udp += extensionLength
        }
        if (nextHeader != 17) return malformed("unsupported-ipv6-next-header:$nextHeader")
        if (length < udp + 20) return malformed("truncated-ipv6-udp")
        val sourcePort = u16(packet, udp)
        val destinationPort = u16(packet, udp + 2)
        if (destinationPort != 53 || length < udp + 20) return malformed("invalid-ipv6-dns")
        val dnsStart = udp + 8
        val name = readName(packet, dnsStart + 12) ?: return malformed("invalid-ipv6-name")
        val query = packet.copyOfRange(dnsStart, length)
        stats.parsed++
        val blocked = matcher.isBlocked(name)
        val response = if (blocked) {
            stats.blocked++
            blockedResponse(query)
        } else {
            forward(query)
        } ?: return null
        return wrapIpv6Response(packet, sourcePort = destinationPort, destinationPort = sourcePort, dns = response)
    }

    private fun forward(query: ByteArray): ByteArray? {
        val queryId = u16(query, 0)
        for (upstream in upstreams) {
            try {
                DatagramSocket().use { socket ->
                    if (!protectSocket(socket)) {
                        stats.protectionFailures++
                        stats.lastError = "protect-failed"
                        return@use
                    }
                    socket.soTimeout = 1800
                    val address = InetAddress.getByName(upstream)
                    socket.send(DatagramPacket(query, query.size, address, 53))
                    val buffer = ByteArray(4096)
                    val reply = DatagramPacket(buffer, buffer.size)
                    socket.receive(reply)
                    if (reply.address.hostAddress != address.hostAddress || reply.port != 53 || reply.length < 12 || u16(buffer, 0) != queryId || buffer[2].toInt() and 0x80 == 0) {
                        stats.lastError = "invalid-upstream-response"
                        return@use
                    }
                    stats.forwarded++
                    return buffer.copyOf(reply.length)
                }
            } catch (_: java.net.SocketTimeoutException) {
                stats.upstreamTimeouts++
                stats.lastError = "upstream-timeout:$upstream"
            } catch (error: Exception) {
                stats.lastError = "upstream-error:${error.javaClass.simpleName}"
            }
        }
        Log.w("ShieldDns", "upstream failed: ${stats.lastError}")
        return null
    }

    private fun malformed(reason: String): ByteArray? {
        stats.malformed++
        stats.lastError = reason
        return null
    }

    private fun blockedResponse(query: ByteArray): ByteArray {
        val response = query.copyOf()
        response[2] = (response[2].toInt() or 0x80).toByte()
        response[3] = (response[3].toInt() or 0x03).toByte()
        response[6] = 0
        response[7] = 0
        return response
    }

    private fun readName(bytes: ByteArray, start: Int): String? {
        var offset = start
        val labels = mutableListOf<String>()
        repeat(64) {
            if (offset >= bytes.size) return null
            val size = bytes[offset++].toInt() and 0xff
            if (size == 0) return labels.joinToString(".")
            if (size > 63 || offset + size > bytes.size) return null
            labels += bytes.copyOfRange(offset, offset + size).toString(Charsets.US_ASCII)
            offset += size
        }
        return null
    }

    private fun wrapIpv4Response(original: ByteArray, ipHeader: Int, sourcePort: Int, destinationPort: Int, dns: ByteArray): ByteArray {
        val udpLength = 8 + dns.size
        val output = ByteArray(ipHeader + udpLength)
        original.copyInto(output, 0, 0, ipHeader)
        original.copyInto(output, 12, ipHeader + 16, ipHeader + 20)
        original.copyInto(output, 16, 12, 16)
        output[2] = (output.size ushr 8).toByte(); output[3] = output.size.toByte()
        output[ipHeader] = (sourcePort ushr 8).toByte(); output[ipHeader + 1] = sourcePort.toByte()
        output[ipHeader + 2] = (destinationPort ushr 8).toByte(); output[ipHeader + 3] = destinationPort.toByte()
        output[ipHeader + 4] = (udpLength ushr 8).toByte(); output[ipHeader + 5] = udpLength.toByte()
        output[ipHeader + 6] = 0; output[ipHeader + 7] = 0
        dns.copyInto(output, ipHeader + 8)
        output[10] = 0; output[11] = 0
        val checksum = checksum(output, 0, ipHeader)
        output[10] = (checksum ushr 8).toByte(); output[11] = checksum.toByte()
        return output
    }

    private fun wrapIpv6Response(original: ByteArray, sourcePort: Int, destinationPort: Int, dns: ByteArray): ByteArray {
        val udpLength = 8 + dns.size
        val output = ByteArray(40 + udpLength)
        original.copyInto(output, 0, 0, 40)
        original.copyInto(output, 8, 24, 40)
        original.copyInto(output, 24, 8, 24)
        output[4] = (udpLength ushr 8).toByte(); output[5] = udpLength.toByte()
        output[6] = 17
        output[40] = (sourcePort ushr 8).toByte(); output[41] = sourcePort.toByte()
        output[42] = (destinationPort ushr 8).toByte(); output[43] = destinationPort.toByte()
        output[44] = (udpLength ushr 8).toByte(); output[45] = udpLength.toByte()
        output[46] = 0; output[47] = 0
        dns.copyInto(output, 48)
        val checksum = ipv6UdpChecksum(output, udpLength)
        output[46] = (checksum ushr 8).toByte(); output[47] = checksum.toByte()
        return output
    }

    private fun ipv6UdpChecksum(packet: ByteArray, udpLength: Int): Int {
        val pseudo = ByteArray(40 + udpLength)
        packet.copyInto(pseudo, 0, 8, 40)
        pseudo[32] = (udpLength ushr 24).toByte(); pseudo[33] = (udpLength ushr 16).toByte()
        pseudo[34] = (udpLength ushr 8).toByte(); pseudo[35] = udpLength.toByte()
        pseudo[39] = 17
        packet.copyInto(pseudo, 40, 40, 40 + udpLength)
        return checksum(pseudo, 0, pseudo.size)
    }

    private fun checksum(data: ByteArray, start: Int, length: Int): Int {
        var sum = 0L
        var i = start
        while (i < start + length - 1) { sum += u16(data, i); i += 2 }
        if (i < start + length) sum += (data[i].toInt() and 0xff) shl 8
        while (sum ushr 16 != 0L) sum = (sum and 0xffff) + (sum ushr 16)
        return sum.inv().toInt() and 0xffff
    }

    private fun u16(bytes: ByteArray, offset: Int): Int = ((bytes[offset].toInt() and 0xff) shl 8) or (bytes[offset + 1].toInt() and 0xff)
}
