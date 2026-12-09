package pe.kennyh.registrocampo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.kennyh.registrocampo.domain.Campo
import pe.kennyh.registrocampo.domain.RegistroForm
import pe.kennyh.registrocampo.domain.Validaciones

class ValidacionesTest {

    private val valido = RegistroForm(
        nombres = "María José",
        apellidos = "Ñahui Pérez",
        documento = "45678912",
        telefono = "987654321",
        email = "maria@example.com",
        distrito = "Ventanilla",
    )

    @Test
    fun formularioValidoNoTieneErrores() {
        assertTrue(Validaciones.validar(valido).isEmpty())
    }

    @Test
    fun correoEsOpcional() {
        assertTrue(Validaciones.validar(valido.copy(email = "")).isEmpty())
    }

    @Test
    fun formularioVacioMarcaLosObligatorios() {
        val errores = Validaciones.validar(RegistroForm())
        assertEquals(
            setOf(Campo.NOMBRES, Campo.APELLIDOS, Campo.DOCUMENTO, Campo.TELEFONO, Campo.DISTRITO),
            errores.keys,
        )
    }

    @Test
    fun validaFormatoDeDniCelularYCorreo() {
        val errores = Validaciones.validar(
            valido.copy(documento = "1234567", telefono = "812345678", email = "maria@correo")
        )
        assertEquals(setOf(Campo.DOCUMENTO, Campo.TELEFONO, Campo.EMAIL), errores.keys)
    }

    @Test
    fun nombresNoAceptanNumeros() {
        val errores = Validaciones.validar(valido.copy(nombres = "Mar1a"))
        assertEquals("Solo se permiten letras", errores[Campo.NOMBRES])
    }
}
