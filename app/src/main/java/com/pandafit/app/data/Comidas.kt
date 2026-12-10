// ============================================================================
//  Panda Fit - Comidas.kt
//  0.2.5: REGISTRO DE COMIDAS (la pantalla solo esta en la version completa).
//  Cada comida guarda el plato, las kcal y, si las hay, proteinas,
//  carbohidratos y grasas. La estimacion por FOTO la hace la IA del usuario
//  (ai/FotoComida.kt); la foto NO se guarda. Entra en la copia de seguridad.
//  0.3.5: las comidas viven en la BASE DE DATOS (tabla "comidas", una fila por
//  comida) y SIN tope de 400. Al primer arranque se copian desde el texto viejo
//  de "panda_comidas" -> "lista", que queda de respaldo. La meta de kcal y el
//  factor de proteina siguen en "panda_comidas".
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.db.ComidaEntity
import com.pandafit.app.data.db.MigracionPrefs
import com.pandafit.app.data.db.PandaDb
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
    private val dao = PandaDb.get(context).comidas()
    private val _entradas = MutableStateFlow(
        MigracionPrefs.cargar(
            TAG, prefs, K, ::leerLista,
            guardarTodos = { l -> dao.guardarTodas(l.map { aFila(it) }) },
            todos = { dao.todas().mapNotNull { desdeFila(it) } }
        )
    )

    /** Comidas apuntadas, de la mas antigua a la mas reciente. */
    val entradas: StateFlow<List<Comida>> = _entradas.asStateFlow()

    private val _meta = MutableStateFlow(prefs.getInt(K_META, META_DEFECTO).coerceIn(META_MIN, META_MAX))

    /** 0.2.7: meta diaria de kcal (la elige el usuario; entra en la copia). */
    val meta: StateFlow<Int> = _meta.asStateFlow()

    private val _factorProteina = MutableStateFlow(
        prefs.getFloat(K_PROTEINA, PROTEINA_DEFECTO).takeIf { it in FACTORES_PROTEINA } ?: PROTEINA_DEFECTO
    )

    /** 0.2.10: gramos de proteina por kg de peso (1,2 / 1,6 / 2,0). */
    val factorProteina: StateFlow<Float> = _factorProteina.asStateFlow()

    fun fijarFactorProteina(f: Float) {
        if (f !in FACTORES_PROTEINA) return
        _factorProteina.value = f
        runCatching { prefs.edit().putFloat(K_PROTEINA, f).apply() }
    }

    fun fijarMeta(kcal: Int) {
        val v = kcal.coerceIn(META_MIN, META_MAX)
        _meta.value = v
        runCatching { prefs.edit().putInt(K_META, v).apply() }
    }

    @Synchronized
    fun anadir(c: Comida) {
        _entradas.value = (_entradas.value.filterNot { it.id == c.id } + c).sortedBy { it.id }
        val fila = aFila(c)
        MigracionPrefs.escribir(TAG, "la comida") { dao.guardar(fila) }
    }

    @Synchronized
    fun borrar(id: Long) {
        _entradas.value = _entradas.value.filterNot { it.id == id }
        MigracionPrefs.escribir(TAG, "el borrado") { dao.borrar(id) }
    }

    /** Para la copia de seguridad: todas las comidas en el formato de siempre. */
    fun exportar(): String = exportarLista(_entradas.value)

    companion object {
        private const val TAG = "Comidas"
        /** Clave del texto viejo (respaldo desde 0.3.5; ya no se escribe). */
        const val K = "lista"
        private val jsonLista = Json { ignoreUnknownKeys = true }
        private val serializer = ListSerializer(Comida.serializer())

        fun leerLista(texto: String): List<Comida> = jsonLista.decodeFromString(serializer, texto)
        fun exportarLista(lista: List<Comida>): String = jsonLista.encodeToString(serializer, lista)
        fun aFila(c: Comida): ComidaEntity = ComidaEntity(c.id, c.fecha, jsonLista.encodeToString(Comida.serializer(), c))
        fun desdeFila(f: ComidaEntity): Comida? =
            runCatching { jsonLista.decodeFromString(Comida.serializer(), f.datos) }.getOrNull()

        private const val K_META = "meta_kcal"
        private const val K_PROTEINA = "proteina_g_kg"
        const val PROTEINA_DEFECTO = 1.6f
        val FACTORES_PROTEINA = listOf(1.2f, 1.6f, 2.0f)

        /** Meta diaria de proteina en gramos para [pesoKg] con [factor] g/kg. */
        fun metaProteina(pesoKg: Number, factor: Float): Int =
            (pesoKg.toDouble() * factor).roundToInt().coerceIn(20, 400)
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

        /** 0.2.8: comidas de hoy para la IA (en espanol: es contexto interno, no se muestra). */
        fun textoIa(hoy: List<Comida>, meta: Int, balance: Balance?, metaProteinaG: Int? = null): String = buildString {
            val m = MacrosDia(
                hoy.sumOf { it.proteinasG ?: 0 }, hoy.sumOf { it.carbohidratosG ?: 0 }, hoy.sumOf { it.grasasG ?: 0 },
                hoy.count { it.proteinasG != null || it.carbohidratosG != null || it.grasasG != null }
            )
            append("Comidas apuntadas hoy (estimaciones): ${hoy.sumOf { it.kcal }} de una meta de $meta kcal")
            if (m.conMacros > 0) append("; macros de las que los tienen: proteínas ${m.proteinasG} g, carbohidratos ${m.carbohidratosG} g, grasas ${m.grasasG} g")
            metaProteinaG?.let { append("; su meta de proteína es $it g al día") }
            appendLine(".")
            TipoComida.entries.forEach { t ->
                val de = hoy.filter { it.tipoReal() == t }
                if (de.isNotEmpty()) {
                    appendLine("- ${t.name.lowercase()}: " + de.joinToString("; ") { "${it.hora} ${it.plato} (${it.kcal} kcal)" })
                }
            }
            balance?.let { b ->
                append(
                    "Balance hasta ahora (estimado): comió ${b.comido} kcal, gastó ${b.gastado} kcal " +
                        "(basal ${b.basal} + actividad ${b.activo}) → " +
                        (if (b.balance >= 0) "superávit de ${b.balance}" else "déficit de ${-b.balance}") + " kcal."
                )
            }
        }.trimEnd()

        /** 0.2.8: media de kcal apuntadas los ultimos 7 dias (sin hoy). null si no hay dias. */
        fun textoIaSemana(lista: List<Comida>, hoy: java.time.LocalDate): String? {
            val dias = (1..7).map { hoy.minusDays(it.toLong()).toString() }.map { kcalDia(lista, it) }.filter { it > 0 }
            if (dias.isEmpty()) return null
            return "Comidas de los últimos 7 días: ${dias.size} días apuntados, media de ${dias.sum() / dias.size} kcal al día."
        }

        /** Instrucciones de sistema para la estimacion por foto. */
        fun sistema(): String =
            "Eres un nutricionista que estima comidas a partir de una foto. Respondes SOLO con un objeto JSON válido, sin texto alrededor."

        /** 0.3.6: instrucciones de sistema para estimar lo que el usuario escribe. */
        fun sistemaTexto(): String =
            "Eres un nutricionista que estima comidas a partir de lo que la persona cuenta que comió. Respondes SOLO con un objeto JSON válido, sin texto alrededor."

        /** Mensaje que acompana a la foto. [detalle] = lo que anade el usuario (opcional). */
        fun promptFoto(detalle: String, idioma: String = Idioma.nombreParaIa()): String = buildString {
            appendLine("Mira la foto y estima la comida que se ve (la ración que aparece en la foto).")
            appendLine("Responde SOLO con este JSON, sin texto antes ni después:")
            appendLine("""{"plato": "nombre corto del plato", "kcal": 0, "proteinas_g": 0, "carbohidratos_g": 0, "grasas_g": 0, "nota": "una frase corta con lo que supusiste (ración, aceite, salsas)"}""")
            appendLine("""Usa números enteros. Si en la foto no hay comida, responde {"plato": "", "kcal": 0}.""")
            appendLine("""Escribe "plato" y "nota" en $idioma.""")
            if (detalle.isNotBlank()) appendLine("Detalles que da el usuario: ${detalle.trim().take(200)}")
        }

        /**
         * 0.3.6: mensaje para estimar lo que el usuario ESCRIBE que comio
         * ("2 panes, un vaso de jugo y una sopa"). Mismo JSON que la foto: asi
         * se lee con [interpretar]. En "nota" va el desglose por alimento.
         */
        fun promptTexto(descripcion: String, idioma: String = Idioma.nombreParaIa()): String = buildString {
            appendLine("El usuario apuntó a mano lo que comió. Estima las calorías y los macros del TOTAL, respetando las cantidades que dice.")
            appendLine("Si no dice cantidad, supón una ración normal de un adulto. Piensa en comida casera latinoamericana si el plato lo es.")
            appendLine("Lo que comió: ${descripcion.trim().take(300)}")
            appendLine("Responde SOLO con este JSON, sin texto antes ni después:")
            appendLine("""{"plato": "resumen corto de lo que comió", "kcal": 0, "proteinas_g": 0, "carbohidratos_g": 0, "grasas_g": 0, "nota": "desglose corto: cada alimento con sus kcal aproximadas"}""")
            appendLine("""Usa números enteros. Si el texto no describe comida ni bebida, responde {"plato": "", "kcal": 0}.""")
            appendLine("""Escribe "plato" y "nota" en $idioma.""")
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
