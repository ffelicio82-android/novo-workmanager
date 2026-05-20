package br.com.nukes.novoworkmanager.platform.download

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import java.util.concurrent.ConcurrentHashMap

@Single
class PackageLockManager {
    private val locks = ConcurrentHashMap<String, Mutex>()

    suspend fun <T> withLock(key: String, block: suspend () -> T): T {
        val mutex = locks.getOrPut(key) { Mutex() }
        return mutex.withLock { block() }
    }

    fun clear(key: String) {
        locks.remove(key)
    }
}