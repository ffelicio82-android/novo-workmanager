package br.com.nukes.novoworkmanager.platform.network.monitor

sealed interface NetworkStatus {
    data object Unavailable : NetworkStatus

    data class Available(
        val type: ConnectionType,
        val isRoaming: Boolean,
        val isValidated: Boolean,
        val wifi: WifiStatus? = null
    ) : NetworkStatus
}