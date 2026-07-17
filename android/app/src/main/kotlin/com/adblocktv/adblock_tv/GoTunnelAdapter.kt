package com.adblocktv.adblock_tv

import android.net.VpnService
import android.net.ConnectivityManager
import android.util.Log
import tunnel.DomainChecker
import tunnel.Engine
import tunnel.SocketProtector
import tunnel.Tunnel
import java.util.concurrent.Executors

/** Thin adapter around the vendored GPL BlockAds full-tunnel engine. */
class GoTunnelAdapter(private val vpnService: VpnService) {
    private val engine: Engine = Tunnel.newEngine()
    private val executor = Executors.newSingleThreadExecutor()
    private var running = false
    private var matcher = DomainMatcher(emptySet())

    fun setRules(blocked: Set<String>, allowed: Set<String>) {
        matcher.replace(blocked, allowed)
        engine.setDomainChecker(object : DomainChecker {
            override fun isBlocked(domain: String): Boolean = matcher.isBlocked(domain)
            override fun getBlockReason(domain: String): String = if (matcher.isBlocked(domain)) "filter_list" else ""
            override fun hasCustomRule(domain: String): Long = if (matcher.isBlocked(domain)) 1L else -1L
        })
    }

    fun configureDns() {
        val connectivity = vpnService.getSystemService(ConnectivityManager::class.java)
        val active = connectivity.activeNetwork
        val dns = active?.let { connectivity.getLinkProperties(it)?.dnsServers.orEmpty() }
            ?.mapNotNull { it.hostAddress }
            ?.filterNot { it.contains(':') }
            .orEmpty()
        val primary = dns.firstOrNull() ?: "1.1.1.1"
        val fallback = dns.drop(1).firstOrNull() ?: "8.8.8.8"
        Log.i("ShieldBlockAds", "Configuring upstream DNS primary=$primary fallback=$fallback")
        engine.setDNS("PLAIN", primary, fallback, "")
        engine.setBlockResponseType("NXDOMAIN")
        engine.setLogCallback { domain, blocked, queryType, responseTimeMs, appName, resolvedIp, blockedBy ->
            Log.i("ShieldBlockAds", "DNS domain=$domain blocked=$blocked type=$queryType ms=$responseTimeMs app=$appName by=$blockedBy")
        }
    }

    fun start(tunFd: Int) {
        if (running) return
        running = true
        val protector = object : SocketProtector {
            override fun protect(fd: Long): Boolean {
                val result = vpnService.protect(fd.toInt())
                if (!result) Log.e("ShieldBlockAds", "VpnService.protect failed fd=$fd")
                return result
            }
        }
        Log.i("ShieldBlockAds", "Starting full tunnel fd=$tunFd")
        executor.execute {
            engine.startFull(tunFd.toLong(), protector)
            running = false
        }
    }

    fun stop() {
        if (!running) return
        engine.stop()
        running = false
    }

    fun isRunning(): Boolean = running && engine.isRunning()
    fun stats(): String = engine.getStats()
}
