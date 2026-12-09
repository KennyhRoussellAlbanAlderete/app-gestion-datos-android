package pe.kennyh.registrocampo.ui

import pe.kennyh.registrocampo.data.SesionExpiradaException
import retrofit2.HttpException
import java.io.IOException

/** Traduce excepciones técnicas a mensajes comprensibles para el usuario. */
fun mensajeDeError(e: Throwable, login: Boolean = false): String = when (e) {
    is SesionExpiradaException -> e.message!!
    is HttpException -> when {
        e.code() == 401 && login -> "Usuario o contraseña incorrectos"
        e.code() == 401 -> "La sesión expiró. Vuelva a ingresar."
        e.code() == 400 -> "El servidor rechazó los datos enviados"
        e.code() >= 500 -> "El servidor no está disponible. Intente más tarde."
        else -> "Error del servidor (${e.code()})"
    }
    is IOException -> "Sin conexión con el servidor. Sus datos quedan guardados en el dispositivo."
    else -> "Ocurrió un error inesperado"
}
