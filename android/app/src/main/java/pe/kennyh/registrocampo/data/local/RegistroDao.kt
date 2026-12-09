package pe.kennyh.registrocampo.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RegistroDao {

    @Query(
        """
        SELECT * FROM registro
        WHERE :q = ''
           OR nombres LIKE '%' || :q || '%'
           OR apellidos LIKE '%' || :q || '%'
           OR documento LIKE :q || '%'
        ORDER BY actualizadoEn DESC
        """
    )
    fun observar(q: String): Flow<List<RegistroEntity>>

    @Query("SELECT COUNT(*) FROM registro WHERE estadoSync = 'PENDIENTE'")
    fun observarPendientes(): Flow<Int>

    @Query("SELECT COUNT(*) FROM registro WHERE estadoSync = 'PENDIENTE'")
    suspend fun contarPendientes(): Int

    @Query("SELECT * FROM registro WHERE estadoSync = 'PENDIENTE' ORDER BY actualizadoEn LIMIT :limite")
    suspend fun pendientes(limite: Int): List<RegistroEntity>

    @Query("SELECT * FROM registro WHERE id = :id")
    suspend fun obtener(id: String): RegistroEntity?

    @Upsert
    suspend fun guardar(registro: RegistroEntity)

    /**
     * Marca como sincronizado solo si no se editó mientras se enviaba al servidor
     * (si cambió [actualizadoEn], el registro sigue pendiente y se enviará en el próximo ciclo).
     */
    @Query(
        "UPDATE registro SET estadoSync = 'SINCRONIZADO', mensajeError = NULL " +
            "WHERE id = :id AND actualizadoEn = :actualizadoEn"
    )
    suspend fun marcarSincronizado(id: String, actualizadoEn: Long)

    @Query("UPDATE registro SET estadoSync = 'ERROR', mensajeError = :mensaje WHERE id = :id")
    suspend fun marcarError(id: String, mensaje: String)

    @Query("DELETE FROM registro")
    suspend fun borrarTodo()
}
