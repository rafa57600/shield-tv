package com.adblocktv.adblock_tv

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DnsPacketEngine(private val matcher: DomainMatcher, private val protectSocket: (DatagramSocket) -> Boolean) {
    var blockedQueries: Long = 0
        private set

    fun process(packet: ByteArray, length: Int): ByteArray? {
        if (length < 28) return null
        val ipHeader = (packet[0].toInt() and 0xf) * 4
        if ((packet[0].toInt() ushr 4) != 4 || length < ipHeader + 8) return null
        if (packet[ipHeader + 9].toInt() and 0xff != 17) return null
        val udp = ipHeader
        val sourcePort = u16(packet, udp)
        val destinationPort = u16(packet, udp + 2)
        if (destinationPort != 53) return null
        val dnsStart = udp + 8
        if (length < dnsStart + 12) return null
        val name = readName(packet, dnsStart + 12) ?: return null
        val query = packet.copyOfRange(dnsStart, length)
        val response = if (matcher.isBlocked(name)) {
            blockedQueries++
            blockedResponse(query)
        } else {
            forward(query)
        } ?: return null
        // Swap UDP ports when returning the DNS response to the requesting app.
        return wrapIpv4Response(packet, ipHeader, destinationPort, sourcePort, response)
    }

    private fun forward(query: ByteArray): ByteArray? = runCatching {
        DatagramSocket().use { socket ->
            protectSocket(socket)
            socket.soTimeout = 2500
            val address = InetAddress.getByName("1.1.1.1")
            socket.send(DatagramPacket(query, query.size, address, 53))
            val buffer = ByteArray(4096)
            val reply = DatagramPacket(buffer, buffer.size)
            socket.receive(reply)
            buffer.copyOf(reply.length)
        }
    }.getOrNull()

    private fun blockedResponse(query: ByteArray): ByteArray {
        val response = query.copyOf()
        response[2] = (response[2].toInt() or 0x80).toByte()
        response[3] = (response[3].toInt() or 0x03).toByte() // NXDOMAIN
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
