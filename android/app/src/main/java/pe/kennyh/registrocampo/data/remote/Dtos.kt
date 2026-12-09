package pe.kennyh.registrocampo.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class LoginResponse(
    val token: String,
    val username: String,
    val nombreCompleto: String,
    val expiraEnSegundos: Long,
)

@Serializable
data class RegistroDto(
    val id: String,
    val nombres: String,
    val apellidos: String,
    val documento: String,
    val telefono: String,
    val email: String? = null,
    val distrito: String,
    val observaciones: String? = null,
    val creadoEn: Long,
    val actualizadoEn: Long,
)

@Serializable
data class SyncRequest(val registros: List<RegistroDto>)

@Serializable
enum class ResultadoSync { ACEPTADO, CONFLICTO, RECHAZADO }

@Serializable
data class ItemResultado(
    val id: String,
    val resultado: ResultadoSync,
    val versionServidor: RegistroDto? = null,
)

@Serializable
data class SyncResponse(val resultados: List<ItemResultado>, val servidorEn: Long)

@Serializable
data class CambiosResponse(val registros: List<RegistroDto>, val servidorEn: Long, val hayMas: Boolean)
