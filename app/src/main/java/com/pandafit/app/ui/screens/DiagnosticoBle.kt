// ============================================================================
//  Panda Fit - DiagnosticoBle.kt
//  0.3.2: el REGISTRO y el DIAGNOSTICO BLE salen del Inicio y viven en
//  "Tu reloj". RegistroBle guarda los ultimos 30 mensajes desde que se abre
//  la app (asi al entrar en "Tu reloj" ya hay historial).
// ============================================================================
package com.pandafit.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.R
import com.pandafit.app.ai.Idioma
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlassPill
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Ultimos mensajes BLE, recogidos en segundo plano desde que se abre la app. */
object RegistroBle {
    private val _lineas = MutableStateFlow<List<String>>(emptyList())
    val lineas: StateFlow<List<String>> = _lineas.asStateFlow()
    @Volatile private var iniciado = false

    fun iniciar(app: PandaFitApplication) {
        if (iniciado) return
        iniciado = true
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            app.bleManager.log.collect { l -> _lineas.value = (_lineas.value + l).takeLast(30) }
        }
    }
}

@Composable
fun DiagnosticoBleCard() {
    val context = LocalContext.current
    val app = remember { PandaFitApplication.get().also { RegistroBle.iniciar(it) } }
    val lineas by RegistroBle.lineas.collectAsStateWithLifecycle()
    var informeBase by remember { mutableStateOf<String?>(null) }

    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.ble_diag),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f)
                )
                PandaGlassPill(
                    text = if (informeBase == null) Idioma.tr("Ver informe", "View report", "Ver relatório", "Voir le rapport", "Vedi rapporto", "Bericht ansehen")
                    else stringResource(R.string.ai_close),
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = { informeBase = if (informeBase == null) app.bleManager.diagnostico() else null }
                )
            }
            Text(
                stringResource(R.string.ble_log_title),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (lineas.isEmpty()) {
                Text(
                    Idioma.tr(
                        "Aún no hay mensajes de la banda en esta sesión.",
                        "No band messages yet in this session.",
                        "Ainda não há mensagens da pulseira nesta sessão.",
                        "Pas encore de messages du bracelet dans cette session.",
                        "Ancora nessun messaggio dal braccialetto in questa sessione.",
                        "Noch keine Nachrichten vom Armband in dieser Sitzung."
                    ),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                lineas.takeLast(6).forEach { l ->
                    Text(
                        "• $l", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
                    )
                }
            }

            val base = informeBase
            if (base != null) {
                val informe = buildString {
                    append(base.trimEnd())
                    if (lineas.isNotEmpty()) {
                        appendLine(); appendLine()
                        appendLine("ULTIMOS MENSAJES:")
                        lineas.forEach { appendLine("- $it") }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PandaGlassPill(
                        text = stringResource(R.string.ble_diag_copy), icon = Icons.Filled.ContentCopy,
                        selected = true, accent = MaterialTheme.colorScheme.primary,
                        onClick = {
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("PandaFit BLE", informe))
                            Toast.makeText(context, R.string.ble_diag_copied, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    PandaGlassPill(
                        text = stringResource(R.string.ble_diag_share), icon = Icons.Filled.Share,
                        selected = true, accent = MaterialTheme.colorScheme.tertiary,
                        onClick = {
                            val envio = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "PandaFit - Diagnóstico BLE")
                                putExtra(Intent.EXTRA_TEXT, informe)
                            }
                            runCatching { context.startActivity(Intent.createChooser(envio, null)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                SelectionContainer {
                    Text(informe, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
