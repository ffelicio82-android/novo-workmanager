package br.com.nukes.novoworkmanager.platform.download

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Call
import okhttp3.Response
import org.koin.core.annotation.Single

@Single
class DownloadController {
    private val mutex = Mutex()

    @Volatile
    private var currentCall: Call? = null

    suspend fun execute(callProvider: () -> Call): Response {
        return mutex.withLock {
            val call = callProvider()
            currentCall = call
            try {
                call.execute()
            } finally {
                currentCall = null
            }
        }
    }

    fun cancelOngoing() {
        currentCall?.cancel()
    }
}