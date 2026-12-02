// ============================================================================
//  Panda Fit - Recuperacion.kt
//  0.2.5: PUNTUACION DE RECUPERACION DIARIA (0-100). Junta:
//   - el SUENO de anoche: minutos dormidos frente a tu meta (el sueno profundo
//     suma o resta un poco),
//   - el PULSO EN REPOSO de hoy frente a tu media de los 14 dias anteriores
//     (si sube varias pulsaciones, el cuerpo aun no se ha recuperado),
//   - el ESFUERZO DE AYER: pasos frente a la meta y minutos de entreno.
//  Pesan 45 / 35 / 20 %; si falta alguna parte se reparte entre las que hay.
//  Sin sueno NI pulso no hay puntuacion (no se inventa nada).
//  La IA (contexto) y el plan local la usan para ajustar la intensidad.
// ============================================================================
package com.pandafit.app.data

import com.pandafit.app.data.model.WorkoutSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class NivelRecuperacion { ALTA, MEDIA, BAJA }

data class FactoresRecuperacion(
    /** Minutos dormidos anoche (null = sin dato). */
    val suenoMin: Int? = null,
    val metaSuenoMin: Int = 480,
    /** Porcentaje de sueno profundo (null si el reloj no dio fases). */
    val profundoPct: Int? = null,
    /** Pulso mas bajo medido hoy. */
    val pulsoReposo: Int? = null,
    /** Mediana del pulso mas bajo de los 14 dias anteriores. */
    val pulsoBase: Int? = null,
    /** 0,6 = cumplir la meta de pasos; 1,2 = meta de pasos + 45 min de entreno. */
    val esfuerzoAyer: Double? = null
)

data class ResultadoRecuperacion(
    val puntos: Int,
    val nivel: NivelRecuperacion,
    val factores: FactoresRecuperacion,
    val puntosSueno: Int?,
    val puntosPulso: Int?,
    val puntosEsfuerzo: Int?
)

object Recuperacion {

    /** Sueno: dormir la meta = 100. Poco profundo (<12 %) resta 10; mucho (>=25 %) suma 5. */
    fun puntosSueno(min: Int, metaMin: Int, profundoPct: Int?): Int {
        val ratio = min.toDouble() / metaMin.coerceAtLeast(60)
        var p = ratio.coerceIn(0.0, 1.0) * 100
        if (profundoPct != null) p += when {
            profundoPct < 12 -> -10.0
            profundoPct >= 25 -> 5.0
            else -> 0.0
        }
        return p.roundToInt().coerceIn(0, 100)
    }

    /** Cada pulsacion por encima de tu media resta 8 puntos. */
    fun puntosPulso(hoy: Int, base: Int): Int = (100 - (hoy - base).coerceAtLeast(0) * 8).coerceIn(0, 100)

    /** Hasta 0,8 (un dia normal) no resta; a partir de ahi baja, nunca por debajo de 30. */
    fun puntosEsfuerzo(esfuerzo: Double): Int =
        if (esfuerzo <= 0.8) 100 else (100 - (esfuerzo - 0.8) * 35).roundToInt().coerceIn(30, 100)

    fun esfuerzo(pasos: Int, metaPasos: Int, minutosEntreno: Int): Double =
        pasos.toDouble() / metaPasos.coerceAtLeast(1_000) * 0.6 + minutosEntreno / 45.0 * 0.6

    fun nivel(puntos: Int): NivelRecuperacion = when {
        puntos >= 75 -> NivelRecuperacion.ALTA
        puntos >= 50 -> NivelRecuperacion.MEDIA
        else -> NivelRecuperacion.BAJA
    }

    /** Funcion pura: null si no hay ni sueno ni pulso. */
    fun calcular(f: FactoresRecuperacion): ResultadoRecuperacion? {
        val ps = f.suenoMin?.takeIf { it > 0 }?.let { puntosSueno(it, f.metaSuenoMin, f.profundoPct) }
        val reposo = f.pulsoReposo
        val base = f.pulsoBase
        val pp = if (reposo != null && base != null && reposo > 0 && base > 0) puntosPulso(reposo, base) else null
        if (ps == null && pp == null) return null
        val pe = f.esfuerzoAyer?.let { puntosEsfuerzo(it) }
        val partes = listOfNotNull(ps?.let { 0.45 to it }, pp?.let { 0.35 to it }, pe?.let { 0.20 to it })
        val total = partes.sumOf { it.first * it.second } / partes.sumOf { it.first }
        val puntos = total.roundToInt().coerceIn(0, 100)
        return ResultadoRecuperacion(puntos, nivel(puntos), f, ps, pp, pe)
    }

