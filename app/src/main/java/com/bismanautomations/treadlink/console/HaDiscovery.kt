package com.bismanautomations.treadlink.console

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.ArrayDeque

/** A Home Assistant found on the network. */
data class HaServer(val name: String, val url: String)

/**
 * Finds Home Assistant with mDNS (`_home-assistant._tcp`, which it
 * advertises with its `internal_url`, `base_url` and `location_name`).
 * [onFound] is called on the main thread.
 */
class HaDiscovery(context: Context, private val onFound: (HaServer) -> Unit) {
    private val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val main = Handler(Looper.getMainLooper())
    private val pending = ArrayDeque<NsdServiceInfo>()
    private var resolving = false
    private var listener: NsdManager.DiscoveryListener? = null

    fun start() {
        if (listener != null) return
        val discovery = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Discovery failed: $errorCode")
                main.post { listener = null }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onServiceLost(info: NsdServiceInfo) = Unit
            override fun onServiceFound(info: NsdServiceInfo) {
                main.post { queue(info) }
            }
        }
        listener = discovery
        nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discovery)
    }

    fun stop() {
        val discovery = listener ?: return
        listener = null
        pending.clear()
        try {
            nsd.stopServiceDiscovery(discovery)
        } catch (e: IllegalArgumentException) {
            // Already stopped.
        }
    }

    // Older Android resolves one service at a time.
    private fun queue(info: NsdServiceInfo) {
        pending.add(info)
        resolveNext()
    }

    @Suppress("DEPRECATION") // resolveService is the only option before Android 14.
    private fun resolveNext() {
        if (resolving || listener == null) return
        val next = pending.poll() ?: return
        resolving = true
        nsd.resolveService(next, object : NsdManager.ResolveListener {
            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                main.post { resolving = false; resolveNext() }
            }

            override fun onServiceResolved(info: NsdServiceInfo) {
                val server = toServer(info)
                main.post {
                    resolving = false
                    if (server != null && listener != null) onFound(server)
                    resolveNext()
                }
            }
        })
    }

    @Suppress("DEPRECATION") // NsdServiceInfo.host, for Android before 14.
    private fun toServer(info: NsdServiceInfo): HaServer? {
        val attributes = info.attributes
        fun attribute(key: String) = attributes[key]?.toString(Charsets.UTF_8)?.takeIf { it.isNotBlank() }
        val url = (attribute("internal_url") ?: attribute("base_url"))
            ?.let(HaProtocol::normalizeUrl)
            ?: info.host?.hostAddress?.let { host ->
                val bracketed = if (':' in host) "[$host]" else host
                "http://$bracketed:${info.port}"
            }
            ?: return null
        return HaServer(attribute("location_name") ?: info.serviceName, url)
    }

    private companion object {
        const val TAG = "TreadLinkDiscovery"
        const val SERVICE_TYPE = "_home-assistant._tcp"
    }
}
