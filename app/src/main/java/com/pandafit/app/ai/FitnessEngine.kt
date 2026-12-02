// ============================================================================
//  Panda Fit - FitnessEngine.kt
//  MOTOR LOCAL de Panda Fit: analisis, planes y sugerencias SIN INTERNET.
//
//  Para que sirve:
//    1. El asistente sigue respondiendo si no hay red o el usuario no ha puesto
//       su API Key (modo local: reglas expertas sobre los datos de la app).
//    2. Los "Insights" del panel se calculan aqui (rapidos y privados).
//    3. Traduce a objeto el PLAN que devuelve Gemini (TrainingPlanParser) para
//       poder mostrarlo con tarjetas bonitas y guardarlo en Firestore.
//
//  0.1.9: todos los textos en los 6 idiomas de la app (Idioma.tr). Los dias,
//  la intensidad y el nivel del plan se GUARDAN en español (LUNES, "Baja",
//  "Intermedio") y se traducen al mostrarlos (Idioma.dia / Idioma.etiqueta).
// ============================================================================
package com.pandafit.app.ai

import com.pandafit.app.data.model.DailyMetrics
import com.pandafit.app.data.model.ExerciseItem
import com.pandafit.app.data.model.HealthReport
import com.pandafit.app.data.model.Insight
import com.pandafit.app.data.model.MetricSeries
import com.pandafit.app.data.model.TrainingDay
import com.pandafit.app.data.model.TrainingPlan
import java.util.UUID

/** Atajo: texto en es, en, pt, fr, it, de. */
private fun t(es: String, en: String, pt: String, fr: String, it: String, de: String) =
    Idioma.tr(es, en, pt, fr, it, de)

object FitnessEngine {

