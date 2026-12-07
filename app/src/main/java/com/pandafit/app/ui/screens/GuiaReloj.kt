// ============================================================================
//  Panda Fit - GuiaReloj.kt
//  0.3.3: selector "¿Que reloj tienes?" + guia de pasos por marca. Se usa en
//  la Bienvenida y en "Tu reloj" (tarjeta plegable).
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.GuiaRelojes
import com.pandafit.app.data.TipoReloj
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlassPill

/** Lista de opciones (una por fila) para elegir el tipo de reloj. */
@Composable
fun SelectorReloj(elegido: TipoReloj?, lima: Color, onElegir: (TipoReloj) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoReloj.entries.forEach { t ->
            val sel = t == elegido
            val forma = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(forma)
                    .background(if (sel) lima.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, if (sel) lima else MaterialTheme.colorScheme.outlineVariant, forma)
                    .selectable(selected = sel, role = Role.RadioButton) { onElegir(t) }
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                Text(
                    t.nombre(), fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) lima else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** Que llega y los pasos numerados para el tipo elegido. */
@Composable
fun GuiaPasos(tipo: TipoReloj, lima: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            tipo.queLee(), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        tipo.pasos().forEachIndexed { i, texto ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(lima.copy(alpha = 0.16f)).border(1.dp, lima, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("${i + 1}", color = lima, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
                Spacer(Modifier.width(10.dp))
                Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

/** Tarjeta plegable de "Tu reloj": ¿Como conecto mi reloj? */
@Composable
fun GuiaRelojCard() {
    val ctx = LocalContext.current
    val lima = MaterialTheme.colorScheme.primary
    var abierta by remember { mutableStateOf(false) }
    var tipo by remember {
        mutableStateOf(
            GuiaRelojes.leer(ctx)
                ?: GuiaRelojes.sugerir(runCatching { PandaFitApplication.get().preferences.lastBleDeviceName }.getOrNull())
        )
    }
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Idioma.tr("¿Cómo conecto mi reloj?", "How do I connect my watch?", "Como conecto meu relógio?", "Comment connecter ma montre ?", "Come collego l'orologio?", "Wie verbinde ich meine Uhr?"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f)
                )
                PandaGlassPill(
                    text = if (abierta) Idioma.tr("Cerrar", "Close", "Fechar", "Fermer", "Chiudi", "Schließen")
                    else Idioma.tr("Ver guía", "View guide", "Ver guia", "Voir le guide", "Vedi guida", "Anleitung"),
                    accent = lima, onClick = { abierta = !abierta }
                )
            }
            if (abierta) {
                SelectorReloj(tipo, lima) { tipo = it; GuiaRelojes.guardar(ctx, it) }
                tipo?.let { GuiaPasos(it, lima) }
            }
        }
    }
}
