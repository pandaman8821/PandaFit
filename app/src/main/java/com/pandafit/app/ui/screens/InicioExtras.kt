// ============================================================================
//  Panda Fit - InicioExtras.kt
//  0.3.2: RESUMEN DE HOY (4 cifras grandes arriba del Inicio; al tocarlas se
//  baja a su tarjeta) y la ventana "Personalizar Inicio" (ordenar y ocultar).
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.ConfigInicio
import com.pandafit.app.data.Formato
import com.pandafit.app.data.TarjetaInicio
import com.pandafit.app.data.TarjetasInicio
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.theme.PandaFitTheme
import java.text.NumberFormat

@Composable
internal fun ResumenHoyCard(
    pasos: Int, metaPasos: Int,
    suenoMin: Int?,
    vasos: Int, metaVasos: Int,
    kcal: Int?, metaKcal: Int,
    pulso: Int?,
    onIr: (TarjetaInicio) -> Unit,
    onComidas: () -> Unit
) {
    val tokens = PandaFitTheme.colors
    val nf = NumberFormat.getIntegerInstance()
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 12.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Cifra(
                nf.format(pasos), Idioma.tr("pasos", "steps", "passos", "pas", "passi", "Schritte"),
                if (metaPasos > 0) pasos.toFloat() / metaPasos else 0f, tokens.steps, Modifier.weight(1f)
            ) { onIr(TarjetaInicio.PASOS) }
            Cifra(
                suenoMin?.let { Formato.horasMin(it).replace(" min", "") } ?: "--",
                Idioma.tr("sueño", "sleep", "sono", "sommeil", "sonno", "Schlaf"),
                (suenoMin ?: 0) / 480f, Color(0xFF8C6EE6), Modifier.weight(1f)
            ) { onIr(TarjetaInicio.SUENO) }
            Cifra(
                "$vasos/$metaVasos", Idioma.tr("vasos", "glasses", "copos", "verres", "bicchieri", "Gläser"),
                if (metaVasos > 0) vasos.toFloat() / metaVasos else 0f, tokens.distance, Modifier.weight(1f)
            ) { onIr(TarjetaInicio.AGUA) }
            if (kcal != null) {
                Cifra(
                    nf.format(kcal), Idioma.tr("kcal comidas", "kcal eaten", "kcal comidas", "kcal mangées", "kcal mangiate", "kcal gegessen"),
                    if (metaKcal > 0) kcal.toFloat() / metaKcal else 0f, tokens.calories, Modifier.weight(1f), onClick = onComidas
                )
            } else {
                Cifra(
                    pulso?.toString() ?: "--", "ppm", 0f, Color(0xFFE65A78), Modifier.weight(1f)
                ) { onIr(TarjetaInicio.PULSO_DIA) }
            }
        }
    }
}

@Composable
private fun Cifra(valor: String, etiqueta: String, progreso: Float, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            // 0.3.3: TalkBack lee "5.230 pasos, 52 % de la meta" de una vez.
            .semantics(mergeDescendants = true) {
                if (progreso > 0f) stateDescription = "${(progreso * 100).toInt().coerceAtMost(999)} %"
            }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            valor, fontSize = 19.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1, overflow = TextOverflow.Clip, textAlign = TextAlign.Center
        )
        Text(
            etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Box(Modifier.fillMaxWidth(0.8f).height(4.dp).clip(CircleShape).background(color.copy(alpha = 0.18f))) {
            if (progreso > 0f) {
                Box(Modifier.fillMaxWidth(progreso.coerceIn(0.04f, 1f)).height(4.dp).clip(CircleShape).background(color))
            }
        }
    }
}

/** Ordenar (flechas) y ocultar (interruptor) las tarjetas del Inicio. */
@Composable
internal fun PersonalizarInicioDialogo(onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val cfgActual by TarjetasInicio.config(ctx).collectAsStateWithLifecycle()
    val cfg = cfgActual ?: return
    val lima = MaterialTheme.colorScheme.primary
    fun guardar(n: ConfigInicio) = TarjetasInicio.guardar(ctx, n)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(
                Idioma.tr("Personalizar Inicio", "Customize Home", "Personalizar Início", "Personnaliser l'accueil", "Personalizza Home", "Startseite anpassen"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Text(
                    Idioma.tr(
                        "Ordena con las flechas y apaga lo que no uses.",
                        "Reorder with the arrows and turn off what you don't use.",
                        "Ordene com as setas e desligue o que não usa.",
                        "Réordonne avec les flèches et désactive ce que tu n'utilises pas.",
                        "Riordina con le frecce e spegni ciò che non usi.",
                        "Mit den Pfeilen sortieren, Unbenutztes ausschalten."
                    ),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                cfg.orden.forEachIndexed { i, t ->
                    val visible = t !in cfg.ocultas
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Flecha("▲", Idioma.tr("Subir", "Move up", "Subir", "Monter", "Sposta su", "Nach oben") + " " + t.nombre(), enabled = i > 0) { guardar(cfg.copy(orden = TarjetasInicio.mover(cfg.orden, t, -1))) }
                        Flecha("▼", Idioma.tr("Bajar", "Move down", "Descer", "Descendre", "Sposta giù", "Nach unten") + " " + t.nombre(), enabled = i < cfg.orden.lastIndex) { guardar(cfg.copy(orden = TarjetasInicio.mover(cfg.orden, t, 1))) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).toggleable(value = visible, role = Role.Switch) { on ->
                                guardar(cfg.copy(ocultas = if (on) cfg.ocultas - t else cfg.ocultas + t))
                            }
                        ) {
                        Text(
                            t.nombre(), modifier = Modifier.weight(1f).padding(start = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = visible,
                            onCheckedChange = null, // 0.3.3: lo maneja toda la fila (mas facil de tocar y de leer)
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = lima)
                        )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text(Idioma.tr("Listo", "Done", "Pronto", "Terminé", "Fatto", "Fertig")) }
        },
        dismissButton = {
            TextButton(onClick = { TarjetasInicio.restablecer(ctx) }) {
                Text(Idioma.tr("Restablecer", "Reset", "Restaurar", "Réinitialiser", "Ripristina", "Zurücksetzen"))
            }
        }
    )
}

@Composable
private fun Flecha(texto: String, descripcion: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto, fontSize = 14.sp, modifier = Modifier.clearAndSetSemantics { },
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        )
    }
}
