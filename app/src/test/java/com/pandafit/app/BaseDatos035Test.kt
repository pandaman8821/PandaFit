// ============================================================================
//  Panda Fit - BaseDatos035Test.kt
//  0.3.5: comidas, peso y entrenos en Room. Se prueba que no se pierda nada:
//  leer el texto viejo, fila <-> registro y la copia en el mismo formato.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.Medida
import com.pandafit.app.data.Peso
import com.pandafit.app.data.WorkoutHistory
import com.pandafit.app.data.db.ComidaEntity
import com.pandafit.app.data.db.EntrenoEntity
import com.pandafit.app.data.db.MedidaEntity
import com.pandafit.app.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BaseDatos035Test {

    private val comida = Comida(1_765_000_000_000, "2026-12-06", "13:05", "Arroz con pollo", 650, 35, 80, 18, "ALMUERZO")
    private val medida = Medida("2026-12-06", 81.4, 92.0)
    private val sesion = WorkoutSession(id = "abc", type = "Carrera", startedAt = 1_765_000_000_000, durationSeconds = 1800, distanceKm = 4.2, caloriesKcal = 310)

    @Test
    fun `comidas - texto viejo con campos desconocidos y fila ida y vuelta`() {
        val viejo = """[{"id":1,"fecha":"2026-12-01","hora":"08:00","plato":"Mangú","kcal":400,"campoFuturo":true}]"""
        val l = Comidas.leerLista(viejo)
        assertEquals("Mangú", l.single().plato)
        val fila = Comidas.aFila(comida)
        assertEquals(comida.id, fila.id)
        assertEquals("2026-12-06", fila.fecha)
        assertEquals(comida, Comidas.desdeFila(fila))
        assertNull(Comidas.desdeFila(ComidaEntity(1, "2026-12-06", "{roto")))
        assertEquals(listOf(comida), Comidas.leerLista(Comidas.exportarLista(listOf(comida))))
    }

    @Test
    fun `peso - fila ida y vuelta y el texto viejo sale ordenado`() {
        assertEquals(medida, Peso.desdeFila(Peso.aFila(medida)))
        assertNull(Peso.desdeFila(MedidaEntity("2026-12-06", "{roto")))
        val l = Peso.leerLista("""[{"fecha":"2026-12-05","kg":82.0},{"fecha":"2026-12-01","kg":83.0}]""")
        assertEquals(listOf("2026-12-01", "2026-12-05"), l.map { it.fecha })
        assertEquals(listOf(medida), Peso.leerLista(Peso.exportarLista(listOf(medida))))
    }

    @Test
    fun `entrenos - fila ida y vuelta, clave sin id y orden`() {
        val fila = WorkoutHistory.aFila(sesion)
        assertEquals("abc", fila.id)
        assertEquals(sesion.startedAt, fila.inicio)
        assertEquals(sesion, WorkoutHistory.desdeFila(fila))
        assertNull(WorkoutHistory.desdeFila(EntrenoEntity("x", 0, "{roto")))
        assertEquals("inicio-5", WorkoutHistory.clave(WorkoutSession(id = "", startedAt = 5)))
        val ordenadas = WorkoutHistory.ordenar(listOf(sesion.copy(id = "a", startedAt = 1), sesion.copy(id = "b", startedAt = 9)))
        assertEquals(listOf("b", "a"), ordenadas.map { it.id })
        assertEquals(listOf(sesion), WorkoutHistory.leerLista(WorkoutHistory.exportarLista(listOf(sesion))))
    }
}
