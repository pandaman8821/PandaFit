// ============================================================================
//  Panda Fit - Novedades025Test.kt
//  0.2.5: recuperacion diaria, lectura de la estimacion de comidas por foto,
//  retos con amigos por codigo y plan local que se adapta a la recuperacion.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.FitnessEngine
import com.pandafit.app.data.AvanceAmigo
import com.pandafit.app.data.CodigoPandaRetos
import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.FactoresRecuperacion
import com.pandafit.app.data.NivelRecuperacion
import com.pandafit.app.data.Recuperacion
import com.pandafit.app.data.ResumenDia
import com.pandafit.app.data.RetoGuardado
import com.pandafit.app.data.RetosAmigos
import com.pandafit.app.data.SuenoDia
import com.pandafit.app.data.TipoRetoAmigos
import com.pandafit.app.data.model.DailyMetrics
import com.pandafit.app.data.model.MetricSeries
import com.pandafit.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

class Novedades025Test {

    private val hoy = LocalDate.of(2026, 12, 10)
    private val zona = ZoneId.of("UTC")

    @Test
    fun `la recuperacion junta sueno, pulso y esfuerzo`() {
        // Meta de sueno cumplida, pulso en su media y un dia normal -> 100.
        val perfecta = Recuperacion.calcular(
            FactoresRecuperacion(suenoMin = 480, metaSuenoMin = 480, pulsoReposo = 58, pulsoBase = 58, esfuerzoAyer = 0.6)
        )!!
        assertEquals(100, perfecta.puntos)
        assertEquals(NivelRecuperacion.ALTA, perfecta.nivel)
        // 6 h de 8 (75), pulso +5 (60), ayer muy duro (44): 0,45*75 + 0,35*60 + 0,2*44 = 63,55 -> 64.
        val cansada = Recuperacion.calcular(
            FactoresRecuperacion(suenoMin = 360, metaSuenoMin = 480, pulsoReposo = 63, pulsoBase = 58, esfuerzoAyer = 2.4)
        )!!
        assertEquals(64, cansada.puntos)
        assertEquals(NivelRecuperacion.MEDIA, cansada.nivel)
        // Sin sueno ni pulso no se inventa nada.
        assertNull(Recuperacion.calcular(FactoresRecuperacion(esfuerzoAyer = 1.0)))
        // Solo sueno: 4 h de 8 -> 50.
        assertEquals(50, Recuperacion.calcular(FactoresRecuperacion(suenoMin = 240, metaSuenoMin = 480))!!.puntos)
        assertEquals(NivelRecuperacion.BAJA, Recuperacion.nivel(49))
    }

    @Test
    fun `recuperacion de hoy con el archivo y los entrenos de ayer`() {
        val dias = (1..10).map { n ->
            ResumenDia(hoy.minusDays(n.toLong()).toString(), pasos = 8_000, metaPasos = 10_000, pulsoMin = if (n <= 5) 56 else 60)
        } + ResumenDia(hoy.toString(), pulsoMin = 60, sueno = SuenoDia(profundoMin = 120, ligeroMin = 300))
        // Media del pulso en reposo: mediana de cinco 56 y cinco 60 = 58.
        assertEquals(58, Recuperacion.pulsoBase(dias, hoy))
        val ayerTarde = hoy.minusDays(1).atStartOfDay(zona).plusHours(18).toInstant().toEpochMilli()
        val sesiones = listOf(WorkoutSession(id = "a", startedAt = ayerTarde, durationSeconds = 45 * 60))
        val r = Recuperacion.deHoy(dias, sesiones, metaSuenoHoras = 8f, hoy = hoy, zona = zona)!!
        // Sueno 7 h de 8 con 28 % profundo (93), pulso +2 (84), ayer 8.000 pasos + 45 min (90) -> 89.
        assertEquals(93, r.puntosSueno)
        assertEquals(84, r.puntosPulso)
        assertEquals(90, r.puntosEsfuerzo)
        assertEquals(89, r.puntos)
        assertEquals(NivelRecuperacion.ALTA, r.nivel)
        assertTrue(Recuperacion.textoIa(r).startsWith("Recuperación de hoy: 89/100 (alta)"))
        assertNull(Recuperacion.deHoy(emptyList(), emptyList(), 8f, hoy, zona))
    }

    @Test
    fun `lee la estimacion de la IA aunque venga con adornos`() {
        val e = Comidas.interpretar(
            "```json\n{\"plato\": \"Arroz con pollo\", \"kcal\": 650, \"proteinas_g\": 35, \"carbohidratos_g\": \"70 g\", " +
                "\"grasas_g\": 18.6, \"nota\": \"Una ración normal\"}\n```"
        )!!
        assertEquals("Arroz con pollo", e.plato)
        assertEquals(650, e.kcal)
        assertEquals(35, e.proteinasG)
        assertEquals(70, e.carbohidratosG)
        assertEquals(19, e.grasasG)
        assertEquals("Una ración normal", e.nota)
        // Sin comida, sin JSON o sin kcal -> null.
        assertNull(Comidas.interpretar("{\"plato\": \"\", \"kcal\": 0}"))
        assertNull(Comidas.interpretar("No veo comida en la foto."))
        assertNull(Comidas.interpretar("{\"plato\": \"Ensalada\"}"))
        // El mensaje pide el idioma del telefono y lleva los detalles del usuario.
        val prompt = Comidas.promptFoto("media ración", idioma = "inglés")
        assertTrue(prompt.contains("en inglés"))
        assertTrue(prompt.contains("media ración"))
        val lista = listOf(
            Comida(1, "2026-12-10", "08:00", "Avena", 350),
            Comida(2, "2026-12-10", "14:00", "Arroz", 650),
            Comida(3, "2026-12-09", "20:00", "Pizza", 900)
        )
        assertEquals(1_000, Comidas.kcalDia(lista, "2026-12-10"))
    }

