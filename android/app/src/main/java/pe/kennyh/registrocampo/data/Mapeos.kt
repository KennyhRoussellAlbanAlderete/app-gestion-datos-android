package pe.kennyh.registrocampo.data

import pe.kennyh.registrocampo.data.local.EstadoSync
import pe.kennyh.registrocampo.data.local.RegistroEntity
import pe.kennyh.registrocampo.data.remote.RegistroDto

fun RegistroEntity.aDto() = RegistroDto(
    id = id, nombres = nombres, apellidos = apellidos, documento = documento, telefono = telefono,
    email = email, distrito = distrito, observaciones = observaciones,
    creadoEn = creadoEn, actualizadoEn = actualizadoEn,
)

fun RegistroDto.aEntidadSincronizada() = RegistroEntity(
    id = id, nombres = nombres, apellidos = apellidos, documento = documento, telefono = telefono,
    email = email, distrito = distrito, observaciones = observaciones,
    creadoEn = creadoEn, actualizadoEn = actualizadoEn, estadoSync = EstadoSync.SINCRONIZADO,
)

/**
 * Decide si un cambio descargado del servidor debe reemplazar la copia local.
 * Una edición local pendiente más reciente se conserva: se enviará y el servidor resolverá
 * el conflicto con la regla "gana la última escritura".
 */
fun debeAplicarRemoto(local: RegistroEntity?, remoto: RegistroDto): Boolean = when {
    local == null -> true
    local.estadoSync != EstadoSync.PENDIENTE -> true
    else -> remoto.actualizadoEn >= local.actualizadoEn
}
