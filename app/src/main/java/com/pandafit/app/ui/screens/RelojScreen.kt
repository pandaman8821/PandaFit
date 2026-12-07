// ============================================================================
//  Panda Fit - RelojScreen.kt
//  0.2.6: TU RELOJ. Bateria (canal estandar 0x2A19: solo lectura), aviso de
//  bateria baja, alertas de pulso alto/bajo y FUNCIONES EN PRUEBA:
//   - "Mas dias de historial": pide A MANO los pasos y el sueno de ayer y
//     anteayer (0x33, argumentos 1-4) tras DOS avisos. Nunca se envia solo.
//   - Buscar mi reloj, notificaciones, alarmas y estres/HRV: PENDIENTES DE
//     VERIFICAR. No se envia nada hasta confirmar sus comandos en este reloj.
// ============================================================================
package com.pandafit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.R
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.AlertasReloj
import com.pandafit.app.data.model.BleState
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlassPill
import com.pandafit.app.ui.components.PandaGlyph
import com.pandafit.app.ui.components.PandaGlyphIcon
import com.pandafit.app.ui.components.PandaProgressBar
import com.pandafit.app.ui.theme.PandaFitTheme

private fun rlSiNo(v: Boolean): String =
    if (v) Idioma.tr("sí", "on", "sim", "oui", "sì", "an") else Idioma.tr("no", "off", "não", "non", "no", "aus")

