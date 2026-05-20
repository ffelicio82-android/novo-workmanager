package br.com.nukes.novoworkmanager.platform.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Single
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

@Single
class GzipDecompressor {
    suspend fun decompressGzipToFile(gzipFile: File, outputFile: File) = withContext(Dispatchers.IO) {
        require(gzipFile.exists()) { "Arquivo gzip não existe: ${gzipFile.absolutePath}" }

        if (outputFile.exists()) outputFile.delete()

        FileInputStream(gzipFile).use { fis ->
            GZIPInputStream(fis).use { gis ->
                FileOutputStream(outputFile, false).use { fos ->
                    val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = gis.read(buf)
                        if (read <= 0) break
                        fos.write(buf, 0, read)
                    }
                    fos.flush()
                }
            }
        }
    }
}