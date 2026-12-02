// ============================================================================
//  Panda Fit - Novedades026Test.kt
//  0.2.6: zonas de pulso en el entreno, alertas de pulso y bateria, puntuacion
//  del sueno y tendencias de oxigeno y presion.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.AlertaPulso
import com.pandafit.app.data.AlertasReloj
import com.pandafit.app.data.Direccion
import com.pandafit.app.data.MotorEntreno
import com.pandafit.app.data.PresionDia
import com.pandafit.app.data.PuntuacionSueno
import com.pandafit.app.data.ResumenDia
import com.pandafit.app.data.Tendencias
import com.pandafit.app.data.ZonasPulso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Novedades026Test {

    @Test
    fun `zonas de pulso con FC max 220 - edad`() {
        assertEquals(190, ZonasPulso.fcMax(30))
        assertEquals(150, ZonasPulso.fcMax(80))     // 140 -> minimo 150
        assertEquals(210, ZonasPulso.fcMax(5))      // 215 -> maximo 210
        assertEquals(1, ZonasPulso.zona(100, 190))
        assertEquals(2, ZonasPulso.zona(120, 190))
        assertEquals(3, ZonasPulso.zona(140, 190))
        assertEquals(4, ZonasPulso.zona(160, 190))
        assertEquals(5, ZonasPulso.zona(180, 190))
        assertEquals(0, ZonasPulso.zona(0, 190))
    }

    @Test
    fun `el entreno cuenta el tiempo en cada zona solo con pulso reciente`() {
        val m = MotorEntreno("Fuerza", usaGps = false, autoPausa = false, fcMax = 190)
        repeat(3) { m.tic(1_000L * it, 140, pulsoReciente = true) }
        repeat(2) { m.tic(5_000L + it, 180, pulsoReciente = true) }
        m.tic(9_000L, 120, pulsoReciente = false)          // pulso viejo: no cuenta
        assertEquals(listOf(0, 0, 3, 0, 2), m.estado().zonasSeg)
        assertEquals(0, m.estado().zonaActual)
        assertEquals(6, m.estado().segundos)
    }

    @Test
    fun `alertas de pulso y de bateria`() {
        assertEquals(AlertaPulso.ALTO, AlertasReloj.evaluar(130, alto = 120, bajo = 40, enEntreno = false))
        assertEquals(AlertaPulso.BAJO, AlertasReloj.evaluar(38, alto = 120, bajo = 40, enEntreno = false))
        assertNull(AlertasReloj.evaluar(130, alto = 120, bajo = 40, enEntreno = true))   // entrenando: normal
        assertNull(AlertasReloj.evaluar(80, alto = 120, bajo = 40, enEntreno = false))
        assertNull(AlertasReloj.evaluar(0, alto = 120, bajo = 40, enEntreno = false))
        // Bateria: un aviso por descarga; se rearma al cargar por encima del 30 %.
        assertEquals(false to false, AlertasReloj.bateria(50, yaAvisada = false))
        assertEquals(true to true, AlertasReloj.bateria(15, yaAvisada = false))
        assertEquals(false to true, AlertasReloj.bateria(10, yaAvisada = true))
        assertEquals(false to false, AlertasReloj.bateria(35, yaAvisada = true))
        assertEquals(false to true, AlertasReloj.bateria(-1, yaAvisada = true))
    }

    @Test
    fun `puntuacion del sueno`() {
        assertEquals(100, PuntuacionSueno.calcular(480, 480, profundoMin = 120, despiertoMin = 0))
        // 4 h de 8 (25) + 10 % profundo (12) + 20 % despierto (0) = 37.
        assertEquals(37, PuntuacionSueno.calcular(240, 480, profundoMin = 24, despiertoMin = 60))
        // Sin fases: solo la duracion (7 h de 8 = 87,5 -> 88).
        assertEquals(88, PuntuacionSueno.calcular(420, 480, profundoMin = null, despiertoMin = null))
        assertNull(PuntuacionSueno.calcular(0, 480, 0, 0))
        assertEquals("excelente", PuntuacionSueno.etiqueta(90))
        assertEquals("buena", PuntuacionSueno.etiqueta(75))
        assertEquals("regular", PuntuacionSueno.etiqueta(55))
        assertEquals("mala", PuntuacionSueno.etiqueta(30))
    }

    @Test
    fun `tendencias de oxigeno y presion`() {
        val dias = listOf(
            ResumenDia("2026-11-01", spo2 = 99),                       // fuera del rango pedido
            ResumenDia("2026-11-20", spo2 = 97, presiones = listOf(PresionDia(120, 80, 480), PresionDia(130, 84, 1200))),
            ResumenDia("2026-11-22", spo2 = 0),                        // sin medida
            ResumenDia("2026-11-21", spo2 = 95)
        )
        assertEquals(listOf("2026-11-20" to 97, "2026-11-21" to 95), Tendencias.spo2(dias, "2026-11-10"))
        val presion = Tendencias.presion(dias, "2026-11-10")
        assertEquals(1, presion.size)
        assertEquals(125, presion[0].sistolica)
        assertEquals(82, presion[0].diastolica)
        assertEquals(Direccion.BAJA, Tendencias.direccion(listOf(96, 96, 97, 97, 94, 93, 93, 92), 1.0))
        assertEquals(Direccion.ESTABLE, Tendencias.direccion(listOf(120, 122, 121, 123), 5.0))
        assertEquals(Direccion.SUBE, Tendencias.direccion(listOf(118, 120, 131, 133), 5.0))
        assertNull(Tendencias.direccion(listOf(120, 121, 119), 5.0))
    }
}
