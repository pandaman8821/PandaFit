// ============================================================================
//  Panda Fit - ModelosChat.kt
//  0.0.8: de la lista de modelos que devuelve cada proveedor, deja solo los
//  que sirven para CHATEAR (fuera voz, imagen, embeddings, transcripcion...),
//  ordenados con los mas utiles primero. Funcion pura (se prueba sin red).
// ============================================================================
package com.pandafit.app.ai

object ModelosChat {

    private val FUERA = listOf(
        "tts", "audio", "image", "imagen", "embedding", "embed", "vision-preview", "transcribe",
        "whisper", "dall-e", "realtime", "moderation", "search", "aqa", "veo", "live",
        "native-audio", "learnlm", "computer-use", "babbage", "davinci", "codex", "instruct",
        "cyber", "rosalind", "translate", "-vision-exp",
        // 0.3.7: modelos nuevos de Google que no son de chat.
        "nano-banana", "omni", "decision", "robotics", "deep-research"
    )

    fun filtrar(proveedor: AiProvider, ids: List<String>): List<String> {
        val chat = ids.map { it.removePrefix("models/").trim() }.filter { it.isNotEmpty() }.distinct().filter { id ->
            val m = id.lowercase()
            // 0.0.10: los retirados no se ofrecen (aunque la cuenta aun los liste).
            id !in AiProvider.RETIRADOS && FUERA.none { m.contains(it) } && when (proveedor) {
                AiProvider.GEMINI -> m.startsWith("gemini") || m.startsWith("gemma")
                AiProvider.OPENAI -> m.startsWith("gpt-") || m.startsWith("chatgpt") || Regex("^o\\d").containsMatchIn(m)
                AiProvider.DEEPSEEK -> m.startsWith("deepseek")
                AiProvider.CLAUDE -> m.startsWith("claude")
            }
        }
        // Primero los sugeridos (en su orden), luego el resto: los mas nuevos arriba.
        val sugeridos = proveedor.suggestedModels.filter { it in chat }
        val resto = (chat - sugeridos.toSet()).sortedWith(compareByDescending<String> { version(it) }.thenBy { it })
        return sugeridos + resto
    }

    /** Numero de version aproximado ("gemini-2.5-pro" -> 2.5) para ordenar. */
    private fun version(id: String): Double =
        Regex("(\\d+(?:\\.\\d+)?)").find(id)?.value?.toDoubleOrNull() ?: 0.0

    /** Descripcion corta para el selector (0.1.9: en el idioma de la app). */
    fun descripcion(id: String, idioma: String = Idioma.actual()): String {
        val m = id.lowercase()
        fun t(es: String, en: String, pt: String, fr: String, it: String, de: String) = Idioma.tr(es, en, pt, fr, it, de, idioma)
        val rapidoListo = t("Rápido y listo (recomendado)", "Fast and smart (recommended)", "Rápido e esperto (recomendado)",
            "Rapide et malin (recommandé)", "Veloce e sveglio (consigliato)", "Schnell und klug (empfohlen)")
        val masListo = t("Más inteligente, algo más lento", "Smarter, a bit slower", "Mais inteligente, um pouco mais lento",
            "Plus intelligent, un peu plus lent", "Più intelligente, un po' più lento", "Klüger, etwas langsamer")
        val rapidoBarato = t("Rápido y económico", "Fast and cheap", "Rápido e econômico", "Rapide et économique", "Veloce ed economico", "Schnell und günstig")
        AiProvider.RETIRADOS[id]?.let { return t("Retirado: usa $it", "Retired: use $it", "Descontinuado: use $it", "Retiré : utilise $it", "Ritirato: usa $it", "Eingestellt: nutze $it") }
        return when {
            // 0.0.10: nombres oficiales actuales.
            m == "gemini-helium" -> rapidoListo
            m == "gemini-3.8-flash" -> t("Rápido, generación anterior", "Fast, previous generation", "Rápido, geração anterior",
                "Rapide, génération précédente", "Veloce, generazione precedente", "Schnell, vorherige Generation")
            m == "gemini-4-neon" || m == "gemini-4-carbon" || m == "gemini-3.1-pro-preview" -> t(
                "Más inteligente; solo con plan de pago", "Smarter; paid plan only", "Mais inteligente; só com plano pago",
                "Plus intelligent ; forfait payant uniquement", "Più intelligente; solo piano a pagamento", "Klüger; nur mit Bezahlplan")
            m.startsWith("gemini-4") -> t("Nueva generación Gemini 4", "New generation Gemini 4", "Nova geração Gemini 4",
                "Nouvelle génération Gemini 4", "Nuova generazione Gemini 4", "Neue Generation Gemini 4")
            m.contains("astra") -> t("El más capaz de OpenAI, más lento", "OpenAI's most capable, slower", "O mais capaz da OpenAI, mais lento",
                "Le plus performant d'OpenAI, plus lent", "Il più capace di OpenAI, più lento", "Das stärkste von OpenAI, langsamer")
            m.contains("-sol") -> t("Equilibrado, el de diario (recomendado)", "Balanced, for everyday use (recommended)",
                "Equilibrado, para o dia a dia (recomendado)", "Équilibré, pour tous les jours (recommandé)",
                "Equilibrato, per tutti i giorni (consigliato)", "Ausgewogen, für jeden Tag (empfohlen)")
            m.contains("terra") -> t("Rápido y eficiente", "Fast and efficient", "Rápido e eficiente", "Rapide et efficace", "Veloce ed efficiente", "Schnell und effizient")
            m.contains("luna") -> t("Muy rápido y económico", "Very fast and cheap", "Muito rápido e econômico",
                "Très rapide et économique", "Velocissimo ed economico", "Sehr schnell und günstig")
            m == "deepseek-flash" -> rapidoListo
            m == "deepseek-v4-pro" -> masListo
            m.contains("fable") -> t("Nueva generación Claude", "New generation Claude", "Nova geração Claude",
                "Nouvelle génération Claude", "Nuova generazione Claude", "Neue Generation Claude")
            // "mini" como palabra suelta: "gemini" tambien contiene "mini".
            m.contains("lite") || Regex("(^|-)mini(-|$)").containsMatchIn(m) || m.contains("haiku") || m.contains("nano") -> rapidoBarato
            m.contains("flash") -> rapidoListo
            m.contains("pro") || m.contains("opus") || m.contains("reasoner") || Regex("^o\\d").containsMatchIn(m) -> masListo
            m.contains("sonnet") || m.startsWith("gpt-4o") || m.startsWith("gpt-4.1") || m.startsWith("gpt-5") ->
                t("Muy completo", "Very complete", "Muito completo", "Très complet", "Molto completo", "Sehr vielseitig")
            m.contains("deepseek-chat") -> t("Equilibrado", "Balanced", "Equilibrado", "Équilibré", "Equilibrato", "Ausgewogen")
            m.contains("gemma") -> t("Abierto y ligero", "Open and lightweight", "Aberto e leve", "Ouvert et léger", "Aperto e leggero", "Offen und leicht")
            else -> ""
        }
    }
}
