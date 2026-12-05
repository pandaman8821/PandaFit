// ============================================================================
//  Panda Fit - InformePdf.kt
//  v26: INFORME PDF de los ultimos 30 dias para ensenarselo al medico:
//  resumen (pasos, sueno, pulso, presion, SpO2), graficas por dia y la tabla
//  con TODAS las presiones medidas y su clasificacion orientativa.
//  Se genera en el telefono (sin internet) y se abre el menu de compartir para
//  guardarlo, imprimirlo o enviarlo. No lleva nombre ni datos de contacto.
//  0.1.9: en el idioma de la app (es, en, pt, fr, it, de).
// ============================================================================
package com.pandafit.app.share

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.ResumenDia
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Atajo: texto en es, en, pt, fr, it, de. */
private fun t(es: String, en: String, pt: String, fr: String, it: String, de: String) =
    Idioma.tr(es, en, pt, fr, it, de)

object InformePdf {

    private const val ANCHO = 595   // A4 en puntos
    private const val ALTO = 842
    private const val MARGEN = 40f

    data class Datos(
        val dias: List<ResumenDia>,
        val edad: Int,
        val pesoKg: Int,
        val metaPasos: Int,
        val metaSueno: Float,
        /** 0.2.10: kcal apuntadas por dia (fecha -> kcal) y su meta. */
        val kcalComidas: Map<String, Int> = emptyMap(),
        val metaKcal: Int = 0,
        /** 0.2.10: registros de peso (fecha -> kg). */
        val pesos: Map<String, Double> = emptyMap()
    )

    /** Clasificacion orientativa (AHA 2017); NO es un diagnostico. */
    fun clasificar(s: Int, d: Int): String = when {
        s >= 180 || d >= 120 -> t("Muy alta: consultar ya", "Very high: see a doctor now", "Muito alta: consulte já",
            "Très élevée : consulter sans attendre", "Molto alta: consultare subito", "Sehr hoch: sofort ärztlich abklären")
        s >= 140 || d >= 90 -> t("Alta (grado 2)", "High (stage 2)", "Alta (estágio 2)", "Élevée (stade 2)", "Alta (grado 2)", "Hoch (Stufe 2)")
        s >= 130 || d >= 80 -> t("Alta (grado 1)", "High (stage 1)", "Alta (estágio 1)", "Élevée (stade 1)", "Alta (grado 1)", "Hoch (Stufe 1)")
        s >= 120 -> t("Elevada", "Elevated", "Elevada", "Augmentée", "Elevata", "Erhöht")
        s < 90 || d < 60 -> t("Baja", "Low", "Baixa", "Basse", "Bassa", "Niedrig")
        else -> t("Normal", "Normal", "Normal", "Normale", "Normale", "Normal")
    }

    /** Crea el PDF y abre "Compartir". Devuelve false si no hay datos. */
    fun compartir(context: Context, datos: Datos): Boolean {
        val archivo = generar(context, datos) ?: return false
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.compartir", archivo)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, t("Informe de salud (Panda Fit)", "Health report (Panda Fit)", "Relatório de saúde (Panda Fit)", "Rapport de santé (Panda Fit)", "Referto sulla salute (Panda Fit)", "Gesundheitsbericht (Panda Fit)"))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(envio, t("Guardar o enviar el informe", "Save or send the report", "Salvar ou enviar o relatório", "Enregistrer ou envoyer le rapport", "Salva o invia il referto", "Bericht speichern oder senden")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return true
    }

