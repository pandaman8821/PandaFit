// ============================================================================
//  Panda Fit - RecordatoriosComida.kt
//  0.2.8: RECORDATORIOS DE COMIDA (solo version completa, que es la que tiene
//  la pantalla de Comidas). Uno por franja y dia, y solo si aun no apuntaste
//  esa comida:  desayuno 9:30-10:59 · almuerzo 14:00-15:29 · cena 20:30-21:59.
//  Si en los ultimos 7 dias no apuntaste ninguna comida no avisa (no molesta
//  a quien no usa la funcion). Se apagan en la pantalla de Comidas.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma
import java.time.LocalDate
import java.time.LocalDateTime

object RecordatoriosComida {

    private const val PREFS = "panda_avisos"
    private const val K_ACTIVOS = "comidas_activos"
    private const val ID_BASE = 5300

    fun activos(c: Context): Boolean = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ACTIVOS, true)

    fun setActivos(c: Context, v: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_ACTIVOS, v).apply()
    }

    /** Franja de aviso (minuto del dia, inicio inclusive y fin exclusive) de cada comida principal. */
    fun franja(tipo: TipoComida): IntRange? = when (tipo) {
        TipoComida.DESAYUNO -> (9 * 60 + 30) until 11 * 60
        TipoComida.ALMUERZO -> 14 * 60 until (15 * 60 + 30)
        TipoComida.CENA -> (20 * 60 + 30) until 22 * 60
        TipoComida.MERIENDA -> null
    }

    /**
     * Que comida toca recordar ahora (funcion pura). null = ninguna.
     * @param yaAvisadas tipos ya avisados hoy.
     */
    fun cualToca(lista: List<Comida>, ahora: LocalDateTime, yaAvisadas: Set<TipoComida>): TipoComida? {
        val hoy = ahora.toLocalDate()
        val desde = hoy.minusDays(7).toString()
        if (lista.none { it.fecha >= desde }) return null
        val minuto = ahora.hour * 60 + ahora.minute
        val tipo = TipoComida.entries.firstOrNull { franja(it)?.contains(minuto) == true } ?: return null
        if (tipo in yaAvisadas) return null
        val apuntadas = Comidas.deDia(lista, hoy.toString()).map { it.tipoReal() }
        return if (tipo in apuntadas) null else tipo
    }

    private fun titulo(tipo: TipoComida): String = when (tipo) {
        TipoComida.DESAYUNO -> Idioma.tr(
            "¿Qué desayunaste?", "What did you have for breakfast?", "O que você tomou no café da manhã?",
            "Qu'as-tu pris au petit-déjeuner ?", "Cosa hai mangiato a colazione?", "Was gab es zum Frühstück?"
        )
        TipoComida.ALMUERZO -> Idioma.tr(
            "¿Qué almorzaste?", "What did you have for lunch?", "O que você almoçou?",
            "Qu'as-tu mangé au déjeuner ?", "Cosa hai mangiato a pranzo?", "Was gab es zum Mittagessen?"
        )
        else -> Idioma.tr(
            "¿Qué cenaste?", "What did you have for dinner?", "O que você jantou?",
            "Qu'as-tu mangé au dîner ?", "Cosa hai mangiato a cena?", "Was gab es zum Abendessen?"
        )
    }

    /** Lo llama el servicio en segundo plano; envia como mucho un aviso por comida y dia. */
    fun revisar(c: Context, lista: List<Comida>) {
        if (!activos(c)) return
        val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val hoy = LocalDate.now().toString()
        val avisadas = TipoComida.entries.filter { prefs.getString("comida_aviso_" + it.name, null) == hoy }.toSet()
        val tipo = cualToca(lista, LocalDateTime.now(), avisadas) ?: return
        prefs.edit().putString("comida_aviso_" + tipo.name, hoy).apply()
        AvisosActividad.notificar(
            c, ID_BASE + tipo.ordinal,
            titulo(tipo),
            Idioma.tr(
                "Apúntalo en Comidas con una foto o a mano.", "Log it in Meals with a photo or by hand.",
                "Anote em Refeições com uma foto ou à mão.", "Note-le dans Repas avec une photo ou à la main.",
                "Annotalo in Pasti con una foto o a mano.", "Trag es unter Mahlzeiten mit Foto oder von Hand ein."
            )
        )
    }
}