    // ========================================================================
    //  1. ANALISIS LOCAL (Insights)
    // ========================================================================
    /**
     * Genera hallazgos accionables a partir de los datos del dia + la semana.
     * Se usa en el panel de Inicio y como contexto para el asistente.
     */
    fun analyze(
        today: DailyMetrics,
        history: MetricSeries,
        sleepGoalHours: Float = 8f
    ): HealthReport {
        val insights = mutableListOf<Insight>()
        val dormido = fmt(today.sleepHours)
        val meta = fmt(sleepGoalHours)

        // ---- Sueno -----------------------------------------------------------
        when {
            today.sleepHours <= 0.0 && history.days.isEmpty() -> insights += Insight(
                title = t("Sin datos de sueño", "No sleep data", "Sem dados de sono", "Pas de données de sommeil", "Nessun dato sul sonno", "Keine Schlafdaten"),
                detail = t("Aún no hay ninguna noche registrada.", "No night has been recorded yet.", "Ainda não há nenhuma noite registrada.",
                    "Aucune nuit n'a encore été enregistrée.", "Non è ancora stata registrata nessuna notte.", "Es wurde noch keine Nacht aufgezeichnet."),
                severity = 0,
                recommendation = t("Conecta la banda o autoriza Health Connect para empezar a medir.",
                    "Connect your band or allow Health Connect to start measuring.",
                    "Conecte a pulseira ou autorize o Health Connect para começar a medir.",
                    "Connecte ton bracelet ou autorise Health Connect pour commencer à mesurer.",
                    "Collega il braccialetto o autorizza Health Connect per iniziare a misurare.",
                    "Verbinde dein Armband oder erlaube Health Connect, um mit dem Messen zu beginnen.")
            )
            today.sleepHours < 6.0 -> insights += Insight(
                title = t("Sueño bajo", "Short sleep", "Sono curto", "Sommeil court", "Sonno scarso", "Wenig Schlaf"),
                detail = t("Dormiste $dormido h, por debajo de las $meta h recomendadas.",
                    "You slept $dormido h, below the recommended $meta h.",
                    "Você dormiu $dormido h, abaixo das $meta h recomendadas.",
                    "Tu as dormi $dormido h, en dessous des $meta h recommandées.",
                    "Hai dormito $dormido h, meno delle $meta h consigliate.",
                    "Du hast $dormido h geschlafen, weniger als die empfohlenen $meta h."),
                severity = 2,
                recommendation = t("Hoy toca entrenamiento suave y un plan de relajación antes de dormir.",
                    "Today calls for an easy workout and a relaxation routine before bed.",
                    "Hoje é dia de treino leve e uma rotina de relaxamento antes de dormir.",
                    "Aujourd'hui, entraînement léger et routine de relaxation avant de dormir.",
                    "Oggi allenamento leggero e una routine di rilassamento prima di dormire.",
                    "Heute leichtes Training und eine Entspannungsroutine vor dem Schlafen.")
            )
            today.sleepHours < sleepGoalHours - 0.5 -> insights += Insight(
                title = t("Puedes dormir un poco más", "You could sleep a bit more", "Você pode dormir um pouco mais",
                    "Tu pourrais dormir un peu plus", "Potresti dormire un po' di più", "Du könntest etwas mehr schlafen"),
                detail = t("Dormiste $dormido h (objetivo $meta h).", "You slept $dormido h (goal $meta h).",
                    "Você dormiu $dormido h (meta $meta h).", "Tu as dormi $dormido h (objectif $meta h).",
                    "Hai dormito $dormido h (obiettivo $meta h).", "Du hast $dormido h geschlafen (Ziel $meta h)."),
                severity = 1,
                recommendation = t("Adelanta 30 minutos la hora de acostarte durante 3 noches.",
                    "Go to bed 30 minutes earlier for 3 nights.",
                    "Vá para a cama 30 minutos mais cedo durante 3 noites.",
                    "Couche-toi 30 minutes plus tôt pendant 3 nuits.",
                    "Vai a letto 30 minuti prima per 3 notti.",
                    "Geh 3 Nächte lang 30 Minuten früher ins Bett.")
            )
            else -> insights += Insight(
                title = t("Descanso correcto", "Good rest", "Bom descanso", "Bon repos", "Buon riposo", "Gute Erholung"),
                detail = t("Dormiste $dormido h con calidad ${today.sleepQuality}/100.",
                    "You slept $dormido h with quality ${today.sleepQuality}/100.",
                    "Você dormiu $dormido h com qualidade ${today.sleepQuality}/100.",
                    "Tu as dormi $dormido h avec une qualité de ${today.sleepQuality}/100.",
                    "Hai dormito $dormido h con qualità ${today.sleepQuality}/100.",
                    "Du hast $dormido h geschlafen, Qualität ${today.sleepQuality}/100."),
                severity = 0,
                recommendation = t("Aprovecha para un entrenamiento de intensidad media o alta.",
                    "A good day for a medium or high intensity workout.",
                    "Aproveite para um treino de intensidade média ou alta.",
                    "Profites-en pour un entraînement d'intensité moyenne ou élevée.",
                    "Approfittane per un allenamento di intensità media o alta.",
                    "Nutze den Tag für ein Training mit mittlerer oder hoher Intensität.")
            )
        }

        // ---- Actividad -------------------------------------------------------
        val goal = today.stepGoal.coerceAtLeast(1)
        val ratio = today.steps.toFloat() / goal
        val pct = (ratio * 100).toInt()
        when {
            ratio >= 1f -> insights += Insight(
                title = t("Meta de pasos completada", "Step goal reached", "Meta de passos concluída",
                    "Objectif de pas atteint", "Obiettivo di passi raggiunto", "Schrittziel erreicht"),
                detail = t("${today.steps} de $goal pasos. Vas por encima del objetivo.",
                    "${today.steps} of $goal steps. You're above your goal.",
                    "${today.steps} de $goal passos. Você está acima da meta.",
                    "${today.steps} sur $goal pas. Tu dépasses ton objectif.",
                    "${today.steps} su $goal passi. Sei sopra l'obiettivo.",
                    "${today.steps} von $goal Schritten. Du liegst über deinem Ziel."),
                severity = 0,
                recommendation = t("Suma 10 minutos de movilidad para que el cuerpo recupere.",
                    "Add 10 minutes of mobility to help your body recover.",
                    "Some 10 minutos de mobilidade para o corpo se recuperar.",
                    "Ajoute 10 minutes de mobilité pour aider ton corps à récupérer.",
                    "Aggiungi 10 minuti di mobilità per aiutare il corpo a recuperare.",
                    "Hänge 10 Minuten Mobilität an, damit sich dein Körper erholt.")
            )
            ratio >= 0.6f -> {
                val min = minutesForRemaining(today)
                insights += Insight(
                    title = t("Buen ritmo de movimiento", "Good activity pace", "Bom ritmo de movimento",
                        "Bon rythme d'activité", "Buon ritmo di movimento", "Gutes Bewegungstempo"),
                    detail = t("$pct% de tu meta de pasos.", "$pct% of your step goal.", "$pct% da sua meta de passos.",
                        "$pct % de ton objectif de pas.", "$pct% del tuo obiettivo di passi.", "$pct % deines Schrittziels."),
                    severity = 0,
                    recommendation = t("Un paseo de $min minutos cierra la meta.",
                        "A $min-minute walk will close your goal.",
                        "Uma caminhada de $min minutos fecha a meta.",
                        "Une marche de $min minutes et l'objectif est atteint.",
                        "Una passeggiata di $min minuti e raggiungi l'obiettivo.",
                        "Ein Spaziergang von $min Minuten und das Ziel ist geschafft.")
                )
            }
            else -> insights += Insight(
                title = t("Poco movimiento", "Low activity", "Pouco movimento", "Peu d'activité", "Poco movimento", "Wenig Bewegung"),
                detail = t("Llevas ${today.steps} pasos ($pct% de la meta).",
                    "You have ${today.steps} steps ($pct% of your goal).",
                    "Você tem ${today.steps} passos ($pct% da meta).",
                    "Tu en es à ${today.steps} pas ($pct % de l'objectif).",
                    "Sei a ${today.steps} passi ($pct% dell'obiettivo).",
                    "Du hast ${today.steps} Schritte ($pct % des Ziels)."),
                severity = 1,
                recommendation = t("Ponte una alarma cada 90 minutos y camina 5 minutos.",
                    "Set a reminder every 90 minutes and walk for 5 minutes.",
                    "Coloque um alarme a cada 90 minutos e caminhe 5 minutos.",
                    "Mets une alarme toutes les 90 minutes et marche 5 minutes.",
                    "Imposta una sveglia ogni 90 minuti e cammina 5 minuti.",
                    "Stell dir alle 90 Minuten einen Wecker und geh 5 Minuten.")
            )
        }

        // ---- Pulso en reposo -------------------------------------------------
        if (today.restingHeartRate > 0) {
            val avg = history.days.map { it.restingHeartRate }.filter { it > 0 }.average()
            val elevated = today.restingHeartRate > 78 || (avg > 0 && today.restingHeartRate > avg + 8)
            val hr = today.restingHeartRate
            val media = if (avg > 0) avg.toInt() else 0
            insights += if (elevated) Insight(
                title = t("Pulso en reposo elevado", "High resting heart rate", "Frequência em repouso elevada",
                    "Fréquence au repos élevée", "Battito a riposo elevato", "Erhöhter Ruhepuls"),
                detail = t("$hr ppm (media de la semana $media ppm).", "$hr bpm (weekly average $media bpm).",
                    "$hr bpm (média da semana $media bpm).", "$hr bpm (moyenne de la semaine $media bpm).",
                    "$hr bpm (media della settimana $media bpm).", "$hr bpm (Wochenschnitt $media bpm)."),
                severity = 1,
                recommendation = t("Hidrátate, evita la cafeína por la tarde y descansa hoy.",
                    "Stay hydrated, avoid caffeine in the afternoon and rest today.",
                    "Hidrate-se, evite cafeína à tarde e descanse hoje.",
                    "Hydrate-toi, évite la caféine l'après-midi et repose-toi aujourd'hui.",
                    "Idratati, evita la caffeina nel pomeriggio e riposa oggi.",
                    "Trink genug, meide nachmittags Koffein und ruh dich heute aus.")
            ) else Insight(
                title = t("Pulso en reposo en rango", "Resting heart rate in range", "Frequência em repouso normal",
                    "Fréquence au repos normale", "Battito a riposo nella norma", "Ruhepuls im Normalbereich"),
                detail = t("$hr ppm.", "$hr bpm.", "$hr bpm.", "$hr bpm.", "$hr bpm.", "$hr bpm."),
                severity = 0,
                recommendation = t("Rango saludable para tu perfil.", "Healthy range for your profile.", "Faixa saudável para o seu perfil.",
                    "Plage saine pour ton profil.", "Intervallo sano per il tuo profilo.", "Gesunder Bereich für dein Profil.")
            )
        }

        // ---- Oxigeno en sangre ----------------------------------------------
        if (today.spo2 in 1..100) {
            val s = today.spo2
            insights += if (s < 94) Insight(
                title = t("Oxígeno en sangre bajo", "Low blood oxygen", "Oxigênio no sangue baixo",
                    "Oxygène sanguin bas", "Ossigeno nel sangue basso", "Niedriger Blutsauerstoff"),
                detail = t("SpO2 $s%. Si se repite, conviene una revisión profesional.",
                    "SpO2 $s%. If it happens again, a professional check-up is advisable.",
                    "SpO2 $s%. Se repetir, convém uma avaliação profissional.",
                    "SpO2 $s %. Si cela se répète, un contrôle médical est conseillé.",
                    "SpO2 $s%. Se si ripete, è consigliabile un controllo medico.",
                    "SpO2 $s %. Wenn das wieder vorkommt, ist eine ärztliche Kontrolle ratsam."),
                severity = 2,
                recommendation = t("Repite la medición sentado y en reposo; si sigue bajo, consulta a un profesional de salud.",
                    "Repeat the measurement sitting and at rest; if it stays low, see a health professional.",
                    "Repita a medição sentado e em repouso; se continuar baixo, consulte um profissional de saúde.",
                    "Refais la mesure assis et au repos ; si elle reste basse, consulte un professionnel de santé.",
                    "Ripeti la misurazione seduto e a riposo; se resta basso, consulta un professionista sanitario.",
                    "Miss noch einmal im Sitzen und in Ruhe; bleibt der Wert niedrig, wende dich an medizinisches Fachpersonal.")
            ) else Insight(
                title = t("Oxígeno en sangre normal", "Normal blood oxygen", "Oxigênio no sangue normal",
                    "Oxygène sanguin normal", "Ossigeno nel sangue normale", "Normaler Blutsauerstoff"),
                detail = "SpO2 $s%.",
                severity = 0,
                recommendation = t("Sin cambios necesarios.", "No changes needed.", "Nenhuma mudança necessária.",
                    "Aucun changement nécessaire.", "Nessun cambiamento necessario.", "Keine Änderungen nötig.")
            )
        }

        // ---- Tendencia semanal ----------------------------------------------
        if (history.days.size >= 3) {
            val weekSteps = history.averageSteps
            val weekSleep = fmt(history.averageSleep)
            insights += Insight(
                title = t("Tu semana en un vistazo", "Your week at a glance", "Sua semana num relance",
                    "Ta semaine en un coup d'œil", "La tua settimana in breve", "Deine Woche auf einen Blick"),
                detail = t("Media de $weekSteps pasos/día y $weekSleep h de sueño.",
                    "Average of $weekSteps steps/day and $weekSleep h of sleep.",
                    "Média de $weekSteps passos/dia e $weekSleep h de sono.",
                    "Moyenne de $weekSteps pas/jour et $weekSleep h de sommeil.",
                    "Media di $weekSteps passi/giorno e $weekSleep h di sonno.",
                    "Durchschnitt von $weekSteps Schritten/Tag und $weekSleep h Schlaf."),
                severity = 0,
                recommendation = if (history.averageSleep < 7.0)
                    t("Prioriza el sueño: es el mejor potenciador del rendimiento.",
                        "Prioritize sleep: it's the best performance booster.",
                        "Priorize o sono: é o melhor potencializador do desempenho.",
                        "Donne la priorité au sommeil : c'est le meilleur booster de performance.",
                        "Dai priorità al sonno: è il miglior potenziatore delle prestazioni.",
                        "Gib dem Schlaf Vorrang: Er ist der beste Leistungsverstärker.")
                else t("Mantener esta constancia te hará progresar rápido.",
                    "Keeping this consistency will help you progress fast.",
                    "Manter essa constância vai fazer você progredir rápido.",
                    "Garder cette régularité te fera progresser vite.",
                    "Mantenere questa costanza ti farà progredire in fretta.",
                    "Wenn du so dranbleibst, machst du schnell Fortschritte.")
            )
        }

        // ---- Puntuacion global (0-100) ---------------------------------------
        val stepScore = (ratio.coerceAtMost(1.2f) / 1.2f) * 45
        val safeSleepGoal = sleepGoalHours.toDouble().coerceAtLeast(4.0)
        val sleepScore = (today.sleepHours / safeSleepGoal).coerceAtMost(1.0) * 35
        val spo2Score = if (today.spo2 >= 95) 20.0 else if (today.spo2 >= 92) 12.0 else 4.0
        val score = (stepScore + sleepScore + spo2Score).toInt().coerceIn(0, 100)

        return HealthReport(
            dateKey = today.dateKey,
            score = score,
            insights = insights,
            summary = buildString {
                append(t("Puntuación Panda Fit: $score/100. ", "Panda Fit score: $score/100. ", "Pontuação Panda Fit: $score/100. ",
                    "Score Panda Fit : $score/100. ", "Punteggio Panda Fit: $score/100. ", "Panda-Fit-Punktzahl: $score/100. "))
                append(insights.maxByOrNull { it.severity }?.title
                    ?: t("Todo en orden.", "All good.", "Tudo certo.", "Tout va bien.", "Tutto a posto.", "Alles in Ordnung."))
            }
        )
    }

