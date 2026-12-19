package com.agendaacademica.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.agendaacademica.R
import com.agendaacademica.datos.AuthRepositorio
import com.agendaacademica.datos.mensajeDeError
import com.agendaacademica.ui.dependencias
import kotlinx.coroutines.launch

data class EstadoLogin(
    val correo: String = "",
    val clave: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
)

class LoginViewModel(private val auth: AuthRepositorio) : ViewModel() {

    var estado by mutableStateOf(EstadoLogin())
        private set

    fun cambiarCorreo(valor: String) {
        estado = estado.copy(correo = valor, error = null)
    }

    fun cambiarClave(valor: String) {
        estado = estado.copy(clave = valor, error = null)
    }

    fun ingresar() {
        if (estado.cargando) return
        if (estado.correo.isBlank() || estado.clave.isBlank()) {
            estado = estado.copy(error = "Escribe tu correo y tu contraseña.")
            return
        }
        estado = estado.copy(cargando = true, error = null)
        viewModelScope.launch {
            estado = try {
                auth.iniciarSesion(estado.correo, estado.clave)
                // La navegación la hace MainActivity al detectar la sesión. Se limpia el formulario
                // para que, al cerrar sesión, no quede la contraseña escrita.
                EstadoLogin()
            } catch (error: Exception) {
                estado.copy(cargando = false, error = mensajeDeError(error))
            }
        }
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { LoginViewModel(dependencias().auth) }
        }
    }
}

/** Pantalla 1: inicio de sesión. */
@Composable
fun LoginPantalla(vm: LoginViewModel = viewModel(factory = LoginViewModel.Fabrica)) {
    val estado = vm.estado
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_tareas),
                contentDescription = null,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(72.dp),
            )
            Text("Agenda Académica", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Tus tareas guardadas en la nube, en cualquier teléfono.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = estado.correo,
                onValueChange = vm::cambiarCorreo,
                label = { Text("Correo") },
                singleLine = true,
                enabled = !estado.cargando,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.clave,
                onValueChange = vm::cambiarClave,
                label = { Text("Contraseña") },
                singleLine = true,
                enabled = !estado.cargando,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.ingresar() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (estado.error != null) {
                Text(
                    estado.error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Button(
                onClick = vm::ingresar,
                enabled = !estado.cargando,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text("Iniciar sesión")
                }
            }
        }
    }
}