@Composable
private fun rlColorBateria(pct: Int): Color = when {
    pct < 0 -> MaterialTheme.colorScheme.onSurfaceVariant
    pct <= AlertasReloj.BATERIA_BAJA -> PandaFitTheme.colors.heart
    pct <= 40 -> PandaFitTheme.colors.calories
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun RelojScreen(onBack: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val ble = app.bleManager
    val estado by ble.state.collectAsStateWithLifecycle()
    val vitals by ble.vitals.collectAsStateWithLifecycle()
    val historial by ble.historialReloj.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val tokens = PandaFitTheme.colors

    var alertasPulso by remember { mutableStateOf(AlertasReloj.pulsoActivas(ctx)) }
    var alto by remember { mutableIntStateOf(AlertasReloj.alto(ctx)) }
    var bajo by remember { mutableIntStateOf(AlertasReloj.bajo(ctx)) }
    var alertaBateria by remember { mutableStateOf(AlertasReloj.bateriaActiva(ctx)) }
    var verPruebas by remember { mutableStateOf(false) }
    var avisoPruebas by remember { mutableStateOf(false) }
    var confirmarHistorial by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }

    val conectado = estado == BleState.CONNECTED
    val pct = vitals.batteryPercent

    com.pandafit.app.ui.navigation.PandaScreen(title = null) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            Idioma.tr("Tu reloj", "Your watch", "Seu relógio", "Ta montre", "Il tuo orologio", "Deine Uhr"),
                            style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (conectado) vitals.deviceName.ifBlank { Idioma.tr("Conectado", "Connected", "Conectado", "Connectée", "Connesso", "Verbunden") }
                            else Idioma.tr("Sin conectar", "Not connected", "Desconectado", "Non connectée", "Non connesso", "Nicht verbunden"),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    PandaGlassPill(text = stringResource(R.string.action_back), onClick = onBack)
                }
            }

            // ------------------------------------------------------------ BATERIA
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                Idioma.tr("Batería", "Battery", "Bateria", "Batterie", "Batteria", "Akku"),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (pct >= 0) "$pct %" else "--",
                                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = rlColorBateria(pct)
                            )
                        }
                        if (pct >= 0) PandaProgressBar(progress = pct / 100f, accent = rlColorBateria(pct))
                        Text(
                            Idioma.tr(
                                "Se lee del canal estándar de batería del reloj: solo lectura, no se le envía nada.",
                                "Read from the watch's standard battery channel: read-only, nothing is sent to it.",
                                "Lida do canal padrão de bateria do relógio: só leitura, nada é enviado.",
                                "Lue sur le canal batterie standard de la montre : lecture seule, rien ne lui est envoyé.",
                                "Letta dal canale batteria standard dell'orologio: sola lettura, non gli si invia nulla.",
                                "Wird über den Standard-Akkukanal der Uhr gelesen: nur lesen, es wird nichts gesendet."
                            ),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PandaGlassPill(
                            text = Idioma.tr("Aviso de batería baja", "Low battery alert", "Aviso de bateria baixa", "Alerte batterie faible", "Avviso batteria scarica", "Warnung bei schwachem Akku") +
                                " (≤${AlertasReloj.BATERIA_BAJA} %): " + rlSiNo(alertaBateria),
                            onClick = {
                                alertaBateria = !alertaBateria
                                AlertasReloj.setBateriaActiva(ctx, alertaBateria)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            selected = alertaBateria,
                            accent = lima
                        )
                    }
                }
            }

            // ------------------------------------------------------------ ALERTAS DE PULSO
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Idioma.tr("Alertas de pulso", "Heart rate alerts", "Alertas de pulso", "Alertes de pouls", "Avvisi del battito", "Puls-Warnungen"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr(
                                "Te aviso si el reloj mide un pulso muy alto o muy bajo fuera de un entreno (como mucho una vez cada 30 min). Uso solo las medidas que ya manda el reloj. No es un aparato médico.",
                                "I'll warn you if the watch measures a very high or very low heart rate outside a workout (at most once every 30 min). Only readings the watch already sends are used. Not a medical device.",
                                "Aviso se o relógio medir um pulso muito alto ou muito baixo fora de um treino (no máximo uma vez a cada 30 min). Uso só as medidas que o relógio já envia. Não é um aparelho médico.",
                                "Je te préviens si la montre mesure un pouls très haut ou très bas hors entraînement (au plus une fois toutes les 30 min). Seules les mesures déjà envoyées par la montre sont utilisées. Ce n'est pas un dispositif médical.",
                                "Ti avviso se l'orologio misura un battito molto alto o molto basso fuori dall'allenamento (al massimo una volta ogni 30 min). Uso solo le misure che l'orologio già invia. Non è un dispositivo medico.",
                                "Ich warne dich, wenn die Uhr außerhalb eines Trainings einen sehr hohen oder sehr niedrigen Puls misst (höchstens alle 30 Min.). Es werden nur Messungen genutzt, die die Uhr ohnehin sendet. Kein Medizinprodukt."
                            ),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PandaGlassPill(
                            text = Idioma.tr("Alertas de pulso", "Heart rate alerts", "Alertas de pulso", "Alertes de pouls", "Avvisi del battito", "Puls-Warnungen") +
                                ": " + rlSiNo(alertasPulso),
                            onClick = {
                                alertasPulso = !alertasPulso
                                AlertasReloj.setPulsoActivas(ctx, alertasPulso)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            selected = alertasPulso,
                            accent = lima
                        )
                        if (alertasPulso) {
                            Text(
                                Idioma.tr("Avisar si pasa de (ppm)", "Alert above (bpm)", "Avisar acima de (bpm)", "Alerter au-dessus de (bpm)", "Avvisa sopra (bpm)", "Warnen über (bpm)"),
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(100, 110, 120, 130, 140).forEach { v ->
                                    PandaGlassPill(
                                        text = "$v",
                                        onClick = { alto = v; AlertasReloj.setAlto(ctx, v) },
                                        modifier = Modifier.weight(1f),
                                        selected = alto == v,
                                        accent = tokens.heart
                                    )
                                }
                            }
                            Text(
                                Idioma.tr("o si baja de (ppm)", "or below (bpm)", "ou abaixo de (bpm)", "ou en dessous de (bpm)", "o sotto (bpm)", "oder unter (bpm)"),
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(35, 40, 45, 50).forEach { v ->
                                    PandaGlassPill(
                                        text = "$v",
                                        onClick = { bajo = v; AlertasReloj.setBajo(ctx, v) },
                                        modifier = Modifier.weight(1f),
                                        selected = bajo == v,
                                        accent = tokens.distance
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 0.3.2: registro y diagnostico BLE (antes estaban en Inicio).
            item { DiagnosticoBleCard() }
            // 0.3.3: guia de conexion por marca.
            item { GuiaRelojCard() }

            // ------------------------------------------------------------ FUNCIONES EN PRUEBA
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Idioma.tr("Funciones en prueba", "Experimental features", "Funções em teste", "Fonctions en test", "Funzioni in prova", "Funktionen im Test"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr(
                                "Necesitan comandos que aún no están verificados en tu reloj. Van detrás de un aviso y nunca se envían solos.",
                                "They need commands not yet verified on your watch. They sit behind a warning and are never sent on their own.",
                                "Precisam de comandos ainda não verificados no seu relógio. Ficam atrás de um aviso e nunca são enviados sozinhos.",
                                "Elles utilisent des commandes pas encore vérifiées sur ta montre. Elles sont derrière un avertissement et ne s'envoient jamais seules.",
                                "Richiedono comandi non ancora verificati sul tuo orologio. Sono dietro un avviso e non vengono mai inviati da soli.",
                                "Sie brauchen Befehle, die auf deiner Uhr noch nicht geprüft sind. Sie liegen hinter einer Warnung und werden nie von selbst gesendet."
                            ),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!verPruebas) {
                            PandaGlassPill(
                                text = Idioma.tr("Ver funciones en prueba", "Show experimental features", "Ver funções em teste", "Voir les fonctions en test", "Mostra funzioni in prova", "Funktionen im Test zeigen"),
                                onClick = { avisoPruebas = true },
                                modifier = Modifier.fillMaxWidth(),
                                accent = tokens.calories
                            )
                        } else {
                            // Mas dias de historial (0x33, argumentos 1-4).
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    Idioma.tr("Más días de historial", "More days of history", "Mais dias de histórico", "Plus de jours d'historique", "Più giorni di storico", "Mehr Tage Verlauf"),
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    Idioma.tr(
                                        "Pide al reloj los pasos y el sueño de ayer y anteayer (comando 0x33, argumentos 1 a 4) y los guarda en tu archivo.",
                                        "Asks the watch for yesterday's and the day before's steps and sleep (command 0x33, arguments 1 to 4) and saves them in your archive.",
                                        "Pede ao relógio os passos e o sono de ontem e anteontem (comando 0x33, argumentos 1 a 4) e os guarda no seu arquivo.",
                                        "Demande à la montre les pas et le sommeil d'hier et d'avant-hier (commande 0x33, arguments 1 à 4) et les enregistre dans ton historique.",
                                        "Chiede all'orologio passi e sonno di ieri e l'altro ieri (comando 0x33, argomenti da 1 a 4) e li salva nel tuo archivio.",
                                        "Fragt die Uhr nach Schritten und Schlaf von gestern und vorgestern (Befehl 0x33, Argumente 1 bis 4) und speichert sie in deinem Archiv."
                                    ),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PandaGlassPill(
                                    text = Idioma.tr("Pedir al reloj", "Ask the watch", "Pedir ao relógio", "Demander à la montre", "Chiedi all'orologio", "Uhr abfragen"),
                                    onClick = { confirmarHistorial = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    accent = tokens.calories
                                )
                                historial.forEach {
                                    Text("• $it", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                aviso?.let {
                                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            // Pendientes de verificar: no envian nada.
                            listOf(
                                Idioma.tr("Buscar mi reloj (que vibre)", "Find my watch (make it vibrate)", "Encontrar meu relógio (vibrar)", "Trouver ma montre (vibration)", "Trova il mio orologio (vibrazione)", "Meine Uhr finden (vibrieren)"),
                                Idioma.tr("Notificaciones del móvil en el reloj", "Phone notifications on the watch", "Notificações do celular no relógio", "Notifications du téléphone sur la montre", "Notifiche del telefono sull'orologio", "Handy-Benachrichtigungen auf der Uhr"),
                                Idioma.tr("Alarmas y recordatorio de moverse", "Alarms and move reminder", "Alarmes e lembrete de se mexer", "Alarmes et rappel de bouger", "Sveglie e promemoria di muoversi", "Wecker und Bewegungserinnerung"),
                                Idioma.tr("Estrés / variabilidad del pulso (HRV)", "Stress / heart rate variability (HRV)", "Estresse / variabilidade do pulso (HRV)", "Stress / variabilité cardiaque (VFC)", "Stress / variabilità cardiaca (HRV)", "Stress / Herzfrequenzvariabilität (HRV)")
                            ).forEach { nombre ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        nombre, modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        Idioma.tr("Pendiente de verificar", "Pending verification", "Pendente de verificação", "À vérifier", "Da verificare", "Noch zu prüfen"),
                                        style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tokens.calories,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(tokens.calories.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                Idioma.tr(
                                    "Para activarlas hay que capturar el registro Bluetooth de la app oficial del reloj (Da Fit) mientras haces esa acción y confirmar el comando. Hasta entonces no se envía nada.",
                                    "To enable them, the official watch app's (Da Fit) Bluetooth log must be captured while doing that action, and the command confirmed. Until then nothing is sent.",
                                    "Para ativá-las é preciso capturar o registro Bluetooth do app oficial do relógio (Da Fit) fazendo essa ação e confirmar o comando. Até lá nada é enviado.",
                                    "Pour les activer, il faut capturer le journal Bluetooth de l'app officielle de la montre (Da Fit) pendant cette action et confirmer la commande. D'ici là, rien n'est envoyé.",
                                    "Per attivarle bisogna registrare il log Bluetooth dell'app ufficiale dell'orologio (Da Fit) mentre fai quell'azione e confermare il comando. Fino ad allora non si invia nulla.",
                                    "Um sie zu aktivieren, muss das Bluetooth-Protokoll der offiziellen Uhr-App (Da Fit) bei dieser Aktion aufgezeichnet und der Befehl bestätigt werden. Bis dahin wird nichts gesendet."
                                ),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (avisoPruebas) {
        AlertDialog(
            onDismissRequest = { avisoPruebas = false },
            title = { Text(Idioma.tr("Funciones en prueba", "Experimental features", "Funções em teste", "Fonctions en test", "Funzioni in prova", "Funktionen im Test")) },
            text = {
                Text(
                    Idioma.tr(
                        "En noviembre, después de que la app enviara comandos de historial automáticamente, el sueño del reloj quedó a cero. Estas funciones solo se usan a mano y lo que llegue se guarda en Panda Fit, pero el riesgo existe: si usas también la app oficial del reloj, esos datos podrían no aparecer allí.",
                        "In November, after the app sent history commands automatically, the watch's sleep data ended up at zero. These features are only used by hand and whatever arrives is saved in Panda Fit, but the risk exists: if you also use the watch's official app, that data might not show up there.",
                        "Em novembro, depois de o app enviar comandos de histórico automaticamente, o sono do relógio ficou zerado. Estas funções só são usadas à mão e o que chegar fica salvo no Panda Fit, mas o risco existe: se você também usa o app oficial do relógio, esses dados podem não aparecer lá.",
                        "En novembre, après l'envoi automatique de commandes d'historique par l'app, le sommeil de la montre est tombé à zéro. Ces fonctions ne s'utilisent qu'à la main et ce qui arrive est enregistré dans Panda Fit, mais le risque existe : si tu utilises aussi l'app officielle de la montre, ces données pourraient ne plus y apparaître.",
                        "A novembre, dopo che l'app aveva inviato automaticamente comandi di storico, il sonno dell'orologio è finito a zero. Queste funzioni si usano solo a mano e ciò che arriva viene salvato in Panda Fit, ma il rischio esiste: se usi anche l'app ufficiale dell'orologio, quei dati potrebbero non comparire lì.",
                        "Im November stand der Schlaf der Uhr auf null, nachdem die App automatisch Verlaufsbefehle gesendet hatte. Diese Funktionen werden nur von Hand genutzt und alles Empfangene wird in Panda Fit gespeichert, aber das Risiko besteht: Wenn du auch die offizielle Uhr-App nutzt, könnten diese Daten dort fehlen."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    avisoPruebas = false
                    verPruebas = true
                }) { Text(Idioma.tr("Entiendo el riesgo", "I understand the risk", "Entendo o risco", "Je comprends le risque", "Capisco il rischio", "Ich verstehe das Risiko")) }
            },
            dismissButton = {
                TextButton(onClick = { avisoPruebas = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (confirmarHistorial) {
        AlertDialog(
            onDismissRequest = { confirmarHistorial = false },
            title = { Text(Idioma.tr("¿Pedir el historial al reloj?", "Ask the watch for its history?", "Pedir o histórico ao relógio?", "Demander l'historique à la montre ?", "Chiedere lo storico all'orologio?", "Verlauf von der Uhr abfragen?")) },
            text = {
                Text(
                    Idioma.tr(
                        "Se enviará el comando 0x33 cuatro veces (pasos y sueño de ayer y anteayer). Es uno de los comandos que se enviaban cuando el sueño del reloj quedó a cero.",
                        "Command 0x33 will be sent four times (steps and sleep for yesterday and the day before). It's one of the commands that were being sent when the watch's sleep ended up at zero.",
                        "O comando 0x33 será enviado quatro vezes (passos e sono de ontem e anteontem). É um dos comandos que eram enviados quando o sono do relógio ficou zerado.",
                        "La commande 0x33 sera envoyée quatre fois (pas et sommeil d'hier et d'avant-hier). C'est l'une des commandes envoyées quand le sommeil de la montre est tombé à zéro.",
                        "Il comando 0x33 verrà inviato quattro volte (passi e sonno di ieri e l'altro ieri). È uno dei comandi che venivano inviati quando il sonno dell'orologio è finito a zero.",
                        "Befehl 0x33 wird viermal gesendet (Schritte und Schlaf von gestern und vorgestern). Er gehörte zu den Befehlen, die gesendet wurden, als der Schlaf der Uhr auf null fiel."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarHistorial = false
                    aviso = if (ble.pedirHistorialManual()) {
                        Idioma.tr(
                            "Pedido enviado. Las respuestas aparecen aquí en unos segundos.", "Request sent. Replies show up here in a few seconds.",
                            "Pedido enviado. As respostas aparecem aqui em alguns segundos.", "Demande envoyée. Les réponses apparaissent ici dans quelques secondes.",
                            "Richiesta inviata. Le risposte compaiono qui tra pochi secondi.", "Anfrage gesendet. Die Antworten erscheinen hier in ein paar Sekunden."
                        )
                    } else {
                        Idioma.tr(
                            "No se pudo pedir: conecta el reloj (y espera 1 minuto entre pedidos).", "Couldn't ask: connect the watch (and wait 1 minute between requests).",
                            "Não foi possível pedir: conecte o relógio (e espere 1 minuto entre pedidos).", "Impossible : connecte la montre (et attends 1 minute entre deux demandes).",
                            "Impossibile: collega l'orologio (e aspetta 1 minuto tra le richieste).", "Nicht möglich: Verbinde die Uhr (und warte 1 Minute zwischen Anfragen)."
                        )
                    }
                }) { Text(Idioma.tr("Pedir", "Ask", "Pedir", "Demander", "Chiedi", "Abfragen")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarHistorial = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

/** Tarjeta de Inicio: bateria del reloj y acceso a "Tu reloj". */
@Composable
fun RelojHomeCard(onOpen: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val vitals by app.bleManager.vitals.collectAsStateWithLifecycle()
    val estado by app.bleManager.state.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val azul = PandaFitTheme.colors.distance
    val alertas = remember { AlertasReloj.pulsoActivas(ctx) }
    val pct = vitals.batteryPercent
    PandaGlassCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(azul.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { PandaGlyphIcon(PandaGlyph.RELOJ, MaterialTheme.colorScheme.surface, principal = azul, size = 28.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Idioma.tr("Tu reloj", "Your watch", "Seu relógio", "Ta montre", "Il tuo orologio", "Deine Uhr"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    listOfNotNull(
                        if (pct >= 0) Idioma.tr("Batería", "Battery", "Bateria", "Batterie", "Batteria", "Akku") + " $pct %" else null,
                        if (estado == BleState.CONNECTED) Idioma.tr("conectado", "connected", "conectado", "connectée", "connesso", "verbunden")
                        else Idioma.tr("sin conectar", "not connected", "desconectado", "non connectée", "non connesso", "nicht verbunden"),
                        if (alertas) Idioma.tr("alertas de pulso", "heart rate alerts", "alertas de pulso", "alertes de pouls", "avvisi del battito", "Puls-Warnungen") else null
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Text(stringResource(R.string.action_see), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = lima)
        }
    }
}
