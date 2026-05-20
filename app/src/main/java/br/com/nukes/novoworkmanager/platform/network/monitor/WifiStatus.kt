package br.com.nukes.novoworkmanager.platform.network.monitor

data class WifiStatus(
    val rssi: Int,              // dBm (negativo)
    val linkSpeedMbps: Int,     // Mbps
    val wifiQuality: WifiQuality
) {
    companion object {
        fun from(rssi: Int, linkSpeedMbps: Int): WifiStatus? {
            if (rssi !in -126..<0) return null
            return WifiStatus(rssi, linkSpeedMbps, WifiQuality.fromRssi(rssi))
        }
    }
}

enum class WifiQuality {
    EXCELLENT,
    GOOD,
    WEAK,
    BAD;

    companion object {
        fun fromRssi(rssi: Int): WifiQuality = when {
            rssi >= -60 -> EXCELLENT
            rssi >= -70 -> GOOD
            rssi >= -80 -> WEAK
            else -> BAD
        }
    }
}