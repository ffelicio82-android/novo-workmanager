package br.com.nukes.novoworkmanager.data.local.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.nukes.novoworkmanager.data.local.preferences.SyncPolicyKeys.INTERVAL_ATTEMPTS
import br.com.nukes.novoworkmanager.data.local.preferences.SyncPolicyKeys.RETRY_ATTEMPTS
import br.com.nukes.novoworkmanager.data.local.preferences.SyncPolicyKeys.SYNC_FREQUENCY
import br.com.nukes.novoworkmanager.domain.model.DEFAULT_SYNC_POLICY
import br.com.nukes.novoworkmanager.domain.model.SyncPolicy
import br.com.nukes.novoworkmanager.sync.policy.SyncPolicyProvider
import kotlinx.coroutines.flow.first
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.seconds

val Context.syncPolicyDataStore by preferencesDataStore(name = "sync_policy")

object SyncPolicyKeys {
    val SYNC_FREQUENCY = longPreferencesKey("sync_frequency")
    val INTERVAL_ATTEMPTS = longPreferencesKey("interval_attempts")
    val RETRY_ATTEMPTS = intPreferencesKey("retry_attempts")
}

@Single
class SyncPolicyDataStore(private val context: Context): SyncPolicyProvider {
    override suspend fun getPolicy(): SyncPolicy {
        val prefs = context.syncPolicyDataStore.data.first()

        return SyncPolicy(
            syncFrequency = prefs[SYNC_FREQUENCY] ?: DEFAULT_SYNC_POLICY.syncFrequency,
            intervalAttempts = prefs[INTERVAL_ATTEMPTS] ?: DEFAULT_SYNC_POLICY.intervalAttempts,
            retryAttempts = prefs[RETRY_ATTEMPTS] ?: DEFAULT_SYNC_POLICY.retryAttempts
        )
    }

    override suspend fun save(policy: SyncPolicy) {
        context.syncPolicyDataStore.edit { prefs ->
            prefs[SYNC_FREQUENCY] = policy.syncFrequency.seconds.inWholeMilliseconds
            prefs[INTERVAL_ATTEMPTS] = policy.intervalAttempts.seconds.inWholeMilliseconds
            prefs[RETRY_ATTEMPTS] = policy.retryAttempts
        }
    }
}