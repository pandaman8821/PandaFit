// ============================================================================
//  Panda Fit - NovedadesDialogo.kt
//  0.2.10: ventana "Novedades" que sale UNA vez despues de actualizar.
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pandafit.app.BuildConfig
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.Novedades

@Composable
fun NovedadesDialogo() {
    val ctx = LocalContext.current
    val libre = com.pandafit.app.servicios.ServiciosSabor.LIBRE
    var lista by remember { mutableStateOf(Novedades.alAbrir(ctx, BuildConfig.VERSION_CODE)) }
    if (lista.isEmpty()) return
    val cerrar = {
        Novedades.marcarVista(ctx, BuildConfig.VERSION_CODE)
        lista = emptyList()
    }
    AlertDialog(
        onDismissRequest = cerrar,
        title = {
            Text(
                Idioma.tr("Novedades", "What's new", "Novidades", "Nouveautés", "Novità", "Neuigkeiten") + " · " + BuildConfig.VERSION_NAME,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                lista.forEach { n ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(n.versionName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        n.puntos().filter { (_, soloCompleta) -> !(libre && soloCompleta) }.forEach { (t, _) ->
                            Text("• $t", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = cerrar) {
                Text(Idioma.tr("Entendido", "Got it", "Entendi", "Compris", "Ho capito", "Verstanden"))
            }
        }
    )
}
