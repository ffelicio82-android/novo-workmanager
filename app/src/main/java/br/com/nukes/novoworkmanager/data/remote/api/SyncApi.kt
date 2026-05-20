package br.com.nukes.novoworkmanager.data.remote.api

import br.com.nukes.novoworkmanager.data.remote.dto.SyncResponseDTO
import retrofit2.http.GET
import retrofit2.http.POST

interface SyncApi {
    @GET("v1/sync")
    suspend fun sendData(): List<SyncResponseDTO>

    @POST("v1/sync/notify")
    suspend fun sendNotification()
}