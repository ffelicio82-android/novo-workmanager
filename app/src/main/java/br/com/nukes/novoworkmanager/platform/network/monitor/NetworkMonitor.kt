package br.com.nukes.novoworkmanager.platform.network.monitor

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    val networkStatus: Flow<NetworkStatus>
}