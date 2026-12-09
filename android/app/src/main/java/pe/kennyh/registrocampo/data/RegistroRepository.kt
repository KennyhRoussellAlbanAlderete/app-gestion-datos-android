package pe.kennyh.registrocampo.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import pe.kennyh.registrocampo.data.local.AppDatabase
import pe.kennyh.registrocampo.data.local.EstadoSync
import pe.kennyh.registrocampo.data.local.RegistroEntity
import pe.kennyh.registrocampo.data.remote.ApiService
import pe.kennyh.registrocampo.data.remote.LoginRequest
import pe.kennyh.registrocampo.data.remote.ResultadoSync
import pe.kennyh.registrocampo.data.remote.SyncRequest
import pe.kennyh.registrocampo.domain.RegistroForm
import pe.kennyh.registrocampo.security.Sesion
import pe.kennyh.registrocampo.security.SesionStore
import retrofit2.HttpException
import java.util.UUID

class SesionExpiradaException : Exception("La sesión expiró. Vuelva a ingresar.")

data class ResultadoSincronizacion(val enviados: Int, val conflictos: Int, val rechazados: Int, val recibidos: Int)

/**
 * Fuente única de datos (offline-first): la UI siempre lee de Room y la red solo se usa
 * para sincronizar en segundo plano.
 */
class RegistroRepository(
    private val db: AppDatabase,
    private val api: ApiService,
    private val sesion: SesionStore,
    private val reloj: () -> Long = System::currentTimeMillis,
) {
    private val dao = db.registroDao()

    fun observar(busqueda: String): Flow<List<RegistroEntity>> = dao.observar(busqueda.trim())

    fun observarPendientes(): Flow<Int> = dao.observarPendientes()

    suspend fun obtener(id: String): RegistroEntity? = dao.obtener(id)

    suspend fun contarPendientes(): Int = dao.contarPendientes()

    suspend fun login(username: String, password: String) {
        val r = api.login(LoginRequest(username.trim(), password))
        val anterior = sesion.ultimoUsuario()
        if (anterior != null && anterior != r.username) {
            // Otro usuario en el mismo dispositivo: no debe ver los datos del anterior.
            dao.borrarTodo()
            sesion.ultimaSincronizacion = 0
        }
        sesion.guardar(Sesion(r.token, r.username, r.nombreCompleto, reloj() + r.expiraEnSegundos * 1000))
    }

    suspend fun cerrarSesion() {
        dao.borrarTodo()
        sesion.cerrar()
    }

    /** Guarda en el dispositivo y deja el registro pendiente de sincronizar. Devuelve su id. */
    suspend fun guardar(id: String?, form: RegistroForm): String {
        val ahora = reloj()
        val existente = id?.let { dao.obtener(it) }
        val entidad = RegistroEntity(
            id = existente?.id ?: UUID.randomUUID().toString(),
            nombres = form.nombres.trim(),
            apellidos = form.apellidos.trim(),
            documento = form.documento.trim(),
            telefono = form.telefono.trim(),
            email = form.email.trim().ifEmpty { null },
            distrito = form.distrito.trim(),
            observaciones = form.observaciones.trim().ifEmpty { null },
            creadoEn = existente?.creadoEn ?: ahora,
            actualizadoEn = ahora,
            estadoSync = EstadoSync.PENDIENTE,
        )
        dao.guardar(entidad)
        return entidad.id
    }

    /** Sube los pendientes por lotes y luego descarga los cambios del servidor. */
    suspend fun sincronizar(): ResultadoSincronizacion {
        if (sesion.token() == null) throw SesionExpiradaException()
        try {
            var enviados = 0
            var conflictos = 0
            var rechazados = 0
            for (intento in 1..MAX_LOTES) {
                val lote = dao.pendientes(TAMANO_LOTE)
                if (lote.isEmpty()) break
                val respuesta = api.subir(SyncRequest(lote.map { it.aDto() }))
                val enviadosPorId = lote.associateBy { it.id }
                db.withTransaction {
                    for (r in respuesta.resultados) {
                        when (r.resultado) {
                            ResultadoSync.ACEPTADO -> {
                                enviados++
                                dao.marcarSincronizado(r.id, enviadosPorId.getValue(r.id).actualizadoEn)
                            }
                            ResultadoSync.CONFLICTO -> {
                                conflictos++
                                r.versionServidor?.let { dao.guardar(it.aEntidadSincronizada()) }
                            }
                            ResultadoSync.RECHAZADO -> {
                                rechazados++
                                dao.marcarError(r.id, "El servidor rechazó el registro")
                            }
                        }
                    }
                }
            }

            var recibidos = 0
            // Se retrocede un margen para no perder cambios confirmados en paralelo; repetir es inocuo.
            var desde = (sesion.ultimaSincronizacion - MARGEN_MS).coerceAtLeast(0)
            do {
                val cambios = api.cambios(desde)
                db.withTransaction {
                    for (remoto in cambios.registros) {
                        if (debeAplicarRemoto(dao.obtener(remoto.id), remoto)) {
                            dao.guardar(remoto.aEntidadSincronizada())
                            recibidos++
                        }
                    }
                }
                desde = cambios.servidorEn
            } while (cambios.hayMas)
            sesion.ultimaSincronizacion = desde

            return ResultadoSincronizacion(enviados, conflictos, rechazados, recibidos)
        } catch (e: HttpException) {
            if (e.code() == 401) {
                sesion.cerrar()
                throw SesionExpiradaException()
            }
            throw e
        }
    }

    private companion object {
        const val TAMANO_LOTE = 100
        const val MAX_LOTES = 20
        const val MARGEN_MS = 5_000L
    }
}
