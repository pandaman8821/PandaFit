// ============================================================================
//  Panda Fit - Novedades033Test.kt
//  0.3.3: guia de relojes por marca y regla del bloqueo con huella.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.BloqueoApp
import com.pandafit.app.data.GuiaRelojes
import com.pandafit.app.data.TipoReloj
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Novedades033Test {

    @Test
    fun `cada tipo de reloj tiene nombre, que lee y pasos`() {
        TipoReloj.entries.forEach { t ->
            assertTrue(t.nombre().isNotBlank())
            assertTrue(t.queLee().isNotBlank())
            assertTrue("${t.name} sin pasos", t.pasos().size >= 2)
        }
    }

    @Test
    fun `wear os y sin reloj no buscan por bluetooth`() {
        assertFalse(TipoReloj.WEAR_OS.buscaPorBluetooth)
        assertFalse(TipoReloj.NINGUNO.buscaPorBluetooth)
        assertTrue(TipoReloj.K56_DAFIT.buscaPorBluetooth)
        assertTrue(TipoReloj.ESTANDAR.buscaPorBluetooth)
    }

    @Test
    fun `la clave guardada vuelve al mismo tipo`() {
        TipoReloj.entries.forEach { assertEquals(it, GuiaRelojes.desdeClave(it.name)) }
        assertNull(GuiaRelojes.desdeClave("NO_EXISTE"))
        assertNull(GuiaRelojes.desdeClave(null))
    }

    @Test
    fun `sugiere el tipo por el nombre del reloj`() {
        assertEquals(TipoReloj.K56_DAFIT, GuiaRelojes.sugerir("K56 Pro"))
        assertEquals(TipoReloj.ESTANDAR, GuiaRelojes.sugerir("Amazfit Bip 5"))
        assertEquals(TipoReloj.DEPORTE, GuiaRelojes.sugerir("Polar H10 1234"))
        assertEquals(TipoReloj.WEAR_OS, GuiaRelojes.sugerir("Galaxy Watch6 (A1B2)"))
        assertNull(GuiaRelojes.sugerir("[TV] Samsung"))
        assertNull(GuiaRelojes.sugerir(null))
    }

    @Test
    fun `bloqueo solo tras un minuto fuera`() {
        val t = 1_000_000_000L
        assertFalse(BloqueoApp.debeBloquear(true, t, t + 59_000))
        assertTrue(BloqueoApp.debeBloquear(true, t, t + 60_000))
        assertFalse(BloqueoApp.debeBloquear(false, t, t + 600_000))
        assertFalse(BloqueoApp.debeBloquear(true, 0L, t))
    }
}
