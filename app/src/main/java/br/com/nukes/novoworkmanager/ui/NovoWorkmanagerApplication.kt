package br.com.nukes.novoworkmanager.ui

import android.app.Application
import android.util.Log
import br.com.nukes.novoworkmanager.sync.worker.SyncWorker
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.annotation.KoinApplication
import org.koin.plugin.module.dsl.startKoin

@KoinApplication
class NovoWorkmanagerApplication: Application() {
    override fun onCreate() {
        super.onCreate()

        startKoin<NovoWorkmanagerApplication> {
            androidContext(this@NovoWorkmanagerApplication)
            workManagerFactory()
        }

        Log.d("NovoWorkmanagerApplication", "onCreate")

        SyncWorker.start(this)
    }
}