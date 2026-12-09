package pe.kennyh.registrocampo

import android.app.Application
import android.content.Context
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import pe.kennyh.registrocampo.data.Conectividad
import pe.kennyh.registrocampo.data.RegistroRepository
import pe.kennyh.registrocampo.data.local.AppDatabase
import pe.kennyh.registrocampo.data.remote.ApiService
import pe.kennyh.registrocampo.security.SesionStore
import pe.kennyh.registrocampo.sync.SyncScheduler
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class RegistroCampoApp : Application() {

    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
        if (contenedor.sesion.token() != null) {
            contenedor.sync.programarPeriodica()
        }
    }
}

/** Inyección de dependencias manual: suficiente para el tamaño de la app y sin magia. */
class Contenedor(context: Context) {

    val sesion = SesionStore(context)
    val sync = SyncScheduler(context)
    val conectividad = Conectividad(context)

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val token = sesion.token()
            val request = if (token != null) {
                chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                chain.request()
            }
            chain.proceed(request)
        }
        .apply {
            if (BuildConfig.DEBUG) {
                // Solo cabeceras básicas: nunca se registran cuerpos con datos personales.
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
        }
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    private val api: ApiService = Retrofit.Builder()
        .baseUrl(BuildConfig.API_URL)
        .client(http)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ApiService::class.java)

    val repositorio = RegistroRepository(AppDatabase.crear(context), api, sesion)
}
