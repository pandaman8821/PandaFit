// ============================================================================
//  Panda Fit - Novedades024Test.kt
//  0.2.4: peso y medidas, exportar a CSV y copias automaticas semanales.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.CopiaAutomatica
import com.pandafit.app.data.Medida
import com.pandafit.app.data.Peso
import com.pandafit.app.share.ExportarCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Novedades024Test {

    @Test
    fun `peso sustituye la medida del mismo dia y deja la lista ordenada`() {
        var lista = emptyList<Medida>()
        lista = Peso.insertar(lista, Medida("2026-11-02", 80.0))
        lista = Peso.insertar(lista, Medida("2026-11-01", 81.0, 92.0))
        lista = Peso.insertar(lista, Medida("2026-11-02", 79.5))
        assertEquals(listOf("2026-11-01", "2026-11-02"), lista.map { it.fecha })
        assertEquals(79.5, lista.last().kg, 1e-9)
        assertEquals(92.0, lista.first().cinturaCm!!, 1e-9)
    }

    @Test
    fun `cambio de peso y ultimas medidas`() {
        assertNull(Peso.cambio(emptyList()))
        assertNull(Peso.cambio(listOf(Medida("2026-11-01", 80.0))))
        val lista = listOf(Medida("2026-11-01", 80.0), Medida("2026-11-08", 79.2), Medida("2026-11-15", 78.5))
        assertEquals(-1.5, Peso.cambio(lista)!!, 1e-9)
        assertEquals(listOf("2026-11-08", "2026-11-15"), Peso.ultimos(lista, 2).map { it.fecha })
        assertEquals(3, Peso.ultimos(lista, 30).size)
        assertTrue(Peso.ultimos(lista, -1).isEmpty())
    }

    @Test
    fun `csv escapa comas, comillas y saltos de linea`() {
        assertEquals("hola", ExportarCsv.escapar("hola"))
        assertEquals("\"a,b\"", ExportarCsv.escapar("a,b"))
        assertEquals("\"di \"\"hola\"\"\"", ExportarCsv.escapar("di \"hola\""))
        assertEquals("\"dos\nlineas\"", ExportarCsv.escapar("dos\nlineas"))
    }

    @Test
    fun `la copia automatica toca la primera vez y cada 7 dias`() {
        val t = 1_780_000_000_000L
        assertTrue(CopiaAutomatica.toca(0L, t))
        assertFalse(CopiaAutomatica.toca(t, t + CopiaAutomatica.SEMANA_MS - 1))
        assertTrue(CopiaAutomatica.toca(t, t + CopiaAutomatica.SEMANA_MS))
        assertTrue(CopiaAutomatica.toca(t, t + 30L * 24 * 60 * 60 * 1000))
    }
}
