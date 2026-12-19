package com.agendaacademica.ui.tareas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.agendaacademica.datos.AuthRepositorio
import com.agendaacademica.datos.EstadoTarea
import com.agendaacademica.datos.MonitorConectividad
import com.agendaacademica.datos.Tarea
import com.agendaacademica.datos.TareaRepositorio
import com.agendaacademica.datos.mensajeDeError
import com.agendaacademica.ui.dependencias
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lo que muestra el listado: cargando, error o la lista (que puede estar vacía). */
sealed interface EstadoListado {
    data object Cargando : EstadoListado
    data class Error(val mensaje: String) : EstadoListado
    data class Listo(
        val tareas: List<Tarea>,
        val desdeCache: Boolean,
        val cambiosSinSincronizar: Int,
    ) : EstadoListado
}

@OptIn(ExperimentalCoroutinesApi::class)
class ListadoViewModel(
    private val auth: AuthRepositorio,
    private val repositorio: TareaRepositorio,
    conectividad: MonitorConectividad,
) : ViewModel() {

    private val uid: String = checkNotNull(auth.usuarioActual).uid
    val correo: String = auth.usuarioActual?.email.orEmpty()

    private val reintentos = MutableStateFlow(0)

    val estado: StateFlow<EstadoListado> = reintentos
        .flatMapLatest {
            repositorio.observar(uid)
                .map<_, EstadoListado> { EstadoListado.Listo(it.tareas, it.desdeCache, it.cambiosSinSincronizar) }
                .onStart { emit(EstadoListado.Cargando) }
                .catch { emit(EstadoListado.Error(mensajeDeError(it))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoListado.Cargando)

    val conectado: StateFlow<Boolean> = conectividad.conectado
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), conectividad.estaConectadoAhora())

    private val avisos = MutableSharedFlow<String>(extraBufferCapacity = 8)

    /** Mensajes cortos para el Snackbar, incluidos los rechazos del servidor al sincronizar. */
    val mensajes: Flow<String> = merge(avisos, repositorio.erroresDeSincronizacion)

    fun reintentar() {
        reintentos.value++
    }

    fun cambiarEstado(tarea: Tarea, completa: Boolean) {
        repositorio.cambiarEstado(tarea, if (completa) EstadoTarea.COMPLETA else EstadoTarea.PENDIENTE)
    }

    fun eliminar(tarea: Tarea) {
        repositorio.eliminar(tarea)
        val sufijo = if (conectado.value) "" else " Se borrará del servidor al volver la conexión."
        avisos.tryEmit("Tarea «${tarea.titulo}» eliminada.$sufijo")
    }

    fun probarAccesoATareasAjenas() {
        viewModelScope.launch { avisos.emit(repositorio.probarAccesoATareasAjenas()) }
    }

    fun cerrarSesion() = auth.cerrarSesion()

    companion object {
        val Fabrica = viewModelFactory {
            initializer {
                val dependencias = dependencias()
                ListadoViewModel(dependencias.auth, dependencias.tareas, dependencias.conectividad)
            }
        }
    }
}
