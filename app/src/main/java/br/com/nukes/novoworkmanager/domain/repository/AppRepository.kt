package br.com.nukes.novoworkmanager.domain.repository

import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.domain.model.App

interface AppRepository {
    suspend fun save(apps: List<App>): DomainResult<Unit>
    suspend fun getCurrentApp(): DomainResult<App?>
    suspend fun getCurrentAppToDownload(): DomainResult<App?>
    suspend fun getBuild(): DomainResult<App?>
    suspend fun delete(app: App): DomainResult<Unit>
}