// ============================================================================
//  Panda Fit - BaseDatos034Test.kt
//  0.3.4: archivo de dias en Room. Se prueba lo que decide que no se pierda
//  nada: leer el formato viejo, fila <-> dia y la mezcla de dias.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.ArchivoDiario
import com.pandafit.app.data.PresionDia
import com.pandafit.app.data.ResumenDia
import com.pandafit.app.data.SuenoDia
import com.pandafit.app.data.db.DiaEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BaseDatos034Test {

    private val dia = ResumenDia(
        fecha = "2026-12-06", pasos = 8123, km = 5.9, kcal = 310, pulsoMedio = 72,
        presiones = listOf(PresionDia(118, 76, 600)), spo2 = 97, vasosAgua = 6,
        sueno = SuenoDia(profundoMin = 70, ligeroMin = 254, dormirMin = 1431, despertarMin = 315)
    )

    @Test
    fun `lee el texto viejo de panda_archivo, con campos desconocidos`() {
        val viejo = """[{"fecha":"2026-11-30","pasos":5000,"campoFuturo":1},{"fecha":"2026-12-01","pasos":7000}]"""
        val l = ArchivoDiario.leerLista(viejo)
        assertEquals(2, l.size)
        assertEquals(5000, l[0].pasos)
        assertEquals("2026-12-01", l[1].fecha)
    }

    @Test
    fun `un dia va y vuelve de la fila sin perder nada`() {
        val fila = ArchivoDiario.aFila(dia)
        assertEquals("2026-12-06", fila.fecha)
        assertEquals(dia, ArchivoDiario.desdeFila(fila))
    }

    @Test
    fun `una fila danada no tumba la carga`() {
        assertNull(ArchivoDiario.desdeFila(DiaEntity("2026-12-06", "{roto")))
    }

    @Test
    fun `la copia exporta en el mismo formato que se lee`() {
        val l = listOf(dia, ResumenDia("2026-12-07", pasos = 10))
        assertEquals(l, ArchivoDiario.leerLista(ArchivoDiario.exportarLista(l)))
    }

    @Test
    fun `mezcla - lo nuevo gana, ordenado y sin tope de 400`() {
        val viejos = (0 until 450).map { i -> ResumenDia("2025-%03d".format(i), pasos = i) }
        val r = ArchivoDiario.fusionar(viejos, listOf(ResumenDia("2025-005", pasos = 99999), ResumenDia("2024-001")))
        assertEquals(451, r.size)
        assertEquals("2024-001", r.first().fecha)
        assertEquals(99999, r.first { it.fecha == "2025-005" }.pasos)
    }
}