    /** Mediana del pulso minimo de los 14 dias anteriores a [hoy] (hacen falta 3 dias con dato). */
    fun pulsoBase(dias: List<ResumenDia>, hoy: LocalDate): Int? {
        val desde = hoy.minusDays(14).toString()
        val hasta = hoy.toString()
        val v = dias.filter { it.fecha >= desde && it.fecha < hasta && it.pulsoMin in 35..120 }.map { it.pulsoMin }.sorted()
        if (v.size < 3) return null
        return if (v.size % 2 == 1) v[v.size / 2] else (v[v.size / 2 - 1] + v[v.size / 2]) / 2
    }

    /** Recuperacion de [hoy] con el archivo de dias (el sueno de anoche se guarda con la fecha de hoy). */
    fun deHoy(
        dias: List<ResumenDia>,
        sesiones: List<WorkoutSession>,
        metaSuenoHoras: Float,
        hoy: LocalDate = LocalDate.now(),
        zona: ZoneId = ZoneId.systemDefault()
    ): ResultadoRecuperacion? {
        val dHoy = dias.firstOrNull { it.fecha == hoy.toString() }
        val ayer = hoy.minusDays(1)
        val dAyer = dias.firstOrNull { it.fecha == ayer.toString() }
        val sueno = dHoy?.sueno
        val minutosEntreno = sesiones
            .filter { Instant.ofEpochMilli(it.startedAt).atZone(zona).toLocalDate() == ayer }
            .sumOf { it.durationSeconds } / 60
        val esfuerzo = if (dAyer == null && minutosEntreno == 0) null
        else esfuerzo(dAyer?.pasos ?: 0, dAyer?.metaPasos ?: 10_000, minutosEntreno)
        return calcular(
            FactoresRecuperacion(
                suenoMin = sueno?.dormidoMin?.takeIf { it > 0 },
                metaSuenoMin = (metaSuenoHoras * 60).roundToInt(),
                profundoPct = sueno?.takeIf { it.tieneFases && it.dormidoMin > 0 }?.let { it.profundoMin * 100 / it.dormidoMin },
                pulsoReposo = dHoy?.pulsoMin?.takeIf { it in 35..120 },
                pulsoBase = pulsoBase(dias, hoy),
                esfuerzoAyer = esfuerzo
            )
        )
    }

    /** "alto" / "normal" / "suave" (claves en espanol para la IA). */
    fun esfuerzoTexto(e: Double): String = when {
        e >= 1.6 -> "alto"
        e >= 0.8 -> "normal"
        else -> "suave"
    }

    /** Linea para el contexto de la IA (en espanol, como el resto del contexto). */
    fun textoIa(r: ResultadoRecuperacion): String = buildString {
        append("Recuperación de hoy: ${r.puntos}/100 (")
        append(
            when (r.nivel) {
                NivelRecuperacion.ALTA -> "alta"
                NivelRecuperacion.MEDIA -> "media"
                NivelRecuperacion.BAJA -> "baja"
            }
        )
        append(")")
        val f = r.factores
        val partes = mutableListOf<String>()
        f.suenoMin?.let { m ->
            partes += "durmió ${m / 60} h ${m % 60} min de ${f.metaSuenoMin / 60} h de meta" + (f.profundoPct?.let { ", $it % profundo" } ?: "")
        }
        if (f.pulsoReposo != null && f.pulsoBase != null) partes += "pulso en reposo ${f.pulsoReposo} (su media ${f.pulsoBase})"
        f.esfuerzoAyer?.let { partes += "esfuerzo de ayer ${esfuerzoTexto(it)}" }
        if (partes.isNotEmpty()) append(": " + partes.joinToString("; "))
        append(". Ajusta la intensidad de lo que propongas a esta recuperación: si es baja, sesiones suaves o descanso; si es alta, puede apretar.")
    }
}
