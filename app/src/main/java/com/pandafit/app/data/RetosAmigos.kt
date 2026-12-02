// ============================================================================
//  Panda Fit - RetosAmigos.kt
//  0.2.5: RETOS CON AMIGOS SIN SERVIDOR. El reto viaja como un CODIGO de texto
//  ("PANDA-RETO:...") que se comparte por WhatsApp o donde sea; cada amigo lo
//  pega en su Panda Fit. El avance viaja igual ("PANDA-AVANCE:..."): al pegarlo
//  se actualiza la tabla del reto. Solo se comparte un apodo y una cifra.
//  El codigo va en hexadecimal: ni WhatsApp ni otras apps lo deforman.
//  Se guarda en SharedPreferences "panda_retos" (entra en la copia).
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.data.model.WorkoutSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.random.Random

enum class TipoRetoAmigos { PASOS, KM, ENTRENOS, DIAS_META }

@Serializable
data class RetoAmigos(
    @SerialName("i") val id: String,
    @SerialName("t") val titulo: String,
    @SerialName("k") val tipo: TipoRetoAmigos,
    /** Pasos, km, entrenos o dias con la meta cumplida. */
    @SerialName("o") val objetivo: Int,
    @SerialName("d") val inicio: String,   // yyyy-MM-dd
    @SerialName("f") val fin: String,      // yyyy-MM-dd (incluido)
    @SerialName("c") val creador: String
)

@Serializable
data class AvanceAmigo(
    @SerialName("r") val retoId: String,
    @SerialName("a") val apodo: String,
    @SerialName("v") val valor: Int,
    @SerialName("u") val actualizado: Long
)

@Serializable
data class RetoGuardado(val reto: RetoAmigos, val amigos: List<AvanceAmigo> = emptyList())

/** Lo que se encuentra al pegar un texto. */
sealed interface CodigoPandaRetos {
    data class Reto(val reto: RetoAmigos) : CodigoPandaRetos
    data class Avance(val avance: AvanceAmigo) : CodigoPandaRetos
}

