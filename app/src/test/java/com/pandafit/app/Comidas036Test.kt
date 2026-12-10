// ============================================================================
//  Panda Fit - Comidas036Test.kt
//  0.3.6: calcular con IA lo que el usuario escribe que comio.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.Comidas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Comidas036Test {

    @Test
    fun `el mensaje lleva lo que comio, el json y el idioma`() {
        val p = Comidas.promptTexto("  2 panes, un vaso de jugo y una sopa ", "español")
        assertTrue(p.contains("Lo que comió: 2 panes, un vaso de jugo y una sopa\n"))
        assertTrue(p.contains("\"kcal\""))
        assertTrue(p.contains("en español"))
    }

    @Test
    fun `una descripcion enorme se recorta`() {
        val p = Comidas.promptTexto("x".repeat(1_000), "español")
        assertTrue(p.contains("x".repeat(300)))
        assertTrue(!p.contains("x".repeat(301)))
    }

    @Test
    fun `se lee la respuesta con desglose`() {
        val r = """```json
{"plato": "Pan, jugo y sopa", "kcal": 620, "proteinas_g": 22, "carbohidratos_g": 95, "grasas_g": 14, "nota": "2 panes ≈ 160; jugo ≈ 120; sopa ≈ 340"}
```"""
        val e = Comidas.interpretar(r)!!
        assertEquals(620, e.kcal)
        assertEquals(22, e.proteinasG)
        assertEquals("2 panes ≈ 160; jugo ≈ 120; sopa ≈ 340", e.nota)
    }

    @Test
    fun `si no es comida no hay estimacion`() {
        assertNull(Comidas.interpretar("""{"plato": "", "kcal": 0}"""))
    }
}
