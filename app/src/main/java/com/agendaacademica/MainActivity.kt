package com.agendaacademica

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.agendaacademica.ui.TemaAgenda
import com.agendaacademica.ui.login.LoginPantalla
import com.agendaacademica.ui.tareas.FormularioPantalla
import com.agendaacademica.ui.tareas.ListadoPantalla

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dependencias = (application as AgendaApp).dependencias
        setContent {
            TemaAgenda {
                if (dependencias == null) FaltaConfiguracion() else Raiz(dependencias)
            }
        }
    }
}

/** Sin sesión muestra el inicio de sesión; con sesión, el listado y el formulario de esa cuenta. */
@Composable
private fun Raiz(dependencias: Dependencias) {
    val flujoUsuario = remember { dependencias.auth.observarUsuario() }
    val usuario by flujoUsuario.collectAsStateWithLifecycle(initialValue = dependencias.auth.usuarioActual)
    val actual = usuario
    if (actual == null) {
        LoginPantalla()
    } else {
        // key: al cambiar de cuenta se crea una navegación nueva, sin datos de la cuenta anterior.
        key(actual.uid) {
            val navegacion = rememberNavController()
            NavHost(navController = navegacion, startDestination = RUTA_LISTADO) {
                composable(RUTA_LISTADO) {
                    ListadoPantalla(alNuevaTarea = { navegacion.navigate(RUTA_FORMULARIO) })
                }
                composable(RUTA_FORMULARIO) {
                    FormularioPantalla(alVolver = { navegacion.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun FaltaConfiguracion() {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.systemBarsPadding().padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Falta configurar Firebase", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Escribe firebase.app_id, firebase.api_key y firebase.project_id en local.properties " +
                    "y vuelve a compilar. Los pasos están en el README del repositorio.",
            )
        }
    }
}

private const val RUTA_LISTADO = "listado"
private const val RUTA_FORMULARIO = "formulario"
