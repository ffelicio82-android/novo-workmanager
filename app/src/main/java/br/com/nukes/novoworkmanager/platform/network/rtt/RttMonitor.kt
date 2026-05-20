package br.com.nukes.novoworkmanager.platform.network.rtt

fun interface RttMonitor {
    /**
     * @return RTT em ms, ou null se não conseguir medir (offline, timeout, etc.)
     */
    suspend fun measureMs(): Long?
}