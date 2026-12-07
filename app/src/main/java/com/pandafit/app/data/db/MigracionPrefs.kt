// ============================================================================
//  Panda Fit - MigracionPrefs.kt
//  0.3.5: piezas comunes para pasar una lista guardada como texto JSON en
//  SharedPreferences a la base de datos (lo mismo que hizo el archivo de dias
//  en la 0.3.4):
//   - Al primer arranque se copia la lista vieja a su tabla y se marca
//     "migrado_room" en ese mismo archivo de preferencias.
//   - El texto viejo NO se borra: queda de respaldo (ya no se actualiza).
//   - Si la base de datos falla al leer, se muestra el respaldo viejo.
//   - Las escrituras van en orden, de una en una, fuera del hilo principal.
// ============================================================================
package com.pandafit.app.data.db

import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object MigracionPrefs {
    /** Marca, dentro de cada archivo de preferencias, de que su lista ya esta en la base de datos. */
    const val K_MIGRADO = "migrado_room"

    /** Cola unica de escritura (en orden y de una en una). */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val escritor = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    fun escribir(tag: String, que: String, bloque: suspend () -> Unit) {
        escritor.launch { runCatching { bloque() }.onFailure { Log.e(tag, "No se pudo guardar $que", it) } }
    }

    /**
     * Carga una lista de la base de datos, migrando antes el texto viejo de
     * [prefs] -> [clave] si todavia no se hizo.
     */
    fun <T> cargar(
        tag: String,
        prefs: SharedPreferences,
        clave: String,
        leerTexto: (String) -> List<T>,
        guardarTodos: suspend (List<T>) -> Unit,
        todos: suspend () -> List<T>
    ): List<T> = runCatching {
        runBlocking(Dispatchers.IO) {
            if (!prefs.getBoolean(K_MIGRADO, false)) {
                prefs.getString(clave, null)?.let { viejo ->
                    // Texto viejo danado = lista vacia (antes tambien se cargaba vacia).
                    val lista = runCatching { leerTexto(viejo) }.getOrDefault(emptyList())
                    guardarTodos(lista)
                    Log.i(tag, "Migrados ${lista.size} registros a la base de datos")
                }
                prefs.edit().putBoolean(K_MIGRADO, true).commit()
            }
            todos()
        }
    }.onFailure { Log.e(tag, "No se pudo leer la base de datos", it) }
        .getOrElse { runCatching { prefs.getString(clave, null)?.let(leerTexto) }.getOrNull().orEmpty() }
}
