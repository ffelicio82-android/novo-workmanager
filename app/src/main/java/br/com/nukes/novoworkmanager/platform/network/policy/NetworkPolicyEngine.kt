package br.com.nukes.novoworkmanager.platform.network.policy

import br.com.nukes.novoworkmanager.platform.network.monitor.ConnectionType
import br.com.nukes.novoworkmanager.platform.network.monitor.NetworkStatus
import org.koin.core.annotation.Single

data class OperationPolicy(
    val minScoreToStart: Int,
    val allowRoaming: Boolean,
    val block2G: Boolean
)

data class DownloadPolicy(
    val startMinScore: Int = 60,
    val cancelBelowScore: Int = 50, // histerese: começa em 60, cancela abaixo de 50
    val allowRoaming: Boolean = false,
    val block2G: Boolean = true
)

@Single
class NetworkPolicyEngine {
    private val syncLight: OperationPolicy = OperationPolicy(
        minScoreToStart = 30,
        allowRoaming = false,
        block2G = true
    )
    private val syncMedium: OperationPolicy = OperationPolicy(
        minScoreToStart = 40,
        allowRoaming = false,
        block2G = true
    )
    private val download: DownloadPolicy = DownloadPolicy()

    fun recommendedChunkSizeBytes(score: Int): Long {
        return when (score) {
            in 80..100 -> 5L * 1024 * 1024   // 5MB
            in 60..79 -> 2L * 1024 * 1024    // 2MB
            in 40..59 -> 512L * 1024         // 512KB
            else -> 128L * 1024              // 128KB
        }
    }

    fun canExecute(networkOperation: NetworkOperation, status: NetworkStatus, score: Int): Boolean {
        val available = status as? NetworkStatus.Available ?: return false

        // regra base: precisa ser “internet de verdade”
        if (!available.isValidated) return false

        // 2G geralmente não vale a pena
        if (available.type == ConnectionType.CELLULAR_2G && blocks2G(networkOperation)) return false

        // roaming depende da política por operação
        if (available.isRoaming && !allowsRoaming(networkOperation)) return false

        val minScore = when (networkOperation) {
            NetworkOperation.SYNC_LIGHT -> syncLight.minScoreToStart
            NetworkOperation.SYNC_MEDIUM -> syncMedium.minScoreToStart
            NetworkOperation.DOWNLOAD_HEAVY -> download.startMinScore
        }

        return score >= minScore
    }

    fun shouldCancelDownload(status: NetworkStatus, score: Int): Boolean {
        val available = status as? NetworkStatus.Available ?: return true

        // se perder validação, cancela
        if (!available.isValidated) return true

        // 2G ou roaming (se bloqueado) cancela
        if (download.block2G && available.type == ConnectionType.CELLULAR_2G) return true
        if (available.isRoaming && !download.allowRoaming) return true

        // histerese do download
        return score < download.cancelBelowScore
    }

    private fun blocks2G(networkOperation: NetworkOperation): Boolean = when (networkOperation) {
        NetworkOperation.SYNC_LIGHT -> syncLight.block2G
        NetworkOperation.SYNC_MEDIUM -> syncMedium.block2G
        NetworkOperation.DOWNLOAD_HEAVY -> download.block2G
    }

    private fun allowsRoaming(networkOperation: NetworkOperation): Boolean = when (networkOperation) {
        NetworkOperation.SYNC_LIGHT -> syncLight.allowRoaming
        NetworkOperation.SYNC_MEDIUM -> syncMedium.allowRoaming
        NetworkOperation.DOWNLOAD_HEAVY -> download.allowRoaming
    }
}