    // ========================================================================
    //  2. PLAN LOCAL (fallback sin internet)
    // ========================================================================
    /**
     * Plan personalizado por reglas: se ajusta a los pasos, sueno y pulso.
     * Es el mismo esquema que el de Gemini, asi la interfaz no cambia.
     */
    fun localPlan(
        today: DailyMetrics,
        history: MetricSeries,
        wantsMuscle: Boolean = false,
        /** 0.2.5: recuperacion de hoy (0-100). Baja (<50) = sesiones mas cortas y suaves. */
        recuperacion: Int? = null
    ): TrainingPlan {
        val avgSteps = if (history.days.isNotEmpty()) history.averageSteps else today.steps
        val avgSleep = if (history.days.isNotEmpty()) history.averageSleep else today.sleepHours
        val lowSleep = avgSleep > 0 && avgSleep < 6.5
        val veryActive = avgSteps >= 12_000
        val recuperacionBaja = recuperacion != null && recuperacion < 50

        val daysPerWeek = when {
            lowSleep -> 3
            veryActive -> 5
            avgSteps >= 8_000 -> 4
            else -> 3
        }
        val minutesPerSession = when {
            recuperacionBaja -> 25
            dayProgress(today) < 0.4 -> 25
            veryActive -> 50
            else -> 35
        }
        // Se guarda en español; la pantalla lo traduce con Idioma.etiqueta.
        val level = when {
            avgSteps >= 11_000 -> "Avanzado"
            avgSteps >= 7_000 -> "Intermedio"
            else -> "Principiante"
        }
        val porLado = t("por lado", "per side", "por lado", "par côté", "per lato", "pro Seite")
        val porPierna = t("por pierna", "per leg", "por perna", "par jambe", "per gamba", "pro Bein")
        val descansoActivo = t("Descanso activo", "Active rest", "Descanso ativo", "Repos actif", "Riposo attivo", "Aktive Erholung")

        val strength = TrainingDay(
            day = "LUNES",
            focus = t("Fuerza cuerpo completo", "Full-body strength", "Força corpo inteiro", "Renforcement complet", "Forza total body", "Ganzkörperkraft"),
            totalMinutes = minutesPerSession,
            intensity = if (lowSleep || recuperacionBaja) "Baja" else "Media",
            exercises = listOf(
                ExerciseItem(t("Sentadillas al aire", "Air squats", "Agachamentos livres", "Squats au poids du corps", "Squat a corpo libero", "Kniebeugen"), 3, "12", 0, 45,
                    t("Rodillas alineadas con los pies", "Knees in line with your feet", "Joelhos alinhados com os pés",
                        "Genoux alignés avec les pieds", "Ginocchia allineate ai piedi", "Knie in einer Linie mit den Füßen")),
                ExerciseItem(t("Flexiones (rodillas si hace falta)", "Push-ups (on knees if needed)", "Flexões (de joelhos se precisar)",
                    "Pompes (sur les genoux si besoin)", "Piegamenti (sulle ginocchia se serve)", "Liegestütze (auf Knien, wenn nötig)"), 3, "8-12", 0, 45),
                ExerciseItem(t("Puente de glúteo", "Glute bridge", "Ponte de glúteo", "Pont fessier", "Ponte glutei", "Glute Bridge"), 3, "15", 0, 40),
                ExerciseItem(t("Plancha frontal", "Front plank", "Prancha frontal", "Gainage", "Plank frontale", "Unterarmstütz"), 3, "", 0, 45,
                    t("Mantén 30-40 segundos", "Hold for 30-40 seconds", "Segure 30-40 segundos", "Tiens 30-40 secondes", "Tieni 30-40 secondi", "30-40 Sekunden halten"))
            )
        )
        val cardio = TrainingDay(
            day = "MIÉRCOLES",
            focus = if (veryActive) t("Cardio intervalos suaves", "Easy interval cardio", "Cardio intervalado leve", "Cardio fractionné léger", "Cardio a intervalli leggeri", "Lockeres Intervall-Cardio")
            else t("Cardio continuo", "Steady cardio", "Cardio contínuo", "Cardio continu", "Cardio continuo", "Gleichmäßiges Cardio"),
            totalMinutes = minutesPerSession,
            intensity = if (lowSleep || recuperacionBaja) "Baja" else "Media",
            exercises = listOf(
                ExerciseItem(t("Caminata rápida", "Brisk walk", "Caminhada rápida", "Marche rapide", "Camminata veloce", "Zügiges Gehen"), durationMinutes = minutesPerSession - 10,
                    notes = t("Ritmo en el que puedas hablar", "A pace at which you can talk", "Ritmo em que você consiga falar",
                        "Un rythme où tu peux parler", "Un ritmo in cui riesci a parlare", "Ein Tempo, bei dem du noch reden kannst")),
                ExerciseItem(t("Intervalos de 1 min rápido / 2 min suave", "Intervals: 1 min fast / 2 min easy", "Intervalos de 1 min rápido / 2 min leve",
                    "Fractionné 1 min rapide / 2 min lent", "Intervalli 1 min veloce / 2 min lento", "Intervalle: 1 Min. schnell / 2 Min. locker"), durationMinutes = 10,
                    notes = t("Repite 4 veces", "Repeat 4 times", "Repita 4 vezes", "Répète 4 fois", "Ripeti 4 volte", "4-mal wiederholen"))
            )
        )
        val mobility = TrainingDay(
            day = "VIERNES",
            focus = t("Movilidad + core", "Mobility + core", "Mobilidade + core", "Mobilité + gainage", "Mobilità + core", "Mobilität + Core"),
            totalMinutes = (minutesPerSession - 10).coerceAtLeast(15),
            intensity = "Baja",
            exercises = listOf(
                ExerciseItem(t("Gato-camello", "Cat-cow", "Gato-camelo", "Chat-vache", "Gatto-cammello", "Katze-Kuh"), 2, "10", 0, 30),
                ExerciseItem(t("Zancada con giro", "Lunge with twist", "Avanço com rotação", "Fente avec rotation", "Affondo con torsione", "Ausfallschritt mit Drehung"), 2, "8 $porLado", 0, 40),
                ExerciseItem(t("Elevación de piernas tumbado", "Lying leg raises", "Elevação de pernas deitado", "Relevés de jambes allongé", "Sollevamento gambe da sdraiato", "Beinheben im Liegen"), 3, "12", 0, 40),
                ExerciseItem(t("Estiramiento de cadena posterior", "Posterior chain stretch", "Alongamento da cadeia posterior",
                    "Étirement de la chaîne postérieure", "Allungamento della catena posteriore", "Dehnung der hinteren Muskelkette"), 1, "", 3, 0)
            )
        )

        val allDays = mutableListOf<TrainingDay>()
        allDays += strength.copy(day = "LUNES")
        allDays += TrainingDay("MARTES", descansoActivo, 20, "Baja",
            listOf(ExerciseItem(t("Paseo tranquilo", "Easy walk", "Caminhada tranquila", "Promenade tranquille", "Passeggiata tranquilla", "Gemütlicher Spaziergang"), durationMinutes = 20)))
        allDays += cardio.copy(day = "MIÉRCOLES")
        allDays += if (daysPerWeek >= 4) TrainingDay(
            "JUEVES", t("Fuerza tren inferior", "Lower-body strength", "Força membros inferiores", "Renforcement bas du corps", "Forza parte inferiore", "Unterkörperkraft"),
            minutesPerSession, "Media",
            listOf(
                ExerciseItem(t("Zancadas alternas", "Alternating lunges", "Avanços alternados", "Fentes alternées", "Affondi alternati", "Wechselnde Ausfallschritte"), 3, "10 $porPierna", 0, 45),
                ExerciseItem(t("Peso muerto a una pierna", "Single-leg deadlift", "Levantamento terra unilateral", "Soulevé de terre sur une jambe", "Stacco a una gamba", "Einbeiniges Kreuzheben"), 3, "10 $porLado", 0, 45),
                ExerciseItem(t("Elevación de talones", "Calf raises", "Elevação de panturrilhas", "Montées sur la pointe des pieds", "Sollevamento talloni", "Wadenheben"), 3, "15", 0, 30)
            )
        ) else TrainingDay("JUEVES", t("Descanso", "Rest", "Descanso", "Repos", "Riposo", "Ruhetag"), 0, "Baja", emptyList())
        allDays += mobility.copy(day = "VIERNES")
        allDays += if (daysPerWeek >= 5 || wantsMuscle) TrainingDay(
            "SÁBADO", t("Fuerza tren superior", "Upper-body strength", "Força membros superiores", "Renforcement haut du corps", "Forza parte superiore", "Oberkörperkraft"),
            minutesPerSession, "Media",
            listOf(
                ExerciseItem(t("Flexiones declinadas", "Decline push-ups", "Flexões declinadas", "Pompes déclinées", "Piegamenti declinati", "Negativ-Liegestütze"), 3, "8-10", 0, 60),
                ExerciseItem(t("Remo con mochila o banda", "Row with a backpack or band", "Remada com mochila ou elástico", "Rowing avec sac à dos ou élastique",
                    "Rematore con zaino o elastico", "Rudern mit Rucksack oder Band"), 3, "12", 0, 60),
                ExerciseItem(t("Fondos en silla", "Chair dips", "Mergulho na cadeira", "Dips sur chaise", "Dip sulla sedia", "Dips am Stuhl"), 3, "10", 0, 45),
                ExerciseItem("Superman", 3, "12", 0, 30)
            )
        ) else TrainingDay("SÁBADO", descansoActivo, 25, "Baja",
            listOf(ExerciseItem(t("Caminata larga", "Long walk", "Caminhada longa", "Longue marche", "Camminata lunga", "Langer Spaziergang"), durationMinutes = 25)))
        allDays += TrainingDay(
            "DOMINGO",
            if (lowSleep) t("Descanso total + relajación", "Full rest + relaxation", "Descanso total + relaxamento", "Repos complet + relaxation", "Riposo totale + rilassamento", "Volle Erholung + Entspannung")
            else t("Descanso y estiramientos", "Rest and stretching", "Descanso e alongamentos", "Repos et étirements", "Riposo e stretching", "Erholung und Dehnen"),
            15, "Baja",
            listOf(ExerciseItem(t("Estiramientos suaves + respiración 4-7-8", "Gentle stretching + 4-7-8 breathing", "Alongamentos leves + respiração 4-7-8",
                "Étirements doux + respiration 4-7-8", "Stretching leggero + respirazione 4-7-8", "Sanftes Dehnen + 4-7-8-Atmung"), durationMinutes = 15))
        )

        val sueno = if (avgSleep > 0) fmt(avgSleep) else null
        val rationale = buildString {
            append(t("Plan ajustado a una media de $avgSteps pasos/día", "Plan adjusted to an average of $avgSteps steps/day",
                "Plano ajustado a uma média de $avgSteps passos/dia", "Plan adapté à une moyenne de $avgSteps pas/jour",
                "Piano adattato a una media di $avgSteps passi/giorno", "Plan angepasst an durchschnittlich $avgSteps Schritte/Tag"))
            if (sueno != null) append(t(" y $sueno h de sueño", " and $sueno h of sleep", " e $sueno h de sono",
                " et $sueno h de sommeil", " e $sueno h di sonno", " und $sueno h Schlaf"))
            append(". ")
            append(
                if (lowSleep) t("Como tu descanso está bajo, se reduce volumen y se prioriza la recuperación.",
                    "Since your rest is low, volume is reduced and recovery comes first.",
                    "Como seu descanso está baixo, o volume é reduzido e a recuperação vem primeiro.",
                    "Comme ton repos est faible, le volume est réduit et la récupération passe en premier.",
                    "Dato che riposi poco, si riduce il volume e si dà priorità al recupero.",
                    "Da du wenig Erholung hast, wird der Umfang reduziert und die Regeneration hat Vorrang.")
                else t("Como tu descanso es correcto, se puede subir intensidad de forma progresiva.",
                    "Since you're resting well, intensity can go up gradually.",
                    "Como seu descanso está bom, a intensidade pode subir aos poucos.",
                    "Comme tu te reposes bien, l'intensité peut augmenter progressivement.",
                    "Dato che riposi bene, l'intensità può aumentare gradualmente.",
                    "Da du gut erholt bist, kann die Intensität schrittweise steigen.")
            )
        }

        return TrainingPlan(
            id = UUID.randomUUID().toString(),
            title = if (wantsMuscle) t("Panda Fuerza $daysPerWeek días", "Panda Strength $daysPerWeek days", "Panda Força $daysPerWeek dias",
                "Panda Force $daysPerWeek jours", "Panda Forza $daysPerWeek giorni", "Panda Kraft $daysPerWeek Tage")
            else t("Panda Activo $daysPerWeek días", "Panda Active $daysPerWeek days", "Panda Ativo $daysPerWeek dias",
                "Panda Actif $daysPerWeek jours", "Panda Attivo $daysPerWeek giorni", "Panda Aktiv $daysPerWeek Tage"),
            goal = if (wantsMuscle) t("Ganar fuerza y masa muscular", "Gain strength and muscle", "Ganhar força e massa muscular",
                "Gagner en force et en masse musculaire", "Aumentare forza e massa muscolare", "Kraft und Muskelmasse aufbauen")
            else t("Moverse más y dormir mejor", "Move more and sleep better", "Mexer-se mais e dormir melhor",
                "Bouger plus et mieux dormir", "Muoversi di più e dormire meglio", "Mehr bewegen und besser schlafen"),
            daysPerWeek = daysPerWeek,
            weeklyMinutes = allDays.sumOf { it.totalMinutes },
            level = level,
            rationale = rationale,
            days = allDays,
            source = "local"
        )
    }

