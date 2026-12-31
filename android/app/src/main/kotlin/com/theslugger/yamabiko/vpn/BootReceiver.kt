package com.theslugger.yamabiko.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import com.theslugger.yamabiko.YamabikoApp
import com.theslugger.yamabiko.data.CommonBypassApps
import com.theslugger.yamabiko.data.CommonProxyApps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Reconnects the last selected node after boot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? YamabikoApp ?: return
        if (VpnService.prepare(app) != null) return
        val cfg = app.store.config.value
        val node = cfg.activeNode ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val pskHex = app.store.deriveOrGetPskHex(node.password)
                YamabikoVpnService.start(
                    app,
                    node.toTunnelConfig(
                        pskHex = pskHex,
                        deviceTunAddr = cfg.deviceTunAddr,
                        routingPolicy = cfg.routingPolicy,
                        strictPrivacyDNS = cfg.strictPrivacyDNS,
                        allowHTTP3 = cfg.allowHTTP3,
                        customDirectDomains = cfg.customDirectDomains,
                        customProxyDomains = cfg.customProxyDomains
                    ),
                    cfg.effectiveAppPackages(CommonProxyApps.packages, CommonBypassApps.packages),
                    cfg.appRoutingMode.wireValue,
                    waitForNetwork = true
                )
            } catch (e: Exception) {
                Log.e("YamabikoBoot", "Auto connect failed", e)
            } finally {
                pending.finish()
            }
        }
    }
}
