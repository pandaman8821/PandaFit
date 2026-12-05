// ============================================================================
//  Panda Fit - BalanceDia.kt
//  0.2.8: BALANCE DEL DIA = kcal comidas - kcal gastadas HASTA AHORA.
//
//  Gastado = metabolismo basal (Mifflin-St Jeor con tu peso, estatura, edad y
//  sexo) repartido por las horas que van del dia + kcal activas (pasos) +
//  lo que los entrenos suman por encima de sus propios pasos (bici, gimnasio...)
//  para no contar dos veces la misma caminata. Todo son estimaciones.
// ============================================================================
package com.pandafit.app.data

import kotlin.math.roundToInt

data class Balance(
    val comido: Int,
    /** Basal repartido hasta ahora. */
    val basal: Int,
    /** Pasos + entrenos. */
    val activo: Int
) {
    val gastado: Int get() = basal + activo
    /** Positivo = superavit (comiste mas de lo gastado); negativo = deficit. */
    val balance: Int get() = comido - gastado
}

object BalanceDia {

    /** kcal por paso (la misma cifra que usa el resto de la app). */
    const val KCAL_POR_PASO = 0.046

    /** Metabolismo basal de un dia completo (Mifflin-St Jeor). */
    fun basalDia(pesoKg: Int, estaturaCm: Int, edad: Int, mujer: Boolean): Int {
        val b = 10.0 * pesoKg + 6.25 * estaturaCm - 5.0 * edad + if (mujer) -161.0 else 5.0
        return b.roundToInt().coerceAtLeast(800)
    }

    /**
     * @param minutoDelDia minutos transcurridos desde las 00:00 (0..1440).
     * @param kcalPasos    kcal activas de los pasos de hoy.
     * @param entrenos     (kcal, pasos) de cada entreno de hoy.
     */
    fun calcular(
        comido: Int,
        basalDia: Int,
        minutoDelDia: Int,
        kcalPasos: Int,
        entrenos: List<Pair<Int, Int>> = emptyList()
    ): Balance {
        val basal = (basalDia * minutoDelDia.coerceIn(0, 1440) / 1440.0).roundToInt()
        val extraEntrenos = entrenos.sumOf { (kcal, pasos) -> (kcal - (pasos * KCAL_POR_PASO).roundToInt()).coerceAtLeast(0) }
        return Balance(comido = comido, basal = basal, activo = kcalPasos.coerceAtLeast(0) + extraEntrenos)
    }
}
