// ============================================================================
//  Panda Fit - Formato.kt
//  0.3.2: UN SOLO FORMATO para las duraciones en toda la app ("7 h 05 min",
//  "45 min"), igual que el informe PDF. Antes convivian "0h 23m" y "8 h".
// ============================================================================
package com.pandafit.app.data

object Formato {
    /** Minutos -> "7 h 05 min" / "45 min" / "8 h". Funcion pura. */
    fun horasMin(minutos: Int): String {
        val m = minutos.coerceAtLeast(0)
        val h = m / 60
        val r = m % 60
        return when {
            h == 0 -> "$r min"
            r == 0 -> "$h h"
            else -> "$h h " + r.toString().padStart(2, '0') + " min"
        }
    }

    /** Horas decimales (7.5) -> "7 h 30 min". */
    fun horasMin(horas: Double): String = horasMin((horas * 60).toInt())
}
