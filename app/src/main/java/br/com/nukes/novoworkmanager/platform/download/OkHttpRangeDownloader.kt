package br.com.nukes.novoworkmanager.platform.download

import br.com.nukes.novoworkmanager.di.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class OkHttpRangeDownloader(
    private val client: OkHttpClient,
    private val controller: DownloadController,
    private val appDispatchers: AppDispatchers
) : FileDownloader {
    override suspend fun downloadRange(
        url: String,
        startByte: Long,
        endByteInclusive: Long,
        targetFile: File
    ): RangeDownloadResult = withContext(appDispatchers.io) {

        require(startByte >= 0) { "startByte inválido: $startByte" }
        require(endByteInclusive >= startByte) { "endByte inválido: $endByteInclusive < $startByte" }

        // Garantia: se existir .part, ele precisa estar no tamanho esperado para append
        val currentSize = if (targetFile.exists()) targetFile.length() else 0L
        if (currentSize != startByte) {
            throw IOException("Arquivo local inconsistente. size=$currentSize, esperado=$startByte")
        }

        val requestedBytes = (endByteInclusive - startByte + 1).coerceAtLeast(0)

        val request = Request.Builder()
            .url(url)
            .addHeader("Range", "bytes=$startByte-$endByteInclusive")
            .build()

        val response = controller.execute { client.newCall(request) }

        response.use { resp ->
            when (resp.code) {
                206 -> handle206(resp, targetFile, startByte, requestedBytes)
                416 -> handle416(resp)
                200 -> handle200(resp, targetFile, startByte)
                else -> throw IOException("HTTP ${resp.code}")
            }
        }
    }

    private fun handle206(
        resp: okhttp3.Response,
        targetFile: File,
        startByte: Long,
        requestedBytes: Long
    ): RangeDownloadResult {
        val body = resp.body ?: throw IOException("Body nulo (206)")

        val parsed = parseContentRange(resp.header("Content-Range"))
        val total = parsed?.totalBytes

        var bytesWritten = 0L
        FileOutputStream(targetFile, true).use { out ->
            body.byteStream().use { input ->
                val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    bytesWritten += read
                }
            }
        }

        val completed = when {
            total != null -> (startByte + bytesWritten) >= total
            else -> bytesWritten < requestedBytes // último chunk costuma vir menor
        }

        return RangeDownloadResult(
            bytesWritten = bytesWritten,
            totalBytes = total,
            completed = completed
        )
    }

    private fun handle416(resp: okhttp3.Response): RangeDownloadResult {
        // Range Not Satisfiable -> geralmente já baixou tudo
        // Content-Range pode vir como "bytes */TOTAL"
        val parsed = parseContentRange(resp.header("Content-Range"))
        return RangeDownloadResult(
            bytesWritten = 0L,
            totalBytes = parsed?.totalBytes,
            completed = true
        )
    }

    private fun handle200(resp: okhttp3.Response, targetFile: File, startByte: Long): RangeDownloadResult {
        // Servidor ignorou Range.
        // Só aceitável se startByte == 0 (download do zero).
        if (startByte != 0L) {
            throw IOException("Servidor ignorou Range (HTTP 200) em start=$startByte")
        }

        val body = resp.body ?: throw IOException("Body nulo (200)")
        var written = 0L

        FileOutputStream(targetFile, false).use { out ->
            body.byteStream().use { input ->
                val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    written += read
                }
            }
        }

        val total = body.contentLength().takeIf { it > 0 }
        return RangeDownloadResult(
            bytesWritten = written,
            totalBytes = total,
            completed = true
        )
    }

    private data class ContentRangeParsed(
        val start: Long,
        val end: Long,
        val totalBytes: Long? // null se "*"
    )

    /**
     * Exemplos:
     * "bytes 0-1048575/8388608"
     * "bytes 0-1048575/*"
     * "bytes */8388608" (em 416)
     */
    private fun parseContentRange(value: String?): ContentRangeParsed? {
        if (value.isNullOrBlank()) return null
        val v = value.trim()

        val parts = v.split(" ")
        if (parts.size < 2) return null
        val rangeAndTotal = parts[1]

        // caso "*/TOTAL"
        if (rangeAndTotal.startsWith("*/")) {
            val totalStr = rangeAndTotal.removePrefix("*/")
            val total = totalStr.toLongOrNull()
            return ContentRangeParsed(0L, 0L, total)
        }

        val rt = rangeAndTotal.split("/")
        if (rt.size != 2) return null

        val range = rt[0]
        val totalStr = rt[1]

        val se = range.split("-")
        if (se.size != 2) return null

        val start = se[0].toLongOrNull() ?: return null
        val end = se[1].toLongOrNull() ?: return null
        val total = totalStr.toLongOrNull() // null se "*"

        return ContentRangeParsed(start, end, total)
    }
}