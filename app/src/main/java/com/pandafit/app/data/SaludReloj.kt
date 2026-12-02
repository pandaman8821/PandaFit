// ============================================================================
//  Panda Fit - SaludReloj.kt
//  0.2.6: calculos PUROS con lo que ya manda el reloj (se prueban sin telefono):
//   - ZONAS DE PULSO (FC max = 220 - edad, igual que la tarjeta de Hoy):
//     Z1 < 60 %, Z2 60-70 %, Z3 70-80 %, Z4 80-90 %, Z5 >= 90 %.
//   - PUNTUACION DEL SUENO (0-100): duracion frente a la meta (50 %), sueno
//     profundo (30 %, el 25 % de profundo ya es la nota maxima) y poco tiempo
//     despierto (20 %, el 15 % despierto ya es la nota minima).
//   - TENDENCIAS de oxigeno y presion de los ultimos dias.
// ============================================================================
package com.pandafit.app.data

import kotlin.math.roundToInt

object ZonasPulso {
    fun fcMax(edad: Int): Int = (220 - edad).coerceIn(150, 210)

    /** Pulso (ppm) donde empieza cada zona Z2..Z5 (los mismos umbrales que la tarjeta de Hoy). */
    fun umbrales(fcMax: Int): List<Int> = listOf(0.6f, 0.7f, 0.8f, 0.9f).map { (it * fcMax).toInt() }

    /** Zona 1-5 del pulso (0 si no hay pulso valido). */
    fun zona(ppm: Int, fcMax: Int): Int {
        if (ppm !in 30..250) return 0
        return 1 + umbrales(fcMax).count { ppm >= it }
    }
}

object PuntuacionSueno {
    /** null si no hay sueno. Sin fases (solo horas) cuenta solo la duracion. */
    fun calcular(dormidoMin: Int, metaMin: Int, profundoMin: Int?, despiertoMin: Int?): Int? {
        if (dormidoMin <= 0) return null
        val duracion = (dormidoMin.toDouble() / metaMin.coerceAtLeast(60)).coerceIn(0.0, 1.0) * 100
        if (profundoMin == null || despiertoMin == null) return duracion.roundToInt().coerceIn(0, 100)
        val profundo = (profundoMin.toDouble() / dormidoMin / 0.25).coerceIn(0.0, 1.0) * 100
        val ratioDespierto = despiertoMin.toDouble() / (dormidoMin + despiertoMin)
        val despierto = (1 - ratioDespierto / 0.15).coerceIn(0.0, 1.0) * 100
        return (duracion * 0.5 + profundo * 0.3 + despierto * 0.2).roundToInt().coerceIn(0, 100)
    }

    /** Clave en espanol: "excelente" / "buena" / "regular" / "mala". */
    fun etiqueta(puntos: Int): String = when {
        puntos >= 85 -> "excelente"
        puntos >= 70 -> "buena"
        puntos >= 50 -> "regular"
        else -> "mala"
    }
}

enum class Direccion { SUBE, BAJA, ESTABLE }

data class PresionMedia(val fecha: String, val sistolica: Int, val diastolica: Int)

object Tendencias {
    /** Oxigeno de cada dia con medida desde [desde] (incluido), del mas antiguo al mas nuevo. */
    fun spo2(dias: List<ResumenDia>, desde: String): List<Pair<String, Int>> =
        dias.filter { it.fecha >= desde && it.spo2 in 70..100 }.sortedBy { it.fecha }.map { it.fecha to it.spo2 }

    /** Presion media de cada dia con medidas desde [desde] (incluido). */
    fun presion(dias: List<ResumenDia>, desde: String): List<PresionMedia> =
        dias.filter { it.fecha >= desde && it.presiones.isNotEmpty() }.sortedBy { it.fecha }.map { d ->
            PresionMedia(
                d.fecha,
                d.presiones.map { it.sistolica }.average().roundToInt(),
                d.presiones.map { it.diastolica }.average().roundToInt()
            )
        }

    /** Compara la media de la segunda mitad con la de la primera. null con menos de 4 datos. */
    fun direccion(valores: List<Int>, umbral: Double): Direccion? {
        if (valores.size < 4) return null
        val mitad = valores.size / 2
        val antes = valores.take(mitad).average()
        val despues = valores.drop(mitad).average()
        return when {
            despues - antes >= umbral -> Direccion.SUBE
            antes - despues >= umbral -> Direccion.BAJA
            else -> Direccion.ESTABLE
        }
    }
}
