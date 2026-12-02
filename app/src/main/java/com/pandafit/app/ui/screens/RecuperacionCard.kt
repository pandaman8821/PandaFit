// ============================================================================
//  Panda Fit - RecuperacionCard.kt
//  0.2.5: tarjeta de Inicio con la PUNTUACION DE RECUPERACION de hoy (0-100),
//  el consejo del dia y las tres partes (sueno, pulso en reposo, esfuerzo de
//  ayer). Sin datos explica que hace falta para verla.
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.NivelRecuperacion
import com.pandafit.app.data.Recuperacion
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlyph
import com.pandafit.app.ui.components.PandaGlyphIcon
import com.pandafit.app.ui.components.PandaProgressBar
import com.pandafit.app.ui.theme.PandaFitTheme

@Composable
fun RecuperacionCard() {
    val app = remember { PandaFitApplication.get() }
    val dias by app.archivo.dias.collectAsStateWithLifecycle()
    val sesiones by app.workoutHistory.sesiones.collectAsStateWithLifecycle()
    val r = remember(dias, sesiones) { Recuperacion.deHoy(dias, sesiones, app.preferences.sleepGoalHours) }
    val tokens = PandaFitTheme.colors
    val color = when (r?.nivel) {
        NivelRecuperacion.ALTA -> MaterialTheme.colorScheme.primary
        NivelRecuperacion.MEDIA -> tokens.calories
        NivelRecuperacion.BAJA -> tokens.heart
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val consejo = when (r?.nivel) {
        NivelRecuperacion.ALTA -> Idioma.tr(
            "Buen día para entrenar fuerte.", "Good day to train hard.", "Bom dia para treinar forte.",
            "Bonne journée pour t'entraîner fort.", "Buona giornata per allenarti forte.", "Guter Tag für ein hartes Training."
        )
        NivelRecuperacion.MEDIA -> Idioma.tr(
            "Entrena moderado: ritmo cómodo y buena técnica.", "Train moderately: easy pace and good form.",
            "Treine moderado: ritmo confortável e boa técnica.", "Entraîne-toi modérément : rythme confortable et bonne technique.",
            "Allenati in modo moderato: ritmo comodo e buona tecnica.", "Trainiere moderat: angenehmes Tempo und saubere Technik."
        )
        NivelRecuperacion.BAJA -> Idioma.tr(
            "Hoy mejor suave: paseo, movilidad o descanso.", "Take it easy today: a walk, mobility or rest.",
            "Hoje melhor leve: caminhada, mobilidade ou descanso.", "Aujourd'hui, vas-y doucement : marche, mobilité ou repos.",
            "Oggi meglio leggero: passeggiata, mobilità o riposo.", "Heute lieber locker: Spaziergang, Mobilität oder Ruhe."
        )
        null -> Idioma.tr(
            "Duerme con el reloj puesto y mide el pulso por la mañana para verla.",
            "Sleep with your watch on and measure your heart rate in the morning to see it.",
            "Durma com o relógio e meça o pulso de manhã para vê-la.",
            "Dors avec ta montre et mesure ton pouls le matin pour la voir.",
            "Dormi con l'orologio e misura il battito al mattino per vederlo.",
            "Schlaf mit der Uhr und miss morgens deinen Puls, um sie zu sehen."
        )
    }
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { PandaGlyphIcon(PandaGlyph.PULSO, MaterialTheme.colorScheme.surface, principal = color, size = 28.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        Idioma.tr("Recuperación", "Recovery", "Recuperação", "Récupération", "Recupero", "Erholung"),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(consejo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (r != null) {
                    Spacer(Modifier.width(8.dp))
                    Text("${r.puntos}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = color)
                }
            }
            if (r != null) {
                PandaProgressBar(progress = r.puntos / 100f, accent = color)
                val f = r.factores
                val partes = mutableListOf<String>()
                f.suenoMin?.let { m ->
                    partes += Idioma.tr("Sueño", "Sleep", "Sono", "Sommeil", "Sonno", "Schlaf") + " ${m / 60} h ${m % 60} min"
                }
                if (f.pulsoReposo != null && f.pulsoBase != null) {
                    partes += Idioma.tr("Pulso en reposo", "Resting HR", "Pulso em repouso", "Pouls au repos", "Battito a riposo", "Ruhepuls") +
                        " ${f.pulsoReposo} (" + Idioma.tr("media", "avg", "média", "moy.", "media", "Schnitt") + " ${f.pulsoBase})"
                }
                f.esfuerzoAyer?.let { e ->
                    partes += Idioma.tr("Ayer", "Yesterday", "Ontem", "Hier", "Ieri", "Gestern") + ": " + when (Recuperacion.esfuerzoTexto(e)) {
                        "alto" -> Idioma.tr("esfuerzo alto", "hard effort", "esforço alto", "effort élevé", "sforzo alto", "hohe Belastung")
                        "normal" -> Idioma.tr("esfuerzo normal", "normal effort", "esforço normal", "effort normal", "sforzo normale", "normale Belastung")
                        else -> Idioma.tr("día suave", "easy day", "dia leve", "journée calme", "giornata leggera", "ruhiger Tag")
                    }
                }
                Text(
                    partes.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
