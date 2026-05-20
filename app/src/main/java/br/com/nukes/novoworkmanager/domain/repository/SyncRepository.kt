package br.com.nukes.novoworkmanager.domain.repository

import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.SyncResponse

interface SyncRepository {
    suspend fun sendData(): DomainResult<SyncResponse>
    suspend fun sendNotification(): DomainResult<Unit>
}