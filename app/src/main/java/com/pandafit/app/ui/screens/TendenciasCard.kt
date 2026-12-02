// ============================================================================
//  Panda Fit - TendenciasCard.kt
//  0.2.6: TENDENCIAS DE OXIGENO Y PRESION de los ultimos 30 dias (lo medido
//  con el reloj y guardado en el archivo). Orientativo: no es un diagnostico.
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.Direccion
import com.pandafit.app.data.Tendencias
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.theme.PandaFitTheme
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun TendenciasCard() {
    val app = remember { PandaFitApplication.get() }
    val dias by app.archivo.dias.collectAsStateWithLifecycle()
    val tokens = PandaFitTheme.colors
    val desde = remember { LocalDate.now().minusDays(29).toString() }
    val spo2 = remember(dias) { Tendencias.spo2(dias, desde) }
    val presion = remember(dias) { Tendencias.presion(dias, desde) }
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                Idioma.tr(
                    "Oxígeno y presión · 30 días", "Oxygen and blood pressure · 30 days", "Oxigênio e pressão · 30 dias",
                    "Oxygène et tension · 30 jours", "Ossigeno e pressione · 30 giorni", "Sauerstoff und Blutdruck · 30 Tage"
                ),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            if (spo2.isEmpty() && presion.isEmpty()) {
                Text(
                    Idioma.tr(
                        "Mide el oxígeno y la presión con el reloj algunos días para ver aquí cómo evolucionan.",
                        "Measure oxygen and blood pressure with your watch on a few days to see their trend here.",
                        "Meça o oxigênio e a pressão com o relógio alguns dias para ver aqui como evoluem.",
                        "Mesure l'oxygène et la tension avec ta montre quelques jours pour voir ici leur évolution.",
                        "Misura ossigeno e pressione con l'orologio per qualche giorno per vederne qui l'andamento.",
                        "Miss an einigen Tagen Sauerstoff und Blutdruck mit der Uhr, um hier den Verlauf zu sehen."
                    ),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (spo2.isNotEmpty()) {
                val valores = spo2.map { it.second }
                val media = valores.average().roundToInt()
                TdFila(
                    Idioma.tr("Oxígeno (SpO2)", "Oxygen (SpO2)", "Oxigênio (SpO2)", "Oxygène (SpO2)", "Ossigeno (SpO2)", "Sauerstoff (SpO2)"),
                    "$media %", Tendencias.direccion(valores, 1.0), tokens.spo2
                )
                TdLinea(listOf(valores.map { it.toFloat() }), listOf(tokens.spo2), min = 85f, max = 100f)
                if (media < 94) {
                    Text(
                        Idioma.tr(
                            "Algo bajo de media. Si se repite y te falta el aire, coméntalo con tu médico.",
                            "A bit low on average. If it keeps happening and you're short of breath, talk to your doctor.",
                            "Um pouco baixo na média. Se repetir e faltar ar, fale com seu médico.",
                            "Un peu bas en moyenne. Si ça se répète et que tu manques de souffle, parles-en à ton médecin.",
                            "Un po' basso in media. Se si ripete e ti manca il fiato, parlane con il medico.",
                            "Im Schnitt etwas niedrig. Wenn es öfter vorkommt und dir die Luft fehlt, sprich mit deinem Arzt."
                        ),
                        style = MaterialTheme.typography.labelSmall, color = tokens.calories
                    )
                }
            }
            if (presion.isNotEmpty()) {
                val sis = presion.map { it.sistolica }
                val dia = presion.map { it.diastolica }
                val mediaS = sis.average().roundToInt()
                val mediaD = dia.average().roundToInt()
                TdFila(
                    Idioma.tr("Presión", "Blood pressure", "Pressão", "Tension", "Pressione", "Blutdruck"),
                    "$mediaS/$mediaD", Tendencias.direccion(sis, 5.0), tokens.heart
                )
                TdLinea(listOf(sis.map { it.toFloat() }, dia.map { it.toFloat() }), listOf(tokens.heart, tokens.distance), min = 50f, max = 180f)
                Text(
                    com.pandafit.app.share.InformePdf.clasificar(mediaS, mediaD),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    color = when {
                        mediaS >= 140 || mediaD >= 90 -> tokens.heart
                        mediaS >= 130 || mediaD >= 80 -> tokens.calories
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            }
            Text(
                Idioma.tr(
                    "Medidas del reloj: orientativas, no son un diagnóstico.", "Watch readings: a guide, not a diagnosis.",
                    "Medidas do relógio: orientativas, não são um diagnóstico.", "Mesures de la montre : indicatives, ce n'est pas un diagnostic.",
                    "Misure dell'orologio: indicative, non sono una diagnosi.", "Messwerte der Uhr: nur Richtwerte, keine Diagnose."
                ),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TdFila(nombre: String, valor: String, dir: Direccion?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(nombre, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        if (dir != null) {
            Text(
                "  " + when (dir) {
                    Direccion.SUBE -> "↑ " + Idioma.tr("sube", "rising", "subindo", "en hausse", "in salita", "steigt")
                    Direccion.BAJA -> "↓ " + Idioma.tr("baja", "falling", "descendo", "en baisse", "in calo", "sinkt")
                    Direccion.ESTABLE -> "→ " + Idioma.tr("estable", "stable", "estável", "stable", "stabile", "stabil")
                },
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Una o varias lineas con el rango vertical fijo [min, max]. */
@Composable
private fun TdLinea(series: List<List<Float>>, colores: List<Color>, min: Float, max: Float) {
    val guia = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
        val margen = 6.dp.toPx()
        val ancho = size.width - margen * 2
        val alto = size.height - margen * 2
        for (i in 0..2) {
            val y = margen + alto * i / 2f
            drawLine(guia, Offset(margen, y), Offset(size.width - margen, y), strokeWidth = 1.dp.toPx())
        }
        series.forEachIndexed { k, valores ->
            if (valores.isEmpty()) return@forEachIndexed
            val color = colores[k % colores.size]
            val puntos = valores.mapIndexed { i, v ->
                val fx = if (valores.size == 1) 0.5f else i / (valores.size - 1).toFloat()
                val fy = (v.coerceIn(min, max) - min) / (max - min)
                Offset(margen + ancho * fx, margen + alto * (1f - fy))
            }
            if (puntos.size >= 2) {
                val camino = Path()
                puntos.forEachIndexed { i, p -> if (i == 0) camino.moveTo(p.x, p.y) else camino.lineTo(p.x, p.y) }
                drawPath(camino, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
            puntos.forEach { drawCircle(color, radius = 3.dp.toPx(), center = it) }
        }
    }
}
