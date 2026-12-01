package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ConnectionType {
    WIFI,
    ETHERNET,
    CELLULAR,
    OFFLINE
}

data class NetworkStatus(
    val connectionType: ConnectionType = ConnectionType.OFFLINE,
    val isUnmetered: Boolean = false
) {
    val hasInternet: Boolean
        get() = connectionType != ConnectionType.OFFLINE

    val isWifiOrUnmetered: Boolean
        get() = connectionType == ConnectionType.WIFI ||
            connectionType == ConnectionType.ETHERNET ||
            (hasInternet && isUnmetered)
}

class NetworkMonitor(context: Context) {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _networkStatus = MutableStateFlow(readCurrentStatus())
    val networkStatus: StateFlow<NetworkStatus> = _networkStatus.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _networkStatus.value = readCurrentStatus()
        }

        override fun onLost(network: Network) {
            _networkStatus.value = readCurrentStatus()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            _networkStatus.value = evaluateCapabilities(networkCapabilities)
        }
    }

    init {
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
    }

    fun refresh() {
        _networkStatus.value = readCurrentStatus()
    }

    private fun readCurrentStatus(): NetworkStatus {
        val activeNetwork = connectivityManager.activeNetwork ?: return NetworkStatus()
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return NetworkStatus()
        return evaluateCapabilities(caps)
    }

    private fun evaluateCapabilities(caps: NetworkCapabilities): NetworkStatus {
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) {
            return NetworkStatus(ConnectionType.OFFLINE, isUnmetered = false)
        }
        val isUnmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.CELLULAR
            else -> ConnectionType.WIFI
        }
        return NetworkStatus(connectionType = type, isUnmetered = isUnmetered)
    }

    fun unregister() {
        runCatching {
            connectivityManager.unregisterNetworkCallback(callback)
        }
    }
}
