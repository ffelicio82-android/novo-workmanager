package br.com.nukes.novoworkmanager.data.local.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import br.com.nukes.novoworkmanager.data.local.database.entity.AppEntity

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(apps: List<AppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(app: AppEntity)

    @Query("""
        SELECT * FROM apps
        WHERE package_name NOT LIKE '%build%'
        ORDER BY `action` ASC, package_name ASC
        LIMIT 1
    """)
    suspend fun getCurrentApp(): AppEntity?

    @Query("""
        SELECT * FROM apps
        WHERE package_name NOT LIKE '%build%'
        AND `action` = 'I'
        ORDER BY package_name ASC
        LIMIT 1
    """)
    suspend fun getCurrentAppToDownload(): AppEntity?

    @Query("SELECT * FROM apps WHERE package_name = :packageName")
    suspend fun getByPackage(packageName: String): AppEntity?

    @Query("SELECT * FROM apps WHERE package_name LIKE '%build%' LIMIT 1")
    suspend fun getBuild(): AppEntity?

    @Delete
    suspend fun delete(appEntity: AppEntity)
}