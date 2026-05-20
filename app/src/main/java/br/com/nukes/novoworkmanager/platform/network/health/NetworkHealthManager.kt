package br.com.nukes.novoworkmanager.platform.network.health

import br.com.nukes.novoworkmanager.core.execution.AppCoroutineScope
import br.com.nukes.novoworkmanager.platform.network.monitor.NetworkMonitor
import br.com.nukes.novoworkmanager.platform.network.monitor.NetworkStatus
import br.com.nukes.novoworkmanager.platform.network.policy.NetworkOperation
import br.com.nukes.novoworkmanager.platform.network.policy.NetworkPolicyEngine
import br.com.nukes.novoworkmanager.platform.network.rtt.RttMonitor
import br.com.nukes.novoworkmanager.platform.network.score.ConnectivityScorer
import br.com.nukes.novoworkmanager.platform.network.score.NetworkHealth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Single

@Single
class NetworkHealthManager(
    networkMonitor: NetworkMonitor,
    private val rttMonitor: RttMonitor,
    private val connectivityScorer: ConnectivityScorer,
    private val networkPolicyEngine: NetworkPolicyEngine,
    scope: AppCoroutineScope
) {
    // Evita ficar medindo RTT a cada callback do Android (que pode ser bem “barulhento”)
    private val rttMinIntervalMs: Long = 15_000L

    private var lastRttMs: Long? = null
    private var lastRttAtMs: Long = 0L
    private var lastSignature: String? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val health: StateFlow<NetworkHealth> =
        networkMonitor.networkStatus
            .distinctUntilChanged()
            .mapLatest { status ->
                if (status is NetworkStatus.Available) {

                    val signature = signatureOf(status)
                    val now = System.currentTimeMillis()

                    val shouldMeasureRtt =
                        status.isValidated && (
                            lastRttMs == null ||
                            signature != lastSignature ||
                            (now - lastRttAtMs) >= rttMinIntervalMs
                        )

                    val rtt = if (shouldMeasureRtt) {
                        val measured = rttMonitor.measureMs()
                        lastRttMs = measured
                        lastRttAtMs = now
                        lastSignature = signature
                        measured
                    } else {
                        lastRttMs
                    }

                    val score = connectivityScorer.calculate(status, rtt)
                    NetworkHealth(networkStatus = status, rttMs = rtt, score = score)

                } else {
                    // offline -> zera
                    lastRttMs = null
                    lastSignature = null
                    NetworkHealth(networkStatus = status, rttMs = null, score = 0)
                }
            }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = NetworkHealth(
                    networkStatus = NetworkStatus.Unavailable,
                    rttMs = null,
                    score = 0
                )
            )

    // ✅ Agora é um StateFlow REAL (pode coletar sem explodir)
    val score: StateFlow<Int> =
        health.map { it.score }
            .stateIn(scope, SharingStarted.Eagerly, 0)

    fun recommendedChunkSizeBytes(): Long =
        networkPolicyEngine.recommendedChunkSizeBytes(health.value.score)

    fun canExecute(networkOperation: NetworkOperation): Boolean {
        return networkPolicyEngine.canExecute(networkOperation, health.value.networkStatus, health.value.score)
    }

    fun shouldCancelDownload(): Boolean {
        return networkPolicyEngine.shouldCancelDownload(health.value.networkStatus, health.value.score)
    }

    private fun signatureOf(a: NetworkStatus.Available): String {
        // Assinatura simples pra detectar mudança relevante.
        // Se quiser, dá pra incluir mais coisas (ex: wifi.quality).
        val wifiSig = a.wifi?.let { "wifi:${it.wifiQuality}:${it.linkSpeedMbps/10}" } ?: "wifi:none"
        return "${a.type}|val:${a.isValidated}|roam:${a.isRoaming}|$wifiSig"
    }
}