package com.agendaacademica.datos

import java.time.LocalDate
import java.time.ZoneId

/** Zona horaria con la que se guardan y muestran las fechas límite. */
val ZONA_AGENDA: ZoneId = ZoneId.of("America/Guayaquil")

/** Estado de una tarea. [valor] es lo que se guarda en Firestore. */
enum class EstadoTarea(val valor: String, val etiqueta: String) {
    PENDIENTE("pendiente", "Pendiente"),
    COMPLETA("completa", "Completa");

    companion object {
        fun desde(valor: String?): EstadoTarea = entries.firstOrNull { it.valor == valor } ?: PENDIENTE
    }
}

/**
 * Una tarea académica: un documento de la colección `tareas` en Firestore.
 *
 * @property id identificador del documento (lo genera Firestore).
 * @property propietarioId uid del usuario de Firebase Authentication dueño de la tarea.
 * @property pendienteDeSincronizar true mientras el cambio solo existe en el teléfono
 *   (por ejemplo, en modo avión) y todavía no llegó al servidor.
 */
data class Tarea(
    val id: String,
    val propietarioId: String,
    val titulo: String,
    val estado: EstadoTarea,
    val fechaLimite: LocalDate,
    val pendienteDeSincronizar: Boolean = false,
)

/**
 * Validaciones del formulario. Las mismas reglas están en `firestore.rules`: la interfaz avisa
 * con un mensaje claro y la base de datos rechaza el dato aunque alguien salte la interfaz.
 */
object ValidacionTarea {
    const val TITULO_MAXIMO = 120

    fun errorTitulo(titulo: String): String? = when {
        titulo.isBlank() -> "El título no puede estar vacío."
        titulo.trim().length > TITULO_MAXIMO -> "El título admite hasta $TITULO_MAXIMO caracteres."
        else -> null
    }

    fun errorFecha(fecha: LocalDate?): String? =
        if (fecha == null) "Elige la fecha límite." else null
}