    fun generar(context: Context, datos: Datos, hoy: LocalDate = LocalDate.now()): File? {
        val desde = hoy.minusDays(29)
        val dias = datos.dias.filter {
            val f = runCatching { LocalDate.parse(it.fecha) }.getOrNull() ?: return@filter false
            f in desde..hoy
        }.sortedBy { it.fecha }
        if (dias.isEmpty()) return null

        val doc = PdfDocument()
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag(Idioma.actual()))
        val corto = DateTimeFormatter.ofPattern("d/M")
        var numPagina = 1
        var pagina = doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numPagina).create())
        var c = pagina.canvas
        var y = MARGEN

        val titulo = Paint().apply { color = Color.rgb(20, 22, 26); textSize = 20f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val sub = Paint().apply { color = Color.rgb(110, 115, 125); textSize = 10f; isAntiAlias = true }
        val texto = Paint().apply { color = Color.rgb(30, 32, 38); textSize = 11f; isAntiAlias = true }
        val negrita = Paint(texto).apply { typeface = Typeface.DEFAULT_BOLD }
        val seccion = Paint().apply { color = Color.rgb(20, 22, 26); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val acento = Color.rgb(95, 160, 40)

        fun nuevaPagina() {
            doc.finishPage(pagina)
            numPagina++
            pagina = doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numPagina).create())
            c = pagina.canvas
            y = MARGEN
        }
        fun asegurar(alto: Float) { if (y + alto > ALTO - MARGEN) nuevaPagina() }

        // ---------------------------------------------------------- CABECERA
        c.drawRect(0f, 0f, ANCHO.toFloat(), 6f, Paint().apply { color = acento })
        y += 14f
        c.drawText(t("Informe de salud", "Health report", "Relatório de saúde", "Rapport de santé", "Referto sulla salute", "Gesundheitsbericht"), MARGEN, y, titulo); y += 18f
        val de = desde.format(fmt); val a = hoy.format(fmt); val n = dias.size; val edad = datos.edad; val peso = datos.pesoKg
        c.drawText(t("Del $de al $a · $n días con datos · Generado con Panda Fit",
            "From $de to $a · $n days with data · Created with Panda Fit",
            "De $de a $a · $n dias com dados · Gerado com Panda Fit",
            "Du $de au $a · $n jours avec données · Généré avec Panda Fit",
            "Dal $de al $a · $n giorni con dati · Generato con Panda Fit",
            "Vom $de bis $a · $n Tage mit Daten · Erstellt mit Panda Fit"), MARGEN, y, sub); y += 14f
        c.drawText(t("Edad: $edad años · Peso: $peso kg · Medido con pulsera y teléfono.",
            "Age: $edad years · Weight: $peso kg · Measured with a band and phone.",
            "Idade: $edad anos · Peso: $peso kg · Medido com pulseira e celular.",
            "Âge : $edad ans · Poids : $peso kg · Mesuré avec un bracelet et un téléphone.",
            "Età: $edad anni · Peso: $peso kg · Misurato con braccialetto e telefono.",
            "Alter: $edad Jahre · Gewicht: $peso kg · Gemessen mit Armband und Handy."), MARGEN, y, sub); y += 12f
        c.drawText(t("Valores orientativos de un dispositivo de consumo: no sustituyen a una medición clínica.",
            "Approximate values from a consumer device: they do not replace a clinical measurement.",
            "Valores aproximados de um dispositivo de consumo: não substituem uma medição clínica.",
            "Valeurs indicatives d'un appareil grand public : elles ne remplacent pas une mesure clinique.",
            "Valori indicativi di un dispositivo di consumo: non sostituiscono una misurazione clinica.",
            "Richtwerte eines Verbrauchergeräts: Sie ersetzen keine klinische Messung."), MARGEN, y, sub); y += 24f

        // ----------------------------------------------------------- RESUMEN
        val presiones = dias.flatMap { d -> d.presiones.map { d.fecha to it } }
        val conPulso = dias.filter { it.pulsoMedio > 0 }
        val conSueno = dias.filter { (it.sueno?.dormidoMin ?: 0) > 0 }
        val conSpo2 = dias.filter { it.spo2 > 0 }
        val conPasos = dias.filter { it.pasos > 0 }
        c.drawText(t("Resumen", "Summary", "Resumo", "Résumé", "Riepilogo", "Zusammenfassung"), MARGEN, y, seccion); y += 18f
        fun fila(etiqueta: String, valor: String) {
            c.drawText(etiqueta, MARGEN, y, texto); c.drawText(valor, MARGEN + 190f, y, negrita); y += 16f
        }
        if (presiones.isNotEmpty()) {
            val ms = presiones.map { it.second.sistolica }.average().roundToInt()
            val md = presiones.map { it.second.diastolica }.average().roundToInt()
            val max = presiones.maxBy { it.second.sistolica }.second
            fila(t("Presión arterial media", "Average blood pressure", "Pressão arterial média", "Tension artérielle moyenne", "Pressione arteriosa media", "Mittlerer Blutdruck"),
                "$ms/$md mmHg  (${clasificar(ms, md)})")
            val np = presiones.size
            fila(t("Presión más alta", "Highest blood pressure", "Pressão mais alta", "Tension la plus élevée", "Pressione più alta", "Höchster Blutdruck"),
                "${max.sistolica}/${max.diastolica} mmHg · " + t("$np mediciones", "$np readings", "$np medições", "$np mesures", "$np misurazioni", "$np Messungen"))
        } else fila(t("Presión arterial", "Blood pressure", "Pressão arterial", "Tension artérielle", "Pressione arteriosa", "Blutdruck"),
            t("Sin mediciones en este periodo", "No readings in this period", "Sem medições neste período", "Aucune mesure sur cette période", "Nessuna misurazione in questo periodo", "Keine Messungen in diesem Zeitraum"))
        val ppm = t("ppm", "bpm", "bpm", "bpm", "bpm", "bpm")
        if (conPulso.isNotEmpty()) {
            fila(t("Pulso medio", "Average heart rate", "Frequência média", "Fréquence cardiaque moyenne", "Battito medio", "Durchschnittspuls"),
                "${conPulso.map { it.pulsoMedio }.average().roundToInt()} $ppm")
            fila(t("Pulso mínimo / máximo", "Min / max heart rate", "Frequência mínima / máxima", "Fréquence min / max", "Battito minimo / massimo", "Puls min. / max."),
                "${conPulso.filter { it.pulsoMin > 0 }.minOfOrNull { it.pulsoMin } ?: "-"} / ${conPulso.maxOf { it.pulsoMax }} $ppm")
        }
        if (conSueno.isNotEmpty()) {
            val m = conSueno.map { it.sueno!!.dormidoMin }.average().roundToInt()
            val h = m / 60; val mm = m % 60; val noches = conSueno.size; val meta = datos.metaSueno
            fila(t("Sueño medio", "Average sleep", "Sono médio", "Sommeil moyen", "Sonno medio", "Durchschnittlicher Schlaf"),
                t("$h h $mm min ($noches noches, meta $meta h)", "$h h $mm min ($noches nights, goal $meta h)", "$h h $mm min ($noches noites, meta $meta h)",
                    "$h h $mm min ($noches nuits, objectif $meta h)", "$h h $mm min ($noches notti, obiettivo $meta h)", "$h h $mm min ($noches Nächte, Ziel $meta h)"))
        }
        val media = t("media", "average", "média", "moyenne", "media", "Schnitt")
        if (conSpo2.isNotEmpty()) fila(t("Oxígeno en sangre (SpO2)", "Blood oxygen (SpO2)", "Oxigênio no sangue (SpO2)", "Oxygène sanguin (SpO2)", "Ossigeno nel sangue (SpO2)", "Blutsauerstoff (SpO2)"),
            "$media ${conSpo2.map { it.spo2 }.average().roundToInt()} % · " + t("mínimo", "minimum", "mínimo", "minimum", "minimo", "Minimum") + " ${conSpo2.minOf { it.spo2 }} %")
        // 0.2.10: comidas apuntadas y peso del periodo.
        val diasKcal = datos.kcalComidas.filter { (f, k) -> k > 0 && runCatching { LocalDate.parse(f) }.getOrNull()?.let { it in desde..hoy } == true }
        if (diasKcal.isNotEmpty()) {
            val mk = diasKcal.values.average().roundToInt(); val nk = diasKcal.size; val metaK = datos.metaKcal
            fila(t("Comidas apuntadas", "Logged meals", "Refeições anotadas", "Repas notés", "Pasti annotati", "Eingetragene Mahlzeiten"),
                t("$media $mk kcal/día ($nk días, meta $metaK)", "$media $mk kcal/day ($nk days, goal $metaK)", "$media $mk kcal/dia ($nk dias, meta $metaK)",
                    "$media $mk kcal/jour ($nk jours, objectif $metaK)", "$media $mk kcal/giorno ($nk giorni, obiettivo $metaK)", "$media $mk kcal/Tag ($nk Tage, Ziel $metaK)"))
        }
        val pesosPeriodo = datos.pesos.filterKeys { f -> runCatching { LocalDate.parse(f) }.getOrNull()?.let { it in desde..hoy } == true }.toSortedMap()
        if (pesosPeriodo.isNotEmpty()) {
            val p0 = pesosPeriodo.values.first(); val p1 = pesosPeriodo.values.last()
            val cambio = p1 - p0
            if (pesosPeriodo.size == 1) {
                fila(t("Peso", "Weight", "Peso", "Poids", "Peso", "Gewicht"),
                    "%.1f kg (".format(p0) + t("1 medida", "1 entry", "1 medida", "1 mesure", "1 misura", "1 Messung") + ")")
            } else {
                fila(t("Peso (primero → último)", "Weight (first → last)", "Peso (primeiro → último)", "Poids (premier → dernier)", "Peso (primo → ultimo)", "Gewicht (erstes → letztes)"),
                    "%.1f → %.1f kg (%s%.1f kg)".format(p0, p1, if (cambio > 0) "+" else "", cambio))
            }
        }
        if (conPasos.isNotEmpty()) fila(t("Pasos al día", "Steps per day", "Passos por dia", "Pas par jour", "Passi al giorno", "Schritte pro Tag"),
            "$media ${conPasos.map { it.pasos }.average().roundToInt()} (" + t("meta", "goal", "meta", "objectif", "obiettivo", "Ziel") + " ${datos.metaPasos})")
        y += 14f

        // ---------------------------------------------------------- GRAFICAS
        val etiquetas = (0..29).map { desde.plusDays(it.toLong()) }
        val porFecha = dias.associateBy { it.fecha }
        fun grafica(nombre: String, unidad: String, color: Int, referencia: Float?, valor: (ResumenDia) -> Float?, rango: ((ResumenDia) -> Pair<Float, Float>?)? = null, ajustarMin: Boolean = false) {
            asegurar(150f)
            c.drawText(nombre, MARGEN, y, seccion); y += 8f
            val izq = MARGEN + 28f; val der = ANCHO - MARGEN; val arriba = y + 6f; val abajo = y + 110f
            val vals = etiquetas.mapNotNull { porFecha[it.toString()]?.let(valor) }
            val altos = etiquetas.mapNotNull { porFecha[it.toString()]?.let { d -> rango?.invoke(d)?.second } }
            if (vals.isEmpty()) { c.drawText(t("Sin datos", "No data", "Sem dados", "Aucune donnée", "Nessun dato", "Keine Daten"), izq, arriba + 50f, sub); y = abajo + 26f; return }
            // 0.3.1: el peso no empieza en 0 (si no, un cambio de 1-2 kg no se ve).
            val minV = if (ajustarMin) ((vals.min() - 2f) / 2f).toInt() * 2f else 0f
            val maxV = if (ajustarMin) ((vals.max() + 2f) / 2f).toInt() * 2f + 2f
                else (listOfNotNull(vals.maxOrNull(), altos.maxOrNull(), referencia).max() * 1.1f).coerceAtLeast(1f)
            fun fr(v: Float) = ((v - minV) / (maxV - minV)).coerceIn(0f, 1f)
            val eje = Paint().apply { this.color = Color.rgb(220, 222, 226); strokeWidth = 0.8f }
            listOf(0f, 0.5f, 1f).forEach { f ->
                val yy = abajo - (abajo - arriba) * f
                c.drawLine(izq, yy, der, yy, eje)
                c.drawText("${(minV + (maxV - minV) * f).roundToInt()}", MARGEN - 4f, yy + 3f, sub)
            }
            referencia?.let { r ->
                val yy = abajo - (abajo - arriba) * fr(r)
                val p = Paint().apply { this.color = Color.rgb(200, 80, 80); strokeWidth = 1f; pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 3f), 0f) }
                c.drawLine(izq, yy, der, yy, p)
            }
            val paso = (der - izq) / 30f
            val barra = Paint().apply { this.color = color; isAntiAlias = true }
            val linea = Paint().apply { this.color = color; strokeWidth = 2f; isAntiAlias = true }
            etiquetas.forEachIndexed { i, f ->
                val d = porFecha[f.toString()] ?: return@forEachIndexed
                val x = izq + paso * i + paso / 2
                rango?.invoke(d)?.let { (a, b) ->
                    c.drawLine(x, abajo - (abajo - arriba) * fr(a), x, abajo - (abajo - arriba) * fr(b), linea)
                }
                val v = valor(d) ?: return@forEachIndexed
                if (rango == null) c.drawRect(x - paso * 0.32f, abajo - (abajo - arriba) * fr(v), x + paso * 0.32f, abajo, barra)
                else c.drawCircle(x, abajo - (abajo - arriba) * fr(v), 2.6f, barra)
                if (i % 5 == 0) c.drawText(f.format(corto), x - 8f, abajo + 12f, sub)
            }
            c.drawText(unidad, der - 40f, arriba - 2f, sub)
            y = abajo + 30f
        }
        grafica(t("Presión sistólica (media del día y rango)", "Systolic pressure (daily average and range)", "Pressão sistólica (média do dia e faixa)",
            "Tension systolique (moyenne du jour et plage)", "Pressione sistolica (media del giorno e intervallo)", "Systolischer Druck (Tagesmittel und Bereich)"), "mmHg", Color.rgb(220, 70, 100), 130f,
            { d -> d.presiones.takeIf { it.isNotEmpty() }?.map { it.sistolica }?.average()?.toFloat() },
            { d -> d.presiones.takeIf { it.isNotEmpty() }?.let { p -> p.minOf { it.diastolica }.toFloat() to p.maxOf { it.sistolica }.toFloat() } })
        grafica(t("Pulso (medio del día, mínimo-máximo)", "Heart rate (daily average, min-max)", "Frequência (média do dia, mín-máx)",
            "Fréquence cardiaque (moyenne du jour, min-max)", "Battito (media del giorno, min-max)", "Puls (Tagesmittel, Min-Max)"), ppm, Color.rgb(230, 90, 120), null,
            { d -> d.pulsoMedio.takeIf { it > 0 }?.toFloat() },
            { d -> if (d.pulsoMin > 0 && d.pulsoMax > 0) d.pulsoMin.toFloat() to d.pulsoMax.toFloat() else null })
        grafica(t("Horas de sueño", "Hours of sleep", "Horas de sono", "Heures de sommeil", "Ore di sonno", "Schlafstunden"), "h", Color.rgb(140, 110, 230), datos.metaSueno,
            { d -> d.sueno?.dormidoMin?.takeIf { it > 0 }?.let { it / 60f } })
        grafica(t("Pasos", "Steps", "Passos", "Pas", "Passi", "Schritte"), t("pasos", "steps", "passos", "pas", "passi", "Schritte"), acento, datos.metaPasos.toFloat(), { d -> d.pasos.takeIf { it > 0 }?.toFloat() })
        // 0.2.10: kcal apuntadas frente a la meta y peso.
        if (datos.kcalComidas.isNotEmpty()) {
            grafica(t("Kcal apuntadas en comidas", "Calories logged in meals", "Kcal anotadas em refeições", "Kcal notées dans les repas", "Kcal annotate nei pasti", "Eingetragene kcal"),
                "kcal", Color.rgb(230, 150, 40), datos.metaKcal.takeIf { it > 0 }?.toFloat(),
                { d -> datos.kcalComidas[d.fecha]?.takeIf { it > 0 }?.toFloat() })
        }
        if (datos.pesos.isNotEmpty()) {
            grafica(t("Peso", "Weight", "Peso", "Poids", "Peso", "Gewicht"), "kg", Color.rgb(70, 150, 220), null,
                { d -> datos.pesos[d.fecha]?.toFloat() }, { d -> datos.pesos[d.fecha]?.let { it.toFloat() to it.toFloat() } }, ajustarMin = true)
        }

        // ------------------------------------------- TABLA DE PRESIONES
        if (presiones.isNotEmpty()) {
            asegurar(60f)
            c.drawText(t("Todas las mediciones de presión", "All blood pressure readings", "Todas as medições de pressão", "Toutes les mesures de tension", "Tutte le misurazioni della pressione", "Alle Blutdruckmessungen"), MARGEN, y, seccion); y += 18f
            fun cabecera() {
                c.drawText(t("Fecha", "Date", "Data", "Date", "Data", "Datum"), MARGEN, y, negrita)
                c.drawText(t("Hora", "Time", "Hora", "Heure", "Ora", "Uhrzeit"), MARGEN + 110f, y, negrita)
                c.drawText(t("Sistólica / Diastólica", "Systolic / Diastolic", "Sistólica / Diastólica", "Systolique / Diastolique", "Sistolica / Diastolica", "Systolisch / Diastolisch"), MARGEN + 170f, y, negrita)
                c.drawText(t("Clasificación", "Category", "Classificação", "Classification", "Classificazione", "Einstufung"), MARGEN + 330f, y, negrita)
                y += 14f
            }
            cabecera()
            presiones.forEach { (fecha, p) ->
                if (y + 14f > ALTO - MARGEN) { nuevaPagina(); cabecera() }
                c.drawText(runCatching { LocalDate.parse(fecha).format(fmt) }.getOrDefault(fecha), MARGEN, y, texto)
                c.drawText("%d:%02d".format(p.minuto / 60, p.minuto % 60), MARGEN + 110f, y, texto)
                c.drawText("${p.sistolica} / ${p.diastolica} mmHg", MARGEN + 170f, y, texto)
                c.drawText(clasificar(p.sistolica, p.diastolica), MARGEN + 330f, y, texto)
                y += 14f
            }
        }
        doc.finishPage(pagina)

        val carpeta = File(context.cacheDir, "compartir").apply { mkdirs() }
        val archivo = File(carpeta, "PandaFit-informe-${hoy}.pdf")
        archivo.outputStream().use { doc.writeTo(it) }
        doc.close()
        return archivo
    }
}
