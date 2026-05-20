package br.com.nukes.novoworkmanager.domain.model

import kotlin.time.Duration.Companion.seconds

data class SyncPolicy(
    val syncFrequency: Long,
    val intervalAttempts: Long,
    val retryAttempts: Int
)

val DEFAULT_SYNC_POLICY = SyncPolicy(
    syncFrequency = 240.seconds.inWholeMilliseconds,
    intervalAttempts = 15.seconds.inWholeMilliseconds,
    retryAttempts = 3
)
