package br.com.nukes.novoworkmanager.data.repository

import br.com.nukes.novoworkmanager.core.execution.SafeCall
import br.com.nukes.novoworkmanager.core.result.DomainResult
import br.com.nukes.novoworkmanager.data.local.database.dao.AppDao
import br.com.nukes.novoworkmanager.data.mapper.toDomain
import br.com.nukes.novoworkmanager.data.mapper.toEntity
import br.com.nukes.novoworkmanager.domain.model.App
import br.com.nukes.novoworkmanager.domain.repository.AppRepository
import org.koin.core.annotation.Single

@Single
class AppRepositoryImpl(
    private val appDao: AppDao,
    private val safeCall: SafeCall
): AppRepository {
    override suspend fun save(apps: List<App>): DomainResult<Unit> = safeCall.execute {
        appDao.insertAll(apps.map { it.toEntity() })
    }

    override suspend fun getCurrentApp(): DomainResult<App?> = safeCall.execute {
        appDao.getCurrentApp()?.toDomain()
    }

    override suspend fun getCurrentAppToDownload(): DomainResult<App?> = safeCall.execute {
        appDao.getCurrentAppToDownload()?.toDomain()
    }

    override suspend fun getBuild(): DomainResult<App?> = safeCall.execute {
        appDao.getBuild()?.toDomain()
    }

    override suspend fun delete(app: App): DomainResult<Unit> = safeCall.execute {
        appDao.delete(app.toEntity())
    }
}