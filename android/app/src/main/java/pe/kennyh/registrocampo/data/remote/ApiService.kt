package pe.kennyh.registrocampo.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("registros/sync")
    suspend fun subir(@Body body: SyncRequest): SyncResponse

    @GET("registros/cambios")
    suspend fun cambios(@Query("desde") desde: Long): CambiosResponse
}
