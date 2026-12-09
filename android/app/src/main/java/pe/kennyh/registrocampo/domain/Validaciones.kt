package pe.kennyh.registrocampo.domain

/** Campos del formulario de registro. */
enum class Campo { NOMBRES, APELLIDOS, DOCUMENTO, TELEFONO, EMAIL, DISTRITO, OBSERVACIONES }

data class RegistroForm(
    val nombres: String = "",
    val apellidos: String = "",
    val documento: String = "",
    val telefono: String = "",
    val email: String = "",
    val distrito: String = "",
    val observaciones: String = "",
)

/**
 * Reglas de validación del formulario. Son Kotlin puro (sin dependencias de Android) para poder
 * probarlas con JUnit y coinciden con las validaciones del servidor.
 */
object Validaciones {

    private val SOLO_LETRAS = Regex("^[\\p{L} '.-]+$")
    private val DNI = Regex("^\\d{8}$")
    private val CELULAR = Regex("^9\\d{8}$")
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun validar(f: RegistroForm): Map<Campo, String> = buildMap {
        nombre(f.nombres, "nombres")?.let { put(Campo.NOMBRES, it) }
        nombre(f.apellidos, "apellidos")?.let { put(Campo.APELLIDOS, it) }

        when {
            f.documento.isBlank() -> put(Campo.DOCUMENTO, "Ingrese el DNI")
            !DNI.matches(f.documento.trim()) -> put(Campo.DOCUMENTO, "El DNI debe tener 8 dígitos")
        }
        when {
            f.telefono.isBlank() -> put(Campo.TELEFONO, "Ingrese el celular")
            !CELULAR.matches(f.telefono.trim()) -> put(Campo.TELEFONO, "Debe tener 9 dígitos y empezar con 9")
        }
        if (f.email.isNotBlank() && (f.email.trim().length > 120 || !EMAIL.matches(f.email.trim()))) {
            put(Campo.EMAIL, "Correo no válido")
        }
        when {
            f.distrito.isBlank() -> put(Campo.DISTRITO, "Ingrese el distrito")
            f.distrito.trim().length > 60 -> put(Campo.DISTRITO, "Máximo 60 caracteres")
        }
        if (f.observaciones.length > 500) put(Campo.OBSERVACIONES, "Máximo 500 caracteres")
    }

    private fun nombre(valor: String, etiqueta: String): String? {
        val v = valor.trim()
        return when {
            v.isEmpty() -> "Ingrese $etiqueta"
            v.length > 80 -> "Máximo 80 caracteres"
            !SOLO_LETRAS.matches(v) -> "Solo se permiten letras"
            else -> null
        }
    }
}
