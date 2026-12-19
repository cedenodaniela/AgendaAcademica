package com.agendaacademica.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colores de la agenda. Cada estado se muestra con texto y color, nunca solo con color. */
object ColoresAgenda {
    val Azul = Color(0xFF2E4A7D)
    val Fondo = Color(0xFFF5F6FA)
    val Pendiente = Color(0xFFB4541A)
    val PendienteFondo = Color(0xFFFCEBDD)
    val Completa = Color(0xFF2F7D4F)
    val CompletaFondo = Color(0xFFE0F1E6)
    val Vencida = Color(0xFFB42318)
    val AvisoFondo = Color(0xFFFFF4D6)
    val AvisoTexto = Color(0xFF5C4300)
}

private val esquema = lightColorScheme(
    primary = ColoresAgenda.Azul,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E2F7),
    onPrimaryContainer = Color(0xFF0F2346),
    background = ColoresAgenda.Fondo,
    surface = Color.White,
    error = ColoresAgenda.Vencida,
)

@Composable
fun TemaAgenda(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = contenido)
}
