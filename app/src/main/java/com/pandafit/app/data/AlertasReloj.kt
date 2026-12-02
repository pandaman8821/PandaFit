// ============================================================================
//  Panda Fit - AlertasReloj.kt
//  0.2.6: ALERTAS DEL RELOJ con lo que el reloj YA manda (no se le envia nada):
//   - PULSO MUY ALTO o MUY BAJO fuera de un entreno (por defecto >= 120 o
//     <= 40 ppm), como mucho un aviso cada 30 min y solo con medidas recientes.
//   - BATERIA BAJA (<= 15 %): un aviso por descarga; se rearma al pasar del 30 %.
//  Ajustes en prefs "panda_avisos" (entran en la copia). No es un aparato medico.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma

enum class AlertaPulso { ALTO, BAJO }

object AlertasReloj {

    private const val PREFS = "panda_avisos"
    private const val K_PULSO = "alerta_pulso"
    private const val K_ALTO = "pulso_alto"
    private const val K_BAJO = "pulso_bajo"
    private const val K_MEDIDA = "pulso_alerta_medida"
    private const val K_AVISO_MS = "pulso_alerta_ms"
    private const val K_BATERIA = "alerta_bateria"
    private const val K_BATERIA_AVISADA = "bateria_avisada"
    private const val ID_PULSO = 5108
    private const val ID_BATERIA = 5109
    const val ALTO_DEFECTO = 120
    const val BAJO_DEFECTO = 40
    const val BATERIA_BAJA = 15
    private const val BATERIA_REARME = 30
    private const val PAUSA_MS = 30 * 60_000L
    private const val MEDIDA_VIEJA_MS = 10 * 60_000L

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun pulsoActivas(c: Context): Boolean = prefs(c).getBoolean(K_PULSO, true)
    fun setPulsoActivas(c: Context, v: Boolean) { prefs(c).edit().putBoolean(K_PULSO, v).apply() }
    fun alto(c: Context): Int = prefs(c).getInt(K_ALTO, ALTO_DEFECTO)
    fun setAlto(c: Context, v: Int) { prefs(c).edit().putInt(K_ALTO, v.coerceIn(90, 180)).apply() }
    fun bajo(c: Context): Int = prefs(c).getInt(K_BAJO, BAJO_DEFECTO)
    fun setBajo(c: Context, v: Int) { prefs(c).edit().putInt(K_BAJO, v.coerceIn(30, 60)).apply() }
    fun bateriaActiva(c: Context): Boolean = prefs(c).getBoolean(K_BATERIA, true)
    fun setBateriaActiva(c: Context, v: Boolean) { prefs(c).edit().putBoolean(K_BATERIA, v).apply() }

    /** Funcion pura: que alerta toca para esta medida (null = ninguna). */
    fun evaluar(ppm: Int, alto: Int, bajo: Int, enEntreno: Boolean): AlertaPulso? = when {
        ppm !in 25..250 || enEntreno -> null
        ppm >= alto -> AlertaPulso.ALTO
        ppm <= bajo -> AlertaPulso.BAJO
        else -> null
    }

    /**
     * Funcion pura de la bateria: devuelve (avisar ahora, nuevo estado "ya avisada").
     * Un aviso por descarga; al pasar del 30 % (cargado) se rearma.
     */
    fun bateria(pct: Int, yaAvisada: Boolean): Pair<Boolean, Boolean> = when {
        pct < 0 -> false to yaAvisada
        pct >= BATERIA_REARME -> false to false
        pct <= BATERIA_BAJA && !yaAvisada -> true to true
        else -> false to yaAvisada
    }

    /** Lo llama el servicio cada 5 s con lo ultimo que mando el reloj. */
    fun revisar(
        c: Context,
        ppm: Int,
        medidoEn: Long,
        enEntreno: Boolean,
        bateriaPct: Int,
        ahora: Long = System.currentTimeMillis()
    ) {
        val p = prefs(c)
        if (bateriaActiva(c)) {
            val antes = p.getBoolean(K_BATERIA_AVISADA, false)
            val (avisar, avisada) = bateria(bateriaPct, antes)
            if (avisada != antes) p.edit().putBoolean(K_BATERIA_AVISADA, avisada).apply()
            if (avisar) {
                AvisosActividad.notificar(
                    c, ID_BATERIA,
                    Idioma.tr("Batería del reloj baja: {p} %", "Watch battery low: {p}%", "Bateria do relógio baixa: {p} %",
                        "Batterie de la montre faible : {p} %", "Batteria dell'orologio scarica: {p} %", "Akku der Uhr schwach: {p} %")
                        .replace("{p}", bateriaPct.toString()),
                    Idioma.tr(
                        "Cárgalo pronto para no perder el sueño de esta noche ni las medidas.",
                        "Charge it soon so you don't miss tonight's sleep or your measurements.",
                        "Carregue logo para não perder o sono desta noite nem as medições.",
                        "Recharge-la bientôt pour ne pas perdre le sommeil de cette nuit ni les mesures.",
                        "Caricalo presto per non perdere il sonno di stanotte né le misurazioni.",
                        "Lade sie bald, damit Schlaf und Messungen von heute Nacht nicht fehlen."
                    )
                )
            }
        }
        if (!pulsoActivas(c) || ppm <= 0 || medidoEn <= 0) return
        if (p.getLong(K_MEDIDA, 0L) == medidoEn) return
        p.edit().putLong(K_MEDIDA, medidoEn).apply()
        if (ahora - medidoEn > MEDIDA_VIEJA_MS) return
        val tipo = evaluar(ppm, alto(c), bajo(c), enEntreno) ?: return
        if (ahora - p.getLong(K_AVISO_MS, 0L) < PAUSA_MS) return
        p.edit().putLong(K_AVISO_MS, ahora).apply()
        val (titulo, texto) = textos(tipo, ppm)
        AvisosActividad.notificar(c, ID_PULSO, titulo, texto)
    }

