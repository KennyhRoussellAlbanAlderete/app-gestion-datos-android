package pe.kennyh.registrocampo.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.kennyh.registrocampo.Contenedor
import pe.kennyh.registrocampo.data.RegistroRepository
import pe.kennyh.registrocampo.sync.SyncScheduler
import pe.kennyh.registrocampo.ui.mensajeDeError

data class LoginEstado(
    val usuario: String = "",
    val clave: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val ingresado: Boolean = false,
)

class LoginViewModel(private val repo: RegistroRepository, private val sync: SyncScheduler) : ViewModel() {

    private val _estado = MutableStateFlow(LoginEstado())
    val estado = _estado.asStateFlow()

    fun usuario(v: String) = _estado.update { it.copy(usuario = v, error = null) }
    fun clave(v: String) = _estado.update { it.copy(clave = v, error = null) }

    fun ingresar() {
        val e = _estado.value
        if (e.usuario.isBlank() || e.clave.isBlank()) {
            _estado.update { it.copy(error = "Ingrese usuario y contraseña") }
            return
        }
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                repo.login(e.usuario, e.clave)
                sync.programarPeriodica()
                sync.sincronizarPronto()
                _estado.update { it.copy(cargando = false, ingresado = true) }
            } catch (ex: Exception) {
                _estado.update { it.copy(cargando = false, error = mensajeDeError(ex, login = true)) }
            }
        }
    }
}

@Composable
fun LoginScreen(contenedor: Contenedor, onIngreso: () -> Unit) {
    val vm: LoginViewModel = viewModel(factory = viewModelFactory {
        initializer { LoginViewModel(contenedor.repositorio, contenedor.sync) }
    })
    val estado by vm.estado.collectAsStateWithLifecycle()
    var verClave by remember { mutableStateOf(false) }

    LaunchedEffect(estado.ingresado) { if (estado.ingresado) onIngreso() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
            .systemBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Card(Modifier.padding(24.dp).widthIn(max = 420.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.AssignmentTurnedIn, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp),
                )
                Text("Registro de Campo", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Captura de datos sin conexión", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(
                    value = estado.usuario, onValueChange = vm::usuario, label = { Text("Usuario") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = estado.clave, onValueChange = vm::clave, label = { Text("Contraseña") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { vm.ingresar() }),
                    trailingIcon = {
                        IconButton(onClick = { verClave = !verClave }) {
                            Icon(
                                if (verClave) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (verClave) "Ocultar contraseña" else "Mostrar contraseña",
                            )
                        }
                    },
                )
                estado.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(20.dp))
                Button(onClick = vm::ingresar, enabled = !estado.cargando, modifier = Modifier.fillMaxWidth()) {
                    if (estado.cargando) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Ingresar")
                    }
                }
            }
        }
    }
}
