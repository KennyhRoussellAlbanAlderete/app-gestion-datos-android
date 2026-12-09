package pe.kennyh.registrocampo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.kennyh.registrocampo.data.debeAplicarRemoto
import pe.kennyh.registrocampo.data.local.EstadoSync
import pe.kennyh.registrocampo.data.local.RegistroEntity
import pe.kennyh.registrocampo.data.remote.RegistroDto

class FusionSyncTest {

    private fun local(estado: EstadoSync, actualizadoEn: Long) = RegistroEntity(
        id = "a", nombres = "Ana", apellidos = "Quispe", documento = "12345678", telefono = "987654321",
        email = null, distrito = "Callao", observaciones = null, creadoEn = 1, actualizadoEn = actualizadoEn,
        estadoSync = estado,
    )

    private fun remoto(actualizadoEn: Long) = RegistroDto(
        id = "a", nombres = "Ana", apellidos = "Quispe", documento = "12345678", telefono = "987654321",
        distrito = "Callao", creadoEn = 1, actualizadoEn = actualizadoEn,
    )

    @Test
    fun registroNuevoDelServidorSeAgrega() {
        assertTrue(debeAplicarRemoto(null, remoto(10)))
    }

    @Test
    fun registroYaSincronizadoSeActualiza() {
        assertTrue(debeAplicarRemoto(local(EstadoSync.SINCRONIZADO, 50), remoto(10)))
    }

    @Test
    fun edicionLocalPendienteMasRecienteSeConserva() {
        assertFalse(debeAplicarRemoto(local(EstadoSync.PENDIENTE, 50), remoto(10)))
    }

    @Test
    fun edicionRemotaMasRecienteGana() {
        assertTrue(debeAplicarRemoto(local(EstadoSync.PENDIENTE, 50), remoto(60)))
    }
}
