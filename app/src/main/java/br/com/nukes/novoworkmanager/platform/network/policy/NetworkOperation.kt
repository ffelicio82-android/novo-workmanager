package br.com.nukes.novoworkmanager.platform.network.policy

enum class NetworkOperation {
    SYNC_LIGHT,     // ping / request de instruções / notify pequeno
    SYNC_MEDIUM,    // upload de logs moderados
    DOWNLOAD_HEAVY  // APK/OTA/ZIP/gzip
}