    // ========================================================================
    //  3. RESPUESTAS LOCALES DEL CHAT (texto markdown sencillo)
    // ========================================================================
    /** Respuesta del motor local cuando no hay Gemini disponible. */
    fun localAnswer(
        intent: AiIntent?,
        message: String,
        report: HealthReport,
        today: DailyMetrics
    ): String = when (intent) {
        AiIntent.PROGRESS, AiIntent.HEART -> localReportText(report, today)
        AiIntent.SLEEP -> localSleepText(today)
        AiIntent.NUTRITION -> localNutritionText(today)
        AiIntent.MOTIVATION -> localMotivationText(report, today)
        AiIntent.TRAINING_PLAN -> t("Pulsa en \"Plan\" y te genero el plan con tus datos.",
            "Tap \"Plan\" and I'll build your plan from your data.",
            "Toque em \"Plano\" e eu gero o plano com seus dados.",
            "Appuie sur « Plan » et je crée ton plan avec tes données.",
            "Tocca \"Piano\" e creo il piano con i tuoi dati.",
            "Tippe auf „Plan“ und ich erstelle deinen Plan aus deinen Daten.")
        null -> charlaLocal(message, today, java.time.LocalTime.now().hour)
            ?: if (message.contains("plan", ignoreCase = true) || message.contains("piano", ignoreCase = true)) {
                t("Claro, pulsa en \"Plan\" y te lo armo con tus datos de esta semana.",
                    "Sure, tap \"Plan\" and I'll put it together with this week's data.",
                    "Claro, toque em \"Plano\" e eu monto com seus dados desta semana.",
                    "Bien sûr, appuie sur « Plan » et je le prépare avec tes données de la semaine.",
                    "Certo, tocca \"Piano\" e lo preparo con i dati di questa settimana.",
                    "Klar, tippe auf „Plan“ und ich stelle ihn mit den Daten dieser Woche zusammen.")
            } else {
                localReportText(report, today)
            }
    }

