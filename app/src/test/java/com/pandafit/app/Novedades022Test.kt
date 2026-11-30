// ============================================================================
//  Panda Fit - Novedades022Test.kt
//  0.2.2: aviso de la tarde cuando la meta de pasos queda lejos.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.AvisosActividad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Novedades022Test {

    @Test
    fun `por la tarde y lejos de la meta calcula los minutos de paseo`() {
        // Faltan 4.000 pasos -> 40 minutos.
        assertEquals(40, AvisosActividad.minutosParaMeta(pasos = 4_000, meta = 8_000, hora = 18))
        // Faltan 2.350 -> 24 min -> se redondea a 25.
        assertEquals(25, AvisosActividad.minutosParaMeta(pasos = 3_650, meta = 6_000, hora = 17))
        // Mucho margen: como mucho 2 horas.
        assertEquals(120, AvisosActividad.minutosParaMeta(pasos = 500, meta = 30_000, hora = 20))
    }

    @Test
    fun `no avisa fuera de hora, cerca de la meta ni sin datos`() {
        assertNull(AvisosActividad.minutosParaMeta(4_000, 8_000, hora = 16))
        assertNull(AvisosActividad.minutosParaMeta(4_000, 8_000, hora = 21))
        assertNull(AvisosActividad.minutosParaMeta(6_500, 8_000, hora = 18))   // ya va por el 81 %
        assertNull(AvisosActividad.minutosParaMeta(3_200, 4_000, hora = 18))   // faltan solo 800
        assertNull(AvisosActividad.minutosParaMeta(0, 8_000, hora = 18))       // sin podometro hoy
        assertNull(AvisosActividad.minutosParaMeta(4_000, 0, hora = 18))
    }
}
