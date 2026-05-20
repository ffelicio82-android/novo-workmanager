package br.com.nukes.novoworkmanager.sync.handler

import android.util.Log
import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.App
import br.com.nukes.novoworkmanager.domain.repository.AppRepository
import br.com.nukes.novoworkmanager.sync.worker.StepResult
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Failure
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Retry
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Success
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

@Single
class InstallAppHandler(
    private val appRepository: AppRepository
): HandlerContract {
    override suspend fun execute(currentAttempt: Int): StepResult {
        return try {
            when (val result = appRepository.getCurrentApp()) {
                is DomainResult.Success<App?> -> {
                    if (result.data != null) {
                        Log.d("SyncWorker-AAAH", "execute: ${result.data}")
                        appRepository.delete(result.data)
                    }
                    Success
                }
                is DomainResult.Failure -> {
                    if (result.error.isRetryable) {
                        Retry(15.seconds.inWholeMilliseconds)
                    } else {
                        Failure(result.error.message ?: "Unknown error")
                    }
                }
            }
        } catch (e: Exception) {
            if (currentAttempt.plus(1) >= 3)
                Failure("Falhou")
            else
                Retry(15.seconds.inWholeMilliseconds)
        }
    }
}