package com.adblocktv.adblock_tv

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodChannel
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine

class MainActivity : FlutterActivity() {
    private val channel = "adblocktv/blocker"
    private val events = "adblocktv/blocker_events"
    private val requestCode = 417
    private var pendingStart = false

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        EventChannel(flutterEngine.dartExecutor.binaryMessenger, events).setStreamHandler(
            AdBlockEventHandler()
        )
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channel).setMethodCallHandler { call, result ->
            when (call.method) {
                "getStatus" -> result.success(AdBlockVpnService.statusMap())
                "start" -> {
                    val intent = VpnService.prepare(this)
                    if (intent != null) {
                        pendingStart = true
                        startActivityForResult(intent, requestCode)
                        result.success(false)
                    } else {
                        startService(Intent(this, AdBlockVpnService::class.java))
                        result.success(true)
                    }
                }
                "stop" -> {
                    stopService(Intent(this, AdBlockVpnService::class.java))
                    result.success(null)
                }
                "replaceSnapshot" -> {
                    val domains = (call.argument<List<String>>("domains") ?: emptyList()).toSet()
                    val allowlist = (call.argument<List<String>>("allowlist") ?: emptyList()).toSet()
                    result.success(AdBlockVpnService.replaceRules(domains, allowlist))
                }
                "setSettings" -> {
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == this.requestCode && resultCode == Activity.RESULT_OK && pendingStart) {
            pendingStart = false
            startService(Intent(this, AdBlockVpnService::class.java))
        }
    }
}

private class AdBlockEventHandler : EventChannel.StreamHandler {
    override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
        AdBlockVpnService.eventSink = events
        events?.success(AdBlockVpnService.status)
    }
    override fun onCancel(arguments: Any?) { AdBlockVpnService.eventSink = null }
}
