package br.com.nukes.novoworkmanager.platform.network.score

import br.com.nukes.novoworkmanager.platform.network.monitor.NetworkStatus

data class NetworkHealth(
    val networkStatus: NetworkStatus,
    val rttMs: Long?,
    val score: Int,
    val updatedAtMs: Long = System.currentTimeMillis()
)