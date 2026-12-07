// ============================================================================
//  Panda Fit - BloqueoPantalla.kt
//  0.3.3: pantalla que tapa la app mientras esta bloqueada y el ajuste de
//  Perfil para activar el bloqueo con huella.
// ============================================================================
package com.pandafit.app.ui.screens

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pandafit.app.R
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.BloqueoApp
import com.pandafit.app.ui.components.PandaGlassCard

/** Tapa toda la app (y se traga los toques) hasta que el usuario se identifique. */
@Composable
fun PantallaBloqueo() {
    val activity = LocalContext.current as? Activity
    val lima = MaterialTheme.colorScheme.primary
    val tinta = lerp(lima, Color.Black, 0.8f)
    LaunchedEffect(Unit) { activity?.let { BloqueoApp.pedir(it) } }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(32.dp)) {
            Image(painterResource(R.drawable.panda_cara), contentDescription = null, modifier = Modifier.size(96.dp))
            Text(
                Idioma.tr("Panda Fit está bloqueada", "Panda Fit is locked", "Panda Fit está bloqueado", "Panda Fit est verrouillé", "Panda Fit è bloccato", "Panda Fit ist gesperrt"),
                fontSize = 22.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center
            )
            Text(
                Idioma.tr("Usa tu huella, tu cara o el PIN del teléfono.", "Use your fingerprint, face or phone PIN.", "Use sua digital, rosto ou o PIN do telefone.", "Utilise ton empreinte, ton visage ou le code du téléphone.", "Usa impronta, volto o il PIN del telefono.", "Nutze Fingerabdruck, Gesicht oder die Telefon-PIN."),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(50))
                    .background(lima)
                    .clickable(role = Role.Button) { activity?.let { BloqueoApp.pedir(it) } },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    Idioma.tr("Desbloquear", "Unlock", "Desbloquear", "Déverrouiller", "Sblocca", "Entsperren"),
                    color = tinta, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

/** Ajuste de Perfil: activar o quitar el bloqueo (pide la huella para activarlo). */
@Composable
fun BloqueoAjusteCard(lima: Color) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    val disponible = remember { BloqueoApp.disponible(ctx) }
    var activo by remember { mutableStateOf(BloqueoApp.activo(ctx)) }

    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, glow = 0f, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    Idioma.tr("Bloqueo con huella", "Fingerprint lock", "Bloqueio com digital", "Verrouillage par empreinte", "Blocco con impronta", "Fingerabdruck-Sperre"),
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (disponible) Idioma.tr(
                        "Pide huella, cara o PIN al abrir la app y al volver tras 1 minuto fuera.",
                        "Asks for fingerprint, face or PIN when opening the app and after 1 minute away.",
                        "Pede digital, rosto ou PIN ao abrir o app e ao voltar após 1 minuto fora.",
                        "Demande empreinte, visage ou code à l'ouverture et après 1 minute d'absence.",
                        "Chiede impronta, volto o PIN all'apertura e dopo 1 minuto fuori.",
                        "Fragt beim Öffnen und nach 1 Minute Abwesenheit nach Fingerabdruck, Gesicht oder PIN."
                    ) else Idioma.tr(
                        "Necesita Android 10 o más y un bloqueo de pantalla puesto en el teléfono.",
                        "Needs Android 10+ and a screen lock set on the phone.",
                        "Precisa do Android 10+ e de um bloqueio de tela no telefone.",
                        "Nécessite Android 10+ et un verrouillage d'écran sur le téléphone.",
                        "Richiede Android 10+ e un blocco schermo sul telefono.",
                        "Benötigt Android 10+ und eine Displaysperre am Telefon."
                    ),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = activo && disponible,
                enabled = disponible,
                onCheckedChange = { on ->
                    if (on) {
                        // Se confirma con la huella ANTES de activarlo: asi nadie se queda fuera.
                        activity?.let { BloqueoApp.pedir(it) { BloqueoApp.activar(ctx, true); activo = true } }
                    } else {
                        BloqueoApp.activar(ctx, false); activo = false
                    }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onPrimary, checkedTrackColor = lima)
            )
        }
    }
}
