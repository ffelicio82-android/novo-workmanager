package br.com.nukes.novoworkmanager.domain.usecase

import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.App
import br.com.nukes.novoworkmanager.domain.repository.AppRepository
import org.koin.core.annotation.Factory

@Factory
class GetCurrentAppUseCase(private val appRepository: AppRepository) {
    suspend operator fun invoke(): DomainResult<App?> {
        return appRepository.getCurrentApp()
    }
}