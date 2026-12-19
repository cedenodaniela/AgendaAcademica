package com.agendaacademica.datos

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestoreException

/** Traduce los errores de Firebase a mensajes claros para el estudiante. */
fun mensajeDeError(error: Throwable): String = when (error) {
    is FirebaseNetworkException ->
        "Sin conexión a internet. Revisa tu red e inténtalo de nuevo."
    is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException ->
        "Correo o contraseña incorrectos."
    is FirebaseTooManyRequestsException ->
        "Demasiados intentos. Espera un momento antes de volver a intentar."
    is FirebaseFirestoreException -> when (error.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Firestore rechazó la operación: no tienes permiso sobre esos datos."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "El servidor no está disponible. Comprueba tu conexión."
        else -> "Error de la base de datos (${error.code})."
    }
    else -> error.localizedMessage ?: "Ocurrió un error inesperado."
}
