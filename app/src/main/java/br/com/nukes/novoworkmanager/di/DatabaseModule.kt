package br.com.nukes.novoworkmanager.di

import android.content.Context
import androidx.room.Room
import br.com.nukes.novoworkmanager.data.local.database.AppDatabase
import br.com.nukes.novoworkmanager.data.local.database.dao.AppDao
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
@ComponentScan("br.com.nukes.novoworkmanager.data.local.database")
@Configuration
class DatabaseModule {
    @Single
    fun provideDatabase(context: Context) : AppDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "mdm_database"
        )
        .build()
    }

    @Single
    fun provideAppDao(database: AppDatabase): AppDao {
        return database.appDao()
    }
}