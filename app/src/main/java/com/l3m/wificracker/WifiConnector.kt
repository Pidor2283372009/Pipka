package com.l3m.wificracker

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiNetworkSpecifier
import android.net.wifi.WifiNetworkSuggestion
import android.net.wifi.WifiManager
import kotlinx.coroutines.*
import kotlin.coroutines.resume

class WifiConnector(private val ctx: Context) {

    private val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    suspend fun tryPassword(ssid: String, password: String, timeoutMs: Long = 6000L): Boolean =
        withContext(Dispatchers.IO) {
            val specifier = WifiNetworkSpecifier.Builder()
                .setSsid(ssid)
                .setWpa2Passphrase(password)
                .build()

            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .setNetworkSpecifier(specifier)
                .build()

            var connected = false
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    connected = true
                    cm.bindProcessToNetwork(network)
                }
                override fun onUnavailable() { connected = false }
                override fun onLost(network: Network) { }
            }

            cm.requestNetwork(request, callback)
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline && !connected) {
                delay(250)
            }
            cm.unregisterNetworkCallback(callback)
            cm.bindProcessToNetwork(null)
            connected
        }

    fun addSuggestion(ssid: String, password: String): Boolean {
        return try {
            val wifi = ctx.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val suggestion = WifiNetworkSuggestion.Builder()
                .setSsid(ssid)
                .setWpa2Passphrase(password)
                .setIsUntrusted(true)
                .build()
            val status = wifi.addNetworkSuggestions(listOf(suggestion))
            status == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS
        } catch (t: Throwable) { false }
    }

    fun removeSuggestion(ssid: String): Boolean {
        val wifi = ctx.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return try {
            @Suppress("DEPRECATION")
            val suggestions = wifi.networkSuggestions ?: return false
            val filtered = suggestions.filter { it.ssid != ssid }
            wifi.removeNetworkSuggestions(filtered)
            true
        } catch (t: Throwable) { false }
    }
}
