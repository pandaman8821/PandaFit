// ============================================================================
//  Panda Fit - Novedades021Test.kt
//  0.2.1: exportar GPX, respuestas sugeridas del asistente y sueno del widget.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.Sugerencias
import com.pandafit.app.data.ResumenDia
import com.pandafit.app.data.SuenoDia
import com.pandafit.app.data.model.TrackPoint
import com.pandafit.app.data.model.WorkoutSession
import com.pandafit.app.share.ExportarGpx
import com.pandafit.app.widget.PandaWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Novedades021Test {

    private val ruta = listOf(
        TrackPoint(40.4168, -3.7038, timestamp = 1_764_489_600_000L, altitude = 650.5),
        TrackPoint(40.4170, -3.7030, timestamp = 1_764_489_660_000L),
        TrackPoint(40.4175, -3.7021, timestamp = 1_764_489_720_000L)
    )

    @Test
    fun `gpx valido con puntos, hora y tipo`() {
        val s = WorkoutSession(id = "a", type = "Carrera", startedAt = 1_764_489_600_000L, trackPoints = ruta)
        val gpx = ExportarGpx.gpx(s, "Carrera & <tarde>")!!
        assertTrue(gpx.startsWith("<?xml"))
        assertTrue(gpx.contains("xmlns=\"http://www.topografix.com/GPX/1/1\""))
        assertEquals(3, Regex("<trkpt ").findAll(gpx).count())
        assertTrue(gpx.contains("lat=\"40.4168000\" lon=\"-3.7038000\""))
        assertTrue(gpx.contains("<ele>650.5</ele>"))
        assertTrue(gpx.contains("<time>2025-11-30T08:00:00Z</time>"))
        assertTrue(gpx.contains("<type>running</type>"))
        assertTrue(gpx.contains("Carrera &amp; &lt;tarde&gt;"))      // nombre escapado
        assertTrue(gpx.trim().endsWith("</gpx>"))
    }

    @Test
    fun `sin ruta no hay gpx y el nombre de archivo es seguro`() {
        assertNull(ExportarGpx.gpx(WorkoutSession(trackPoints = ruta.take(1))))
        assertNull(ExportarGpx.gpx(WorkoutSession(trackPoints = listOf(TrackPoint(0.0, 0.0), TrackPoint(0.0, 0.0)))))
        val nombre = ExportarGpx.nombreArchivo(WorkoutSession(type = "Caminata rápida", startedAt = 1_764_489_600_000L))
        assertTrue(nombre.startsWith("PandaFit-Caminata-rapida-"))
        assertTrue(nombre.endsWith(".gpx"))
        assertEquals("cycling", ExportarGpx.tipoGpx("Bicicleta"))
        assertEquals("walking", ExportarGpx.tipoGpx("Caminata"))
    }

    @Test
    fun `las sugerencias se separan del texto`() {
        val (texto, opciones) = Sugerencias.extraer(
            "¿Te animas a 20 minutos hoy?\n[SUGERENCIAS: Sí, a las 19:00 | Mejor mañana | ¿Por qué 20?]"
        )
        assertEquals("¿Te animas a 20 minutos hoy?", texto)
        assertEquals(listOf("Sí, a las 19:00", "Mejor mañana", "¿Por qué 20?"), opciones)
    }

    @Test
    fun `sugerencias a medio llegar se ocultan y se limitan a tres`() {
        assertEquals("Hola", Sugerencias.sinEtiqueta("Hola\n[SUGEREN"))
        assertEquals("Hola", Sugerencias.sinEtiqueta("Hola [SUGERENCIAS: Sí | No"))
        val (_, opciones) = Sugerencias.extraer("x [SUGERENCIAS: a | b | a | c | d]")
        assertEquals(listOf("a", "b", "c"), opciones)
        val (sin, nada) = Sugerencias.extraer("Texto normal sin botones")
        assertEquals("Texto normal sin botones", sin)
        assertTrue(nada.isEmpty())
    }

    @Test
    fun `el widget muestra el sueno de hoy o el de ayer`() {
        val hoy = LocalDate.of(2026, 11, 30)
        val noche = SuenoDia(profundoMin = 100, ligeroMin = 320)
        assertEquals(420, PandaWidget.suenoAnoche(listOf(ResumenDia(hoy.toString(), sueno = noche)), hoy))
        assertEquals(420, PandaWidget.suenoAnoche(listOf(ResumenDia(hoy.minusDays(1).toString(), sueno = noche)), hoy))
        assertNull(PandaWidget.suenoAnoche(listOf(ResumenDia(hoy.minusDays(3).toString(), sueno = noche)), hoy))
        assertFalse(PandaWidget.suenoAnoche(emptyList(), hoy) != null)
    }
}
