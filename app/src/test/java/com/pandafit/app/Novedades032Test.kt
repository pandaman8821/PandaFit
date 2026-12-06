// ============================================================================
//  Panda Fit - Novedades032Test.kt
//  0.3.2: formato unico de duraciones y tarjetas del Inicio (orden/ocultas).
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.Formato
import com.pandafit.app.data.TarjetaInicio
import com.pandafit.app.data.TarjetasInicio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Novedades032Test {

    @Test
    fun `duraciones con un solo formato`() {
        assertEquals("7 h 05 min", Formato.horasMin(425))
        assertEquals("45 min", Formato.horasMin(45))
        assertEquals("8 h", Formato.horasMin(480))
        assertEquals("0 min", Formato.horasMin(-3))
        assertEquals("7 h 30 min", Formato.horasMin(7.5))
    }

    @Test
    fun `orden guardado mas tarjetas nuevas al final`() {
        val o = TarjetasInicio.leerOrden("AGUA, PASOS,NO_EXISTE,AGUA", libre = false)
        assertEquals(TarjetaInicio.AGUA, o[0])
        assertEquals(TarjetaInicio.PASOS, o[1])
        assertEquals(TarjetaInicio.entries.size, o.size)
        assertEquals(o.size, o.toSet().size)
        // Sin nada guardado: el orden por defecto.
        assertEquals(TarjetasInicio.ORDEN_DEFECTO, TarjetasInicio.leerOrden(null, libre = false))
        // Version libre: sin Comidas.
        assertFalse(TarjetaInicio.COMIDAS in TarjetasInicio.leerOrden("COMIDAS,AGUA", libre = true))
    }

    @Test
    fun `ocultas y mover`() {
        assertEquals(setOf(TarjetaInicio.CLIMA, TarjetaInicio.LOGROS), TarjetasInicio.leerOcultas("CLIMA,LOGROS,raro"))
        assertTrue(TarjetasInicio.leerOcultas("").isEmpty())
        val l = listOf(TarjetaInicio.CLIMA, TarjetaInicio.PASOS, TarjetaInicio.AGUA)
        assertEquals(listOf(TarjetaInicio.PASOS, TarjetaInicio.CLIMA, TarjetaInicio.AGUA), TarjetasInicio.mover(l, TarjetaInicio.PASOS, -1))
        assertEquals(listOf(TarjetaInicio.CLIMA, TarjetaInicio.AGUA, TarjetaInicio.PASOS), TarjetasInicio.mover(l, TarjetaInicio.PASOS, 1))
        // En los bordes no cambia nada.
        assertEquals(l, TarjetasInicio.mover(l, TarjetaInicio.CLIMA, -1))
        assertEquals(l, TarjetasInicio.mover(l, TarjetaInicio.AGUA, 1))
    }
}
