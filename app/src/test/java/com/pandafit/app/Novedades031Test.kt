// ============================================================================
//  Panda Fit - Novedades031Test.kt
//  0.3.1: temporizador de ayuno y menu del dia con la IA.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.MenuDiaIa
import com.pandafit.app.data.Ayuno
import com.pandafit.app.data.Comida
import com.pandafit.app.data.EstadoAyuno
import com.pandafit.app.data.TipoComida
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class Novedades031Test {

    private val h = EstadoAyuno.HORA_MS

    @Test
    fun `ayuno cuenta el tiempo y avisa una sola vez`() {
        val e = EstadoAyuno(inicioMs = 1_000_000L, horas = 16)
        assertEquals(1_000_000L + 16 * h, e.finMs)
        assertEquals(0.5f, Ayuno.progreso(e, e.inicioMs + 8 * h), 0.001f)
        assertEquals(1f, Ayuno.progreso(e, e.finMs + h), 0.001f)
        assertEquals(2 * h, Ayuno.restanteMs(e, e.finMs - 2 * h))
        assertEquals(0L, Ayuno.restanteMs(e, e.finMs + 1))
        assertEquals("15:05", Ayuno.formato(15 * h + 5 * 60_000L))
        assertEquals("0:00", Ayuno.formato(-5))
        // Antes de terminar no avisa; al terminar si; ya avisado ese ayuno, no.
        assertFalse(Ayuno.debeAvisar(e, e.finMs - 1, 0L))
        assertTrue(Ayuno.debeAvisar(e, e.finMs, 0L))
        assertFalse(Ayuno.debeAvisar(e, e.finMs + h, e.inicioMs))
        // Sin ayuno activo, nada.
        assertFalse(Ayuno.debeAvisar(EstadoAyuno(), Long.MAX_VALUE, 0L))
        assertEquals(0f, Ayuno.progreso(EstadoAyuno(), 5L))
    }

    @Test
    fun `historial de ayunos`() {
        val hist = Ayuno.leerHistorial("2026-12-03;970;16\nroto\n2026-12-04;800;16\n2026-12-05;845;14\n")
        assertEquals(3, hist.size)
        assertEquals(Triple("2026-12-04", 800, 16), hist[1])
        // 970 >= 960 si; 800 < 960 no; 845 >= 840 si.
        assertEquals(2, Ayuno.cumplidos(hist))
        assertEquals(listOf(14, 16, 18), Ayuno.PLANES)
    }

    private fun comida(hora: String, tipo: TipoComida) =
        Comida(id = hora.hashCode().toLong(), fecha = "2026-12-05", hora = hora, plato = "X", kcal = 400, tipo = tipo.name)

    @Test
    fun `que comidas planear`() {
        // 9:00 sin nada apuntado: todo el dia.
        assertEquals(TipoComida.entries.toList() to false, MenuDiaIa.quePlanear(emptyList(), LocalTime.of(9, 0)))
        // 13:00 con el desayuno apuntado: almuerzo, merienda y cena.
        assertEquals(
            listOf(TipoComida.ALMUERZO, TipoComida.MERIENDA, TipoComida.CENA) to false,
            MenuDiaIa.quePlanear(listOf(comida("08:00", TipoComida.DESAYUNO)), LocalTime.of(13, 0))
        )
        // 17:00 con merienda apuntada: solo la cena.
        assertEquals(
            listOf(TipoComida.CENA) to false,
            MenuDiaIa.quePlanear(listOf(comida("17:00", TipoComida.MERIENDA)), LocalTime.of(17, 30))
        )
        // 22:00 con la cena apuntada: menu de manana.
        assertEquals(
            TipoComida.entries.toList() to true,
            MenuDiaIa.quePlanear(listOf(comida("20:00", TipoComida.CENA)), LocalTime.of(22, 0))
        )
    }

    @Test
    fun `prompt del menu lleva meta, lo que queda y la proteina`() {
        val p = MenuDiaIa.prompt(
            meta = 2000, comidoHoy = 700, metaProteina = 128, proteinaHoy = 30,
            tipos = listOf(TipoComida.ALMUERZO, TipoComida.CENA), paraManana = false,
            habituales = listOf("Arroz con pollo", "Avena"), idioma = "español"
        )
        assertTrue(p, p.contains("le quedan 1300 kcal"))
        assertTrue(p, p.contains("ALMUERZO, CENA"))
        assertTrue(p, p.contains("le faltan unos 98 g"))
        assertTrue(p, p.contains("Arroz con pollo; Avena"))
        val m = MenuDiaIa.prompt(2000, 1800, null, 0, TipoComida.entries.toList(), true, emptyList(), "español")
        assertTrue(m, m.contains("MAÑANA"))
    }

    @Test
    fun `lee el menu de la IA`() {
        val r = MenuDiaIa.interpretar(
            """```json
            {"platos": [
              {"momento": "cena", "plato": "Pescado con ensalada", "kcal": "520 kcal", "proteinas_g": 40},
              {"momento": "ALMUERZO", "plato": "Arroz, habichuelas y pollo", "kcal": 750, "proteinas_g": 45, "carbohidratos_g": 90, "grasas_g": 18},
              {"momento": "OTRO", "plato": "Nada", "kcal": 100},
              {"momento": "CENA", "plato": "Repetida", "kcal": 300},
              {"momento": "MERIENDA", "plato": "", "kcal": 200}
            ], "nota": "Bebe agua."}
            ```""",
            paraManana = false
        )!!
        assertEquals(listOf(TipoComida.ALMUERZO, TipoComida.CENA), r.platos.map { it.tipo })
        assertEquals(520, r.platos[1].kcal)
        assertEquals("Pescado con ensalada", r.platos[1].plato)
        assertEquals(90, r.platos[0].carbohidratosG)
        assertEquals("Bebe agua.", r.nota)
        assertFalse(r.paraManana)
        assertNull(MenuDiaIa.interpretar("no sé", false))
        assertNull(MenuDiaIa.interpretar("""{"platos": []}""", false))
    }
}
