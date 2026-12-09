package pe.kennyh.registrocampo.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EstadoSync { PENDIENTE, SINCRONIZADO, ERROR }

@Entity(tableName = "registro", indices = [Index("estadoSync"), Index("actualizadoEn")])
data class RegistroEntity(
    /** UUID generado en el dispositivo: permite crear registros sin conexión. */
    @PrimaryKey val id: String,
    val nombres: String,
    val apellidos: String,
    val documento: String,
    val telefono: String,
    val email: String?,
    val distrito: String,
    val observaciones: String?,
    val creadoEn: Long,
    val actualizadoEn: Long,
    val estadoSync: EstadoSync,
    val mensajeError: String? = null,
)
