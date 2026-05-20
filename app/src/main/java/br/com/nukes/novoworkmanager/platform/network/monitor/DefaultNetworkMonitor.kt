package br.com.nukes.novoworkmanager.platform.network.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import android.net.NetworkCapabilities.TRANSPORT_WIFI
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.TelephonyManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.core.annotation.Single

@Single(binds = [NetworkMonitor::class])
class DefaultNetworkMonitor(context: Context) : NetworkMonitor {
    companion object {
        private const val INVALID_RSSI_FALLBACK = -127
    }

    private val appContext = context.applicationContext

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val telephonyManager =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    override val networkStatus: Flow<NetworkStatus> = callbackFlow {
        fun emitCurrent() {
            trySend(readCurrentStatus())
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = emitCurrent()
            override fun onLost(network: Network) = emitCurrent()
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = emitCurrent()
        }

        // estado inicial
        emitCurrent()

        // Preferível: callback apenas da “rede default” (menos barulho)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connectivityManager.registerDefaultNetworkCallback(callback)
            } else {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                connectivityManager.registerNetworkCallback(request, callback)
            }
        } catch (_: Throwable) {
            // se algo der errado, ainda assim não derruba seu app
        }

        awaitClose {
            try {
                connectivityManager.unregisterNetworkCallback(callback)
            } catch (_: Throwable) {
                // ignore
            }
        }
    }
    .distinctUntilChanged()
    .conflate()

    private fun readCurrentStatus(): NetworkStatus {
        val network = connectivityManager.activeNetwork ?: return NetworkStatus.Unavailable
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return NetworkStatus.Unavailable

        val isValidated = caps.hasCapability(NET_CAPABILITY_VALIDATED)

        return when {
            caps.hasTransport(TRANSPORT_WIFI) -> {
                NetworkStatus.Available(
                    type = ConnectionType.WIFI,
                    isRoaming = false, // roaming não se aplica ao Wi-Fi
                    isValidated = isValidated,
                    wifi = readWifiStatusSafely()
                )
            }

            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                NetworkStatus.Available(
                    type = ConnectionType.ETHERNET,
                    isRoaming = false,
                    isValidated = isValidated,
                    wifi = null
                )
            }

            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                val roaming = safeIsRoaming()
                NetworkStatus.Available(
                    type = resolveMobileGenerationSafely(),
                    isRoaming = roaming,
                    isValidated = isValidated,
                    wifi = null
                )
            }

            else -> {
                NetworkStatus.Available(
                    type = ConnectionType.UNKNOWN,
                    isRoaming = false,
                    isValidated = isValidated,
                    wifi = null
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readWifiStatusSafely(): WifiStatus? {
        return try {
            val info = wifiManager.connectionInfo ?: return null

            // Alguns devices retornam valores “inválidos” quando desconectados
            val rssi = info.rssi
            val linkSpeed = info.linkSpeed

            if (rssi == INVALID_RSSI_FALLBACK || rssi >= 0 || rssi <= INVALID_RSSI_FALLBACK) return null

            WifiStatus.from(rssi = rssi, linkSpeedMbps = linkSpeed)
        } catch (_: SecurityException) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    private fun safeIsRoaming(): Boolean {
        return try {
            // Roaming real do modem (melhor para celular)
            telephonyManager.isNetworkRoaming
        } catch (_: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveMobileGenerationSafely(): ConnectionType {
        return try {
            when (telephonyManager.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_GPRS,
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_CDMA,
                TelephonyManager.NETWORK_TYPE_1xRTT,
                TelephonyManager.NETWORK_TYPE_IDEN -> ConnectionType.CELLULAR_2G

                TelephonyManager.NETWORK_TYPE_UMTS,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_TD_SCDMA,
                TelephonyManager.NETWORK_TYPE_EHRPD,
                TelephonyManager.NETWORK_TYPE_EVDO_0,
                TelephonyManager.NETWORK_TYPE_EVDO_A,
                TelephonyManager.NETWORK_TYPE_EVDO_B -> ConnectionType.CELLULAR_3G

                TelephonyManager.NETWORK_TYPE_LTE,
                TelephonyManager.NETWORK_TYPE_IWLAN -> ConnectionType.CELLULAR_4G

                // constante existe em compile-time; em runtime é só um int
                TelephonyManager.NETWORK_TYPE_NR -> ConnectionType.CELLULAR_5G

                else -> ConnectionType.UNKNOWN
            }
        } catch (_: SecurityException) {
            ConnectionType.UNKNOWN
        } catch (_: Throwable) {
            ConnectionType.UNKNOWN
        }
    }
}