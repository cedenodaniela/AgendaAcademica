package com.agendaacademica.datos

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Autenticación con Firebase Authentication (correo y contraseña).
 *
 * La sesión queda guardada en el teléfono: al cerrar y abrir la app, o sin conexión, el usuario
 * sigue autenticado. Iniciar sesión por primera vez sí necesita internet.
 */
class AuthRepositorio(private val auth: FirebaseAuth) {

    val usuarioActual: FirebaseUser? get() = auth.currentUser

    /** Emite el usuario cada vez que inicia o cierra sesión. */
    fun observarUsuario(): Flow<FirebaseUser?> = callbackFlow {
        val oyente = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(oyente)
        awaitClose { auth.removeAuthStateListener(oyente) }
    }

    suspend fun iniciarSesion(correo: String, clave: String) {
        auth.signInWithEmailAndPassword(correo.trim(), clave).await()
    }

    fun cerrarSesion() = auth.signOut()
}
