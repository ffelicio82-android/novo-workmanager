package br.com.nukes.novoworkmanager.sync.handler

import android.util.Log
import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.App
import br.com.nukes.novoworkmanager.domain.repository.AppRepository
import br.com.nukes.novoworkmanager.domain.repository.DownloadOutcome
import br.com.nukes.novoworkmanager.domain.repository.DownloadRepository
import br.com.nukes.novoworkmanager.platform.network.health.NetworkHealthManager
import br.com.nukes.novoworkmanager.platform.network.policy.NetworkOperation
import br.com.nukes.novoworkmanager.sync.handler.AppStatus.DOWNLOADED
import br.com.nukes.novoworkmanager.sync.handler.AppStatus.DOWNLOADING
import br.com.nukes.novoworkmanager.sync.handler.AppStatus.PENDING
import br.com.nukes.novoworkmanager.sync.worker.StepResult
import org.koin.core.annotation.Single

object AppStatus {
    const val PENDING = "PENDING"
    const val DOWNLOADING = "DOWNLOADING"
    const val DOWNLOADED = "DOWNLOADED"
    const val FAILED = "FAILED"
}

@Single
class DownloadAppHandler(
    private val appRepository: AppRepository,
    private val networkHealthManager: NetworkHealthManager,
    private val downloadRepository: DownloadRepository
): HandlerContract {
    override suspend fun execute(currentAttempt: Int): StepResult {
        if (!networkHealthManager.canExecute(NetworkOperation.DOWNLOAD_HEAVY)) {
            return StepResult.Defer(syncIntervalMs = 15_000L)
        }

        return when (val currentApp = appRepository.getCurrentAppToDownload()) {
            is DomainResult.Success<App?> -> {
                val app = currentApp.data ?: return StepResult.Success // (se isso acontecer aqui, ok)

                when (app.status) {
                    DOWNLOADED -> StepResult.Success
                    PENDING, DOWNLOADING -> {
                        val score = networkHealthManager.health.value.score
                        val maxChunks = when (score) {
                            in 80..100 -> 30
                            in 60..79 -> 12
                            in 40..59 -> 6
                            else -> 3
                        }

                        val outcome = downloadRepository.download(app.packageName, maxChunks)
                        Log.d("SyncWorker", "outcome: $outcome")

                        when (outcome) {
                            DownloadOutcome.Completed,
                            DownloadOutcome.NoPendingApp -> StepResult.Success

                            DownloadOutcome.DeferredByBudget -> StepResult.Defer(syncIntervalMs = 1_500L) // ✅ continua logo
                            DownloadOutcome.DeferredByNetwork -> StepResult.Defer(syncIntervalMs = 15_000L) // ✅ dá tempo da rede estabilizar
                            is DownloadOutcome.Failed -> StepResult.Retry(syncIntervalMs = 10_000L)
                        }
                    }
                    else -> StepResult.Failure("test")
                }
            }
            is DomainResult.Failure -> {
                // aqui eu prefiro Retry curto ao invés de engolir
                StepResult.Retry(syncIntervalMs = 5_000L)
            }
        }
    }
}