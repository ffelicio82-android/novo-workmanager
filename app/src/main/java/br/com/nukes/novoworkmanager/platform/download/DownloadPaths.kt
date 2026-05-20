package br.com.nukes.novoworkmanager.platform.download

import android.content.Context
import org.koin.core.annotation.Single
import java.io.File

@Single
class DownloadPaths(
    private val context: Context
) {
    /**
     * Diretório “privado” do app (não precisa de permissão).
     * Bom para .part/.apk.gzip/.apk/.zip
     */
    fun baseDir(): File = File(context.filesDir, "downloads")
}