package br.com.nukes.novoworkmanager.sync.policy

import br.com.nukes.novoworkmanager.domain.model.SyncPolicy

interface SyncPolicyProvider {
    suspend fun getPolicy(): SyncPolicy
    suspend fun save(policy: SyncPolicy)
}