    /**
     * Respuestas de charla del motor local (sin IA): saludos, gracias, "como
     * estas", despedidas o desanimo. Devuelve null si el mensaje no es charla.
     * Antes un simple "hola" devolvia el informe entero de datos.
     * 0.1.9: entiende y responde tambien en en, pt, fr, it y de.
     */
    fun charlaLocal(message: String, today: DailyMetrics, hora: Int): String? {
        val txt = java.text.Normalizer.normalize(message.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace("ß", "ss")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ").trim()
        if (txt.isEmpty()) return null
        fun tiene(vararg p: String) = p.any { Regex("\\b$it\\b").containsMatchIn(txt) }
        val corto = txt.split(" ").size <= 6
        val pasos = today.steps
        val faltan = (today.stepGoal - pasos).coerceAtLeast(0)
        val saludoHora = when (hora) {
            in 5..11 -> t("Buenos días", "Good morning", "Bom dia", "Bonjour", "Buongiorno", "Guten Morgen")
            in 12..19 -> t("Buenas tardes", "Good afternoon", "Boa tarde", "Bonjour", "Buon pomeriggio", "Guten Tag")
            else -> t("Buenas noches", "Good evening", "Boa noite", "Bonsoir", "Buonasera", "Guten Abend")
        }
        val gancho = when {
            pasos <= 0 -> t("¿Qué te apetece hacer hoy?", "What do you feel like doing today?", "O que você quer fazer hoje?",
                "Qu'est-ce que tu as envie de faire aujourd'hui ?", "Cosa ti va di fare oggi?", "Worauf hast du heute Lust?")
            faltan == 0 -> t("Por cierto, ya cumpliste tu meta de pasos hoy. ¡Bien hecho! ¿En qué te ayudo?",
                "By the way, you already hit your step goal today. Well done! How can I help?",
                "Aliás, você já bateu sua meta de passos hoje. Muito bem! Em que posso ajudar?",
                "Au fait, tu as déjà atteint ton objectif de pas aujourd'hui. Bravo ! Comment puis-je t'aider ?",
                "A proposito, hai già raggiunto il tuo obiettivo di passi oggi. Ben fatto! Come posso aiutarti?",
                "Übrigens hast du dein Schrittziel heute schon erreicht. Gut gemacht! Wie kann ich helfen?")
            hora >= 20 -> t("Llevas $pasos pasos hoy. ¿Qué tal el día?", "You've done $pasos steps today. How was your day?",
                "Você já deu $pasos passos hoje. Como foi o dia?", "Tu as fait $pasos pas aujourd'hui. Comment s'est passée ta journée ?",
                "Oggi hai fatto $pasos passi. Com'è andata la giornata?", "Du hast heute $pasos Schritte gemacht. Wie war dein Tag?")
            else -> t("Llevas $pasos pasos; te faltan unos $faltan para la meta. ¿Te animas a un paseo?",
                "You're at $pasos steps; about $faltan more to reach your goal. Up for a walk?",
                "Você está com $pasos passos; faltam uns $faltan para a meta. Topa uma caminhada?",
                "Tu en es à $pasos pas ; il t'en manque environ $faltan pour l'objectif. Une petite marche ?",
                "Sei a $pasos passi; te ne mancano circa $faltan per l'obiettivo. Ti va una passeggiata?",
                "Du bist bei $pasos Schritten; bis zum Ziel fehlen etwa $faltan. Lust auf einen Spaziergang?")
        }
        val descansa = t("Que descanses. Mañana seguimos. 🌙", "Sleep well. We'll carry on tomorrow. 🌙", "Descanse bem. Amanhã continuamos. 🌙",
            "Repose-toi bien. On continue demain. 🌙", "Riposa bene. Domani continuiamo. 🌙", "Schlaf gut. Morgen machen wir weiter. 🌙")
        return when {
            // "Buenas noches" a partir de las 21 h es despedida, no saludo.
            corto && hora >= 21 && tiene("buenas noches", "good night", "boa noite", "bonne nuit", "buonanotte", "gute nacht") -> descansa
            corto && tiene("hola", "buenas", "buenos dias", "buenas tardes", "buenas noches", "hey", "que tal", "saludos",
                "hello", "hi", "good morning", "good afternoon", "good evening", "ola", "oi", "bom dia", "boa tarde",
                "bonjour", "salut", "bonsoir", "ciao", "buongiorno", "buonasera", "hallo", "guten morgen", "guten tag", "guten abend", "servus") ->
                "$saludoHora 🐼 $gancho"
            tiene("como estas", "como andas", "como te va", "que haces", "how are you", "how s it going", "tudo bem", "como vai",
                "ca va", "comment vas tu", "come stai", "wie geht s", "wie geht es dir") ->
                t("Aquí, con ganas de verte moverte un poco. 😄 ¿Y tú, cómo te sientes hoy?",
                    "Right here, keen to see you move a bit. 😄 And you, how do you feel today?",
                    "Aqui, com vontade de ver você se mexer um pouco. 😄 E você, como se sente hoje?",
                    "Ici, impatient de te voir bouger un peu. 😄 Et toi, comment te sens-tu aujourd'hui ?",
                    "Qui, con la voglia di vederti muovere un po'. 😄 E tu, come ti senti oggi?",
                    "Hier, und ich freue mich, wenn du dich ein bisschen bewegst. 😄 Und du, wie fühlst du dich heute?")
            corto && tiene("gracias", "muchas gracias", "te lo agradezco", "genial gracias", "thanks", "thank you",
                "obrigado", "obrigada", "merci", "grazie", "danke") ->
                t("¡A ti! Para eso estoy. Si necesitas algo más, aquí me tienes.",
                    "You're welcome! That's what I'm here for. If you need anything else, just ask.",
                    "De nada! É para isso que estou aqui. Se precisar de mais alguma coisa, é só falar.",
                    "Avec plaisir ! Je suis là pour ça. Si tu as besoin d'autre chose, je suis là.",
                    "Figurati! Sono qui per questo. Se ti serve altro, chiedi pure.",
                    "Gern geschehen! Dafür bin ich da. Wenn du noch etwas brauchst, sag Bescheid.")
            corto && tiene("adios", "chao", "hasta luego", "nos vemos", "buenas noches panda", "bye", "goodbye", "see you",
                "tchau", "ate logo", "au revoir", "a plus", "arrivederci", "a dopo", "tschuss", "bis spater", "auf wiedersehen") ->
                if (hora >= 20) descansa else t("¡Hasta luego! Sigue sumando pasos.", "See you! Keep adding steps.",
                    "Até logo! Continue somando passos.", "À plus ! Continue d'ajouter des pas.",
                    "A dopo! Continua a sommare passi.", "Bis später! Sammle weiter Schritte.")
            tiene("cansado", "cansada", "agotado", "agotada", "sin ganas", "desanimado", "desanimada", "triste", "estresado", "estresada",
                "tired", "exhausted", "sad", "stressed", "unmotivated", "cansado", "exausto", "exausta", "estressado", "estressada",
                "fatigue", "epuise", "epuisee", "stresse", "stressee", "stanco", "stanca", "stressato", "stressata",
                "mude", "erschopft", "traurig", "gestresst") ->
                t("Te entiendo, hay días así y no pasa nada. Hoy no hace falta darlo todo: " +
                    "un paseo tranquilo de 10 minutos o unos estiramientos ya cuentan. " +
                    "Y si puedes, acuéstate un poco antes esta noche. ¿Qué crees que te ha dejado así?",
                    "I get it, some days are like that and that's fine. You don't need to give it your all today: " +
                        "a calm 10-minute walk or some stretching already counts. " +
                        "And if you can, go to bed a bit earlier tonight. What do you think left you feeling this way?",
                    "Eu entendo, tem dias assim e está tudo bem. Hoje não precisa dar tudo: " +
                        "uma caminhada tranquila de 10 minutos ou uns alongamentos já contam. " +
                        "E se puder, deite-se um pouco mais cedo hoje. O que você acha que te deixou assim?",
                    "Je comprends, il y a des jours comme ça et ce n'est pas grave. Pas besoin de tout donner aujourd'hui : " +
                        "une marche tranquille de 10 minutes ou quelques étirements, ça compte déjà. " +
                        "Et si tu peux, couche-toi un peu plus tôt ce soir. Qu'est-ce qui t'a mis dans cet état, à ton avis ?",
                    "Ti capisco, ci sono giorni così e va bene. Oggi non serve dare il massimo: " +
                        "una passeggiata tranquilla di 10 minuti o un po' di stretching contano già. " +
                        "E se puoi, stasera vai a letto un po' prima. Cosa pensi che ti abbia fatto sentire così?",
                    "Ich verstehe dich, solche Tage gibt es, und das ist in Ordnung. Du musst heute nicht alles geben: " +
                        "ein ruhiger Spaziergang von 10 Minuten oder etwas Dehnen zählt schon. " +
                        "Und wenn du kannst, geh heute etwas früher ins Bett. Was glaubst du, hat dich so mitgenommen?")
            corto && tiene("ok", "vale", "perfecto", "listo", "entendido", "dale", "okay", "perfect", "got it", "fine",
                "certo", "beleza", "d accord", "parfait", "va bene", "perfetto", "alles klar", "gut", "perfekt") ->
                t("Perfecto. Cuando quieras seguimos.", "Perfect. We'll continue whenever you like.", "Perfeito. Quando quiser, continuamos.",
                    "Parfait. On continue quand tu veux.", "Perfetto. Continuiamo quando vuoi.", "Perfekt. Wir machen weiter, wann du willst.")
            else -> null
        }
    }

    private fun localReportText(report: HealthReport, today: DailyMetrics): String = buildString {
        appendLine(t("Te cuento cómo vas hoy:", "Here's how you're doing today:", "Veja como você está hoje:",
            "Voici où tu en es aujourd'hui :", "Ecco come stai andando oggi:", "So läuft es heute bei dir:"))
        appendLine()
        appendLine("- " + t("Puntuación", "Score", "Pontuação", "Score", "Punteggio", "Punktzahl") + ": **${report.score}/100**")
        appendLine("- " + t("Pasos", "Steps", "Passos", "Pas", "Passi", "Schritte") + ": **${today.steps}** " +
            t("de", "of", "de", "sur", "su", "von") + " ${today.stepGoal}")
        appendLine("- " + t("Sueño", "Sleep", "Sono", "Sommeil", "Sonno", "Schlaf") + ": **${fmt(today.sleepHours)} h** (" +
            t("calidad", "quality", "qualidade", "qualité", "qualità", "Qualität") + " ${today.sleepQuality}/100)")
        if (today.avgHeartRate > 0) appendLine("- " + t("Pulso medio", "Average heart rate", "Frequência média",
            "Fréquence moyenne", "Battito medio", "Durchschnittspuls") + ": **${today.avgHeartRate} " +
            t("ppm", "bpm", "bpm", "bpm", "bpm", "bpm") + "**")
        if (today.spo2 > 0) appendLine("- " + t("Oxígeno", "Oxygen", "Oxigênio", "Oxygène", "Ossigeno", "Sauerstoff") + ": **${today.spo2}%**")
        appendLine()
        appendLine(t("Lo que yo miraría:", "What I'd look at:", "O que eu olharia:", "Ce que je regarderais :", "Cosa guarderei:", "Worauf ich achten würde:"))
        report.insights.take(3).forEach { insight ->
            appendLine("- **${insight.title}**: ${insight.detail}")
            if (insight.recommendation.isNotBlank()) appendLine("  - ${insight.recommendation}")
        }
        appendLine()
        appendLine(t("¿Quieres que profundicemos en alguno de estos puntos?", "Want to dig deeper into any of these points?",
            "Quer que a gente aprofunde algum desses pontos?", "Tu veux qu'on approfondisse l'un de ces points ?",
            "Vuoi approfondire uno di questi punti?", "Sollen wir einen dieser Punkte genauer anschauen?"))
    }

    private fun localSleepText(today: DailyMetrics): String = buildString {
        appendLine(t("**PLAN DE RELAJACIÓN PARA HOY** (motor local)", "**RELAXATION PLAN FOR TODAY** (local engine)",
            "**PLANO DE RELAXAMENTO PARA HOJE** (motor local)", "**PLAN DE RELAXATION POUR AUJOURD'HUI** (moteur local)",
            "**PIANO DI RILASSAMENTO PER OGGI** (motore locale)", "**ENTSPANNUNGSPLAN FÜR HEUTE** (lokale Engine)"))
        appendLine(t("- 2 h antes de dormir: baja las luces y evita la cafeína.", "- 2 h before bed: dim the lights and avoid caffeine.",
            "- 2 h antes de dormir: diminua as luzes e evite cafeína.", "- 2 h avant de dormir : baisse les lumières et évite la caféine.",
            "- 2 h prima di dormire: abbassa le luci ed evita la caffeina.", "- 2 h vor dem Schlafen: Licht dimmen und Koffein meiden."))
        appendLine(t("- 1 h antes: deja el móvil fuera de la cama.", "- 1 h before: keep your phone out of bed.",
            "- 1 h antes: deixe o celular fora da cama.", "- 1 h avant : laisse ton téléphone hors du lit.",
            "- 1 h prima: lascia il telefono fuori dal letto.", "- 1 h vorher: Handy aus dem Bett verbannen."))
        appendLine(t("- 30 min antes: respiración 4-7-8 durante 5 minutos (inhala 4 s, retén 7 s, suelta 8 s).",
            "- 30 min before: 4-7-8 breathing for 5 minutes (inhale 4 s, hold 7 s, exhale 8 s).",
            "- 30 min antes: respiração 4-7-8 por 5 minutos (inspire 4 s, segure 7 s, solte 8 s).",
            "- 30 min avant : respiration 4-7-8 pendant 5 minutes (inspire 4 s, retiens 7 s, expire 8 s).",
            "- 30 min prima: respirazione 4-7-8 per 5 minuti (inspira 4 s, trattieni 7 s, espira 8 s).",
            "- 30 Min. vorher: 4-7-8-Atmung für 5 Minuten (4 s einatmen, 7 s halten, 8 s ausatmen)."))
        appendLine(t("- 15 min antes: estiramientos suaves de espalda y piernas.", "- 15 min before: gentle back and leg stretches.",
            "- 15 min antes: alongamentos leves de costas e pernas.", "- 15 min avant : étirements doux du dos et des jambes.",
            "- 15 min prima: stretching leggero di schiena e gambe.", "- 15 Min. vorher: sanftes Dehnen von Rücken und Beinen."))
        appendLine(t("- Hora objetivo: acostarte siempre a la misma hora, incluso el fin de semana.",
            "- Target time: go to bed at the same time every day, even on weekends.",
            "- Horário-alvo: deitar sempre no mesmo horário, inclusive no fim de semana.",
            "- Heure cible : te coucher toujours à la même heure, même le week-end.",
            "- Orario obiettivo: andare a letto sempre alla stessa ora, anche nel fine settimana.",
            "- Zielzeit: immer zur gleichen Zeit ins Bett gehen, auch am Wochenende."))
        if (today.sleepHours > 0) {
            val h = fmt(today.sleepHours)
            appendLine()
            appendLine(t("Dormiste **$h h**. Con pequeños ajustes de rutina se ganan 30-45 minutos por noche.",
                "You slept **$h h**. Small routine tweaks can add 30-45 minutes a night.",
                "Você dormiu **$h h**. Pequenos ajustes na rotina rendem 30-45 minutos por noite.",
                "Tu as dormi **$h h**. De petits ajustements de routine font gagner 30-45 minutes par nuit.",
                "Hai dormito **$h h**. Piccoli ritocchi alla routine fanno guadagnare 30-45 minuti a notte.",
                "Du hast **$h h** geschlafen. Kleine Anpassungen der Routine bringen 30-45 Minuten pro Nacht."))
        }
    }

    private fun localNutritionText(today: DailyMetrics): String = buildString {
        val kcal = today.caloriesKcal
        appendLine(t("**IDEAS SENCILLAS SEGÚN TU ACTIVIDAD DE HOY** ($kcal kcal activas)",
            "**SIMPLE IDEAS BASED ON TODAY'S ACTIVITY** ($kcal active kcal)",
            "**IDEIAS SIMPLES DE ACORDO COM SUA ATIVIDADE DE HOJE** ($kcal kcal ativas)",
            "**IDÉES SIMPLES SELON TON ACTIVITÉ DU JOUR** ($kcal kcal actives)",
            "**IDEE SEMPLICI IN BASE ALLA TUA ATTIVITÀ DI OGGI** ($kcal kcal attive)",
            "**EINFACHE IDEEN PASSEND ZU DEINER HEUTIGEN AKTIVITÄT** ($kcal aktive kcal)"))
        appendLine(t("- Desayuno: avena con fruta y yogur natural.", "- Breakfast: oats with fruit and plain yogurt.",
            "- Café da manhã: aveia com fruta e iogurte natural.", "- Petit-déjeuner : flocons d'avoine, fruits et yaourt nature.",
            "- Colazione: avena con frutta e yogurt bianco.", "- Frühstück: Haferflocken mit Obst und Naturjoghurt."))
        appendLine(t("- Comida: proteína (pollo, huevo, legumbre) + verdura + arroz o patata.",
            "- Lunch: protein (chicken, eggs, legumes) + vegetables + rice or potato.",
            "- Almoço: proteína (frango, ovo, leguminosas) + legumes + arroz ou batata.",
            "- Déjeuner : protéines (poulet, œuf, légumineuses) + légumes + riz ou pomme de terre.",
            "- Pranzo: proteine (pollo, uova, legumi) + verdura + riso o patate.",
            "- Mittagessen: Eiweiß (Hähnchen, Ei, Hülsenfrüchte) + Gemüse + Reis oder Kartoffeln."))
        appendLine(t("- Snack: fruta + un puñado de frutos secos.", "- Snack: fruit + a handful of nuts.",
            "- Lanche: fruta + um punhado de castanhas.", "- En-cas : un fruit + une poignée de fruits secs.",
            "- Spuntino: frutta + una manciata di frutta secca.", "- Snack: Obst + eine Handvoll Nüsse."))
        appendLine(t("- Cena: ligera, tipo tortilla con ensalada.", "- Dinner: something light, like an omelette with salad.",
            "- Jantar: leve, tipo omelete com salada.", "- Dîner : léger, comme une omelette avec une salade.",
            "- Cena: leggera, tipo frittata con insalata.", "- Abendessen: leicht, zum Beispiel ein Omelett mit Salat."))
        appendLine()
        appendLine(t("Bebe agua a intervalos regulares: es la mejora de rendimiento más barata.",
            "Drink water at regular intervals: it's the cheapest performance boost.",
            "Beba água em intervalos regulares: é a melhoria de desempenho mais barata.",
            "Bois de l'eau à intervalles réguliers : c'est le gain de performance le moins cher.",
            "Bevi acqua a intervalli regolari: è il miglioramento delle prestazioni più economico.",
            "Trink regelmäßig Wasser: Das ist die günstigste Leistungssteigerung."))
    }

    private fun localMotivationText(report: HealthReport, today: DailyMetrics): String = buildString {
        val missing = (today.stepGoal - today.steps).coerceAtLeast(0)
        val metaPasos = today.stepGoal
        appendLine(t("**RETO DE HOY**", "**TODAY'S CHALLENGE**", "**DESAFIO DE HOJE**", "**DÉFI DU JOUR**", "**SFIDA DI OGGI**", "**HEUTIGE HERAUSFORDERUNG**"))
        appendLine(
            if (missing > 0) t("Te quedan **$missing pasos** para tu meta. Con 2 paseos de 10 minutos la cierras.",
                "You have **$missing steps** left to your goal. Two 10-minute walks will do it.",
                "Faltam **$missing passos** para sua meta. Com 2 caminhadas de 10 minutos você fecha.",
                "Il te reste **$missing pas** pour ton objectif. Deux marches de 10 minutes et c'est fait.",
                "Ti mancano **$missing passi** per il tuo obiettivo. Con 2 passeggiate di 10 minuti ci arrivi.",
                "Dir fehlen noch **$missing Schritte** bis zum Ziel. Zwei Spaziergänge à 10 Minuten reichen.")
            else t("Ya superaste tu meta de **$metaPasos pasos**. Ahora suma 10 minutos de movilidad.",
                "You've already passed your goal of **$metaPasos steps**. Now add 10 minutes of mobility.",
                "Você já superou sua meta de **$metaPasos passos**. Agora some 10 minutos de mobilidade.",
                "Tu as déjà dépassé ton objectif de **$metaPasos pas**. Ajoute maintenant 10 minutes de mobilité.",
                "Hai già superato il tuo obiettivo di **$metaPasos passi**. Ora aggiungi 10 minuti di mobilità.",
                "Du hast dein Ziel von **$metaPasos Schritten** schon übertroffen. Jetzt noch 10 Minuten Mobilität.")
        )
        appendLine()
        val s = report.score
        appendLine(t("Puntuación de hoy: **$s/100**. Mañana lo importante no es empezar de cero, es no parar.",
            "Today's score: **$s/100**. Tomorrow, what matters isn't starting from scratch, it's not stopping.",
            "Pontuação de hoje: **$s/100**. Amanhã, o importante não é começar do zero, é não parar.",
            "Score du jour : **$s/100**. Demain, l'important n'est pas de repartir de zéro, c'est de ne pas s'arrêter.",
            "Punteggio di oggi: **$s/100**. Domani l'importante non è ripartire da zero, ma non fermarsi.",
            "Heutige Punktzahl: **$s/100**. Morgen geht es nicht darum, bei null anzufangen, sondern nicht aufzuhören."))
    }

    // ========================================================================
    //  UTILIDADES
    // ========================================================================
    private fun fmt(value: Double): String = ((value * 10).toInt() / 10.0).toString()

    private fun fmt(value: Float): String = ((value * 10).toInt() / 10.0).toString()

    private fun minutesForRemaining(today: DailyMetrics): Int {
        val remaining = (today.stepGoal - today.steps).coerceAtLeast(0)
        return (remaining / 110).coerceIn(5, 45)   // ~110 pasos por minuto
    }

    private fun dayProgress(today: DailyMetrics): Float =
        if (today.stepGoal <= 0) 0f else (today.steps.toFloat() / today.stepGoal).coerceIn(0f, 1f)
}

// ============================================================================
//  PARSER DEL PLAN DE GEMINI -> TrainingPlan
// ============================================================================
/**
 * Convierte el texto markdown que devuelve Gemini (formato de PromptBuilder) en
 * un [TrainingPlan] mostrable. Si algo falta, se rellena con valores sensatos;
 * si no se reconoce ningun dia, se devuelve null y se usa el plan local.
 * Las etiquetas del formato (PLAN:, LUNES:...) siempre van en español.
 */
object TrainingPlanParser {

