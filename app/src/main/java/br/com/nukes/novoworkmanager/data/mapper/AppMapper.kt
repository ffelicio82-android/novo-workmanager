package br.com.nukes.novoworkmanager.data.mapper

import br.com.nukes.novoworkmanager.data.local.database.entity.AppEntity
import br.com.nukes.novoworkmanager.domain.model.App

fun App.toEntity(): AppEntity {
    return AppEntity(
        packageName = packageName,
        action = action,
        url = url,
        retryCount = retryCount,
        status = status,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        localPath = localPath,
        updatedAtMs = updatedAtMs
    )
}

fun AppEntity.toDomain(): App {
    return App(
        packageName = packageName,
        action = action,
        url = url,
        retryCount = retryCount,
        status = status,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        localPath = localPath,
        updatedAtMs = updatedAtMs
    )
}