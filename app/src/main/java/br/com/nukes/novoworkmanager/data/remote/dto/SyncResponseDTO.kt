package br.com.nukes.novoworkmanager.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SyncResponseDTO(
    @SerializedName("configurations")
    val configurations: ConfigurationsDTO,

    @SerializedName("apps")
    val apps: List<AppDTO>?,
)

data class ConfigurationsDTO(
    @SerializedName("retry_attempts")
    val retryAttempts: Int,

    @SerializedName("interval_attempts")
    val intervalAttempts: Long,

    @SerializedName("sync_frequency")
    val syncFrequency: Long
)

data class AppDTO(
    @SerializedName("package_name")
    val packageName: String,

    @SerializedName("action")
    val action: String,

    @SerializedName("url")
    val url: String? = null,
)
