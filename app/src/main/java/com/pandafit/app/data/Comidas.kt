// ============================================================================
//  Panda Fit - Comidas.kt
//  0.2.5: REGISTRO DE COMIDAS (la pantalla solo esta en la version completa).
//  Cada comida guarda el plato, las kcal y, si las hay, proteinas,
//  carbohidratos y grasas. La estimacion por FOTO la hace la IA del usuario
//  (ai/FotoComida.kt); la foto NO se guarda. Se guarda en SharedPreferences
//  "panda_comidas" y entra en la copia de seguridad.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

@Serializable
data class Comida(
    /** Momento (ms) en que se apunto; sirve de identificador. */
    val id: Long,
    val fecha: String,   // yyyy-MM-dd
    val hora: String,    // HH:mm
    val plato: String,
    val kcal: Int,
    val proteinasG: Int? = null,
    val carbohidratosG: Int? = null,
    val grasasG: Int? = null,
    /** 0.2.7: nombre de [TipoComida] (null en las comidas antiguas: se deduce por la hora). */
    val tipo: String? = null
) {
    /** Tipo guardado o, si falta, el que toca por la hora. */
    fun tipoReal(): TipoComida =
        tipo?.let { t -> TipoComida.entries.firstOrNull { it.name == t } }
            ?: TipoComida.porHora(hora.substringBefore(':').toIntOrNull() ?: 12)
}

/** 0.2.7: momento del dia de cada comida. */
enum class TipoComida {
    DESAYUNO, ALMUERZO, MERIENDA, CENA;

    fun nombre(): String = when (this) {
        DESAYUNO -> Idioma.tr("Desayuno", "Breakfast", "Café da manhã", "Petit-déjeuner", "Colazione", "Frühstück")
        ALMUERZO -> Idioma.tr("Almuerzo", "Lunch", "Almoço", "Déjeuner", "Pranzo", "Mittagessen")
        MERIENDA -> Idioma.tr("Merienda", "Snack", "Lanche", "Goûter", "Merenda", "Snack")
        CENA -> Idioma.tr("Cena", "Dinner", "Jantar", "Dîner", "Cena", "Abendessen")
    }

    companion object {
        /** 4-10 desayuno, 11-15 almuerzo, 16-18 merienda, el resto cena. */
        fun porHora(h: Int): TipoComida = when (h) {
            in 4..10 -> DESAYUNO
            in 11..15 -> ALMUERZO
            in 16..18 -> MERIENDA
            else -> CENA
        }
    }
}

/** 0.2.7: suma de macros de un dia (solo de las comidas que los traen). */
data class MacrosDia(val proteinasG: Int, val carbohidratosG: Int, val grasasG: Int, val conMacros: Int)

/** Lo que devuelve la IA al mirar la foto. */
data class EstimacionComida(
    val plato: String,
    val kcal: Int,
    val proteinasG: Int? = null,
    val carbohidratosG: Int? = null,
    val grasasG: Int? = null,
    val nota: String? = null
)

