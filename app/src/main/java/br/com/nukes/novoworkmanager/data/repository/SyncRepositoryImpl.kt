package br.com.nukes.novoworkmanager.data.repository

import br.com.nukes.novoworkmanager.core.execution.SafeCall
import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.data.mapper.toDomain
import br.com.nukes.novoworkmanager.data.remote.api.SyncApi
import br.com.nukes.novoworkmanager.domain.model.SyncResponse
import br.com.nukes.novoworkmanager.domain.repository.SyncRepository
import org.koin.core.annotation.Single

@Single
class SyncRepositoryImpl(
    private val syncApi: SyncApi,
    private val safeCall: SafeCall
): SyncRepository {
    override suspend fun sendData(): DomainResult<SyncResponse> = safeCall.execute {
        syncApi.sendData().firstOrNull()?.toDomain()
            ?: throw IllegalStateException("Empty sync response")
    }

    override suspend fun sendNotification() = safeCall.execute {
        TODO("Not yet implemented")
    }
}