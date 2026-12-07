// ============================================================================
//  Panda Fit - Peso.kt
//  0.2.4: PESO Y MEDIDAS. Una entrada por dia (peso en kg y, opcional, la
//  cintura en cm). Entra en la copia de seguridad.
//  0.3.5: vive en la BASE DE DATOS (tabla "medidas", una fila por dia). Al
//  primer arranque se copia desde el texto viejo de "panda_peso" ->
//  "entradas", que queda de respaldo.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.data.db.MedidaEntity
import com.pandafit.app.data.db.MigracionPrefs
import com.pandafit.app.data.db.PandaDb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class Medida(val fecha: String, val kg: Double, val cinturaCm: Double? = null)

class Peso(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("panda_peso", Context.MODE_PRIVATE)
    private val dao = PandaDb.get(context).medidas()
    private val _entradas = MutableStateFlow(
        MigracionPrefs.cargar(
            TAG, prefs, K, ::leerLista,
            guardarTodos = { l -> dao.guardarTodas(l.map { aFila(it) }) },
            todos = { dao.todas().mapNotNull { desdeFila(it) } }
        )
    )
    val entradas: StateFlow<List<Medida>> = _entradas.asStateFlow()

    /** Anade o sustituye la medida de ese dia; la lista queda ordenada por fecha. */
    @Synchronized
    fun anadir(medida: Medida) {
        _entradas.value = insertar(_entradas.value, medida)
        val fila = aFila(medida)
        MigracionPrefs.escribir(TAG, "la medida") { dao.guardar(fila) }
    }

    @Synchronized
    fun borrar(fecha: String) {
        _entradas.value = _entradas.value.filterNot { it.fecha == fecha }
        MigracionPrefs.escribir(TAG, "el borrado") { dao.borrar(fecha) }
    }

    /** Para la copia de seguridad: todas las medidas en el formato de siempre. */
    fun exportar(): String = exportarLista(_entradas.value)

    companion object {
        private const val TAG = "Peso"
        /** Clave del texto viejo (respaldo desde 0.3.5; ya no se escribe). */
        const val K = "entradas"
        private val json = Json { ignoreUnknownKeys = true }
        private val serializer = ListSerializer(Medida.serializer())

        fun leerLista(texto: String): List<Medida> = json.decodeFromString(serializer, texto).sortedBy { it.fecha }
        fun exportarLista(lista: List<Medida>): String = json.encodeToString(serializer, lista)
        fun aFila(m: Medida): MedidaEntity = MedidaEntity(m.fecha, json.encodeToString(Medida.serializer(), m))
        fun desdeFila(f: MedidaEntity): Medida? =
            runCatching { json.decodeFromString(Medida.serializer(), f.datos) }.getOrNull()

        /** Inserta (o sustituye por fecha) y ordena. Funcion pura. */
        fun insertar(lista: List<Medida>, m: Medida): List<Medida> =
            (lista.filterNot { it.fecha == m.fecha } + m).sortedBy { it.fecha }

        /** Diferencia de peso entre la ultima y la primera medida (kg). null si hay menos de 2. */
        fun cambio(lista: List<Medida>): Double? =
            if (lista.size < 2) null else lista.last().kg - lista.first().kg

        /** Las ultimas n medidas (ya ordenadas por fecha). */
        fun ultimos(lista: List<Medida>, n: Int): List<Medida> = lista.takeLast(n.coerceAtLeast(0))
    }
}
