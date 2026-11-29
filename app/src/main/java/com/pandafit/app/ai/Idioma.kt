// ============================================================================
//  Panda Fit - Idioma.kt
//  0.1.7: idioma de la app = el del telefono, si es uno de los traducidos
//  (espanol, ingles, portugues, frances, italiano, aleman); si no, espanol.
//  Lo usan la voz del telefono, la voz del entrenador y la IA (para que
//  responda en ese idioma).
// ============================================================================
package com.pandafit.app.ai

import java.util.Locale

object Idioma {

    val SOPORTADOS = listOf("es", "en", "pt", "fr", "it", "de")

    /** Codigo del idioma a usar ("es", "en", ...). */
    fun actual(locale: Locale = Locale.getDefault()): String =
        locale.language.lowercase().takeIf { it in SOPORTADOS } ?: "es"

    /** Nombre del idioma para decirselo a la IA ("inglés", "portugués"...). */
    fun nombreParaIa(codigo: String = actual()): String = when (codigo) {
        "en" -> "inglés (English)"
        "pt" -> "portugués (Português)"
        "fr" -> "francés (Français)"
        "it" -> "italiano (Italiano)"
        "de" -> "alemán (Deutsch)"
        else -> "español"
    }

    /**
     * 0.1.9: texto en el idioma de la app para lo que vive FUERA de la
     * interfaz (motor local, logros, PDF, clima, avisos...). Orden fijo:
     * es, en, pt, fr, it, de.
     */
    fun tr(es: String, en: String, pt: String, fr: String, it: String, de: String, idioma: String = actual()): String =
        when (idioma) {
            "en" -> en
            "pt" -> pt
            "fr" -> fr
            "it" -> it
            "de" -> de
            else -> es
        }

    /** Dia de la semana (clave en español: LUNES, MIERCOLES...) en el idioma de la app. */
    fun dia(clave: String, idioma: String = actual()): String {
        val k = java.text.Normalizer.normalize(clave.uppercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^A-Z]"), "")
        val i = listOf("LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO", "DOMINGO").indexOf(k)
        if (i < 0 || idioma == "es") return clave
        return when (idioma) {
            "en" -> listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
            "pt" -> listOf("SEGUNDA", "TERÇA", "QUARTA", "QUINTA", "SEXTA", "SÁBADO", "DOMINGO")
            "fr" -> listOf("LUNDI", "MARDI", "MERCREDI", "JEUDI", "VENDREDI", "SAMEDI", "DIMANCHE")
            "it" -> listOf("LUNEDÌ", "MARTEDÌ", "MERCOLEDÌ", "GIOVEDÌ", "VENERDÌ", "SABATO", "DOMENICA")
            "de" -> listOf("MONTAG", "DIENSTAG", "MITTWOCH", "DONNERSTAG", "FREITAG", "SAMSTAG", "SONNTAG")
            else -> return clave
        }[i]
    }

    /** Intensidad/nivel guardados en español ("Baja", "Intermedio"...) en el idioma de la app. */
    fun etiqueta(valor: String, idioma: String = actual()): String = when (valor.lowercase()) {
        "baja" -> tr("Baja", "Low", "Baixa", "Faible", "Bassa", "Niedrig", idioma)
        "media" -> tr("Media", "Medium", "Média", "Moyenne", "Media", "Mittel", idioma)
        "alta" -> tr("Alta", "High", "Alta", "Élevée", "Alta", "Hoch", idioma)
        "principiante" -> tr("Principiante", "Beginner", "Iniciante", "Débutant", "Principiante", "Anfänger", idioma)
        "intermedio" -> tr("Intermedio", "Intermediate", "Intermediário", "Intermédiaire", "Intermedio", "Mittelstufe", idioma)
        "avanzado" -> tr("Avanzado", "Advanced", "Avançado", "Avancé", "Avanzato", "Fortgeschritten", idioma)
        else -> valor
    }
}
