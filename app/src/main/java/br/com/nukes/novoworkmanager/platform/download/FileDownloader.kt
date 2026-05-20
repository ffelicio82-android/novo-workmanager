package br.com.nukes.novoworkmanager.platform.download

import java.io.File

data class RangeDownloadResult(
    val bytesWritten: Long,
    val totalBytes: Long?,  // null se desconhecido
    val completed: Boolean
)

fun interface FileDownloader {
    suspend fun downloadRange(
        url: String,
        startByte: Long,
        endByteInclusive: Long,
        targetFile: File
    ): RangeDownloadResult
}