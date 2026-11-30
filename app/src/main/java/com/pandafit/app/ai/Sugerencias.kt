// ============================================================================
//  Panda Fit - Sugerencias.kt
//  0.2.1: RESPUESTAS SUGERIDAS. Al final de su respuesta la IA puede proponer
//  hasta 3 respuestas cortas que el usuario daria, asi:
//      [SUGERENCIAS: Sí, hoy a las 7 | Mejor mañana | ¿Por qué?]
//  La app las quita del texto (y de la voz) y las muestra como botones bajo el
//  ultimo mensaje: un toque las envia. Funciones puras: se prueban sin telefono.
// ============================================================================
package com.pandafit.app.ai

object Sugerencias {

    private const val MAX = 3
    private const val MAX_LARGO = 48

    private val ETIQUETA = Regex("\\[\\s*SUGERENCIAS?\\s*:([^\\]]*)\\]", RegexOption.IGNORE_CASE)

    /** Etiqueta a medio escribir mientras llega el texto en streaming ("[SUG..."). */
    private val ETIQUETA_ABIERTA = Regex(
        "\\[\\s*S(?:U(?:G(?:E(?:R(?:E(?:N(?:C(?:I(?:A(?:S?[^\\]]*)?)?)?)?)?)?)?)?)?)?\\s*$",
        RegexOption.IGNORE_CASE
    )

    /** Separa el texto visible de las respuestas sugeridas. */
    fun extraer(texto: String): Pair<String, List<String>> {
        val opciones = ETIQUETA.findAll(texto).lastOrNull()?.groupValues?.get(1).orEmpty()
            .split("|", "\n")
            .map { it.trim().trim('"', '“', '”', '-', '•', '*').trim() }
            .filter { it.length in 1..MAX_LARGO }
            .distinctBy { it.lowercase() }
            .take(MAX)
        return sinEtiqueta(texto) to opciones
    }

    /** Quita la etiqueta (completa o a medio llegar). */
    fun sinEtiqueta(texto: String): String =
        texto.replace(ETIQUETA, "").replace(ETIQUETA_ABIERTA, "").replace(Regex("\\n{3,}"), "\n\n").trimEnd()
}
