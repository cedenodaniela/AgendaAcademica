package com.agendaacademica.datos

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/** Lo que el listado recibe de Firestore en cada cambio. */
data class InstantaneaTareas(
    val tareas: List<Tarea>,
    /** true si los datos salen de la caché del teléfono (sin confirmar con el servidor). */
    val desdeCache: Boolean,
    /** Cantidad de tareas con cambios que todavía no llegaron al servidor. */
    val cambiosSinSincronizar: Int,
)

/**
 * CRUD de tareas en la colección `tareas` de Cloud Firestore.
 *
 * **Sin conexión:** Firestore guarda cada escritura en su caché local y la envía al volver la red.
 * Por eso las escrituras no se esperan con `await()`: sin internet, la tarea de Firebase no termina
 * hasta que el servidor confirma, y la interfaz quedaría bloqueada. El listener muestra el cambio al
 * instante y marca la tarea como «pendiente de sincronizar».
 *
 * **Seguridad:** la consulta filtra por `propietarioId`, pero eso no es lo que protege los datos.
 * Lo hacen las reglas de `firestore.rules`, que el servidor aplica aunque la app se modifique.
 */
class TareaRepositorio(private val db: FirebaseFirestore) {

    private val coleccion = db.collection(COLECCION)

    private val _erroresDeSincronizacion = MutableSharedFlow<String>(extraBufferCapacity = 8)

    /**
     * Errores que aparecen cuando el servidor rechaza un cambio, a veces mucho después de hacerlo
     * (por ejemplo, al recuperar la conexión).
     */
    val erroresDeSincronizacion: SharedFlow<String> = _erroresDeSincronizacion.asSharedFlow()

    /**
     * Escucha las tareas del usuario. Una sola suscripción: Firestore envía solo los documentos que
     * cambian, en vez de volver a leer toda la colección.
     */
    fun observar(uid: String): Flow<InstantaneaTareas> = callbackFlow {
        val registro = coleccion
            .whereEqualTo(CAMPO_PROPIETARIO, uid)
            // INCLUDE avisa también cuando una tarea pasa de «pendiente» a «sincronizada».
            // Esos avisos de metadatos no cuentan como lecturas facturables.
            .addSnapshotListener(MetadataChanges.INCLUDE) { instantanea, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (instantanea == null) return@addSnapshotListener
                // Se ordena en el teléfono para no necesitar un índice compuesto en Firestore.
                val tareas = instantanea.documents
                    .mapNotNull { it.aTarea() }
                    .sortedWith(compareBy<Tarea>({ it.estado == EstadoTarea.COMPLETA }, { it.fechaLimite }, { it.titulo.lowercase() }))
                trySend(
                    InstantaneaTareas(
                        tareas = tareas,
                        desdeCache = instantanea.metadata.isFromCache,
                        cambiosSinSincronizar = tareas.count { it.pendienteDeSincronizar },
                    ),
                )
            }
        awaitClose { registro.remove() }
    }

    /** Crea una tarea. Funciona sin conexión: queda en la caché y se sube al volver la red. */
    fun crear(uid: String, titulo: String, fechaLimite: LocalDate) {
        val tituloLimpio = titulo.trim()
        val documento = coleccion.document()
        documento.set(
            mapOf(
                CAMPO_PROPIETARIO to uid,
                "titulo" to tituloLimpio,
                "estado" to EstadoTarea.PENDIENTE.valor,
                "fechaLimite" to fechaLimite.aTimestamp(),
                "creadaEn" to FieldValue.serverTimestamp(),
                "actualizadaEn" to FieldValue.serverTimestamp(),
            ),
        ).addOnFailureListener { reportar("No se pudo guardar «$tituloLimpio»", it) }
    }

    fun cambiarEstado(tarea: Tarea, nuevoEstado: EstadoTarea) {
        coleccion.document(tarea.id)
            .update(
                mapOf(
                    "estado" to nuevoEstado.valor,
                    "actualizadaEn" to FieldValue.serverTimestamp(),
                ),
            )
            .addOnFailureListener { reportar("No se pudo actualizar «${tarea.titulo}»", it) }
    }

    fun eliminar(tarea: Tarea) {
        coleccion.document(tarea.id)
            .delete()
            .addOnFailureListener { reportar("No se pudo eliminar «${tarea.titulo}»", it) }
    }

    /**
     * Prueba de seguridad para la exposición: pide al servidor **toda** la colección, sin filtrar
     * por propietario, como lo haría una app modificada. Las reglas deben rechazarla.
     *
     * @return el mensaje con el resultado real de la prueba.
     */
    suspend fun probarAccesoATareasAjenas(): String = try {
        val resultado = coleccion.get(Source.SERVER).await()
        "⚠️ El servidor devolvió ${resultado.size()} tareas sin filtrar. Revisa las reglas de seguridad."
    } catch (error: Exception) {
        "Prueba de seguridad: ${mensajeDeError(error)}"
    }

    private fun reportar(contexto: String, error: Exception) {
        _erroresDeSincronizacion.tryEmit("$contexto. ${mensajeDeError(error)}")
    }

    private fun DocumentSnapshot.aTarea(): Tarea? {
        val fecha = getTimestamp("fechaLimite") ?: return null
        return Tarea(
            id = id,
            propietarioId = getString(CAMPO_PROPIETARIO) ?: return null,
            titulo = getString("titulo").orEmpty(),
            estado = EstadoTarea.desde(getString("estado")),
            fechaLimite = fecha.toInstant().atZone(ZONA_AGENDA).toLocalDate(),
            pendienteDeSincronizar = metadata.hasPendingWrites(),
        )
    }

    private fun LocalDate.aTimestamp(): Timestamp =
        Timestamp(atStartOfDay(ZONA_AGENDA).toInstant())

    companion object {
        const val COLECCION = "tareas"
        const val CAMPO_PROPIETARIO = "propietarioId"
    }
}
