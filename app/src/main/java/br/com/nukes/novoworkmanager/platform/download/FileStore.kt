package br.com.nukes.novoworkmanager.platform.download

import org.koin.core.annotation.Single
import java.io.File

@Single
class FileStore(paths: DownloadPaths) {
    private val baseDir: File = paths.baseDir()

    fun ensureDir() { if (!baseDir.exists()) baseDir.mkdirs() }

    fun partFile(id: String, type: ArtifactType): File =
        File(baseDir, "$id${type.downloadExt}.part")

    fun downloadedFile(id: String, type: ArtifactType): File =
        File(baseDir, "$id${type.downloadExt}")

    fun finalFile(id: String, type: ArtifactType): File {
        val ext = type.finalExt ?: type.downloadExt
        return File(baseDir, "$id$ext")
    }

    fun finalizePartToDownloaded(id: String, type: ArtifactType) {
        val part = partFile(id, type)
        val downloaded = downloadedFile(id, type)
        if (downloaded.exists()) downloaded.delete()
        if (!part.renameTo(downloaded)) {
            part.copyTo(downloaded, overwrite = true)
            part.delete()
        }
    }
}