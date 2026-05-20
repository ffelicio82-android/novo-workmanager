package br.com.nukes.novoworkmanager.di

import br.com.nukes.novoworkmanager.di.NetworkConstants.DOWNLOAD
import br.com.nukes.novoworkmanager.di.NetworkConstants.PING
import br.com.nukes.novoworkmanager.platform.download.DownloadController
import br.com.nukes.novoworkmanager.platform.download.FileDownloader
import br.com.nukes.novoworkmanager.platform.download.OkHttpRangeDownloader
import br.com.nukes.novoworkmanager.platform.network.rtt.OkHttpRttMonitor
import br.com.nukes.novoworkmanager.platform.network.rtt.RttMonitor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Module
@Configuration
@ComponentScan("br.com.nukes.novoworkmanager.platform")
class PlatformModule {
    @Single
    fun provideOkHttpRttMonitor(
        @Named(PING) okHttp: OkHttpClient,
        appDispatchers: AppDispatchers,
    ): RttMonitor {
        return OkHttpRttMonitor(okHttp, appDispatchers)
    }

    @Single
    fun provideOkHttpRangeDownloader(
        @Named(DOWNLOAD) client: OkHttpClient,
        controller: DownloadController,
        appDispatchers: AppDispatchers,
    ): FileDownloader {
        return OkHttpRangeDownloader(client, controller, appDispatchers)
    }
}

data class AppDispatchers(
    val io: CoroutineDispatcher,
    val default: CoroutineDispatcher,
)

@Module
@Configuration
class DispatchersModule {

    @Single
    @Named("io")
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Single
    @Named("default")
    fun defaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Single
    @Named("main")
    fun mainDispatcher(): CoroutineDispatcher = Dispatchers.Main

    @Single
    fun appDispatchers(): AppDispatchers = AppDispatchers(
        io = Dispatchers.IO,
        default = Dispatchers.Default
    )
}