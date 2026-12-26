// ============================================================================
//  Panda Fit - Ayuno.kt
//  0.3.1: TEMPORIZADOR DE AYUNO INTERMITENTE (14:10, 16:8 o 18:6). Se guarda
//  la hora de inicio y las horas del plan; el servicio en segundo plano lo
//  revisa cada minuto y manda UN aviso al terminar. No hace falta que la app
//  este abierta, pero si el servicio esta parado el aviso llega al abrirla.
//  Guarda los ultimos ayunos terminados para ver la racha.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma

data class EstadoAyuno(val inicioMs: Long = 0L, val horas: Int = 16) {
    val activo: Boolean get() = inicioMs > 0L
    val finMs: Long get() = inicioMs + horas * HORA_MS

    companion object {
        const val HORA_MS = 3_600_000L
    }
}

object Ayuno {

    internal const val PREFS = "panda_ayuno"
    internal const val K_INICIO = "inicio"
    private const val K_HORAS = "horas"
    private const val K_AVISADO = "avisado_inicio"
    private const val K_HISTORIAL = "historial"
    const val ID_AVISO = 5400

    /** Planes: horas de ayuno (el resto del dia es la ventana para comer). */
    val PLANES = listOf(14, 16, 18)
    const val PLAN_DEFECTO = 16

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun cargar(c: Context): EstadoAyuno {
        val p = prefs(c)
        val horas = p.getInt(K_HORAS, PLAN_DEFECTO).takeIf { it in PLANES } ?: PLAN_DEFECTO
        return EstadoAyuno(p.getLong(K_INICIO, 0L), horas)
    }

    fun empezar(c: Context, horas: Int, ahoraMs: Long = System.currentTimeMillis()): EstadoAyuno {
        val h = horas.takeIf { it in PLANES } ?: PLAN_DEFECTO
        prefs(c).edit().putLong(K_INICIO, ahoraMs).putInt(K_HORAS, h).apply()
        return EstadoAyuno(ahoraMs, h)
    }

    /** Cambia el plan (tambien a mitad de un ayuno: cuenta desde la misma hora de inicio). */
    fun cambiarPlan(c: Context, horas: Int): EstadoAyuno {
        val h = horas.takeIf { it in PLANES } ?: return cargar(c)
        prefs(c).edit().putInt(K_HORAS, h).apply()
        return cargar(c)
    }

    /** Termina el ayuno. Si duro al menos una hora se guarda en el historial (fecha de fin, minutos, meta). */
    fun terminar(c: Context, ahoraMs: Long = System.currentTimeMillis()): EstadoAyuno {
        val e = cargar(c)
        val p = prefs(c)
        if (e.activo) {
            val minutos = ((ahoraMs - e.inicioMs) / 60_000L).toInt()
            if (minutos >= 60) {
                val fecha = java.time.Instant.ofEpochMilli(ahoraMs).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                val linea = "$fecha;$minutos;${e.horas}"
                val previo = p.getString(K_HISTORIAL, "").orEmpty().lines().filter { it.isNotBlank() }
                p.edit().putString(K_HISTORIAL, (previo + linea).takeLast(30).joinToString("\n")).apply()
            }
        }
        p.edit().putLong(K_INICIO, 0L).apply()
        return e.copy(inicioMs = 0L)
    }

    /** Ayunos terminados: (fecha, minutos, horas meta), del mas viejo al mas nuevo. */
    fun historial(c: Context): List<Triple<String, Int, Int>> = leerHistorial(prefs(c).getString(K_HISTORIAL, "").orEmpty())

    /** Funcion pura: interpreta el historial guardado (ignora lineas rotas). */
    fun leerHistorial(texto: String): List<Triple<String, Int, Int>> =
        texto.lines().mapNotNull { l ->
            val p = l.split(';')
            if (p.size != 3) return@mapNotNull null
            val min = p[1].toIntOrNull() ?: return@mapNotNull null
            val h = p[2].toIntOrNull() ?: return@mapNotNull null
            Triple(p[0], min, h)
        }

    /** Cuantos de los ultimos ayunos llegaron a su meta. */
    fun cumplidos(h: List<Triple<String, Int, Int>>): Int = h.count { (_, min, horas) -> min >= horas * 60 }

    // ---------------------------------------------------------------- calculos puros

    /** 0.3.8: al restaurar una copia solo se reanuda un ayuno en curso que empezo hace menos de un dia. */
    fun reanudable(inicioMs: Long, ahoraMs: Long): Boolean =
        inicioMs > 0L && ahoraMs - inicioMs in 0L until 24 * EstadoAyuno.HORA_MS

    /** Fraccion hecha (0..1). */
    fun progreso(e: EstadoAyuno, ahoraMs: Long): Float =
        if (!e.activo) 0f else ((ahoraMs - e.inicioMs).toFloat() / (e.horas * EstadoAyuno.HORA_MS)).coerceIn(0f, 1f)

    /** Milisegundos que faltan (0 si ya termino). */
    fun restanteMs(e: EstadoAyuno, ahoraMs: Long): Long = if (!e.activo) 0L else (e.finMs - ahoraMs).coerceAtLeast(0L)

    /** "h:mm" de una duracion. */
    fun formato(ms: Long): String {
        val min = (ms.coerceAtLeast(0L) / 60_000L)
        return "${min / 60}:" + (min % 60).toString().padStart(2, '0')
    }

    /** Toca avisar: ayuno activo, ya cumplido y aun no avisado (por inicio). */
    fun debeAvisar(e: EstadoAyuno, ahoraMs: Long, avisadoInicio: Long): Boolean =
        e.activo && ahoraMs >= e.finMs && avisadoInicio != e.inicioMs

    /** Lo llama el servicio cada minuto (y la pantalla al abrir). Como mucho un aviso por ayuno. */
    fun revisar(c: Context, ahoraMs: Long = System.currentTimeMillis()) {
        val e = cargar(c)
        val p = prefs(c)
        if (!debeAvisar(e, ahoraMs, p.getLong(K_AVISADO, 0L))) return
        p.edit().putLong(K_AVISADO, e.inicioMs).apply()
        AvisosActividad.notificar(
            c, ID_AVISO,
            Idioma.tr(
                "Ayuno de ${e.horas} h completado", "${e.horas} h fast complete", "Jejum de ${e.horas} h concluído",
                "Jeûne de ${e.horas} h terminé", "Digiuno di ${e.horas} h completato", "${e.horas}-h-Fasten geschafft"
            ),
            Idioma.tr(
                "Ya puedes comer. Termínalo en Comidas para guardarlo.",
                "You can eat now. End it in Meals to save it.",
                "Já pode comer. Encerre em Refeições para salvar.",
                "Tu peux manger. Termine-le dans Repas pour l'enregistrer.",
                "Ora puoi mangiare. Chiudilo in Pasti per salvarlo.",
                "Du darfst jetzt essen. Beende es unter Mahlzeiten, um es zu speichern."
            )
        )
    }
}
