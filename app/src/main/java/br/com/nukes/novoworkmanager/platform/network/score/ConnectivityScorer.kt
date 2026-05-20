package br.com.nukes.novoworkmanager.platform.network.score

import br.com.nukes.novoworkmanager.platform.network.monitor.ConnectionType
import br.com.nukes.novoworkmanager.platform.network.monitor.NetworkStatus
import br.com.nukes.novoworkmanager.platform.network.monitor.WifiQuality
import org.koin.core.annotation.Single
import kotlin.math.roundToInt

@Single
class ConnectivityScorer {
    /**
     * Score 0..100
     */
    fun calculate(status: NetworkStatus, rttMs: Long?): Int {
        if (status !is NetworkStatus.Available) return 0

        var score = 0

        // 1) Tipo de conexão (0..30)
        score += when (status.type) {
            ConnectionType.WIFI, ConnectionType.ETHERNET -> 30
            ConnectionType.CELLULAR_5G -> 28
            ConnectionType.CELLULAR_4G -> 25
            ConnectionType.CELLULAR_3G -> 10
            ConnectionType.CELLULAR_2G -> 0
            ConnectionType.UNKNOWN -> 5
        }

        // 2) Wi-Fi RSSI + linkSpeed (0..20)
        status.wifi?.let { wifi ->
            score += when (wifi.wifiQuality) {
                WifiQuality.EXCELLENT -> 20
                WifiQuality.GOOD -> 15
                WifiQuality.WEAK -> 8
                WifiQuality.BAD -> 2
            }

            // penaliza link speed muito baixo
            if (wifi.linkSpeedMbps in 1..9) score -= 5
        }

        // 3) RTT (0..30) — se não mediu RTT, não dá score cheio
        val rttScore = when (rttMs) {
            null -> 10 // “desconhecido”, mas não mata o score
            else -> when {
                rttMs < 50 -> 30
                rttMs < 100 -> 25
                rttMs < 200 -> 15
                rttMs < 400 -> 5
                else -> 0
            }
        }
        score += rttScore

        // 4) Validação (0..20)
        if (status.isValidated) score += 20

        // Penalidades
        if (status.isRoaming) score -= 25

        return score.coerceIn(0, 100)
    }

    /**
     * Útil se você quiser “suavizar” o score pra não oscilar muito.
     * new = old*0.7 + current*0.3
     */
    fun smooth(oldScore: Int, current: Int, alpha: Double = 0.3): Int {
        val v = oldScore * (1.0 - alpha) + current * alpha
        return v.roundToInt().coerceIn(0, 100)
    }
}