    @Test
    fun `el codigo del reto y del avance va y vuelve`() {
        val reto = RetosAmigos.nuevo(TipoRetoAmigos.PASOS, 7, "Semana fuerte ñ", "Ana", hoy = hoy, azar = Random(1))
        assertEquals(56_000, reto.objetivo)
        assertEquals(hoy.toString(), reto.inicio)
        assertEquals(hoy.plusDays(6).toString(), reto.fin)
        val codigo = RetosAmigos.codigo(reto)
        assertTrue(codigo.startsWith(RetosAmigos.PREFIJO_RETO))
        // Dentro de un mensaje de WhatsApp con texto alrededor.
        assertEquals(listOf<CodigoPandaRetos>(CodigoPandaRetos.Reto(reto)), RetosAmigos.leer("¡Te reto! Copia esto:\n\n$codigo\n\nSaludos"))
        val avance = AvanceAmigo(reto.id, "Luis", 41_250, 1_780_000_000_000L)
        assertEquals(
            listOf<CodigoPandaRetos>(CodigoPandaRetos.Avance(avance)),
            RetosAmigos.leer("Mi avance: " + RetosAmigos.codigo(avance))
        )
        // Basura o codigos rotos no cuelan.
        assertTrue(RetosAmigos.leer("PANDA-RETO:zzzz hola").isEmpty())
        assertTrue(RetosAmigos.leer("PANDA-RETO:" + "ab".repeat(20)).isEmpty())
    }

    @Test
    fun `cifra propia y tabla del reto`() {
        val reto = RetosAmigos.nuevo(TipoRetoAmigos.PASOS, 3, "", "Yo", hoy = hoy, azar = Random(2))
        val dias = listOf(
            ResumenDia(hoy.minusDays(1).toString(), pasos = 20_000),                 // antes del reto: no cuenta
            ResumenDia(hoy.toString(), pasos = 9_000, metaPasos = 8_000),
            ResumenDia(hoy.plusDays(1).toString(), pasos = 7_000, metaPasos = 8_000),
            ResumenDia(hoy.plusDays(3).toString(), pasos = 5_000)                    // despues del fin: no cuenta
        )
        assertEquals(16_000, RetosAmigos.valor(reto, dias, emptyList(), zona))
        assertEquals(1, RetosAmigos.valor(reto.copy(tipo = TipoRetoAmigos.DIAS_META), dias, emptyList(), zona))
        val dentro = hoy.atStartOfDay(zona).plusHours(9).toInstant().toEpochMilli()
        val fuera = hoy.minusDays(2).atStartOfDay(zona).toInstant().toEpochMilli()
        val sesiones = listOf(WorkoutSession(id = "1", startedAt = dentro), WorkoutSession(id = "2", startedAt = fuera))
        assertEquals(1, RetosAmigos.valor(reto.copy(tipo = TipoRetoAmigos.ENTRENOS), dias, sesiones, zona))
        val g = RetoGuardado(reto, listOf(AvanceAmigo(reto.id, "Ana", 18_000, 1L), AvanceAmigo(reto.id, "Luis", 9_000, 1L)))
        val tabla = RetosAmigos.tabla(g, 16_000, "Yo")
        assertEquals(listOf("Ana", "Yo", "Luis"), tabla.map { it.first })
        assertTrue(tabla[1].third)
        assertEquals(3, RetosAmigos.diasQueQuedan(reto, hoy))
        assertFalse(RetosAmigos.terminado(reto, hoy.plusDays(2)))
        assertTrue(RetosAmigos.terminado(reto, hoy.plusDays(3)))
    }

    @Test
    fun `el plan local baja la intensidad con la recuperacion baja`() {
        val today = DailyMetrics(steps = 9_000, stepGoal = 10_000, sleepHours = 7.5)
        val normal = FitnessEngine.localPlan(today, MetricSeries())
        val cansado = FitnessEngine.localPlan(today, MetricSeries(), recuperacion = 35)
        val lunesNormal = normal.days.first { it.day == "LUNES" }
        val lunesCansado = cansado.days.first { it.day == "LUNES" }
        assertEquals("Media", lunesNormal.intensity)
        assertEquals("Baja", lunesCansado.intensity)
        assertTrue(lunesCansado.totalMinutes <= lunesNormal.totalMinutes)
    }
}
