package pe.kennyh.registrocampo.ui.lista

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.kennyh.registrocampo.Contenedor
import pe.kennyh.registrocampo.data.Conectividad
import pe.kennyh.registrocampo.data.RegistroRepository
import pe.kennyh.registrocampo.data.SesionExpiradaException
import pe.kennyh.registrocampo.data.local.EstadoSync
import pe.kennyh.registrocampo.data.local.RegistroEntity
import pe.kennyh.registrocampo.sync.SyncScheduler
import pe.kennyh.registrocampo.ui.mensajeDeError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class RegistrosViewModel(
    private val repo: RegistroRepository,
    private val sync: SyncScheduler,
    conectividad: Conectividad,
) : ViewModel() {

    val busqueda = MutableStateFlow("")

    val registros: StateFlow<List<RegistroEntity>> = busqueda
        .debounce(250)
        .flatMapLatest { repo.observar(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pendientes = repo.observarPendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val enLinea = conectividad.observar()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val sincronizando = MutableStateFlow(false)
    val mensajes = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val sesionCerrada = MutableStateFlow(false)

    fun sincronizar() {
        if (sincronizando.value) return
        sincronizando.value = true
        viewModelScope.launch {
            try {
                val r = repo.sincronizar()
                mensajes.emit(
                    buildString {
                        append("Sincronizado: ${r.enviados} enviados, ${r.recibidos} recibidos")
                        if (r.conflictos > 0) append(", ${r.conflictos} actualizados desde el servidor")
                        if (r.rechazados > 0) append(", ${r.rechazados} rechazados")
                    }
                )
            } catch (e: SesionExpiradaException) {
                sesionCerrada.value = true
            } catch (e: Exception) {
                mensajes.emit(mensajeDeError(e))
            } finally {
                sincronizando.value = false
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            sync.cancelarTodo()
            repo.cerrarSesion()
            sesionCerrada.value = true
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrosScreen(
    contenedor: Contenedor,
    onNuevo: () -> Unit,
    onEditar: (String) -> Unit,
    onSesionCerrada: () -> Unit,
) {
    val vm: RegistrosViewModel = viewModel(factory = viewModelFactory {
        initializer { RegistrosViewModel(contenedor.repositorio, contenedor.sync, contenedor.conectividad) }
    })
    val registros by vm.registros.collectAsStateWithLifecycle()
    val pendientes by vm.pendientes.collectAsStateWithLifecycle()
    val enLinea by vm.enLinea.collectAsStateWithLifecycle()
    val sincronizando by vm.sincronizando.collectAsStateWithLifecycle()
    val busqueda by vm.busqueda.collectAsStateWithLifecycle()
    val sesionCerrada by vm.sesionCerrada.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarSalida by remember { mutableStateOf(false) }
    val nombreUsuario = remember { contenedor.sesion.actual()?.nombreCompleto }

    LaunchedEffect(Unit) { vm.mensajes.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(sesionCerrada) { if (sesionCerrada) onSesionCerrada() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Registros")
                        nombreUsuario?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                    }
                },
                actions = {
                    BadgedBox(badge = { if (pendientes > 0) Badge { Text("$pendientes") } }) {
                        IconButton(onClick = vm::sincronizar, enabled = enLinea && !sincronizando) {
                            Icon(Icons.Default.Sync, contentDescription = "Sincronizar")
                        }
                    }
                    IconButton(onClick = { confirmarSalida = true }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNuevo,
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Nuevo") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (sincronizando) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!enLinea) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudOff, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Sin conexión. Los registros se guardan en el dispositivo y se enviarán automáticamente.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            OutlinedTextField(
                value = busqueda,
                onValueChange = { vm.busqueda.value = it },
                placeholder = { Text("Buscar por nombre o DNI") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp),
            )
            if (registros.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (busqueda.isBlank()) "Aún no hay registros.\nToque «Nuevo» para empezar." else "Sin resultados",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp)) {
                    items(registros, key = { it.id }) { r ->
                        RegistroItem(r, onClick = { onEditar(r.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = {
                Text(
                    if (pendientes > 0) {
                        "Tiene $pendientes registro(s) sin sincronizar. Si cierra sesión se eliminarán de este dispositivo."
                    } else {
                        "Se borrarán los datos guardados en este dispositivo."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmarSalida = false; vm.cerrarSesion() }) { Text("Cerrar sesión") }
            },
            dismissButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") } },
        )
    }
}

private val formatoFecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE"))

@Composable
private fun RegistroItem(r: RegistroEntity, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${r.nombres} ${r.apellidos}", style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "DNI ${r.documento} · ${r.distrito}", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    formatoFecha.format(Date(r.actualizadoEn)), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                r.mensajeError?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
            EstadoIcono(r.estadoSync)
        }
    }
}

@Composable
private fun EstadoIcono(estado: EstadoSync) {
    val (icono, color, texto) = when (estado) {
        EstadoSync.SINCRONIZADO -> Triple(Icons.Default.CloudDone, MaterialTheme.colorScheme.tertiary, "Sincronizado")
        EstadoSync.PENDIENTE -> Triple(Icons.Default.CloudUpload, MaterialTheme.colorScheme.secondary, "Pendiente")
        EstadoSync.ERROR -> Triple(Icons.Default.ErrorOutline, MaterialTheme.colorScheme.error, "Error")
    }
    Icon(icono, contentDescription = texto, tint = color)
}
