package pe.kennyh.registrocampo.ui.form

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
import pe.kennyh.registrocampo.domain.Campo
import pe.kennyh.registrocampo.domain.RegistroForm
import pe.kennyh.registrocampo.domain.Validaciones
import pe.kennyh.registrocampo.sync.SyncScheduler

data class FormEstado(
    val form: RegistroForm = RegistroForm(),
    val errores: Map<Campo, String> = emptyMap(),
    val cargando: Boolean = false,
    val guardado: Boolean = false,
)

class RegistroFormViewModel(
    private val id: String?,
    private val repo: RegistroRepository,
    private val sync: SyncScheduler,
) : ViewModel() {

    private val _estado = MutableStateFlow(FormEstado(cargando = id != null))
    val estado = _estado.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val r = repo.obtener(id)
                _estado.update {
                    it.copy(
                        cargando = false,
                        form = if (r == null) it.form else RegistroForm(
                            r.nombres, r.apellidos, r.documento, r.telefono, r.email.orEmpty(), r.distrito,
                            r.observaciones.orEmpty(),
                        ),
                    )
                }
            }
        }
    }

    fun cambiar(campo: Campo, valor: String) = _estado.update {
        val f = it.form
        val nuevo = when (campo) {
            Campo.NOMBRES -> f.copy(nombres = valor)
            Campo.APELLIDOS -> f.copy(apellidos = valor)
            Campo.DOCUMENTO -> f.copy(documento = valor.filter(Char::isDigit).take(8))
            Campo.TELEFONO -> f.copy(telefono = valor.filter(Char::isDigit).take(9))
            Campo.EMAIL -> f.copy(email = valor)
            Campo.DISTRITO -> f.copy(distrito = valor)
            Campo.OBSERVACIONES -> f.copy(observaciones = valor.take(500))
        }
        it.copy(form = nuevo, errores = it.errores - campo)
    }

    fun guardar() {
        val errores = Validaciones.validar(_estado.value.form)
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        viewModelScope.launch {
            repo.guardar(id, _estado.value.form)
            sync.sincronizarPronto()
            _estado.update { it.copy(guardado = true) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroFormScreen(contenedor: Contenedor, id: String?, onVolver: () -> Unit) {
    val vm: RegistroFormViewModel = viewModel(factory = viewModelFactory {
        initializer { RegistroFormViewModel(id, contenedor.repositorio, contenedor.sync) }
    })
    val estado by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.guardado) { if (estado.guardado) onVolver() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (id == null) "Nuevo registro" else "Editar registro") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        if (estado.cargando) {
            Box(Modifier.padding(padding).fillMaxSize()) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val f = estado.form
            CampoTexto(vm, estado, Campo.NOMBRES, "Nombres", f.nombres, capitalizar = true)
            CampoTexto(vm, estado, Campo.APELLIDOS, "Apellidos", f.apellidos, capitalizar = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(vm, estado, Campo.DOCUMENTO, "DNI", f.documento, teclado = KeyboardType.Number,
                    modifier = Modifier.weight(1f))
                CampoTexto(vm, estado, Campo.TELEFONO, "Celular", f.telefono, teclado = KeyboardType.Phone,
                    modifier = Modifier.weight(1f))
            }
            CampoTexto(vm, estado, Campo.EMAIL, "Correo (opcional)", f.email, teclado = KeyboardType.Email)
            CampoTexto(vm, estado, Campo.DISTRITO, "Distrito", f.distrito, capitalizar = true)
            CampoTexto(vm, estado, Campo.OBSERVACIONES, "Observaciones (opcional)", f.observaciones, lineas = 3,
                ayuda = "${f.observaciones.length}/500")
            Button(onClick = vm::guardar, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Guardar")
            }
            Text(
                "El registro se guarda en el dispositivo y se sincroniza automáticamente cuando hay conexión.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CampoTexto(
    vm: RegistroFormViewModel,
    estado: FormEstado,
    campo: Campo,
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    teclado: KeyboardType = KeyboardType.Text,
    capitalizar: Boolean = false,
    lineas: Int = 1,
    ayuda: String? = null,
) {
    val error = estado.errores[campo]
    OutlinedTextField(
        value = valor,
        onValueChange = { vm.cambiar(campo, it) },
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = if (error != null || ayuda != null) {
            { Text(error ?: ayuda.orEmpty()) }
        } else {
            null
        },
        singleLine = lineas == 1,
        minLines = lineas,
        keyboardOptions = KeyboardOptions(
            keyboardType = teclado,
            capitalization = if (capitalizar) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            imeAction = if (lineas == 1) ImeAction.Next else ImeAction.Default,
        ),
        modifier = modifier,
    )
}
