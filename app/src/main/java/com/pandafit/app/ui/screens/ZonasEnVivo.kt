// ============================================================================
//  Panda Fit - ZonasEnVivo.kt
//  0.2.6: ZONAS DE PULSO durante el entreno: zona actual (con su nombre) y una
//  barra con el tiempo en cada zona. Solo cuenta el pulso reciente del reloj.
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pandafit.app.ai.Idioma
import com.pandafit.app.ui.theme.PandaFitTheme

@Composable
fun ZonasEnVivo(zonaActual: Int, zonasSeg: List<Int>) {
    val tokens = PandaFitTheme.colors
    val colores = listOf(tokens.sleep, tokens.distance, tokens.steps, tokens.calories, tokens.heart)
    val nombres = listOf(
        Idioma.tr("Muy suave", "Very light", "Muito leve", "Très légère", "Molto leggera", "Sehr leicht"),
        Idioma.tr("Suave", "Light", "Leve", "Légère", "Leggera", "Leicht"),
        Idioma.tr("Aeróbica", "Aerobic", "Aeróbica", "Aérobie", "Aerobica", "Aerob"),
        Idioma.tr("Intensa", "Hard", "Intensa", "Intense", "Intensa", "Intensiv"),
        Idioma.tr("Máxima", "Maximum", "Máxima", "Maximale", "Massima", "Maximal")
    )
    val total = zonasSeg.sum()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            if (zonaActual in 1..5) {
                Idioma.tr("Zona {z} · {n}", "Zone {z} · {n}", "Zona {z} · {n}", "Zone {z} · {n}", "Zona {z} · {n}", "Zone {z} · {n}")
                    .replace("{z}", zonaActual.toString()).replace("{n}", nombres[zonaActual - 1])
            } else {
                Idioma.tr(
                    "Zona de pulso: sin pulso reciente del reloj", "Heart rate zone: no recent reading from the watch",
                    "Zona de pulso: sem pulso recente do relógio", "Zone cardiaque : pas de pouls récent de la montre",
                    "Zona cardiaca: nessun battito recente dall'orologio", "Pulszone: kein aktueller Puls von der Uhr"
                )
            },
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            color = if (zonaActual in 1..5) colores[zonaActual - 1] else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (total > 0) {
                zonasSeg.forEachIndexed { i, s ->
                    if (s > 0) Box(Modifier.weight(s.toFloat()).fillMaxHeight().background(colores[i % colores.size]))
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            (0 until 5).forEach { i ->
                val s = zonasSeg.getOrElse(i) { 0 }
                Text(
                    "Z${i + 1} ${s / 60}:${(s % 60).toString().padStart(2, '0')}",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = colores[i],
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
