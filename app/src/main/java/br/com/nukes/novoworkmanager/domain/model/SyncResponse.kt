package br.com.nukes.novoworkmanager.domain.model

data class SyncResponse(
    val syncPolicy: SyncPolicy,
    val apps: List<App>?,
)

data class App(
    val packageName: String,
    val action: String,
    val url: String? = null,
    val retryCount: Int = 0,
    val status: String = "PENDING",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val localPath: String? = null,
    val updatedAtMs: Long = 0L
)
