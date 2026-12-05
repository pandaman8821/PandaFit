// ============================================================================
//  Panda Fit - MenuDia.kt
//  0.3.1: MENU DEL DIA CON LA IA (solo version completa). Con la meta de kcal,
//  la meta de proteina, lo que ya comiste hoy y los platos que sueles apuntar,
//  la IA del usuario propone las comidas que faltan hoy (o las de manana si ya
//  ceno). Una sola peticion por toque; nada se guarda hasta que el usuario
//  apunta un plato.
// ============================================================================
package com.pandafit.app.ai

import com.pandafit.app.PandaFitApplication
import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.TipoComida
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

data class PlatoMenu(
    val tipo: TipoComida,
    val plato: String,
    val kcal: Int,
    val proteinasG: Int? = null,
    val carbohidratosG: Int? = null,
    val grasasG: Int? = null
)

data class MenuDia(val platos: List<PlatoMenu>, val nota: String?, val paraManana: Boolean)

/** Estado de la tarjeta (vive fuera de la pantalla: hacer scroll no cancela la peticion). */
data class EstadoMenu(
    val menu: MenuDia? = null,
    val pidiendo: Boolean = false,
    val aviso: String? = null,
    val apuntados: Set<String> = emptySet()
)

object MenuDiaIa {

    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _estado = MutableStateFlow(EstadoMenu())
    val estado: StateFlow<EstadoMenu> = _estado.asStateFlow()

    fun marcarApuntado(clave: String) {
        _estado.value = _estado.value.copy(apuntados = _estado.value.apuntados + clave)
    }

    /** Lanza la peticion (una a la vez). */
    fun lanzar(app: PandaFitApplication, metaProteina: Int?) {
        if (_estado.value.pidiendo) return
        _estado.value = _estado.value.copy(pidiendo = true, aviso = null)
        ambito.launch {
            val r = runCatching { pedir(app, metaProteina) }
            r.onSuccess { _estado.value = EstadoMenu(menu = it) }
                .onFailure {
                    com.pandafit.app.data.RegistroErrores.anotar(app, "Comidas: menú del día", it)
                    _estado.value = _estado.value.copy(
                        pidiendo = false,
                        aviso = it.message ?: Idioma.tr(
                            "No se pudo pedir el menú.", "Couldn't get the menu.", "Não foi possível pedir o cardápio.",
                            "Impossible d'obtenir le menu.", "Impossibile ottenere il menù.", "Menü konnte nicht geladen werden."
                        )
                    )
                }
        }
    }

    /**
     * Comidas que faltan hoy (desde la que toca por la hora). Si ya no queda
     * ninguna (de noche y con la cena apuntada), el menu es para manana.
     */
    fun quePlanear(hoy: List<Comida>, ahora: LocalTime): Pair<List<TipoComida>, Boolean> {
        val apuntadas = hoy.map { it.tipoReal() }.toSet()
        val desde = TipoComida.porHora(ahora.hour)
        // De madrugada (0-3 h) porHora da CENA: se planea el dia que empieza.
        val madrugada = ahora.hour < 4
        if (madrugada) return TipoComida.entries.toList() to false
        val faltan = TipoComida.entries.filter { it.ordinal >= desde.ordinal && it !in apuntadas }
        return if (faltan.isEmpty()) TipoComida.entries.toList() to true else faltan to false
    }

    fun sistema(): String =
        "Eres un nutricionista práctico. Propones comidas sencillas, baratas y fáciles de conseguir. " +
            "Respondes SOLO con un objeto JSON válido, sin texto alrededor."

    fun prompt(
        meta: Int, comidoHoy: Int, metaProteina: Int?, proteinaHoy: Int,
        tipos: List<TipoComida>, paraManana: Boolean, habituales: List<String>,
        idioma: String = Idioma.nombreParaIa()
    ): String = buildString {
        val disponibles = if (paraManana) meta else (meta - comidoHoy).coerceAtLeast(0)
        if (paraManana) {
            appendLine("Propón el menú de MAÑANA completo para una meta de $meta kcal.")
        } else {
            appendLine("Hoy ya comió $comidoHoy kcal de una meta de $meta kcal: le quedan $disponibles kcal.")
            appendLine("Propón SOLO estas comidas que faltan hoy: " + tipos.joinToString(", ") { it.name } + ".")
            if (disponibles < 150) appendLine("Le queda muy poco: propón opciones muy ligeras y dilo en la nota.")
        }
        if (metaProteina != null) {
            val falta = if (paraManana) metaProteina else (metaProteina - proteinaHoy).coerceAtLeast(0)
            appendLine("Meta de proteína: $metaProteina g al día (le faltan unos $falta g).")
        }
        if (habituales.isNotEmpty()) {
            appendLine("Platos que suele comer (úsalos como inspiración, que sea comida de su día a día): " + habituales.joinToString("; ") { it.take(60) })
        }
        appendLine("Responde SOLO con este JSON, sin texto antes ni después:")
        appendLine("""{"platos": [{"momento": "ALMUERZO", "plato": "nombre corto con cantidades", "kcal": 0, "proteinas_g": 0, "carbohidratos_g": 0, "grasas_g": 0}], "nota": "una frase corta con un consejo"}""")
        appendLine("\"momento\" es uno de: DESAYUNO, ALMUERZO, MERIENDA, CENA. Un plato por momento. Números enteros.")
        appendLine("La suma de kcal debe acercarse a lo que le queda, sin pasarse mucho.")
        appendLine("""Escribe "plato" y "nota" en $idioma.""")
    }