class RetosAmigos(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("panda_retos", Context.MODE_PRIVATE)
    private val serializer = ListSerializer(RetoGuardado.serializer())
    private val _retos = MutableStateFlow(cargar())
    val retos: StateFlow<List<RetoGuardado>> = _retos.asStateFlow()

    /** Apodo que ven tus amigos (por defecto "Panda"). */
    var apodo: String
        get() = prefs.getString(K_APODO, null)?.takeIf { it.isNotBlank() } ?: "Panda"
        set(valor) {
            prefs.edit().putString(K_APODO, limpiarApodo(valor)).apply()
        }

    /** Anade el reto. false si ya lo tenias. */
    @Synchronized
    fun unirse(reto: RetoAmigos): Boolean {
        if (_retos.value.any { it.reto.id == reto.id }) return false
        guardar(_retos.value + RetoGuardado(reto))
        return true
    }

    /**
     * Apunta el avance de un amigo. null = no tienes ese reto; false = es tu
     * propio avance (mismo apodo); true = apuntado (o ya tenias uno mas nuevo).
     */
    @Synchronized
    fun apuntarAvance(a: AvanceAmigo): Boolean? {
        val g = _retos.value.firstOrNull { it.reto.id == a.retoId } ?: return null
        if (a.apodo.equals(apodo, ignoreCase = true)) return false
        val previo = g.amigos.firstOrNull { it.apodo.equals(a.apodo, ignoreCase = true) }
        if (previo != null && previo.actualizado >= a.actualizado) return true
        val amigos = g.amigos.filterNot { it.apodo.equals(a.apodo, ignoreCase = true) } + a
        guardar(_retos.value.map { if (it.reto.id == a.retoId) it.copy(amigos = amigos) else it })
        return true
    }

    @Synchronized
    fun borrar(id: String) {
        guardar(_retos.value.filterNot { it.reto.id == id })
    }

    private fun guardar(lista: List<RetoGuardado>) {
        _retos.value = lista
        runCatching { prefs.edit().putString(K_LISTA, JSON.encodeToString(serializer, lista)).apply() }
    }

    private fun cargar(): List<RetoGuardado> = runCatching {
        prefs.getString(K_LISTA, null)?.let { JSON.decodeFromString(serializer, it) }
    }.getOrNull().orEmpty()

    companion object {
        private const val K_LISTA = "lista"
        private const val K_APODO = "apodo"
        const val PREFIJO_RETO = "PANDA-RETO:"
        const val PREFIJO_AVANCE = "PANDA-AVANCE:"
        private val JSON = Json { ignoreUnknownKeys = true }
        private val PATRON = Regex("PANDA-(RETO|AVANCE):([0-9a-fA-F]{8,4000})")
        private const val LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val SALTOS = Regex("[\\r\\n\\t]")

        fun limpiarApodo(s: String): String = s.replace(SALTOS, " ").trim().take(20)

        /** Objetivo propuesto segun el tipo y los dias del reto. */
        fun objetivoSugerido(tipo: TipoRetoAmigos, dias: Int): Int = when (tipo) {
            TipoRetoAmigos.PASOS -> 8_000 * dias
            TipoRetoAmigos.KM -> 4 * dias
            TipoRetoAmigos.ENTRENOS -> (dias / 2).coerceAtLeast(1)
            TipoRetoAmigos.DIAS_META -> dias
        }

        /** Crea un reto que empieza [hoy] y dura [dias] dias (incluido hoy). */
        fun nuevo(
            tipo: TipoRetoAmigos,
            dias: Int,
            titulo: String,
            creador: String,
            hoy: LocalDate = LocalDate.now(),
            azar: Random = Random.Default
        ): RetoAmigos {
            val d = dias.coerceIn(1, 60)
            return RetoAmigos(
                id = (1..8).map { LETRAS[azar.nextInt(LETRAS.length)] }.joinToString(""),
                titulo = titulo.replace(SALTOS, " ").trim().take(40),
                tipo = tipo,
                objetivo = objetivoSugerido(tipo, d),
                inicio = hoy.toString(),
                fin = hoy.plusDays((d - 1).toLong()).toString(),
                creador = limpiarApodo(creador)
            )
        }

        private fun hex(s: String): String =
            s.toByteArray(Charsets.UTF_8).joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

        private fun deHex(s: String): String =
            String(s.chunked(2).map { it.toInt(16).toByte() }.toByteArray(), Charsets.UTF_8)

        fun codigo(r: RetoAmigos): String = PREFIJO_RETO + hex(JSON.encodeToString(RetoAmigos.serializer(), r))

        fun codigo(a: AvanceAmigo): String = PREFIJO_AVANCE + hex(JSON.encodeToString(AvanceAmigo.serializer(), a))

        /** Busca los codigos de Panda Fit dentro de un texto (p. ej. un mensaje de WhatsApp entero). */
        fun leer(texto: String): List<CodigoPandaRetos> = PATRON.findAll(texto).mapNotNull { m ->
            runCatching {
                val crudo = deHex(m.groupValues[2])
                if (m.groupValues[1] == "RETO") {
                    JSON.decodeFromString(RetoAmigos.serializer(), crudo).takeIf { valido(it) }?.let { CodigoPandaRetos.Reto(it) }
                } else {
                    JSON.decodeFromString(AvanceAmigo.serializer(), crudo).takeIf { valido(it) }
                        ?.let { CodigoPandaRetos.Avance(it.copy(apodo = limpiarApodo(it.apodo))) }
                }
            }.getOrNull()
        }.toList()

        fun valido(r: RetoAmigos): Boolean = runCatching {
            val i = LocalDate.parse(r.inicio)
            val f = LocalDate.parse(r.fin)
            r.id.length in 4..16 && r.objetivo in 1..10_000_000 && !f.isBefore(i) &&
                ChronoUnit.DAYS.between(i, f) <= 366 && r.creador.length <= 40 && r.titulo.length <= 80
        }.getOrDefault(false)

        fun valido(a: AvanceAmigo): Boolean =
            a.retoId.length in 4..16 && a.valor in 0..100_000_000 && limpiarApodo(a.apodo).isNotEmpty()

        /** Tu cifra en el reto, con tus dias archivados y tus entrenos. */
        fun valor(
            r: RetoAmigos,
            dias: List<ResumenDia>,
            sesiones: List<WorkoutSession>,
            zona: ZoneId = ZoneId.systemDefault()
        ): Int {
            val enRango = dias.filter { it.fecha >= r.inicio && it.fecha <= r.fin }
            return when (r.tipo) {
                TipoRetoAmigos.PASOS -> enRango.sumOf { it.pasos }
                TipoRetoAmigos.KM -> enRango.sumOf { it.km }.toInt()
                TipoRetoAmigos.ENTRENOS -> sesiones.count { s ->
                    val f = Instant.ofEpochMilli(s.startedAt).atZone(zona).toLocalDate().toString()
                    f >= r.inicio && f <= r.fin
                }
                TipoRetoAmigos.DIAS_META -> enRango.count { it.metaPasos > 0 && it.pasos >= it.metaPasos }
            }
        }

        fun terminado(r: RetoAmigos, hoy: LocalDate = LocalDate.now()): Boolean = hoy.toString() > r.fin

        fun diasQueQuedan(r: RetoAmigos, hoy: LocalDate = LocalDate.now()): Int = runCatching {
            ChronoUnit.DAYS.between(hoy, LocalDate.parse(r.fin)).toInt() + 1
        }.getOrDefault(0).coerceAtLeast(0)

        /** Tabla del reto: (apodo, valor, esTuyo), de mayor a menor. */
        fun tabla(g: RetoGuardado, propio: Int, apodoPropio: String): List<Triple<String, Int, Boolean>> =
            (g.amigos.map { Triple(it.apodo, it.valor, false) } + Triple(apodoPropio, propio, true))
                .sortedByDescending { it.second }
    }
}