    private fun textos(tipo: AlertaPulso, ppm: Int): Pair<String, String> = when (tipo) {
        AlertaPulso.ALTO -> Idioma.tr(
            "Pulso alto: {p} ppm", "High heart rate: {p} bpm", "Pulso alto: {p} bpm",
            "Pouls élevé : {p} bpm", "Battito alto: {p} bpm", "Hoher Puls: {p} bpm"
        ).replace("{p}", ppm.toString()) to Idioma.tr(
            "Tu reloj midió {p} ppm sin que estuvieras entrenando. Si no hiciste esfuerzo y te notas mal (mareo, dolor en el pecho, falta de aire), para y busca atención médica. El reloj también puede medir mal: repite la medida en reposo.",
            "Your watch measured {p} bpm while you weren't training. If you didn't exert yourself and feel unwell (dizziness, chest pain, shortness of breath), stop and seek medical care. The watch can also measure wrong: repeat it at rest.",
            "Seu relógio mediu {p} bpm sem você estar treinando. Se não fez esforço e se sente mal (tontura, dor no peito, falta de ar), pare e procure atendimento médico. O relógio também pode medir errado: repita em repouso.",
            "Ta montre a mesuré {p} bpm sans entraînement. Si tu n'as pas fait d'effort et que tu te sens mal (vertiges, douleur thoracique, essoufflement), arrête-toi et consulte un médecin. La montre peut aussi se tromper : refais la mesure au repos.",
            "Il tuo orologio ha misurato {p} bpm senza che ti stessi allenando. Se non hai fatto sforzi e ti senti male (capogiri, dolore al petto, fiato corto), fermati e cerca assistenza medica. L'orologio può anche sbagliare: ripeti la misura a riposo.",
            "Deine Uhr hat {p} bpm gemessen, ohne dass du trainiert hast. Wenn du dich nicht angestrengt hast und dich schlecht fühlst (Schwindel, Brustschmerz, Atemnot), hör auf und such ärztliche Hilfe. Die Uhr kann auch falsch messen: miss in Ruhe noch einmal."
        ).replace("{p}", ppm.toString())
        AlertaPulso.BAJO -> Idioma.tr(
            "Pulso bajo: {p} ppm", "Low heart rate: {p} bpm", "Pulso baixo: {p} bpm",
            "Pouls bas : {p} bpm", "Battito basso: {p} bpm", "Niedriger Puls: {p} bpm"
        ).replace("{p}", ppm.toString()) to Idioma.tr(
            "Tu reloj midió {p} ppm. Si te notas mareado o muy débil, busca atención médica. En personas muy deportistas es normal tenerlo bajo en reposo, y el reloj también puede medir mal.",
            "Your watch measured {p} bpm. If you feel dizzy or very weak, seek medical care. Very fit people often have a low resting rate, and the watch can also measure wrong.",
            "Seu relógio mediu {p} bpm. Se sentir tontura ou muita fraqueza, procure atendimento médico. Em pessoas muito esportistas é normal tê-lo baixo em repouso, e o relógio também pode medir errado.",
            "Ta montre a mesuré {p} bpm. Si tu as des vertiges ou te sens très faible, consulte un médecin. Chez les grands sportifs, un pouls bas au repos est normal, et la montre peut aussi se tromper.",
            "Il tuo orologio ha misurato {p} bpm. Se hai capogiri o ti senti molto debole, cerca assistenza medica. Negli sportivi è normale averlo basso a riposo, e l'orologio può anche sbagliare.",
            "Deine Uhr hat {p} bpm gemessen. Wenn dir schwindlig ist oder du dich sehr schwach fühlst, such ärztliche Hilfe. Bei sehr sportlichen Menschen ist ein niedriger Ruhepuls normal, und die Uhr kann auch falsch messen."
        ).replace("{p}", ppm.toString())
    }
}
