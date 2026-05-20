package br.com.nukes.novoworkmanager.sync.handler

import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.usecase.SendDataUseCase
import br.com.nukes.novoworkmanager.platform.network.health.NetworkHealthManager
import br.com.nukes.novoworkmanager.platform.network.policy.NetworkOperation
import br.com.nukes.novoworkmanager.sync.policy.SyncPolicyProvider
import br.com.nukes.novoworkmanager.sync.worker.StepResult
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Failure
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Retry
import br.com.nukes.novoworkmanager.sync.worker.StepResult.Success
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

@Single
class SendRequestDataHandler(
    private val sendDataUseCase: SendDataUseCase,
    private val syncPolicyProvider: SyncPolicyProvider,
    private val networkHealthManager: NetworkHealthManager
) : HandlerContract {
    override suspend fun execute(currentAttempt: Int): StepResult {
        val policy = syncPolicyProvider.getPolicy()

        if (!networkHealthManager.canExecute(NetworkOperation.SYNC_LIGHT)) {
            return Retry(30.seconds.inWholeMilliseconds)
        }

        return try {
            when (val result = sendDataUseCase()) {
                is DomainResult.Success -> Success
                is DomainResult.Failure -> {
                    if (result.error.isRetryable) {
                        Retry(policy.intervalAttempts)
                    } else {
                        Failure(result.error.message ?: "Unknown error")
                    }
                }
            }
        } catch (e: Exception) {
            if (currentAttempt.plus(1) >= policy.retryAttempts)
                Failure("Falhou")
            else
                Retry(policy.intervalAttempts)
        }
    }
}