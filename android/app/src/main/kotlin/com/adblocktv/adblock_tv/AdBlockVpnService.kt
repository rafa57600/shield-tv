package com.adblocktv.adblock_tv

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import io.flutter.plugin.common.EventChannel
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors

class AdBlockVpnService : VpnService() {
    private var tunnel: ParcelFileDescriptor? = null
    private var engine: DnsPacketEngine? = null
    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (tunnel != null) return START_STICKY
        status = "starting"; eventSink?.success(status)
        createNotificationChannel()
        startForeground(19, notification())
        engine = DnsPacketEngine(DomainMatcher(blockedDomains, allowedDomains), ::protect)
        // Route only the synthetic DNS endpoint. A default route would capture and
        // discard all non-DNS traffic because this MVP is DNS-only.
        tunnel = Builder().setSession("Shield TV DNS").addAddress("10.10.0.2", 32).addRoute("10.10.0.1", 32).addDnsServer("10.10.0.1").establish()
        if (tunnel == null) { status = "error"; eventSink?.success(status); stopSelf(); return START_NOT_STICKY }
        status = "running"; eventSink?.success(status)
        executor.execute { loop() }
        return START_STICKY
    }

    private fun loop() {
        val localTunnel = tunnel ?: return
        FileInputStream(localTunnel.fileDescriptor).use { input ->
            FileOutputStream(localTunnel.fileDescriptor).use { output ->
                val buffer = ByteArray(32767)
                while (tunnel != null) {
                    val length = input.read(buffer)
                    if (length <= 0) break
                    val response = engine?.process(buffer, length) ?: continue
                    output.write(response)
                }
            }
        }
    }

    override fun onDestroy() {
        status = "stopped"; eventSink?.success(status)
        tunnel?.close(); tunnel = null
        executor.shutdownNow()
        instance = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("shield", "Shield TV", NotificationManager.IMPORTANCE_LOW))
    }

    private fun notification(): Notification = if (Build.VERSION.SDK_INT >= 26) {
        Notification.Builder(this, "shield").setContentTitle("Shield TV is active").setContentText("DNS protection is running locally").setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true).build()
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(this).setContentTitle("Shield TV is active").setContentText("DNS protection is running locally").setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true).build()
    }

    companion object {
        var status: String = "idle"
        var eventSink: EventChannel.EventSink? = null
        var blockedDomains: Set<String> = setOf("doubleclick.net", "googlesyndication.com", "adservice.google.com", "adsrvr.org")
        var allowedDomains: Set<String> = emptySet()
        fun replaceRules(blocked: Set<String>, allowed: Set<String>): Boolean {
            blockedDomains = blocked
            allowedDomains = allowed
            return true
        }
        fun statusMap(): Map<String, Any> = mapOf("status" to status, "blockedQueries" to (instance?.engine?.blockedQueries ?: 0), "ruleCount" to blockedDomains.size, "listCount" to 1)

        private var instance: AdBlockVpnService? = null
    }
}
