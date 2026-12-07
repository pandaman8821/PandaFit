// ============================================================================
//  Panda Fit - ArchivoDiario.kt
//  v26: ARCHIVO DE DIAS (ultimos 400). Antes solo se guardaba el dia de hoy
//  (DayLog) y una cache de 7 dias. Ahora cada dia queda resumido en el telefono:
//  pasos, pulso (medio/min/max), TODAS las presiones medidas, SpO2, agua y el
//  sueno con sus fases. Lo usan: logros y retos, el analisis semanal del sueno,
//  el informe PDF mensual, la copia de seguridad y Health Connect.
//  Solo datos MEDIDOS (nunca los de ejemplo).
//
//  0.3.4: se guarda en la BASE DE DATOS (Room, data/db/PandaDb.kt), una fila
//  por dia y SIN tope de 400 dias. Antes todo el archivo era un unico texto
//  JSON en "panda_archivo" que se reescribia entero en cada cambio.
//  MIGRACION: al primer arranque se copian los dias de "panda_archivo" a la
//  base de datos y se marca "migrado_room". El texto viejo NO se borra: queda
//  como respaldo (ya no se actualiza).
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import android.util.Log
import com.pandafit.app.data.db.DiaEntity
import com.pandafit.app.data.db.PandaDb
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class PresionDia(val sistolica: Int, val diastolica: Int, val minuto: Int)

@Serializable
data class SuenoDia(
    val profundoMin: Int = 0,
    val ligeroMin: Int = 0,
    val despiertoMin: Int = 0,
    /** Minuto del dia en que se durmio / desperto (-1 si no se sabe). */
    val dormirMin: Int = -1,
    val despertarMin: Int = -1,
    /** Horas totales si solo se conoce el total (p. ej. Health Connect). */
    val horasTotal: Double = 0.0
) {
    val dormidoMin: Int get() = if (profundoMin + ligeroMin > 0) profundoMin + ligeroMin else (horasTotal * 60).toInt()
    val tieneFases: Boolean get() = profundoMin + ligeroMin > 0
}

@Serializable
data class ResumenDia(
    val fecha: String,                 // yyyy-MM-dd
    val pasos: Int = 0,
    val metaPasos: Int = 10_000,
    val km: Double = 0.0,
    val kcal: Int = 0,
    val pulsoMedio: Int = 0,
    val pulsoMin: Int = 0,
    val pulsoMax: Int = 0,
    val presiones: List<PresionDia> = emptyList(),
    val spo2: Int = 0,
    val vasosAgua: Int = 0,
    val sueno: SuenoDia? = null
)

class ArchivoDiario(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("panda_archivo", Context.MODE_PRIVATE)
    private val dao = PandaDb.get(context).dias()
    /** Escrituras en orden, de una en una, fuera del hilo principal. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val escritor = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private val _dias = MutableStateFlow(cargar())
    /** Dias guardados, del mas antiguo al mas reciente. */
    val dias: StateFlow<List<ResumenDia>> = _dias.asStateFlow()

    /** Sustituye (o crea) el resumen de un dia, conservando lo que ya tenia. */
    @Synchronized
    fun actualizar(fecha: String, cambio: (ResumenDia) -> ResumenDia) {
        val actual = _dias.value.firstOrNull { it.fecha == fecha } ?: ResumenDia(fecha)
        val nuevo = cambio(actual)
        if (nuevo == actual && _dias.value.any { it.fecha == fecha }) return
        _dias.value = fusionar(_dias.value, listOf(nuevo))
        val fila = aFila(nuevo)
        escritor.launch { runCatching { dao.guardar(fila) }.onFailure { Log.e(TAG, "No se pudo guardar el dia", it) } }
    }

    /** Para la copia de seguridad: todo el archivo como JSON (mismo formato que antes). */
    fun exportar(): String = exportarLista(_dias.value)

    /**
     * Restaura una copia (se mezcla: lo restaurado gana dia a dia). Escribe en
     * la base de datos ANTES de volver: tras restaurar la app se reinicia.
     */
    @Synchronized
    fun importar(texto: String): Int {
        val entrada = leerLista(texto)
        _dias.value = fusionar(_dias.value, entrada)
        // Por la misma cola que las demas escrituras (asi ninguna anterior la pisa) y esperando a que acabe.
        val filas = entrada.map { aFila(it) }
        var fallo: Throwable? = null
        runBlocking { escritor.launch { fallo = runCatching { dao.guardarTodos(filas) }.exceptionOrNull() }.join() }
        fallo?.let { throw it }  // la restauracion avisa del error en vez de reiniciar sin datos
        return entrada.size
    }

    /** Carga la base de datos (migrando antes el texto viejo si hace falta). */
    private fun cargar(): List<ResumenDia> = runCatching {
        runBlocking(Dispatchers.IO) {
            if (!prefs.getBoolean(K_MIGRADO, false)) migrar()
            dao.todos().mapNotNull { desdeFila(it) }
        }
    }.onFailure { Log.e(TAG, "No se pudo leer la base de datos", it) }
        // Si la base de datos falla, al menos se ve el respaldo viejo.
        .getOrElse { runCatching { leerLista(prefs.getString(K, null) ?: "[]") }.getOrDefault(emptyList()) }

    private suspend fun migrar() {
        val viejo = prefs.getString(K, null)
        if (viejo != null) {
            val lista = leerLista(viejo)
            dao.guardarTodos(lista.map { aFila(it) })
            Log.i(TAG, "Migrados ${lista.size} dias a la base de datos")
        }
        prefs.edit().putBoolean(K_MIGRADO, true).commit()
    }

    companion object {
        private const val TAG = "ArchivoDiario"
        /** Clave del texto viejo (respaldo desde 0.3.4; ya no se escribe). */
        private const val K = "dias"
        private const val K_MIGRADO = "migrado_room"

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
        private val serializer = ListSerializer(ResumenDia.serializer())

        fun leerLista(texto: String): List<ResumenDia> = json.decodeFromString(serializer, texto)
        fun exportarLista(lista: List<ResumenDia>): String = json.encodeToString(serializer, lista)

        fun aFila(d: ResumenDia): DiaEntity = DiaEntity(d.fecha, json.encodeToString(ResumenDia.serializer(), d))
        fun desdeFila(f: DiaEntity): ResumenDia? =
            runCatching { json.decodeFromString(ResumenDia.serializer(), f.datos) }.getOrNull()

        /** Mezcla dias: los de "nuevos" ganan; resultado ordenado por fecha, sin tope. */
        fun fusionar(actuales: List<ResumenDia>, nuevos: List<ResumenDia>): List<ResumenDia> {
            val porFecha = actuales.associateBy { it.fecha }.toMutableMap()
            nuevos.forEach { porFecha[it.fecha] = it }
            return porFecha.values.sortedBy { it.fecha }
        }

        /** Anade una presion si no estaba ya (misma cifra en el mismo minuto). */
        fun conPresion(lista: List<PresionDia>, p: PresionDia): List<PresionDia> =
            if (lista.any { it.sistolica == p.sistolica && it.diastolica == p.diastolica && kotlin.math.abs(it.minuto - p.minuto) <= 1 }) lista
            else (lista + p).sortedBy { it.minuto }.takeLast(48)
    }
}
