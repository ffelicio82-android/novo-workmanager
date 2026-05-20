package br.com.nukes.novoworkmanager.domain.usecase

import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.SyncResponse
import br.com.nukes.novoworkmanager.domain.repository.AppRepository
import br.com.nukes.novoworkmanager.domain.repository.SyncRepository
import br.com.nukes.novoworkmanager.sync.policy.SyncPolicyProvider
import org.koin.core.annotation.Factory

@Factory
class SendDataUseCase(
    private val syncRepository: SyncRepository,
    private val syncPolicyProvider: SyncPolicyProvider,
    private val appRepository: AppRepository
) {
    suspend operator fun invoke(): DomainResult<SyncResponse> {
        return try {
            val result = syncRepository.sendData()

            if (result is DomainResult.Success) {
                // save policy
                syncPolicyProvider.save(result.data.syncPolicy)

                // save apps
                requireNotNull(result.data.apps) { "Apps cannot be null" }
                appRepository.save(result.data.apps)
            }

            result
        } catch (e: Exception) {
            throw e
        }
    }
}