package br.com.nukes.novoworkmanager.data.repository

import android.os.SystemClock
import br.com.nukes.novoworkmanager.data.local.database.dao.AppDao
import br.com.nukes.novoworkmanager.domain.repository.DownloadOutcome
import br.com.nukes.novoworkmanager.domain.repository.DownloadRepository
import br.com.nukes.novoworkmanager.platform.download.ArtifactType
import br.com.nukes.novoworkmanager.platform.download.DownloadController
import br.com.nukes.novoworkmanager.platform.download.FileDownloader
import br.com.nukes.novoworkmanager.platform.download.FileStore
import br.com.nukes.novoworkmanager.platform.download.GzipDecompressor
import br.com.nukes.novoworkmanager.platform.download.PackageLockManager
import br.com.nukes.novoworkmanager.platform.network.health.NetworkHealthManager
import br.com.nukes.novoworkmanager.platform.network.policy.NetworkOperation
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@Single
class DownloadRepositoryImpl(
    private val appDao: AppDao,
    private val health: NetworkHealthManager,
    private val fileStore: FileStore,
    private val downloader: FileDownloader,
    private val gzip: GzipDecompressor,
    private val locks: PackageLockManager,
    private val controller: DownloadController
) : DownloadRepository {
    /*override suspend fun download(packageName: String, maxChunksThisRun: Int): DownloadOutcome {
        val app = appDao.getByPackage(packageName) ?: return DownloadOutcome.NoPendingApp

        // Regra: só começa download pesado se a policy permitir
        if (!health.canExecute(NetworkOperation.DOWNLOAD_HEAVY)) {
            return DownloadOutcome.DeferredByNetwork
        }

        val pkg = app.packageName
        val url = app.url ?: return DownloadOutcome.Failed(
            IllegalStateException("url nulo p/ $pkg")
        )

        // Para app, o artefato correto é APP_GZIP (.apk.gzip -> .apk)
        // Se você quiser reaproveitar esse repo para testes OVH (.dat), troque por ArtifactType.DAT
        val type = ArtifactType.DAT

        return locks.withLock(pkg) {
            fileStore.ensureDir()

            val part = fileStore.partFile(pkg, type)

            // ✅ Disco é a fonte de verdade
            val diskBytes = if (part.exists()) part.length() else 0L
            var downloaded = diskBytes
            var total = app.totalBytes

            // Marca como "DOWNLOADING" e salva caminho/bytes alinhados
            appDao.insert(
                app.copy(
                    status = "DOWNLOADING",
                    localPath = part.absolutePath,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    updatedAtMs = System.currentTimeMillis()
                )
            )

            var chunks = 0
            while (chunks < maxChunksThisRun) {

                // Se rede degradou, cancela call atual e “defer”
                if (health.shouldCancelDownload()) {
                    controller.cancelOngoing()
                    persistProgress(pkg, downloaded, total)
                    return@withLock DownloadOutcome.DeferredByNetwork
                }

                val chunkSize = health.recommendedChunkSizeBytes()
                val start = downloaded
                val end = start + chunkSize - 1

                // Logs essenciais para entender o chunk
                println("DL pkg=$pkg start=$start end=$end chunk=$chunkSize partSize=${part.length()}")

                val result = try {
                    downloader.downloadRange(url, start, end, part)
                } catch (e: IOException) {
                    // Se foi cancelado por rede, defer; senão falha
                    if (health.shouldCancelDownload()) {
                        controller.cancelOngoing()
                        persistProgress(pkg, downloaded, total)
                        return@withLock DownloadOutcome.DeferredByNetwork
                    }
                    return@withLock DownloadOutcome.Failed(e)
                } catch (t: Throwable) {
                    if (health.shouldCancelDownload()) {
                        controller.cancelOngoing()
                        persistProgress(pkg, downloaded, total)
                        return@withLock DownloadOutcome.DeferredByNetwork
                    }
                    return@withLock DownloadOutcome.Failed(t)
                }

                downloaded += result.bytesWritten
                if (result.totalBytes != null) total = result.totalBytes

                println("DL wrote=${result.bytesWritten} total=$total completed=${result.completed} partNow=${part.length()}")

                // Persiste após o chunk
                val refreshed = appDao.getByPackage(pkg) ?: return@withLock DownloadOutcome.Failed(
                    IllegalStateException("App sumiu: $pkg")
                )

                appDao.insert(
                    refreshed.copy(
                        downloadedBytes = downloaded,
                        totalBytes = total,
                        status = if (result.completed) "DOWNLOADED" else "DOWNLOADING",
                        updatedAtMs = System.currentTimeMillis()
                    )
                )

                if (result.completed) {
                    // ✅ Finaliza .part -> .apk.gzip
                    fileStore.finalizePartToDownloaded(pkg, type)

                    // ✅ Só descompacta se for APP_GZIP
                    if (type == ArtifactType.APP_GZIP) {
                        val gzipFile = fileStore.downloadedFile(pkg, type) // pkg.apk.gzip
                        val apkFile = fileStore.finalFile(pkg, type)       // pkg.apk
                        gzip.decompressGzipToFile(gzipFile, apkFile)
                        gzipFile.delete()
                    }

                    // Atualiza localPath para o arquivo final (opcional, mas ajuda)
                    val finalPath = fileStore.finalFile(pkg, type).absolutePath
                    val done = appDao.getByPackage(pkg)
                    if (done != null) {
                        appDao.insert(
                            done.copy(
                                localPath = finalPath,
                                status = "DOWNLOADED",
                                updatedAtMs = System.currentTimeMillis()
                            )
                        )
                    }

                    return@withLock DownloadOutcome.Completed
                }

                chunks++
            }

            // Não terminou nesta execução → defer (por chunk limit)
            // (Você pode criar outro outcome depois, mas por ora reutilizamos o mesmo)
            persistProgress(pkg, downloaded, total)
            DownloadOutcome.DeferredByNetwork
        }
    }*/

    @OptIn(FlowPreview::class)
    override suspend fun download(packageName: String, maxChunksThisRun: Int): DownloadOutcome {
        val app = appDao.getByPackage(packageName) ?: return DownloadOutcome.NoPendingApp

        if (!health.canExecute(NetworkOperation.DOWNLOAD_HEAVY)) {
            return DownloadOutcome.DeferredByNetwork
        }

        val pkg = app.packageName
        val url = app.url ?: return DownloadOutcome.Failed(IllegalStateException("url nulo p/ $pkg"))

        val type = ArtifactType.APP_GZIP
        return locks.withLock(pkg) {
            fileStore.ensureDir()

            val part = fileStore.partFile(pkg, type)

            // ✅ disco é a verdade
            var downloaded = if (part.exists()) part.length() else 0L
            var total = app.totalBytes

            appDao.insert(app.copy(
                status = "DOWNLOADING",
                localPath = part.absolutePath,
                downloadedBytes = downloaded,
                totalBytes = total,
                updatedAtMs = System.currentTimeMillis()
            ))

            // ✅ Baixa vários chunks na mesma execução, mas com limite de tempo
            val deadlineMs = SystemClock.elapsedRealtime() + 25_000L // 25s por execução (ajuste)

            return@withLock coroutineScope {
                // watcher reativo: se degradar, cancela a Call do OkHttp
                val monitorJob = launch {
                    health.health
                        .sample(800) // evita spam; 800ms é um bom começo
                        .collect {
                            if (health.shouldCancelDownload()) {
                                controller.cancelOngoing()
                            }
                        }
                }

                try {
                    var chunks = 0

                    while (chunks < maxChunksThisRun && SystemClock.elapsedRealtime() < deadlineMs) {

                        // check rápido antes do chunk
                        if (health.shouldCancelDownload()) {
                            controller.cancelOngoing()
                            persistProgress(pkg, downloaded, total)
                            return@coroutineScope DownloadOutcome.DeferredByNetwork
                        }

                        val chunkSize = health.recommendedChunkSizeBytes()
                        val start = downloaded
                        val end = start + chunkSize - 1

                        val result = downloader.downloadRange(url, start, end, part)

                        downloaded += result.bytesWritten
                        if (result.totalBytes != null) total = result.totalBytes

                        val refreshed = appDao.getByPackage(pkg)
                            ?: return@coroutineScope DownloadOutcome.Failed(IllegalStateException("App sumiu: $pkg"))

                        appDao.insert(refreshed.copy(
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            status = if (result.completed) "DOWNLOADED" else "DOWNLOADING",
                            updatedAtMs = System.currentTimeMillis()
                        ))

                        if (result.completed) {
                            fileStore.finalizePartToDownloaded(pkg, type)

                            // ✅ Só descompacta se for APP_GZIP
                            if (type == ArtifactType.APP_GZIP) {
                                val gzipFile = fileStore.downloadedFile(pkg, type) // pkg.apk.gzip
                                val apkFile = fileStore.finalFile(pkg, type)       // pkg.apk
                                gzip.decompressGzipToFile(gzipFile, apkFile)
                                gzipFile.delete()
                            }

                            // Atualiza localPath para o arquivo final (opcional, mas ajuda)
                            val finalPath = fileStore.finalFile(pkg, type).absolutePath
                            val done = appDao.getByPackage(pkg)
                            if (done != null) {
                                appDao.insert(
                                    done.copy(
                                        localPath = finalPath,
                                        status = "DOWNLOADED",
                                        updatedAtMs = System.currentTimeMillis()
                                    )
                                )
                            }

                            return@coroutineScope DownloadOutcome.Completed
                        }

                        chunks++
                    }

                    // não terminou, mas também não travou o worker
                    persistProgress(pkg, downloaded, total)
                    DownloadOutcome.DeferredByNetwork // (melhor: criar DeferredByBudget depois)
                } catch (e: CancellationException) {
                    // cancelado pelo monitorJob ou pelo Worker
                    persistProgress(pkg, downloaded, total)
                    DownloadOutcome.DeferredByNetwork
                } catch (t: Throwable) {
                    if (health.shouldCancelDownload()) {
                        persistProgress(pkg, downloaded, total)
                        DownloadOutcome.DeferredByNetwork
                    } else {
                        DownloadOutcome.Failed(t)
                    }
                } finally {
                    monitorJob.cancel()
                }
            }
        }
    }

    private suspend fun persistProgress(pkg: String, downloaded: Long, total: Long?) {
        val current = appDao.getByPackage(pkg) ?: return
        appDao.insert(
            current.copy(
                downloadedBytes = downloaded,
                totalBytes = total,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }
}