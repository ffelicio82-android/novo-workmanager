package br.com.nukes.novoworkmanager.data.local.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "apps")
data class AppEntity(
    @PrimaryKey
    @ColumnInfo(name = "package_name")
    val packageName: String,

    @ColumnInfo(name = "action")
    val action: String,

    @ColumnInfo(name = "url", defaultValue = "NULL")
    val url: String?,

    @ColumnInfo(name = "retry_count", defaultValue = "0")
    val retryCount: Int,

    @ColumnInfo(name = "status", defaultValue = "PENDING")
    val status: String, // PENDING | DOWNLOADING | DOWNLOADED | FAILED_DOWNLOAD | INSTALLING | INSTALLED | FAILED_INSTALL | UNINSTALLING | UNINSTALLED | FAILED_UNINSTALL

    @ColumnInfo(name = "downloaded_bytes", defaultValue = "0")
    val downloadedBytes: Long,

    @ColumnInfo(name = "total_bytes", defaultValue = "NULL")
    val totalBytes: Long?,

    @ColumnInfo(name = "local_path", defaultValue = "NULL")
    val localPath: String?,

    @ColumnInfo(name = "updated_at_ms", defaultValue = "0")
    val updatedAtMs: Long
)