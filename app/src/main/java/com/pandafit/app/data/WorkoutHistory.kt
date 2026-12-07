// ============================================================================
//  Panda Fit - WorkoutHistory.kt
//  HISTORIAL LOCAL DE ENTRENAMIENTOS (v20). El recorrido se reduce a 200
//  puntos: basta para dibujarlo y ocupa poco.
//  0.3.5: vive en la BASE DE DATOS (tabla "entrenos", una fila por sesion) y
//  SIN el tope de 30 sesiones. Al primer arranque se copia desde el texto
//  viejo de "panda_entrenos" -> "sesiones", que queda de respaldo.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.data.db.EntrenoEntity
import com.pandafit.app.data.db.MigracionPrefs
import com.pandafit.app.data.db.PandaDb
import com.pandafit.app.data.model.WorkoutSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class WorkoutHistory(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("panda_entrenos", Context.MODE_PRIVATE)
    private val dao = PandaDb.get(context).entrenos()

    private val _sesiones = MutableStateFlow(
        MigracionPrefs.cargar(
            TAG, prefs, K, ::leerLista,
            guardarTodos = { l -> dao.guardarTodos(l.map { aFila(it) }) },
            todos = { dao.todos().mapNotNull { desdeFila(it) } }
        )
    )
    /** Sesiones guardadas, la mas reciente primero. */
    val sesiones: StateFlow<List<WorkoutSession>> = _sesiones.asStateFlow()

    @Synchronized
    fun anadir(sesion: WorkoutSession) {
        if (sesion.durationSeconds < 30) return        // pulsaciones sin querer: no se guardan
        val ligera = sesion.copy(trackPoints = reducir(sesion.trackPoints, 200))
        _sesiones.value = ordenar(listOf(ligera) + _sesiones.value.filterNot { clave(it) == clave(ligera) })
        val fila = aFila(ligera)
        MigracionPrefs.escribir(TAG, "el entreno") { dao.guardar(fila) }
    }

    @Synchronized
    fun borrar(id: String) {
        val claves = _sesiones.value.filter { it.id == id }.map { clave(it) }
        _sesiones.value = _sesiones.value.filterNot { it.id == id }
        MigracionPrefs.escribir(TAG, "el borrado") { claves.forEach { dao.borrar(it) } }
    }

    /** Para la copia de seguridad: todas las sesiones en el formato de siempre. */
    fun exportar(): String = exportarLista(_sesiones.value)

    companion object {
        private const val TAG = "WorkoutHistory"
        /** Clave del texto viejo (respaldo desde 0.3.5; ya no se escribe). */
        const val K = "sesiones"
        private val json = Json { ignoreUnknownKeys = true }
        private val serializer = ListSerializer(WorkoutSession.serializer())

        fun leerLista(texto: String): List<WorkoutSession> = json.decodeFromString(serializer, texto)
        fun exportarLista(lista: List<WorkoutSession>): String = json.encodeToString(serializer, lista)

        /** Clave de la fila: el id, o el inicio si una sesion vieja no lo tuviera. */
        fun clave(s: WorkoutSession): String = s.id.ifBlank { "inicio-${s.startedAt}" }
        fun aFila(s: WorkoutSession): EntrenoEntity =
            EntrenoEntity(clave(s), s.startedAt, json.encodeToString(WorkoutSession.serializer(), s))
        fun desdeFila(f: EntrenoEntity): WorkoutSession? =
            runCatching { json.decodeFromString(WorkoutSession.serializer(), f.datos) }.getOrNull()

        /** La mas reciente primero. */
        fun ordenar(l: List<WorkoutSession>): List<WorkoutSession> = l.sortedByDescending { it.startedAt }

        /** Deja como mucho [max] puntos, repartidos y conservando el primero y el ultimo. */
        fun <T> reducir(lista: List<T>, max: Int): List<T> {
            if (lista.size <= max || max < 2) return lista
            val paso = (lista.size - 1).toDouble() / (max - 1)
            // Redondeo (no truncado): con truncado el ultimo indice podia caer en
            // lastIndex - 1 y el recorrido perdia su punto final.
            return (0 until max).map { lista[Math.round(it * paso).toInt().coerceIn(0, lista.lastIndex)] }
        }

        /** Totales de las sesiones de los ultimos 7 dias: (sesiones, minutos, km, kcal). */
        fun resumenSemana(sesiones: List<WorkoutSession>, ahora: Long = System.currentTimeMillis()): Resumen {
            val desde = ahora - 7L * 24 * 3600 * 1000
            val semana = sesiones.filter { it.startedAt >= desde }
            return Resumen(
                sesiones = semana.size,
                minutos = semana.sumOf { it.durationSeconds } / 60,
                km = semana.sumOf { it.distanceKm },
                kcal = semana.sumOf { it.caloriesKcal }
            )
        }
    }

    data class Resumen(val sesiones: Int, val minutos: Int, val km: Double, val kcal: Int)
}