    private val WEEK_DAYS = listOf(
        "LUNES", "MARTES", "MIERCOLES", "MIÉRCOLES", "JUEVES", "VIERNES", "SABADO", "SÁBADO", "DOMINGO"
    )

    /** Palabras de descanso en los 6 idiomas (la IA escribe el enfoque en el idioma del usuario). */
    private val DESCANSO = listOf("descanso", "rest", "repos", "riposo", "ruhe", "erholung", "pausa")

    private fun esDescanso(focus: String) = DESCANSO.any { focus.contains(it, ignoreCase = true) }

    fun parse(text: String): TrainingPlan? {
        val clean = text.replace("*", "").replace("```", "")
        val days = WEEK_DAYS.mapNotNull { day -> parseDay(clean, day) }
        if (days.isEmpty()) return null

        val title = Regex("PLAN\\s*:\\s*(.+)", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.trim()?.take(80)
            ?: t("Plan de entrenamiento Panda Fit", "Panda Fit training plan", "Plano de treino Panda Fit",
                "Plan d'entraînement Panda Fit", "Piano di allenamento Panda Fit", "Panda-Fit-Trainingsplan")
        val goal = Regex("OBJETIVO\\s*:\\s*(.+)", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.trim()
            ?: t("Mejorar la forma física", "Improve fitness", "Melhorar a forma física", "Améliorer la forme physique",
                "Migliorare la forma fisica", "Fitness verbessern")
        val level = Regex("NIVEL\\s*:\\s*(.+)", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.trim()?.split(" ")?.firstOrNull() ?: "Intermedio"
        val daysPerWeek = Regex("DIAS_SEMANA\\s*:\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.toIntOrNull()
            ?: days.count { !esDescanso(it.focus) }.coerceAtLeast(1)
        val weeklyMinutes = Regex("MINUTOS_SEMANA\\s*:\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.toIntOrNull()
            ?: days.sumOf { it.totalMinutes }
        val rationale = Regex("MOTIVO\\s*:\\s*(.+)", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.trim()
            ?: t("Generado por el Asistente IA Fitness con tus datos agregados.",
                "Generated by the AI Fitness Assistant from your aggregated data.",
                "Gerado pelo Assistente IA Fitness com seus dados agregados.",
                "Généré par l'assistant IA Fitness à partir de tes données agrégées.",
                "Generato dall'Assistente IA Fitness con i tuoi dati aggregati.",
                "Vom KI-Fitnessassistenten aus deinen zusammengefassten Daten erstellt.")

        return TrainingPlan(
            id = UUID.randomUUID().toString(),
            title = title,
            goal = goal,
            daysPerWeek = daysPerWeek.coerceIn(1, 7),
            weeklyMinutes = weeklyMinutes,
            level = level,
            rationale = rationale,
            days = days,
            source = "gemini"
        )
    }

    private fun parseDay(text: String, day: String): TrainingDay? {
        // Se normalizan los acentos del nombre del dia (MIERCOLES / MIÉRCOLES).
        val normalized = day.replace("É", "E").replace("Í", "I").replace("Á", "A")
        // El separador puede ser ":" o "|" y admite espacios antes.
        val regex = Regex(
            "^\\s*$normalized\\s*[:|]\\s*(.+)$",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
        )
        val line = regex.find(text)?.groupValues?.get(1)?.trim() ?: return null

        val parts = line.split("|").map { it.trim() }
        val focus = parts.getOrNull(0)?.takeIf { it.isNotBlank() }
            ?: t("Entrenamiento", "Workout", "Treino", "Entraînement", "Allenamento", "Training")
        val minutes = parts.getOrNull(1)?.let { Regex("(\\d+)").find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: 0
        val exercisesRaw = parts.drop(2).joinToString("|")

        val exercises = exercisesRaw
            .split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { parseExercise(it) }

        val isRest = esDescanso(focus) && exercises.isEmpty()
        return TrainingDay(
            day = day,
            focus = focus,
            totalMinutes = if (isRest) 0 else minutes.coerceIn(0, 180),
            intensity = when {
                isRest -> "Baja"
                focus.contains("alta", true) || focus.contains("hiit", true) -> "Alta"
                focus.contains("suave", true) || focus.contains("movilidad", true) -> "Baja"
                else -> "Media"
            },
            exercises = exercises
        )
    }

    /**
     * "Sentadillas: 3x12"  ->  sets=3, reps="12"
     * "Caminata: 20 minutos" -> durationMinutes=20
     */
    private fun parseExercise(raw: String): ExerciseItem {
        val name = raw.substringBefore(":").trim().ifBlank { raw.take(40) }
        val detail = raw.substringAfter(":", "").trim()

        Regex("(\\d+)\\s*[xX×-]\\s*(\\d+[\\-\\d]*)").find(detail)?.let { match ->
            return ExerciseItem(
                name = name,
                sets = match.groupValues[1].toIntOrNull() ?: 0,
                reps = match.groupValues[2],
                durationMinutes = 0,
                restSeconds = 45
            )
        }
        Regex("(\\d+)\\s*(?:min|minutos|minutes|minuti|minuten)", RegexOption.IGNORE_CASE).find(detail)?.let { match ->
            return ExerciseItem(
                name = name,
                durationMinutes = match.groupValues[1].toIntOrNull() ?: 0,
                notes = if (detail.length > match.value.length) detail else ""
            )
        }
        Regex("(\\d+)\\s*(?:seg|segundos|s\\b|sec|seconds|secondes|secondi|sekunden)", RegexOption.IGNORE_CASE).find(detail)?.let { match ->
            return ExerciseItem(
                name = name,
                sets = 1,
                durationMinutes = 0,
                notes = "${match.groupValues[1]} " + t("segundos", "seconds", "segundos", "secondes", "secondi", "Sekunden")
            )
        }
        return ExerciseItem(name = name, notes = detail)
    }
}
