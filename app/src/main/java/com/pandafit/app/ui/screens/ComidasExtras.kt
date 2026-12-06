// ============================================================================
//  Panda Fit - ComidasExtras.kt
//  0.3.1: tarjetas de la pantalla de Comidas: temporizador de ayuno y menu
//  del dia con la IA.
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.ai.Idioma
import com.pandafit.app.ai.MenuDia
import com.pandafit.app.ai.MenuDiaIa
import com.pandafit.app.data.Ayuno
import com.pandafit.app.data.Comida
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlassPill
import com.pandafit.app.ui.theme.PandaFitTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Temporizador de ayuno intermitente. */
@Composable
internal fun AyunoCard() {
    val ctx = LocalContext.current
    var estado by remember { mutableStateOf(Ayuno.cargar(ctx)) }
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var historial by remember { mutableStateOf(Ayuno.historial(ctx)) }
    LaunchedEffect(estado.inicioMs) {
        while (true) {
            ahora = System.currentTimeMillis()
            Ayuno.revisar(ctx, ahora)
            delay(30_000)
        }
    }
    // 0.3.2: confeti una sola vez por ayuno al llegar a la meta.
    val completo = estado.activo && Ayuno.restanteMs(estado, ahora) == 0L
    LaunchedEffect(completo, estado.inicioMs) {
        if (completo) {
            com.pandafit.app.ui.components.Celebraciones.unaVez(
                ctx, "ayuno",
                Idioma.tr(
                    "¡Ayuno de ${estado.horas} h completado!", "${estado.horas} h fast done!", "Jejum de ${estado.horas} h concluído!",
                    "Jeûne de ${estado.horas} h terminé !", "Digiuno di ${estado.horas} h completato!", "${estado.horas}-h-Fasten geschafft!"
                ),
                marca = estado.inicioMs.toString()
            )
        }
    }
    val lima = MaterialTheme.colorScheme.primary
    val hora = DateTimeFormatter.ofPattern("HH:mm")
    fun horaDe(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime().format(hora)

    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                Idioma.tr("Ayuno intermitente", "Intermittent fasting", "Jejum intermitente", "Jeûne intermittent", "Digiuno intermittente", "Intervallfasten"),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ayuno.PLANES.forEach { h ->
                    PandaGlassPill(
                        text = "$h:${24 - h}",
                        selected = estado.horas == h,
                        modifier = Modifier.weight(1f),
                        onClick = { estado = Ayuno.cambiarPlan(ctx, h) }
                    )
                }
            }
            if (estado.activo) {
                val restante = Ayuno.restanteMs(estado, ahora)
                val hecho = restante == 0L
                Text(
                    if (hecho) Idioma.tr("¡Completado! Ya puedes comer.", "Done! You can eat now.", "Concluído! Já pode comer.", "Terminé ! Tu peux manger.", "Completato! Ora puoi mangiare.", "Geschafft! Du darfst essen.")
                    else Idioma.tr("Faltan", "Left", "Faltam", "Reste", "Mancano", "Noch") + " " + com.pandafit.app.data.Formato.horasMin(((restante + 59_999) / 60_000).toInt()),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = if (hecho) lima else MaterialTheme.colorScheme.onSurface
                )
                LinearProgressIndicator(
                    progress = { Ayuno.progreso(estado, ahora) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = lima, trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Text(
                    Idioma.tr("Empezaste a las", "Started at", "Começou às", "Commencé à", "Iniziato alle", "Begonnen um") + " " + horaDe(estado.inicioMs) +
                        " · " + Idioma.tr("terminas a las", "ends at", "termina às", "fin à", "finisce alle", "Ende um") + " " + horaDe(estado.finMs) +
                        " · " + Idioma.tr("llevas", "elapsed", "já são", "écoulé", "trascorse", "vergangen") + " " + com.pandafit.app.data.Formato.horasMin(((ahora - estado.inicioMs) / 60_000).toInt()),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PandaGlassPill(
                    text = Idioma.tr("Terminar ayuno", "End fast", "Encerrar jejum", "Terminer le jeûne", "Termina digiuno", "Fasten beenden"),
                    onClick = {
                        estado = Ayuno.terminar(ctx)
                        historial = Ayuno.historial(ctx)
                    }
                )
            } else {
                Text(
                    Idioma.tr(
                        "Empieza al terminar tu última comida. Te aviso cuando acabe.",
                        "Start it after your last meal. You'll get a notice when it ends.",
                        "Comece ao terminar sua última refeição. Aviso quando acabar.",
                        "Lance-le après ton dernier repas. Tu seras prévenu à la fin.",
                        "Avvialo dopo l'ultimo pasto. Ti avviso quando finisce.",
                        "Starte nach deiner letzten Mahlzeit. Du bekommst eine Nachricht am Ende."
                    ),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PandaGlassPill(
                    text = Idioma.tr("Empezar ayuno", "Start fast", "Começar jejum", "Commencer le jeûne", "Inizia digiuno", "Fasten starten"),
                    selected = true,
                    onClick = {
                        estado = Ayuno.empezar(ctx, estado.horas)
                        ahora = System.currentTimeMillis()
                    }
                )
            }
            val ultimos = historial.takeLast(7)
            if (ultimos.isNotEmpty()) {
                Text(
                    Idioma.tr("Últimos ayunos", "Recent fasts", "Últimos jejuns", "Derniers jeûnes", "Ultimi digiuni", "Letzte Fasten") + ": " +
                        Ayuno.cumplidos(ultimos) + " / " + ultimos.size + " " +
                        Idioma.tr("cumplidos", "completed", "cumpridos", "réussis", "completati", "geschafft") + " · " +
                        ultimos.joinToString("  ") { (_, min, _) -> Ayuno.formato(min * 60_000L) },
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                Idioma.tr(
                    "Si tienes diabetes, estás embarazada o tomas medicación, consúltalo antes con tu médico.",
                    "If you have diabetes, are pregnant or take medication, check with your doctor first.",
                    "Se tem diabetes, está grávida ou toma medicação, consulte antes seu médico.",
                    "Si tu as du diabète, es enceinte ou prends un traitement, demande d'abord à ton médecin.",
                    "Se hai il diabete, sei incinta o prendi farmaci, chiedi prima al medico.",
                    "Bei Diabetes, Schwangerschaft oder Medikamenten frag vorher deinen Arzt."
                ),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Menu del dia con la IA del usuario. */
@Composable
internal fun MenuDiaCard(metaProteina: Int?) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val ambar = PandaFitTheme.colors.calories
    val nf = remember { NumberFormat.getIntegerInstance() }
    // 0.3.1: el estado vive en MenuDiaIa; si haces scroll mientras piensa, no se cancela.
    val est by MenuDiaIa.estado.collectAsStateWithLifecycle()
    val menu = est.menu
    val pidiendo = est.pidiendo
    val aviso = est.aviso
    val apuntados = est.apuntados
    val pedir: () -> Unit = { MenuDiaIa.lanzar(app, metaProteina) }

    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                Idioma.tr("Menú del día con la IA", "Today's menu with AI", "Cardápio do dia com IA", "Menu du jour avec l'IA", "Menù del giorno con l'IA", "Tagesmenü mit KI"),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                Idioma.tr(
                    "Te propone lo que falta hoy según tu meta, tu proteína y lo que sueles comer.",
                    "Suggests what's left today based on your goal, protein and usual meals.",
                    "Sugere o que falta hoje pela sua meta, proteína e o que você costuma comer.",
                    "Propose ce qui reste aujourd'hui selon ton objectif, tes protéines et tes habitudes.",
                    "Propone ciò che manca oggi in base a obiettivo, proteine e abitudini.",
                    "Schlägt vor, was heute noch fehlt – nach Ziel, Eiweiß und deinen üblichen Gerichten."
                ),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            menu?.let { m ->
                if (m.paraManana) {
                    Text(
                        Idioma.tr("Para mañana", "For tomorrow", "Para amanhã", "Pour demain", "Per domani", "Für morgen"),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ambar
                    )
                }
                m.platos.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.tipo.nombre() + " · " + nf.format(p.kcal) + " kcal" +
                                    (p.proteinasG?.let { " · " + it + " g " + Idioma.tr("prot.", "prot.", "prot.", "prot.", "prot.", "Eiw.") } ?: ""),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ambar
                            )
                            Text(p.plato, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (!m.paraManana) {
                            val clave = p.tipo.name + p.plato
                            val hecho = clave in apuntados
                            PandaGlassPill(
                                text = if (hecho) Idioma.tr("Apuntado", "Logged", "Anotado", "Noté", "Annotato", "Eingetragen")
                                else Idioma.tr("Apuntar", "Log", "Anotar", "Noter", "Annota", "Eintragen"),
                                selected = hecho,
                                onClick = {
                                    if (!hecho) {
                                        val ahora = LocalDateTime.now()
                                        app.comidas.anadir(
                                            Comida(
                                                id = System.currentTimeMillis(),
                                                fecha = LocalDate.now().toString(),
                                                hora = ahora.format(DateTimeFormatter.ofPattern("HH:mm")),
                                                plato = p.plato, kcal = p.kcal,
                                                proteinasG = p.proteinasG, carbohidratosG = p.carbohidratosG, grasasG = p.grasasG,
                                                tipo = p.tipo.name
                                            )
                                        )
                                        MenuDiaIa.marcarApuntado(clave)
                                    }
                                }
                            )
                        }
                    }
                }
                Text(
                    Idioma.tr("Total", "Total", "Total", "Total", "Totale", "Summe") + ": " + nf.format(m.platos.sumOf { it.kcal }) + " kcal" +
                        (m.nota?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // 0.3.2: esqueleto mientras la IA piensa el menu.
            if (pidiendo) com.pandafit.app.ui.components.Esqueleto(anchos = listOf(0.35f, 0.9f, 0.8f, 0.85f))
            aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            PandaGlassPill(
                text = when {
                    pidiendo -> Idioma.tr("Pensando…", "Thinking…", "Pensando…", "Je réfléchis…", "Sto pensando…", "Denke nach…")
                    menu == null -> Idioma.tr("Proponer menú", "Suggest menu", "Sugerir cardápio", "Proposer un menu", "Proponi menù", "Menü vorschlagen")
                    else -> Idioma.tr("Otro menú", "Another menu", "Outro cardápio", "Un autre menu", "Altro menù", "Anderes Menü")
                },
                selected = menu == null,
                onClick = pedir
            )
        }
    }
}
