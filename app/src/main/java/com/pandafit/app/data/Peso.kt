// ============================================================================
//  Panda Fit - Peso.kt
//  0.2.4: PESO Y MEDIDAS. Una entrada por dia (peso en kg y, opcional, la
//  cintura en cm). Se guarda en SharedPreferences "panda_peso" y entra en la
//  copia de seguridad.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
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
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Medida.serializer())
    private val _entradas = MutableStateFlow(cargar())
    val entradas: StateFlow<List<Medida>> = _entradas.asStateFlow()

    /** Anade o sustituye la medida de ese dia; la lista queda ordenada por fecha. */
    @Synchronized
    fun anadir(medida: Medida) {
        guardar(insertar(_entradas.value, medida))
    }

    @Synchronized
    fun borrar(fecha: String) {
        guardar(_entradas.value.filterNot { it.fecha == fecha })
    }

    private fun guardar(lista: List<Medida>) {
        _entradas.value = lista
        runCatching { prefs.edit().putString(K, json.encodeToString(serializer, lista)).apply() }
    }

    private fun cargar(): List<Medida> = runCatching {
        prefs.getString(K, null)?.let { json.decodeFromString(serializer, it) }
    }.getOrNull().orEmpty()

    companion object {
        private const val K = "entradas"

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