    /** Lee la respuesta (tolera ```json y numeros con texto). null si no sirve. */
    fun interpretar(texto: String, paraManana: Boolean): MenuDia? {
        val i = texto.indexOf('{')
        val j = texto.lastIndexOf('}')
        if (i < 0 || j <= i) return null
        val obj = runCatching { Json.parseToJsonElement(texto.substring(i, j + 1)).jsonObject }.getOrNull() ?: return null
        val lista = runCatching { obj["platos"]?.jsonArray }.getOrNull() ?: return null
        val platos = lista.mapNotNull { el ->
            val o = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            val tipo = o.texto("momento")?.trim()?.uppercase()?.let { m -> TipoComida.entries.firstOrNull { it.name == m } }
                ?: return@mapNotNull null
            val plato = o.texto("plato")?.trim().orEmpty()
            val kcal = o.entero("kcal") ?: return@mapNotNull null
            if (plato.isBlank() || kcal <= 0) return@mapNotNull null
            PlatoMenu(
                tipo, plato.take(160), kcal.coerceAtMost(3_000),
                o.entero("proteinas_g"), o.entero("carbohidratos_g"), o.entero("grasas_g")
            )
        }.distinctBy { it.tipo }.sortedBy { it.tipo.ordinal }
        if (platos.isEmpty()) return null
        return MenuDia(platos, obj.texto("nota")?.trim()?.take(200)?.takeIf { it.isNotEmpty() }, paraManana)
    }

    private fun JsonObject.texto(k: String): String? = runCatching { this[k]?.jsonPrimitive?.contentOrNull }.getOrNull()

    private fun JsonObject.entero(k: String): Int? =
        texto(k)?.let { v -> v.trim().toDoubleOrNull()?.roundToInt() ?: Regex("\\d+").find(v)?.value?.toIntOrNull() }?.takeIf { it >= 0 }

    /** IA a usar: la elegida si tiene clave; si no, cualquiera con clave. */
    fun proveedor(app: PandaFitApplication): AiProvider? =
        (listOf(app.preferences.aiProvider) + AiProvider.entries).distinct()
            .firstOrNull { !app.preferences.getApiKey(it).isNullOrBlank() }

    /** Pide el menu. Lanza una excepcion con un mensaje claro si falla. */
    suspend fun pedir(app: PandaFitApplication, metaProteina: Int?): MenuDia {
        val p = proveedor(app) ?: throw IllegalStateException(
            Idioma.tr(
                "Para el menú hace falta la clave de una IA. Añádela en los ajustes del asistente.",
                "The menu needs an AI key. Add it in the assistant settings.",
                "O cardápio precisa da chave de uma IA. Adicione-a nos ajustes do assistente.",
                "Le menu a besoin d'une clé d'IA. Ajoute-la dans les réglages de l'assistant.",
                "Il menù richiede la chiave di un'IA. Aggiungila nelle impostazioni dell'assistente.",
                "Für das Menü brauchst du einen KI-Schlüssel. Füge ihn in den Assistent-Einstellungen hinzu."
            )
        )
        val todas = app.comidas.entradas.value
        val hoy = Comidas.deDia(todas, LocalDate.now().toString())
        val (tipos, manana) = quePlanear(hoy, LocalTime.now())
        val peticion = AiRequest(
            systemInstruction = sistema(),
            turns = listOf(
                GeminiTurn(
                    fromUser = true,
                    text = prompt(
                        meta = app.comidas.meta.value,
                        comidoHoy = hoy.sumOf { it.kcal },
                        metaProteina = metaProteina,
                        proteinaHoy = hoy.sumOf { it.proteinasG ?: 0 },
                        tipos = tipos, paraManana = manana,
                        habituales = Comidas.recientes(todas, 10).map { it.plato }
                    )
                )
            ),
            temperature = 0.7f,
            maxOutputTokens = 4_000,
            rapido = true,
            // Modelo rapido del proveedor: los que razonan mucho (p. ej. deepseek-v4-pro)
            // pasaban de los 60 s de espera y el menu daba "timeout".
            model = p.defaultModel
        )
        val texto = app.aiClients.clientFor(p).chat(peticion)
        return interpretar(texto, manana) ?: throw IllegalStateException(
            Idioma.tr(
                "La IA no devolvió un menú válido. Prueba otra vez.",
                "The AI didn't return a valid menu. Try again.",
                "A IA não devolveu um cardápio válido. Tente de novo.",
                "L'IA n'a pas renvoyé de menu valide. Réessaie.",
                "L'IA non ha restituito un menù valido. Riprova.",
                "Die KI hat kein gültiges Menü geliefert. Versuch es noch mal."
            )
        )
    }
}
