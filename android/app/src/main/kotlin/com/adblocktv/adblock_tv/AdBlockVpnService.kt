package com.adblocktv.adblock_tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import io.flutter.plugin.common.EventChannel

class AdBlockVpnService : VpnService() {
    private var tunnel: ParcelFileDescriptor? = null
    private var adapter: GoTunnelAdapter? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (tunnel != null) return START_STICKY
        status = "starting"; eventSink?.success(status)
        createNotificationChannel()
        startForeground(19, notification())

        val builder = Builder()
            .setSession("Shield TV full tunnel")
            .setMtu(1500)
            .addAddress("10.10.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addAddress("fd00:ad:beef::2", 128)
            .addRoute("::", 0)
            .addDnsServer("10.10.0.1")
        tunnel = builder.establish()
        if (tunnel == null) {
            status = "error"; eventSink?.success(status); stopSelf(); return START_NOT_STICKY
        }

        val go = GoTunnelAdapter(this)
        go.setRules(blockedDomains, allowedDomains)
        go.configureDns()
        adapter = go
        go.start(tunnel!!.fd)
        status = "running"; eventSink?.success(status)
        return START_STICKY
    }

    override fun onDestroy() {
        adapter?.stop(); adapter = null
        tunnel?.close(); tunnel = null
        status = "stopped"; eventSink?.success(status)
        instance = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("shield", "Shield TV", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(): Notification = if (Build.VERSION.SDK_INT >= 26) {
        Notification.Builder(this, "shield").setContentTitle("Shield TV is active").setContentText("Full-tunnel protection is running locally").setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true).build()
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(this).setContentTitle("Shield TV is active").setContentText("Full-tunnel protection is running locally").setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true).build()
    }

    companion object {
        var status: String = "idle"
        var eventSink: EventChannel.EventSink? = null
        var blockedDomains: Set<String> = setOf("doubleclick.net", "googlesyndication.com", "adservice.google.com", "adsrvr.org")
        var allowedDomains: Set<String> = emptySet()
        private var instance: AdBlockVpnService? = null

        fun replaceRules(blocked: Set<String>, allowed: Set<String>): Boolean {
            blockedDomains = blocked
            allowedDomains = allowed
            instance?.adapter?.setRules(blocked, allowed)
            return true
        }

        fun statusMap(): Map<String, Any?> = mapOf(
            "status" to status,
            "engine" to "blockads-full-tunnel",
            "ruleCount" to blockedDomains.size,
            "listCount" to 1,
        )
    }
}
