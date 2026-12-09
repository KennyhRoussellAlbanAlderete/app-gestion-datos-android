package pe.kennyh.registrocampo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pe.kennyh.registrocampo.Contenedor
import pe.kennyh.registrocampo.RegistroCampoApp
import pe.kennyh.registrocampo.ui.form.RegistroFormScreen
import pe.kennyh.registrocampo.ui.lista.RegistrosScreen
import pe.kennyh.registrocampo.ui.login.LoginScreen
import pe.kennyh.registrocampo.ui.theme.RegistroCampoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val contenedor = (application as RegistroCampoApp).contenedor
        setContent {
            RegistroCampoTheme {
                Navegacion(contenedor, inicio = if (contenedor.sesion.token() != null) LISTA else LOGIN)
            }
        }
    }
}

private const val LOGIN = "login"
private const val LISTA = "registros"
private const val FORM = "registro?id={id}"

@Composable
private fun Navegacion(contenedor: Contenedor, inicio: String) {
    val nav = rememberNavController()
    val irALogin = {
        nav.navigate(LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
    }
    NavHost(navController = nav, startDestination = inicio) {
        composable(LOGIN) {
            LoginScreen(contenedor, onIngreso = { nav.navigate(LISTA) { popUpTo(LOGIN) { inclusive = true } } })
        }
        composable(LISTA) {
            RegistrosScreen(
                contenedor,
                onNuevo = { nav.navigate("registro") },
                onEditar = { id -> nav.navigate("registro?id=$id") },
                onSesionCerrada = irALogin,
            )
        }
        composable(FORM, arguments = listOf(navArgument("id") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        })) { entry ->
            RegistroFormScreen(
                contenedor,
                id = entry.arguments?.getString("id"),
                onVolver = { nav.popBackStack() },
            )
        }
    }
}
