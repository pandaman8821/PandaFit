// ============================================================================
//  Panda Fit - TraduccionTest.kt
//  0.1.9: lo que vive fuera de strings.xml (asistente sin clave, plan local,
//  informe PDF, selector de modelos) sale en el idioma del telefono.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.FitnessEngine
import com.pandafit.app.ai.Idioma
import com.pandafit.app.ai.ModelosChat
import com.pandafit.app.data.model.DailyMetrics
import com.pandafit.app.data.model.MetricSeries
import com.pandafit.app.share.InformePdf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TraduccionTest {

    private val idiomaOriginal = Locale.getDefault()
    @After fun restaurar() = Locale.setDefault(idiomaOriginal)

    private val hoy = DailyMetrics(dateKey = "2026-11-28", steps = 3000, stepGoal = 8000, sleepHours = 5.0, spo2 = 97)

    @Test
    fun `tr elige el idioma y cae en espanol si no lo conoce`() {
        assertEquals("Hi", Idioma.tr("Hola", "Hi", "Oi", "Salut", "Ciao", "Hallo", "en"))
        assertEquals("Hallo", Idioma.tr("Hola", "Hi", "Oi", "Salut", "Ciao", "Hallo", "de"))
        assertEquals("Hola", Idioma.tr("Hola", "Hi", "Oi", "Salut", "Ciao", "Hallo", "ja"))
    }

    @Test
    fun `dias y etiquetas del plan se traducen al mostrarlos`() {
        assertEquals("WEDNESDAY", Idioma.dia("MIÉRCOLES", "en"))
        assertEquals("WEDNESDAY", Idioma.dia("MIERCOLES", "en"))
        assertEquals("SAMSTAG", Idioma.dia("SÁBADO", "de"))
        assertEquals("LUNES", Idioma.dia("LUNES", "es"))
        assertEquals("Beginner", Idioma.etiqueta("Principiante", "en"))
        assertEquals("Faible", Idioma.etiqueta("Baja", "fr"))
        assertEquals("Otro", Idioma.etiqueta("Otro", "en"))
    }

    @Test
    fun `el asistente sin clave responde en ingles`() {
        Locale.setDefault(Locale.US)
        val saludo = FitnessEngine.charlaLocal("hello", hoy, hora = 9)
        assertNotNull(saludo)
        assertTrue(saludo!!.startsWith("Good morning"))
        assertTrue(FitnessEngine.charlaLocal("thanks", hoy, hora = 12)!!.contains("welcome"))
        val informe = FitnessEngine.analyze(hoy, MetricSeries(), 8f)
        assertTrue(informe.insights.any { it.title == "Short sleep" })
        assertTrue(informe.summary.startsWith("Panda Fit score"))
    }

    @Test
    fun `el plan local sale en aleman sin cambiar las claves guardadas`() {
        Locale.setDefault(Locale.GERMANY)
        val plan = FitnessEngine.localPlan(hoy, MetricSeries())
        assertTrue(plan.title.startsWith("Panda Aktiv"))
        assertEquals("LUNES", plan.days.first().day)          // clave en español
        assertEquals("Ganzkörperkraft", plan.days.first().focus)
        assertFalse(plan.rationale.contains("pasos"))
    }

    @Test
    fun `informe pdf y modelos en frances e italiano`() {
        Locale.setDefault(Locale.FRANCE)
        assertEquals("Élevée (stade 1)", InformePdf.clasificar(132, 78))
        assertEquals("Rapide et économique", ModelosChat.descripcion("gemini-3.5-flash-lite"))
        assertEquals("Veloce ed economico", ModelosChat.descripcion("gemini-3.5-flash-lite", "it"))
    }
}
