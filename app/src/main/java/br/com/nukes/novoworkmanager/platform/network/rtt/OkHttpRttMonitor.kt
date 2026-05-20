package br.com.nukes.novoworkmanager.platform.network.rtt

import br.com.nukes.novoworkmanager.di.AppDispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class OkHttpRttMonitor(
    baseClient: OkHttpClient,
    private val appDispatchers: AppDispatchers
) : RttMonitor {

    companion object {
        private const val PING_URL = "https://www.google.com"
    }

    // Cliente “barato”: timeouts curtos + tempo total máximo
    private val client: OkHttpClient = baseClient.newBuilder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .writeTimeout(3, TimeUnit.SECONDS)
        .callTimeout(4, TimeUnit.SECONDS)
        .build()

    override suspend fun measureMs(): Long? = withContext(appDispatchers.io) {
        // 1) tenta HEAD (mais leve)
        measure(headRequest())
            ?: measure(tinyGetRequest()) // 2) fallback GET mínimo (1 byte)
    }

    private fun headRequest(): Request =
        Request.Builder()
            .url(PING_URL)
            .head()
            .header("Cache-Control", "no-cache")
            .build()

    private fun tinyGetRequest(): Request =
        Request.Builder()
            .url(PING_URL)
            .get()
            .header("Range", "bytes=0-0") // baixa só 1 byte (quando suportado)
            .header("Cache-Control", "no-cache")
            .build()

    private fun measure(req: Request): Long? {
        return try {
            val start = System.nanoTime()
            client.newCall(req).execute().use {
                val end = System.nanoTime()
                (end - start) / 1_000_000
            }
        } catch (_: Throwable) {
            null
        }
    }
}