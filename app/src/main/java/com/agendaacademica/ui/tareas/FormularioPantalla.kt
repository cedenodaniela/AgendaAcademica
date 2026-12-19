package com.agendaacademica.ui.tareas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.agendaacademica.R
import com.agendaacademica.datos.AuthRepositorio
import com.agendaacademica.datos.MonitorConectividad
import com.agendaacademica.datos.TareaRepositorio
import com.agendaacademica.datos.ValidacionTarea
import com.agendaacademica.ui.dependencias
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFechaLarga = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-EC"))

/**
 * Formulario de una tarea nueva. El borrador (título y fecha) vive en un [SavedStateHandle]: se
 * conserva al girar el teléfono o si Android cierra la app en segundo plano.
 */
class FormularioViewModel(
    private val auth: AuthRepositorio,
    private val repositorio: TareaRepositorio,
    conectividad: MonitorConectividad,
    private val borrador: SavedStateHandle,
) : ViewModel() {

    var titulo by mutableStateOf(borrador.get<String>(CLAVE_TITULO).orEmpty())
        private set
    var fecha by mutableStateOf(borrador.get<Long>(CLAVE_FECHA)?.let(LocalDate::ofEpochDay))
        private set

    /** Los errores se muestran después del primer intento de guardar, no mientras se escribe. */
    var intentoGuardar by mutableStateOf(false)
        private set

    val errorTitulo get() = if (intentoGuardar) ValidacionTarea.errorTitulo(titulo) else null
    val errorFecha get() = if (intentoGuardar) ValidacionTarea.errorFecha(fecha) else null

    val conectado: StateFlow<Boolean> = conectividad.conectado
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), conectividad.estaConectadoAhora())

    fun cambiarTitulo(valor: String) {
        titulo = valor
        borrador[CLAVE_TITULO] = valor
    }

    fun cambiarFecha(valor: LocalDate) {
        fecha = valor
        borrador[CLAVE_FECHA] = valor.toEpochDay()
    }

    /** @return true si la tarea se guardó (en la nube o, sin conexión, en el teléfono). */
    fun guardar(): Boolean {
        intentoGuardar = true
        val fechaElegida = fecha
        if (ValidacionTarea.errorTitulo(titulo) != null || fechaElegida == null) return false
        val uid = auth.usuarioActual?.uid ?: return false
        repositorio.crear(uid, titulo, fechaElegida)
        borrador.remove<String>(CLAVE_TITULO)
        borrador.remove<Long>(CLAVE_FECHA)
        return true
    }

    companion object {
        private const val CLAVE_TITULO = "titulo"
        private const val CLAVE_FECHA = "fecha"

        val Fabrica = viewModelFactory {
            initializer {
                val dependencias = dependencias()
                FormularioViewModel(dependencias.auth, dependencias.tareas, dependencias.conectividad, createSavedStateHandle())
            }
        }
    }
}

/** Pantalla 3: formulario de tarea. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioPantalla(
    alVolver: () -> Unit,
    vm: FormularioViewModel = viewModel(factory = FormularioViewModel.Fabrica),
) {
    val conectado by vm.conectado.collectAsStateWithLifecycle()
    var mostrarCalendario by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nueva tarea") },
                navigationIcon = {
                    IconButton(onClick = alVolver) {
                        Icon(painterResource(R.drawable.ic_atras), contentDescription = "Volver")
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = vm.titulo,
                onValueChange = vm::cambiarTitulo,
                label = { Text("Título") },
                placeholder = { Text("Ej.: Informe de laboratorio de Física") },
                isError = vm.errorTitulo != null,
                supportingText = {
                    Text(vm.errorTitulo ?: "${vm.titulo.trim().length}/${ValidacionTarea.TITULO_MAXIMO}")
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            Column {
                OutlinedButton(
                    onClick = { mostrarCalendario = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_calendario), contentDescription = null)
                    Text(
                        vm.fecha?.let { "Entrega: ${it.format(formatoFechaLarga)}" } ?: "Elegir fecha límite",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (vm.errorFecha != null) {
                    Text(
                        vm.errorFecha!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp),
                    )
                }
            }

            Text(
                "La tarea se crea con estado «Pendiente».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!conectado) {
                Text(
                    "Sin conexión: la tarea se guardará en el teléfono y se subirá a la nube al volver la red.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = { if (vm.guardar()) alVolver() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Guardar tarea") }
        }
    }

    if (mostrarCalendario) {
        // El DatePicker trabaja con milisegundos en UTC a medianoche.
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = vm.fecha?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let {
                        vm.cambiarFecha(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}
