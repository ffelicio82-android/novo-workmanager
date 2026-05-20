package br.com.nukes.novoworkmanager.domain.repository

sealed interface DownloadOutcome {
    data object Completed : DownloadOutcome
    data object DeferredByNetwork : DownloadOutcome
    data object NoPendingApp : DownloadOutcome
    data object DeferredByBudget : DownloadOutcome
    data class Failed(val error: Throwable) : DownloadOutcome
}

interface DownloadRepository {
    suspend fun download(packageName: String, maxChunksThisRun: Int = 2): DownloadOutcome
}