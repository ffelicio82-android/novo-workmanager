package br.com.nukes.novoworkmanager.di

import br.com.nukes.novoworkmanager.data.remote.api.SyncApi
import br.com.nukes.novoworkmanager.di.NetworkConstants.BASE_URL
import br.com.nukes.novoworkmanager.di.NetworkConstants.DOWNLOAD
import br.com.nukes.novoworkmanager.di.NetworkConstants.PING
import br.com.nukes.novoworkmanager.di.NetworkConstants.SYNC_OKHTTP_CLIENT
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkConstants {
    const val SYNC_OKHTTP_CLIENT = "SyncOkHttpClient"
    const val BASE_URL = "https://68842230745306380a379f4b.mockapi.io/api/"
    const val DOWNLOAD = "download"
    const val PING = "ping"
}

@Module
@Configuration
class NetworkModule {
    @Single
    @Named(SYNC_OKHTTP_CLIENT)
    fun provideSyncOkHttpClient(): OkHttpClient {
        return OkHttpClient
            .Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .build()
    }

    @Single
    @Named(DOWNLOAD)
    fun provideDownloadOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(35, TimeUnit.SECONDS)
            .build()
    }

    @Single
    @Named(PING)
    fun providePingOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .writeTimeout(3, TimeUnit.SECONDS)
            .callTimeout(4, TimeUnit.SECONDS)
            .build()
    }
}

@Module
@Configuration
class RetrofitModule {
    @Single
    fun provideRetrofit(
        @Named(SYNC_OKHTTP_CLIENT) okHttp: OkHttpClient
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}

@Module
@Configuration
class ApiModule {
    @Single
    fun provideSyncApi(retrofit: Retrofit): SyncApi = retrofit.create(SyncApi::class.java)
}