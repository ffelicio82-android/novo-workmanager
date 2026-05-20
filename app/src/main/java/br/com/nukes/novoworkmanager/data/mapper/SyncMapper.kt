package br.com.nukes.novoworkmanager.data.mapper

import br.com.nukes.novoworkmanager.data.remote.dto.AppDTO
import br.com.nukes.novoworkmanager.data.remote.dto.ConfigurationsDTO
import br.com.nukes.novoworkmanager.data.remote.dto.SyncResponseDTO
import br.com.nukes.novoworkmanager.domain.model.App
import br.com.nukes.novoworkmanager.domain.model.SyncPolicy
import br.com.nukes.novoworkmanager.domain.model.SyncResponse

fun SyncResponseDTO.toDomain(): SyncResponse {
    return SyncResponse(
        syncPolicy = configurations.toDomain(),
        apps = apps?.map { it.toDomain() }
    )
}

fun ConfigurationsDTO.toDomain(): SyncPolicy {
    return SyncPolicy(
        retryAttempts = retryAttempts,
        intervalAttempts = intervalAttempts,
        syncFrequency = syncFrequency
    )
}

fun AppDTO.toDomain(): App {
    return App(
        packageName = packageName,
        action = action,
        url = url
    )
}