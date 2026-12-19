package com.agendaacademica

import android.app.Application
import com.agendaacademica.datos.AuthRepositorio
import com.agendaacademica.datos.MonitorConectividad
import com.agendaacademica.datos.TareaRepositorio
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

/**
 * Inicia Firebase y crea las dependencias de la app.
 *
 * Firebase se configura con los datos de `local.properties` (no se versiona), así el repositorio
 * no lleva `google-services.json`. Si faltan, la app muestra cómo configurarlos en vez de cerrarse.
 */
class AgendaApp : Application() {

    /** null si Firebase no está configurado en local.properties. */
    var dependencias: Dependencias? = null
        private set

    override fun onCreate() {
        super.onCreate()
        val opciones = opcionesFirebase() ?: return
        FirebaseApp.initializeApp(this, opciones)

        val firestore = FirebaseFirestore.getInstance()
        // Caché persistente: las tareas se guardan en el teléfono, se leen sin conexión y las
        // escrituras hechas en modo avión se envían al volver la red. En Android viene activada
        // por defecto; se declara aquí para dejar explícita la configuración (100 MB).
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                PersistentCacheSettings.newBuilder()
                    .setSizeBytes(TAMANO_CACHE_BYTES)
                    .build(),
            )
            .build()

        dependencias = Dependencias(
            auth = AuthRepositorio(FirebaseAuth.getInstance()),
            tareas = TareaRepositorio(firestore),
            conectividad = MonitorConectividad(this),
        )
    }

    private fun opcionesFirebase(): FirebaseOptions? {
        val datos = listOf(BuildConfig.FIREBASE_APP_ID, BuildConfig.FIREBASE_API_KEY, BuildConfig.FIREBASE_PROJECT_ID)
        if (datos.any { it.isBlank() }) return null
        return FirebaseOptions.Builder()
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .build()
    }

    private companion object {
        const val TAMANO_CACHE_BYTES = 100L * 1024 * 1024
    }
}

/** Dependencias compartidas por las pantallas. */
class Dependencias(
    val auth: AuthRepositorio,
    val tareas: TareaRepositorio,
    val conectividad: MonitorConectividad,
)
