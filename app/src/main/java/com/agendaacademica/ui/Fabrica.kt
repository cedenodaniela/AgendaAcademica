package com.agendaacademica.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.agendaacademica.AgendaApp
import com.agendaacademica.Dependencias

/** Las dependencias de la app, para crear los ViewModel en sus fábricas. */
fun CreationExtras.dependencias(): Dependencias {
    val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AgendaApp
    return checkNotNull(app.dependencias) { "Firebase no está configurado" }
}
