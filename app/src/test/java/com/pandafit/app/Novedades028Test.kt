// ============================================================================
//  Panda Fit - Novedades028Test.kt
//  0.2.8: balance del dia, recordatorios de comida, comidas en la IA y
//  registro de errores.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.BalanceDia
import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.RecordatoriosComida
import com.pandafit.app.data.RegistroErrores
import com.pandafit.app.data.TipoComida
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class Novedades028Test {

    private fun comida(fecha: String, hora: String, plato: String, kcal: Int, tipo: TipoComida? = null) =
        Comida(id = (fecha + hora).hashCode().toLong(), fecha = fecha, hora = hora, plato = plato, kcal = kcal, tipo = tipo?.name)

    @Test
    fun `basal de Mifflin-St Jeor`() {
        // Hombre 80 kg, 180 cm, 30 años: 800 + 1125 - 150 + 5 = 1780.
        assertEquals(1780, BalanceDia.basalDia(80, 180, 30, mujer = false))
        // Mujer 60 kg, 165 cm, 30 años: 600 + 1031,25 - 150 - 161 = 1320,25 -> 1320.
        assertEquals(1320, BalanceDia.basalDia(60, 165, 30, mujer = true))
    }

    @Test
    fun `balance reparte el basal y no cuenta dos veces los pasos del entreno`() {
        // Mediodia: medio basal (890). Pasos 10000 -> 460 kcal.
        // Entreno de bici (300 kcal, 0 pasos) suma 300; caminata (200 kcal, 4000 pasos = 184) suma solo 16.
        val b = BalanceDia.calcular(
            comido = 1500, basalDia = 1780, minutoDelDia = 720, kcalPasos = 460,
            entrenos = listOf(300 to 0, 200 to 4000)
        )
        assertEquals(890, b.basal)
        assertEquals(776, b.activo)
        assertEquals(1666, b.gastado)
        assertEquals(-166, b.balance)
        // A las 00:00 no se ha gastado basal todavia.
        assertEquals(0, BalanceDia.calcular(0, 1780, 0, 0).gastado)
    }

    @Test
    fun `recordatorio solo en su franja, si falta esa comida y una vez`() {
        val hoy = LocalDate.of(2026, 12, 5)
        val ayer = comida("2026-12-04", "13:00", "Arroz", 600)
        val a = LocalDateTime.of(2026, 12, 5, 9, 45)
        assertEquals(TipoComida.DESAYUNO, RecordatoriosComida.cualToca(listOf(ayer), a, emptySet()))
        // Ya avisado hoy: no se repite.
        assertNull(RecordatoriosComida.cualToca(listOf(ayer), a, setOf(TipoComida.DESAYUNO)))
        // Ya apuntado el desayuno: no avisa.
        val desayuno = comida(hoy.toString(), "08:30", "Avena", 300)
        assertNull(RecordatoriosComida.cualToca(listOf(ayer, desayuno), a, emptySet()))
        // Fuera de franja (12:00) y merienda nunca avisa.
        assertNull(RecordatoriosComida.cualToca(listOf(ayer), LocalDateTime.of(2026, 12, 5, 12, 0), emptySet()))
        assertNull(RecordatoriosComida.cualToca(listOf(ayer), LocalDateTime.of(2026, 12, 5, 17, 0), emptySet()))
        assertEquals(TipoComida.CENA, RecordatoriosComida.cualToca(listOf(ayer), LocalDateTime.of(2026, 12, 5, 21, 0), emptySet()))
        // Quien no apunto nada en 7 dias no recibe avisos.
        val viejo = comida("2026-11-20", "13:00", "Arroz", 600)
        assertNull(RecordatoriosComida.cualToca(listOf(viejo), a, emptySet()))
    }

    @Test
    fun `la IA recibe platos, momento, meta y balance`() {
        val hoy = listOf(
            comida("2026-12-05", "08:00", "Avena", 300).copy(proteinasG = 10, carbohidratosG = 50, grasasG = 6),
            comida("2026-12-05", "13:30", "Arroz con pollo", 650)
        )
        val b = BalanceDia.calcular(950, 1800, 840, 300)
        val t = Comidas.textoIa(hoy, 2000, b)
        assertTrue(t, t.contains("950 de una meta de 2000"))
        assertTrue(t, t.contains("desayuno: 08:00 Avena (300 kcal)"))
        assertTrue(t, t.contains("almuerzo: 13:30 Arroz con pollo (650 kcal)"))
        assertTrue(t, t.contains("proteínas 10 g"))
        assertTrue(t, t.contains("déficit de"))
        val semana = Comidas.textoIaSemana(
            listOf(comida("2026-12-04", "13:00", "A", 1800), comida("2026-12-03", "13:00", "B", 2200)), LocalDate.of(2026, 12, 5)
        )
        assertEquals("Comidas de los últimos 7 días: 2 días apuntados, media de 2000 kcal al día.", semana)
        assertNull(Comidas.textoIaSemana(emptyList(), LocalDate.of(2026, 12, 5)))
    }

    @Test
    fun `registro de errores cuenta entradas y recorta por el principio`() {
        val e1 = RegistroErrores.entrada("Prueba", IllegalStateException("boom"), null, "0.2.8", cuando = LocalDateTime.of(2026, 12, 5, 10, 0))
        assertTrue(e1, e1.startsWith("=== 2026-12-05 10:00:00 · Prueba"))
        assertTrue(e1, e1.contains("IllegalStateException: boom"))
        val muchas = (1..50).joinToString("") { RegistroErrores.entrada("E$it", null, "x".repeat(100), "0.2.8") }
        assertEquals(50, RegistroErrores.cuantos(muchas))
        val corto = RegistroErrores.recortar(muchas, 2_000)
        assertTrue(corto.length <= 2_000)
        assertTrue(corto.startsWith("=== "))
        assertTrue(corto.contains("E50"))
    }
}
