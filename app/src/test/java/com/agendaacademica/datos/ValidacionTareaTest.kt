package com.agendaacademica.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ValidacionTareaTest {

    @Test
    fun `dado un titulo vacio cuando se valida entonces se rechaza con un mensaje claro`() {
        assertEquals("El título no puede estar vacío.", ValidacionTarea.errorTitulo(""))
    }

    @Test
    fun `dado un titulo con solo espacios cuando se valida entonces se rechaza`() {
        assertNotNull(ValidacionTarea.errorTitulo("    "))
    }

    @Test
    fun `dado un titulo demasiado largo cuando se valida entonces se rechaza`() {
        assertNotNull(ValidacionTarea.errorTitulo("a".repeat(ValidacionTarea.TITULO_MAXIMO + 1)))
    }

    @Test
    fun `dado un titulo valido cuando se valida entonces no hay error`() {
        assertNull(ValidacionTarea.errorTitulo("Informe de Física"))
    }

    @Test
    fun `dada una tarea sin fecha limite cuando se valida entonces se pide elegirla`() {
        assertNotNull(ValidacionTarea.errorFecha(null))
        assertNull(ValidacionTarea.errorFecha(LocalDate.of(2026, 12, 21)))
    }

    @Test
    fun `dado un estado desconocido cuando se lee entonces se toma como pendiente`() {
        assertEquals(EstadoTarea.PENDIENTE, EstadoTarea.desde("otro"))
        assertEquals(EstadoTarea.COMPLETA, EstadoTarea.desde("completa"))
    }
}
