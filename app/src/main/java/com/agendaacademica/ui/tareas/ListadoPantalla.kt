package com.agendaacademica.ui.tareas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agendaacademica.R
import com.agendaacademica.datos.EstadoTarea
import com.agendaacademica.datos.Tarea
import com.agendaacademica.datos.ZONA_AGENDA
import com.agendaacademica.ui.ColoresAgenda
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFecha = DateTimeFormatter.ofPattern("EEE d 'de' MMM yyyy", Locale.forLanguageTag("es-EC"))

/** Pantalla 2: listado de las tareas del usuario autenticado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListadoPantalla(
    alNuevaTarea: () -> Unit,
    vm: ListadoViewModel = viewModel(factory = ListadoViewModel.Fabrica),
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val conectado by vm.conectado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tareaPorEliminar by remember { mutableStateOf<Tarea?>(null) }
    var confirmarSalida by remember { mutableStateOf(false) }
    var menuAbierto by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.mensajes.collect { snackbar.showSnackbar(it) }
    }

    val cambiosSinSincronizar = (estado as? EstadoListado.Listo)?.cambiosSinSincronizar ?: 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Mis tareas")
                        Text(
                            vm.correo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(painterResource(R.drawable.ic_mas_opciones), contentDescription = "Más opciones")
                        }
                        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                            DropdownMenuItem(
                                text = { Text("Probar acceso a tareas ajenas") },
                                onClick = {
                                    menuAbierto = false
                                    vm.probarAccesoATareasAjenas()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Cerrar sesión") },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_salir), contentDescription = null) },
                                onClick = {
                                    menuAbierto = false
                                    if (cambiosSinSincronizar > 0) confirmarSalida = true else vm.cerrarSesion()
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = alNuevaTarea,
                icon = { Icon(painterResource(R.drawable.ic_agregar), contentDescription = null) },
                text = { Text("Nueva tarea") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { relleno ->
        Column(Modifier.padding(relleno).fillMaxSize()) {
            AnimatedVisibility(visible = !conectado) {
                Aviso(
                    icono = R.drawable.ic_sin_conexion,
                    texto = "Sin conexión. Puedes seguir creando y editando tareas: se guardan en el " +
                        "teléfono y se sincronizarán al volver la red.",
                )
            }
            AnimatedVisibility(visible = conectado && cambiosSinSincronizar > 0) {
                Aviso(
                    icono = R.drawable.ic_nube_pendiente,
                    texto = "Sincronizando $cambiosSinSincronizar " +
                        if (cambiosSinSincronizar == 1) "cambio…" else "cambios…",
                )
            }
            when (val actual = estado) {
                EstadoListado.Cargando -> Centrado {
                    CircularProgressIndicator()
                    Spacer(Modifier.size(12.dp))
                    Text("Cargando tus tareas…")
                }
                is EstadoListado.Error -> Centrado {
                    Text(
                        "No se pudieron cargar las tareas",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.size(4.dp))
                    Text(actual.mensaje, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.size(16.dp))
                    Button(onClick = vm::reintentar) { Text("Reintentar") }
                }
                is EstadoListado.Listo -> if (actual.tareas.isEmpty()) {
                    Centrado {
                        Image(
                            painterResource(R.drawable.ic_tareas),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(64.dp),
                        )
                        Spacer(Modifier.size(12.dp))
                        Text("No tienes tareas", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Toca «Nueva tarea» para registrar tu primera entrega.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(actual.tareas, key = { it.id }) { tarea ->
                            TarjetaTarea(
                                tarea = tarea,
                                alCambiarEstado = { vm.cambiarEstado(tarea, it) },
                                alEliminar = { tareaPorEliminar = tarea },
                            )
                        }
                    }
                }
            }
        }
    }

    tareaPorEliminar?.let { tarea ->
        AlertDialog(
            onDismissRequest = { tareaPorEliminar = null },
            title = { Text("¿Eliminar la tarea?") },
            text = { Text("Se eliminará «${tarea.titulo}». Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.eliminar(tarea)
                    tareaPorEliminar = null
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { tareaPorEliminar = null }) { Text("Cancelar") } },
        )
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Hay cambios sin sincronizar") },
            text = {
                Text(
                    "Tienes $cambiosSinSincronizar cambios que aún no llegan a la nube. Si cierras sesión " +
                        "ahora, se enviarán con otra cuenta y el servidor los rechazará. Conéctate y espera a " +
                        "que se sincronicen.",
                )
            },
            confirmButton = { TextButton(onClick = { confirmarSalida = false }) { Text("Esperar") } },
            dismissButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    vm.cerrarSesion()
                }) { Text("Cerrar sesión igual") }
            },
        )
    }
}

@Composable
private fun TarjetaTarea(tarea: Tarea, alCambiarEstado: (Boolean) -> Unit, alEliminar: () -> Unit) {
    val completa = tarea.estado == EstadoTarea.COMPLETA
    val vencida = !completa && tarea.fechaLimite.isBefore(LocalDate.now(ZONA_AGENDA))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Checkbox(checked = completa, onCheckedChange = alCambiarEstado)
            Column(Modifier.weight(1f)) {
                Text(
                    tarea.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (completa) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.size(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_calendario),
                        contentDescription = null,
                        tint = if (vencida) ColoresAgenda.Vencida else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        tarea.fechaLimite.format(formatoFecha) + if (vencida) " · Vencida" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (vencida) ColoresAgenda.Vencida else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.size(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaEstado(tarea.estado)
                    if (tarea.pendienteDeSincronizar) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            painterResource(R.drawable.ic_nube_pendiente),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Sin sincronizar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(onClick = alEliminar) {
                Icon(painterResource(R.drawable.ic_eliminar), contentDescription = "Eliminar «${tarea.titulo}»")
            }
        }
    }
}

@Composable
private fun EtiquetaEstado(estado: EstadoTarea) {
    val (texto, fondo) = when (estado) {
        EstadoTarea.PENDIENTE -> ColoresAgenda.Pendiente to ColoresAgenda.PendienteFondo
        EstadoTarea.COMPLETA -> ColoresAgenda.Completa to ColoresAgenda.CompletaFondo
    }
    Surface(color = fondo, shape = RoundedCornerShape(50)) {
        Text(
            estado.etiqueta,
            color = texto,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun Aviso(icono: Int, texto: String) {
    Surface(color = ColoresAgenda.AvisoFondo, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(painterResource(icono), contentDescription = null, tint = ColoresAgenda.AvisoTexto)
            Spacer(Modifier.width(12.dp))
            Text(texto, color = ColoresAgenda.AvisoTexto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Centrado(contenido: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) { contenido() }
}
