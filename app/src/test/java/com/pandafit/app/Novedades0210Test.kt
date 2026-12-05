// ============================================================================
//  Panda Fit - Novedades0210Test.kt
//  0.2.10: comidas y peso en CSV, meta de proteina, linea del widget y la
//  ventana de novedades.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.Medida
import com.pandafit.app.data.Novedades
import com.pandafit.app.share.ExportarCsv
import com.pandafit.app.widget.PandaWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Novedades0210Test {

    @Test
    fun `csv de comidas y de peso`() {
        val comidas = listOf(
            Comida(id = 2, fecha = "2026-12-05", hora = "13:30", plato = "Arroz, habichuelas y pollo", kcal = 650, tipo = "ALMUERZO"),
            Comida(id = 1, fecha = "2026-12-05", hora = "08:00", plato = "Avena", kcal = 300, proteinasG = 10, tipo = "DESAYUNO")
        )
        val c = ExportarCsv.csvComidas(comidas).lines()
        assertEquals("fecha,hora,momento,plato,kcal,proteinasG,carbohidratosG,grasasG", c[0])
        assertEquals("2026-12-05,08:00,desayuno,Avena,300,10,,", c[1])
        // El plato con comas va entre comillas.
        assertEquals("2026-12-05,13:30,almuerzo,\"Arroz, habichuelas y pollo\",650,,,", c[2])

        val p = ExportarCsv.csvPeso(listOf(Medida("2026-12-05", 80.25), Medida("2026-12-01", 81.0, 90.5))).lines()
        assertEquals("fecha,kg,cinturaCm", p[0])
        assertEquals("2026-12-01,81.00,90.50", p[1])
        assertEquals("2026-12-05,80.25,", p[2])
    }

    @Test
    fun `meta de proteina por peso`() {
        assertEquals(128, Comidas.metaProteina(80, 1.6f))
        assertEquals(96, Comidas.metaProteina(80.0, 1.2f))
        assertEquals(160, Comidas.metaProteina(80, 2.0f))
        // Limites razonables.
        assertEquals(20, Comidas.metaProteina(5, 1.2f))
        assertEquals(400, Comidas.metaProteina(300, 2.0f))
        assertEquals(1.6f, Comidas.PROTEINA_DEFECTO)
    }

    @Test
    fun `linea del widget`() {
        assertNull(PandaWidget.lineaComida(0, -500))
        val l = PandaWidget.lineaComida(950, 150)!!
        assertTrue(l, l.contains("950 kcal"))
        assertTrue(l, l.endsWith("+150"))
        assertTrue(PandaWidget.lineaComida(300, -166)!!.endsWith("-166"))
    }

    @Test
    fun `novedades pendientes`() {
        // Venia de la 0.2.8 (58) y abre la 0.2.10 (60): ve 0.2.10 y 0.2.9, la mas nueva primero.
        assertEquals(listOf("0.2.10", "0.2.9"), Novedades.pendientes(58, 60).map { it.versionName })
        // Ya vista: nada.
        assertTrue(Novedades.pendientes(60, 60).isEmpty())
        // Como mucho 3.
        assertEquals(3, Novedades.pendientes(0, 60).size)
        // Las entradas van de la mas nueva a la mas vieja y sin repetir.
        val codigos = Novedades.LISTA.map { it.versionCode }
        assertEquals(codigos.sortedDescending(), codigos)
        assertEquals(codigos.size, codigos.toSet().size)
        assertEquals(BuildConfig.VERSION_CODE, codigos.first())
        Novedades.LISTA.forEach { assertTrue(it.puntos().isNotEmpty()) }
    }
}