class Comidas(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("panda_comidas", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Comida.serializer())
    private val _entradas = MutableStateFlow(cargar())

    /** Comidas apuntadas, de la mas antigua a la mas reciente. */
    val entradas: StateFlow<List<Comida>> = _entradas.asStateFlow()

    private val _meta = MutableStateFlow(prefs.getInt(K_META, META_DEFECTO).coerceIn(META_MIN, META_MAX))

    /** 0.2.7: meta diaria de kcal (la elige el usuario; entra en la copia). */
    val meta: StateFlow<Int> = _meta.asStateFlow()

    fun fijarMeta(kcal: Int) {
        val v = kcal.coerceIn(META_MIN, META_MAX)
        _meta.value = v
        runCatching { prefs.edit().putInt(K_META, v).apply() }
    }

    @Synchronized
    fun anadir(c: Comida) {
        guardar((_entradas.value + c).sortedBy { it.id }.takeLast(MAX))
    }

    @Synchronized
    fun borrar(id: Long) {
        guardar(_entradas.value.filterNot { it.id == id })
    }

    private fun guardar(lista: List<Comida>) {
        _entradas.value = lista
        runCatching { prefs.edit().putString(K, json.encodeToString(serializer, lista)).apply() }
    }

    private fun cargar(): List<Comida> = runCatching {
        prefs.getString(K, null)?.let { json.decodeFromString(serializer, it) }
    }.getOrNull().orEmpty()

    companion object {
        private const val K = "lista"
        private const val K_META = "meta_kcal"
        const val MAX = 400
        const val META_DEFECTO = 2000
        const val META_MIN = 800
        const val META_MAX = 6000

        /** Platos distintos mas recientes (sin repetir nombre), para volver a apuntarlos en un toque. */
        fun recientes(lista: List<Comida>, n: Int = 6): List<Comida> =
            lista.sortedByDescending { it.id }.distinctBy { it.plato.trim().lowercase() }.take(n)

        fun macrosDia(lista: List<Comida>, fecha: String): MacrosDia {
            val d = deDia(lista, fecha)
            return MacrosDia(
                proteinasG = d.sumOf { it.proteinasG ?: 0 },
                carbohidratosG = d.sumOf { it.carbohidratosG ?: 0 },
                grasasG = d.sumOf { it.grasasG ?: 0 },
                conMacros = d.count { it.proteinasG != null || it.carbohidratosG != null || it.grasasG != null }
            )
        }

        fun deDia(lista: List<Comida>, fecha: String): List<Comida> = lista.filter { it.fecha == fecha }

        fun kcalDia(lista: List<Comida>, fecha: String): Int = deDia(lista, fecha).sumOf { it.kcal }

        /** Instrucciones de sistema para la estimacion por foto. */
        fun sistema(): String =
            "Eres un nutricionista que estima comidas a partir de una foto. Respondes SOLO con un objeto JSON válido, sin texto alrededor."

        /** Mensaje que acompana a la foto. [detalle] = lo que anade el usuario (opcional). */
        fun promptFoto(detalle: String, idioma: String = Idioma.nombreParaIa()): String = buildString {
            appendLine("Mira la foto y estima la comida que se ve (la ración que aparece en la foto).")
            appendLine("Responde SOLO con este JSON, sin texto antes ni después:")
            appendLine("""{"plato": "nombre corto del plato", "kcal": 0, "proteinas_g": 0, "carbohidratos_g": 0, "grasas_g": 0, "nota": "una frase corta con lo que supusiste (ración, aceite, salsas)"}""")
            appendLine("""Usa números enteros. Si en la foto no hay comida, responde {"plato": "", "kcal": 0}.""")
            appendLine("""Escribe "plato" y "nota" en $idioma.""")
            if (detalle.isNotBlank()) appendLine("Detalles que da el usuario: ${detalle.trim().take(200)}")
        }

        /** Lee la respuesta de la IA (tolera ```json y numeros con texto). null si no hay comida. */
        fun interpretar(texto: String): EstimacionComida? {
            val i = texto.indexOf('{')
            val j = texto.lastIndexOf('}')
            if (i < 0 || j <= i) return null
            val obj = runCatching { Json.parseToJsonElement(texto.substring(i, j + 1)).jsonObject }.getOrNull() ?: return null
            val plato = (obj.texto("plato") ?: obj.texto("dish") ?: "").trim()
            val kcal = obj.entero("kcal", "calorias", "calories") ?: return null
            if (plato.isBlank() || kcal <= 0) return null
            return EstimacionComida(
                plato = plato.take(80),
                kcal = kcal.coerceAtMost(5_000),
                proteinasG = obj.entero("proteinas_g", "proteinas", "protein_g"),
                carbohidratosG = obj.entero("carbohidratos_g", "carbohidratos", "carbs_g"),
                grasasG = obj.entero("grasas_g", "grasas", "fat_g"),
                nota = obj.texto("nota")?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            )
        }

        private fun JsonObject.texto(k: String): String? = runCatching { this[k]?.jsonPrimitive?.contentOrNull }.getOrNull()

        private fun JsonObject.entero(vararg claves: String): Int? = claves.firstNotNullOfOrNull { k ->
            texto(k)?.let { v -> v.trim().toDoubleOrNull()?.roundToInt() ?: Regex("\\d+").find(v)?.value?.toIntOrNull() }
        }?.takeIf { it >= 0 }
    }
}
