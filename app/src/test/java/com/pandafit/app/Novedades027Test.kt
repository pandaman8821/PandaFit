// ============================================================================
//  Panda Fit - Novedades027Test.kt
//  0.2.7: comidas por momento del dia, platos recientes y macros del dia.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.TipoComida
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Novedades027Test {

    private fun comida(id: Long, hora: String, plato: String, kcal: Int, p: Int? = null, c: Int? = null, g: Int? = null, tipo: String? = null) =
        Comida(id = id, fecha = "2026-12-05", hora = hora, plato = plato, kcal = kcal, proteinasG = p, carbohidratosG = c, grasasG = g, tipo = tipo)

    @Test
    fun `el momento del dia sale de la hora`() {
        assertEquals(TipoComida.CENA, TipoComida.porHora(2))
        assertEquals(TipoComida.DESAYUNO, TipoComida.porHora(4))
        assertEquals(TipoComida.DESAYUNO, TipoComida.porHora(10))
        assertEquals(TipoComida.ALMUERZO, TipoComida.porHora(11))
        assertEquals(TipoComida.ALMUERZO, TipoComida.porHora(15))
        assertEquals(TipoComida.MERIENDA, TipoComida.porHora(16))
        assertEquals(TipoComida.CENA, TipoComida.porHora(19))
    }

    @Test
    fun `el tipo guardado manda y las comidas viejas lo deducen`() {
        assertEquals(TipoComida.MERIENDA, comida(1, "08:00", "Batido", 200, tipo = "MERIENDA").tipoReal())
        assertEquals(TipoComida.ALMUERZO, comida(2, "13:30", "Arroz", 600).tipoReal())
        // Un valor raro no rompe: se deduce por la hora.
        assertEquals(TipoComida.CENA, comida(3, "21:00", "Sopa", 300, tipo = "BRUNCH").tipoReal())
    }

    @Test
    fun `las comidas guardadas antes de la 0_2_7 se siguen leyendo`() {
        val viejo = """[{"id":1,"fecha":"2026-12-01","hora":"09:15","plato":"Mangú","kcal":450}]"""
        val lista = Json { ignoreUnknownKeys = true }.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(Comida.serializer()), viejo
        )
        assertNull(lista[0].tipo)
        assertEquals(TipoComida.DESAYUNO, lista[0].tipoReal())
    }

    @Test
    fun `recientes sin repetir plato y el mas nuevo primero`() {
        val lista = listOf(
            comida(1, "08:00", "Avena", 300),
            comida(2, "13:00", "Arroz con pollo", 650),
            comida(3, "20:00", "avena ", 320),
            comida(4, "21:00", "Ensalada", 150)
        )
        val r = Comidas.recientes(lista, n = 6)
        assertEquals(listOf("Ensalada", "avena ", "Arroz con pollo"), r.map { it.plato })
        assertEquals(320, r[1].kcal)
        assertEquals(2, Comidas.recientes(lista, n = 2).size)
    }

    @Test
    fun `macros del dia suman solo lo que hay`() {
        val lista = listOf(
            comida(1, "08:00", "Huevos", 220, p = 18, c = 2, g = 15),
            comida(2, "13:00", "Arroz", 400, p = 8, c = 85),
            comida(3, "16:00", "Fruta", 90),
            comida(4, "20:00", "Otro día", 500, p = 50).copy(fecha = "2026-12-04")
        )
        val m = Comidas.macrosDia(lista, "2026-12-05")
        assertEquals(26, m.proteinasG)
        assertEquals(87, m.carbohidratosG)
        assertEquals(15, m.grasasG)
        assertEquals(2, m.conMacros)
    }
}
