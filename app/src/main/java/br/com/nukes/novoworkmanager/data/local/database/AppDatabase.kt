package br.com.nukes.novoworkmanager.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import br.com.nukes.novoworkmanager.data.local.database.dao.AppDao
import br.com.nukes.novoworkmanager.data.local.database.entity.AppEntity

@Database(entities = [AppEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase: RoomDatabase() {
    abstract fun appDao(): AppDao
}