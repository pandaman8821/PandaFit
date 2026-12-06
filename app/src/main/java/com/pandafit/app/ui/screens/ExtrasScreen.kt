// ============================================================================
//  Panda Fit - ExtrasScreen.kt
//  0.2.4: pantalla EXTRAS (se abre desde su tarjeta de Inicio):
//   - PESO Y MEDIDAS: una entrada por dia (kg y, opcional, cintura), grafica de
//     las ultimas 30 y lista para borrar. Guardar tambien actualiza el peso del
//     perfil (se usa para calcular las kcal).
//   - EXPORTAR A CSV: dias y entrenamientos, para Excel u hojas de calculo.
//   - COPIAS AUTOMATICAS: fecha de la ultima, hacer una ahora, compartirla o
//     restaurarla (con confirmacion; la app se reinicia como en Perfil).
// ============================================================================
package com.pandafit.app.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.R
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.CopiaAutomatica
import com.pandafit.app.data.CopiaSeguridad
import com.pandafit.app.data.Medida
import com.pandafit.app.data.Peso
import com.pandafit.app.share.ExportarCsv
import com.pandafit.app.ui.components.MapaSinConexion
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlassPill
import com.pandafit.app.ui.components.PandaGlassTextField
import com.pandafit.app.ui.components.PandaGlyph
import com.pandafit.app.ui.components.PandaGlyphIcon
import com.pandafit.app.ui.theme.PandaFitTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ExtrasScreen(onBack: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val entradas by app.peso.entradas.collectAsStateWithLifecycle()
    val dias by app.archivo.dias.collectAsStateWithLifecycle()
    val sesiones by app.workoutHistory.sesiones.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val tokens = PandaFitTheme.colors
    val scope = rememberCoroutineScope()

    var kgTexto by remember { mutableStateOf("") }
    var cinturaTexto by remember { mutableStateOf("") }
    var avisoPeso by remember { mutableStateOf<String?>(null) }
    var avisoCsv by remember { mutableStateOf<String?>(null) }
    var avisoCopia by remember { mutableStateOf<String?>(null) }
    var copias by remember { mutableStateOf(CopiaAutomatica.listar(ctx)) }
    var ultimaCopia by remember { mutableLongStateOf(CopiaAutomatica.ultima(ctx)) }
    var copiando by remember { mutableStateOf(false) }
    var borrarFecha by remember { mutableStateOf<String?>(null) }
    var restaurarArchivo by remember { mutableStateOf<File?>(null) }
    // 0.2.5: mapa sin conexion.
    var soloMapasGuardados by remember { mutableStateOf(MapaSinConexion.soloGuardados(ctx)) }
    var mapaBytes by remember { mutableLongStateOf(-1L) }
    var borrarMapas by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mapaBytes = withContext(Dispatchers.IO) { MapaSinConexion.bytesGuardados(ctx) } }

    val guardarPeso: () -> Unit = guardar@{
        val kg = exNumero(kgTexto)
        if (kg == null || kg < 20.0 || kg > 400.0) {
            avisoPeso = Idioma.tr(
                "Escribe un peso válido (entre 20 y 400 kg).", "Enter a valid weight (20 to 400 kg).",
                "Digite um peso válido (entre 20 e 400 kg).", "Saisissez un poids valide (entre 20 et 400 kg).",
                "Inserisci un peso valido (tra 20 e 400 kg).", "Gib ein gültiges Gewicht ein (20 bis 400 kg)."
            )
            return@guardar
        }
        val cintura = exNumero(cinturaTexto)
        if (cinturaTexto.isNotBlank() && (cintura == null || cintura < 30.0 || cintura > 300.0)) {
            avisoPeso = Idioma.tr(
                "La cintura no es válida (entre 30 y 300 cm).", "The waist isn't valid (30 to 300 cm).",
                "A cintura não é válida (entre 30 e 300 cm).", "Le tour de taille n'est pas valide (entre 30 et 300 cm).",
                "Il girovita non è valido (tra 30 e 300 cm).", "Die Taille ist ungültig (30 bis 300 cm)."
            )
            return@guardar
        }
        app.peso.anadir(Medida(LocalDate.now().toString(), exRedondear(kg), cintura?.let { exRedondear(it) }))
        // El ultimo peso pasa al perfil: es el que se usa para las kcal.
        app.preferences.userWeightKg = kg.roundToInt()
        kgTexto = ""
        cinturaTexto = ""
        avisoPeso = Idioma.tr(
            "Guardado. También se actualizó el peso de tu perfil.", "Saved. Your profile weight was updated too.",
            "Salvo. O peso do seu perfil também foi atualizado.", "Enregistré. Le poids de votre profil a aussi été mis à jour.",
            "Salvato. Anche il peso del profilo è stato aggiornato.", "Gespeichert. Auch das Gewicht in deinem Profil wurde aktualisiert."
        )
    }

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
                            Idioma.tr("Extras", "Extras", "Extras", "Extras", "Extra", "Extras"),
                            style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr(
                                "Peso, exportar datos y copias", "Weight, data export and backups",
                                "Peso, exportação de dados e cópias", "Poids, export des données et sauvegardes",
                                "Peso, esportazione dati e copie", "Gewicht, Datenexport und Sicherungen"
                            ),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PandaGlassPill(text = stringResource(R.string.action_back), onClick = onBack)
                }
            }

            // ------------------------------------------------------------ PESO
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExtrasTitulo(
                            Idioma.tr("Peso y medidas", "Weight and measurements", "Peso e medidas", "Poids et mensurations", "Peso e misure", "Gewicht und Maße"),
                            Idioma.tr(
                                "Una medida por día. Si apuntas otra hoy, se sustituye.", "One entry per day. A new one today replaces it.",
                                "Uma medida por dia. Se anotar outra hoje, ela substitui a anterior.", "Une mesure par jour. Une nouvelle aujourd'hui remplace l'ancienne.",
                                "Una misura al giorno. Se ne annoti un'altra oggi, sostituisce la precedente.", "Ein Eintrag pro Tag. Ein neuer von heute ersetzt den alten."
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    Idioma.tr("Peso (kg)", "Weight (kg)", "Peso (kg)", "Poids (kg)", "Peso (kg)", "Gewicht (kg)"),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                PandaGlassTextField(
                                    value = kgTexto,
                                    onValueChange = { kgTexto = exSoloNumero(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = app.preferences.userWeightKg.toString(),
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    Idioma.tr("Cintura (cm)", "Waist (cm)", "Cintura (cm)", "Tour de taille (cm)", "Girovita (cm)", "Taille (cm)"),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                PandaGlassTextField(
                                    value = cinturaTexto,
                                    onValueChange = { cinturaTexto = exSoloNumero(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    placeholder = Idioma.tr("opcional", "optional", "opcional", "facultatif", "facoltativo", "optional"),
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done,
                                    onImeAction = guardarPeso
                                )
                            }
                        }
                        PandaGlassPill(
                            text = Idioma.tr(
                                "Guardar la medida de hoy", "Save today's entry", "Salvar a medida de hoje",
                                "Enregistrer la mesure du jour", "Salva la misura di oggi", "Heutigen Wert speichern"
                            ),
                            onClick = guardarPeso,
                            modifier = Modifier.fillMaxWidth(),
                            selected = true,
                            accent = lima
                        )
                        avisoPeso?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (entradas.isNotEmpty()) {
                item {
                    val ultimos = Peso.ultimos(entradas, 30)
                    val cambio = Peso.cambio(entradas)
                    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        Idioma.tr("Último", "Latest", "Último", "Dernier", "Ultimo", "Zuletzt"),
                                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        exKg(entradas.last().kg), style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (cambio != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            Idioma.tr("Desde el {f}", "Since {f}", "Desde {f}", "Depuis le {f}", "Dal {f}", "Seit {f}")
                                                .replace("{f}", exFecha(entradas.first().fecha)),
                                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            exCambio(cambio), style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold, color = tokens.distance
                                        )
                                    }
                                }
                            }
                            if (ultimos.size >= 2) {
                                ExtrasGrafica(ultimos, tokens.distance)
                                Row {
                                    Text(
                                        exFecha(ultimos.first().fecha), modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        Idioma.tr("mín", "min", "mín", "min", "min", "min") + " " + exKg(ultimos.minOf { it.kg }) + " · " +
                                            Idioma.tr("máx", "max", "máx", "max", "max", "max") + " " + exKg(ultimos.maxOf { it.kg }),
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    Idioma.tr(
                                        "Con dos medidas o más verás la gráfica.", "Add two or more entries to see the chart.",
                                        "Com duas medidas ou mais você verá o gráfico.", "Avec deux mesures ou plus, vous verrez le graphique.",
                                        "Con due o più misure vedrai il grafico.", "Ab zwei Einträgen siehst du das Diagramm."
                                    ),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(entradas.asReversed(), key = { "peso-" + it.fecha }) { m ->
                    ExtrasFilaMedida(m, onBorrar = { borrarFecha = m.fecha })
                }
            } else {
                // 0.3.2: estado vacio con el panda en vez de nada.
                item(key = "peso-vacio") {
                    com.pandafit.app.ui.components.EstadoVacio(
                        titulo = Idioma.tr("Aún no hay pesos", "No weights yet", "Ainda não há pesos", "Pas encore de poids", "Ancora nessun peso", "Noch kein Gewicht"),
                        texto = Idioma.tr(
                            "Apunta tu peso arriba y aquí verás cómo cambia.",
                            "Log your weight above and you'll see how it changes here.",
                            "Anote seu peso acima e veja aqui como muda.",
                            "Note ton poids ci-dessus et tu verras ici son évolution.",
                            "Annota il tuo peso qui sopra e vedrai come cambia.",
                            "Trag oben dein Gewicht ein und sieh hier den Verlauf."
                        )
                    )
                }
            }

            // ------------------------------------------------------------ CSV
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExtrasTitulo(
                            Idioma.tr("Exportar a CSV", "Export to CSV", "Exportar para CSV", "Exporter en CSV", "Esporta in CSV", "Als CSV exportieren"),
                            Idioma.tr(
                                "Para abrir en Excel u hojas de cálculo. Lo compartes con la app que quieras.",
                                "Open it in Excel or any spreadsheet. Share it with any app.",
                                "Para abrir no Excel ou em planilhas. Compartilhe com o app que quiser.",
                                "À ouvrir dans Excel ou un tableur. Partagez-le avec l'app de votre choix.",
                                "Da aprire in Excel o in un foglio di calcolo. Condividilo con l'app che vuoi.",
                                "Zum Öffnen in Excel oder Tabellen. Mit jeder App teilen."
                            )
                        )
                        val errorCsv = Idioma.tr(
                            "No se pudo exportar", "Couldn't export", "Não foi possível exportar",
                            "Impossible d'exporter", "Impossibile esportare", "Export fehlgeschlagen"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PandaGlassPill(
                                text = Idioma.tr("Días", "Days", "Dias", "Jours", "Giorni", "Tage") + " (${dias.size})",
                                onClick = {
                                    avisoCsv = if (dias.isEmpty()) {
                                        Idioma.tr(
                                            "Todavía no hay días guardados.", "No saved days yet.", "Ainda não há dias salvos.",
                                            "Aucun jour enregistré pour l'instant.", "Non ci sono ancora giorni salvati.", "Noch keine gespeicherten Tage."
                                        )
                                    } else {
                                        runCatching { ExportarCsv.compartir(ctx, "PandaFit-dias.csv", ExportarCsv.csvDias(dias)) }
                                            .exceptionOrNull()?.let { errorCsv + ": " + (it.message ?: "") }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                accent = tokens.steps
                            )
                            PandaGlassPill(
                                text = Idioma.tr("Entrenos", "Workouts", "Treinos", "Entraînements", "Allenamenti", "Trainings") + " (${sesiones.size})",
                                onClick = {
                                    avisoCsv = if (sesiones.isEmpty()) {
                                        Idioma.tr(
                                            "Todavía no hay entrenamientos.", "No workouts yet.", "Ainda não há treinos.",
                                            "Aucun entraînement pour l'instant.", "Non ci sono ancora allenamenti.", "Noch keine Trainings."
                                        )
                                    } else {
                                        runCatching { ExportarCsv.compartir(ctx, "PandaFit-entrenos.csv", ExportarCsv.csvEntrenos(sesiones)) }
                                            .exceptionOrNull()?.let { errorCsv + ": " + (it.message ?: "") }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                accent = tokens.heart
                            )
                        }
                        // 0.2.10: peso y comidas (comidas solo en la version completa).
                        val comidasCsv = app.comidas.entradas.value
                        val sinDatos = Idioma.tr(
                            "Todavía no hay nada apuntado.", "Nothing logged yet.", "Ainda não há nada anotado.",
                            "Rien de noté pour l'instant.", "Ancora niente annotato.", "Noch nichts eingetragen."
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PandaGlassPill(
                                text = Idioma.tr("Peso", "Weight", "Peso", "Poids", "Peso", "Gewicht") + " (${entradas.size})",
                                onClick = {
                                    avisoCsv = if (entradas.isEmpty()) sinDatos else
                                        runCatching { ExportarCsv.compartir(ctx, "PandaFit-peso.csv", ExportarCsv.csvPeso(entradas)) }
                                            .exceptionOrNull()?.let { errorCsv + ": " + (it.message ?: "") }
                                },
                                modifier = Modifier.weight(1f),
                                accent = tokens.distance
                            )
                            if (!com.pandafit.app.servicios.ServiciosSabor.LIBRE) {
                                PandaGlassPill(
                                    text = Idioma.tr("Comidas", "Meals", "Refeições", "Repas", "Pasti", "Mahlzeiten") + " (${comidasCsv.size})",
                                    onClick = {
                                        avisoCsv = if (comidasCsv.isEmpty()) sinDatos else
                                            runCatching { ExportarCsv.compartir(ctx, "PandaFit-comidas.csv", ExportarCsv.csvComidas(comidasCsv)) }
                                                .exceptionOrNull()?.let { errorCsv + ": " + (it.message ?: "") }
                                    },
                                    modifier = Modifier.weight(1f),
                                    accent = PandaFitTheme.colors.calories
                                )
                            }
                        }
                        avisoCsv?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // ------------------------------------------------------------ MAPA SIN CONEXION
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExtrasTitulo(
                            Idioma.tr("Mapa sin conexión", "Offline map", "Mapa sem conexão", "Carte hors ligne", "Mappa offline", "Offline-Karte"),
                            Idioma.tr(
                                "Las zonas del mapa que ya viste se guardan 30 días y se ven sin internet. OpenStreetMap no permite descargar zonas por adelantado.",
                                "Map areas you've already seen are kept for 30 days and work without internet. OpenStreetMap doesn't allow downloading areas in advance.",
                                "As áreas do mapa que você já viu ficam salvas 30 dias e funcionam sem internet. O OpenStreetMap não permite baixar áreas com antecedência.",
                                "Les zones de carte déjà vues sont gardées 30 jours et marchent sans internet. OpenStreetMap n'autorise pas le téléchargement de zones à l'avance.",
                                "Le zone della mappa già viste restano salvate 30 giorni e funzionano senza internet. OpenStreetMap non permette di scaricare zone in anticipo.",
                                "Bereits angesehene Kartenbereiche bleiben 30 Tage gespeichert und funktionieren ohne Internet. OpenStreetMap erlaubt kein Vorab-Herunterladen von Gebieten."
                            )
                        )
                        Text(
                            Idioma.tr("Ocupa: ", "Size: ", "Ocupa: ", "Taille : ", "Occupa: ", "Größe: ") + exMb(mapaBytes),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PandaGlassPill(
                                text = Idioma.tr("Solo guardados", "Saved only", "Só salvos", "Hors ligne seul.", "Solo salvate", "Nur gespeichert") +
                                    if (soloMapasGuardados) ": " + Idioma.tr("sí", "on", "sim", "oui", "sì", "an") else ": " + Idioma.tr("no", "off", "não", "non", "no", "aus"),
                                onClick = {
                                    soloMapasGuardados = !soloMapasGuardados
                                    MapaSinConexion.setSoloGuardados(ctx, soloMapasGuardados)
                                },
                                modifier = Modifier.weight(1f),
                                selected = soloMapasGuardados,
                                accent = tokens.distance
                            )
                            PandaGlassPill(
                                text = Idioma.tr("Borrar mapas", "Delete maps", "Apagar mapas", "Supprimer", "Elimina mappe", "Karten löschen"),
                                onClick = { borrarMapas = true },
                                modifier = Modifier.weight(1f),
                                accent = tokens.heart
                            )
                        }
                        Text(
                            Idioma.tr(
                                "Con «Solo guardados» el mapa no gasta datos: usa solo lo que ya tienes.",
                                "With \"Saved only\" the map uses no data: it shows only what you already have.",
                                "Com «Só salvos» o mapa não gasta dados: usa só o que você já tem.",
                                "Avec « Hors ligne seul. » la carte ne consomme pas de données : elle n'affiche que ce que tu as déjà.",
                                "Con «Solo salvate» la mappa non consuma dati: usa solo ciò che hai già.",
                                "Mit „Nur gespeichert“ verbraucht die Karte keine Daten: Sie zeigt nur, was du schon hast."
                            ),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // ------------------------------------------------------------ 0.2.8: REGISTRO DE ERRORES
            item { RegistroErroresCard() }

            // ------------------------------------------------------------ COPIAS
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ExtrasTitulo(
                            Idioma.tr("Copias automáticas", "Automatic backups", "Cópias automáticas", "Sauvegardes automatiques", "Copie automatiche", "Automatische Sicherungen"),
                            Idioma.tr(
                                "Cada 7 días, al abrir la app, se guarda una copia sola. Se guardan las 4 últimas.",
                                "Every 7 days, when you open the app, a backup is saved by itself. The last 4 are kept.",
                                "A cada 7 dias, ao abrir o app, uma cópia é salva sozinha. As 4 últimas são mantidas.",
                                "Tous les 7 jours, à l'ouverture de l'app, une sauvegarde se fait toute seule. Les 4 dernières sont gardées.",
                                "Ogni 7 giorni, quando apri l'app, si salva da sola una copia. Si tengono le ultime 4.",
                                "Alle 7 Tage wird beim Öffnen der App automatisch eine Sicherung gespeichert. Die letzten 4 bleiben erhalten."
                            )
                        )
                        Text(
                            Idioma.tr("Última copia: ", "Last backup: ", "Última cópia: ", "Dernière sauvegarde : ", "Ultima copia: ", "Letzte Sicherung: ") +
                                if (ultimaCopia == 0L) Idioma.tr("nunca", "never", "nunca", "jamais", "mai", "nie") else exMomento(ultimaCopia),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        PandaGlassPill(
                            text = if (copiando) {
                                Idioma.tr("Guardando…", "Saving…", "Salvando…", "Enregistrement…", "Salvataggio…", "Speichern…")
                            } else {
                                Idioma.tr("Hacer copia ahora", "Back up now", "Fazer cópia agora", "Sauvegarder maintenant", "Fai una copia ora", "Jetzt sichern")
                            },
                            onClick = {
                                if (!copiando) {
                                    copiando = true
                                    scope.launch {
                                        val r = withContext(Dispatchers.IO) { runCatching { CopiaAutomatica.hacerAhora(ctx) } }
                                        copias = withContext(Dispatchers.IO) { CopiaAutomatica.listar(ctx) }
                                        ultimaCopia = CopiaAutomatica.ultima(ctx)
                                        copiando = false
                                        avisoCopia = if (r.isSuccess) {
                                            Idioma.tr("Copia guardada.", "Backup saved.", "Cópia salva.", "Sauvegarde enregistrée.", "Copia salvata.", "Sicherung gespeichert.")
                                        } else {
                                            Idioma.tr(
                                                "No se pudo guardar la copia.", "Couldn't save the backup.", "Não foi possível salvar a cópia.",
                                                "Impossible d'enregistrer la sauvegarde.", "Impossibile salvare la copia.", "Sicherung konnte nicht gespeichert werden."
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            selected = true,
                            accent = lima
                        )
                        avisoCopia?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        copias.forEach { f ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    exFechaCopia(f) + " · " + ((f.length() + 1023) / 1024) + " KB",
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PandaGlassPill(
                                        text = Idioma.tr("Compartir", "Share", "Compartilhar", "Partager", "Condividi", "Teilen"),
                                        onClick = {
                                            avisoCopia = runCatching { exCompartirCopia(ctx, f) }.exceptionOrNull()?.let {
                                                Idioma.tr(
                                                    "No se pudo compartir", "Couldn't share", "Não foi possível compartilhar",
                                                    "Impossible de partager", "Impossibile condividere", "Teilen fehlgeschlagen"
                                                ) + ": " + (it.message ?: "")
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        accent = tokens.distance
                                    )
                                    PandaGlassPill(
                                        text = Idioma.tr("Restaurar", "Restore", "Restaurar", "Restaurer", "Ripristina", "Wiederherstellen"),
                                        onClick = { restaurarArchivo = f },
                                        modifier = Modifier.weight(1f),
                                        accent = tokens.calories
                                    )
                                }
                            }
                        }
                        Text(
                            Idioma.tr(
                                "Están en Android/data/com.pandafit.app/files/copias y no llevan tus claves de IA. Si desinstalas la app se borran: de vez en cuando comparte una a Drive o a tu correo.",
                                "They're in Android/data/com.pandafit.app/files/copias and don't include your AI keys. Uninstalling the app deletes them: now and then, share one to Drive or your email.",
                                "Ficam em Android/data/com.pandafit.app/files/copias e não levam suas chaves de IA. Se desinstalar o app, elas são apagadas: de vez em quando compartilhe uma no Drive ou no seu e-mail.",
                                "Elles sont dans Android/data/com.pandafit.app/files/copias et ne contiennent pas vos clés d'IA. Si vous désinstallez l'app, elles sont supprimées : de temps en temps, partagez-en une sur Drive ou par e-mail.",
                                "Sono in Android/data/com.pandafit.app/files/copias e non contengono le tue chiavi IA. Se disinstalli l'app vengono cancellate: ogni tanto condividine una su Drive o via e-mail.",
                                "Sie liegen in Android/data/com.pandafit.app/files/copias und enthalten keine KI-Schlüssel. Beim Deinstallieren der App werden sie gelöscht: Teile ab und zu eine in Drive oder per E-Mail."
                            ),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    borrarFecha?.let { fecha ->
        AlertDialog(
            onDismissRequest = { borrarFecha = null },
            title = {
                Text(Idioma.tr("¿Borrar esta medida?", "Delete this entry?", "Apagar esta medida?", "Supprimer cette mesure ?", "Eliminare questa misura?", "Diesen Eintrag löschen?"))
            },
            text = { Text(exFecha(fecha)) },
            confirmButton = {
                TextButton(onClick = {
                    app.peso.borrar(fecha)
                    borrarFecha = null
                }) { Text(Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen")) }
            },
            dismissButton = {
                TextButton(onClick = { borrarFecha = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    restaurarArchivo?.let { f ->
        AlertDialog(
            onDismissRequest = { restaurarArchivo = null },
            title = {
                Text(Idioma.tr("¿Restaurar esta copia?", "Restore this backup?", "Restaurar esta cópia?", "Restaurer cette sauvegarde ?", "Ripristinare questa copia?", "Diese Sicherung wiederherstellen?"))
            },
            text = {
                Text(
                    Idioma.tr(
                        "Se cargarán los datos de la copia ({f}). Lo que hayas apuntado después puede perderse y la app se reiniciará.",
                        "The data from this backup ({f}) will be loaded. Anything recorded after it may be lost, and the app will restart.",
                        "Os dados da cópia ({f}) serão carregados. O que você registrou depois pode se perder e o app será reiniciado.",
                        "Les données de la sauvegarde ({f}) seront chargées. Ce que vous avez noté après peut être perdu et l'app redémarrera.",
                        "Verranno caricati i dati della copia ({f}). Quanto registrato dopo potrebbe andare perso e l'app si riavvierà.",
                        "Die Daten der Sicherung ({f}) werden geladen. Spätere Einträge können verloren gehen, und die App startet neu."
                    ).replace("{f}", exFechaCopia(f))
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    restaurarArchivo = null
                    runCatching { CopiaSeguridad.restaurar(ctx, f.readText()) }
                        .onSuccess {
                            // Reinicio limpio para que toda la app lea los datos restaurados (igual que en Perfil).
                            val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)
                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            if (i != null) ctx.startActivity(i)
                            Runtime.getRuntime().exit(0)
                        }
                        .onFailure { avisoCopia = it.message ?: ctx.getString(R.string.backup_restore_failed) }
                }) { Text(Idioma.tr("Restaurar", "Restore", "Restaurar", "Restaurer", "Ripristina", "Wiederherstellen")) }
            },
            dismissButton = {
                TextButton(onClick = { restaurarArchivo = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (borrarMapas) {
        AlertDialog(
            onDismissRequest = { borrarMapas = false },
            title = {
                Text(Idioma.tr("¿Borrar los mapas guardados?", "Delete saved maps?", "Apagar os mapas salvos?", "Supprimer les cartes enregistrées ?", "Eliminare le mappe salvate?", "Gespeicherte Karten löschen?"))
            },
            text = {
                Text(
                    Idioma.tr(
                        "Sin internet no se verá el mapa hasta que vuelvas a mirar esas zonas. Tus rutas no se borran.",
                        "Without internet the map won't show until you view those areas again. Your routes aren't deleted.",
                        "Sem internet o mapa não aparecerá até você ver essas áreas de novo. Suas rotas não são apagadas.",
                        "Sans internet, la carte ne s'affichera pas tant que tu n'auras pas revu ces zones. Tes parcours ne sont pas supprimés.",
                        "Senza internet la mappa non si vedrà finché non rivedi quelle zone. I tuoi percorsi non vengono cancellati.",
                        "Ohne Internet wird die Karte erst wieder angezeigt, wenn du diese Gebiete erneut ansiehst. Deine Routen bleiben erhalten."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    borrarMapas = false
                    scope.launch {
                        withContext(Dispatchers.IO) { MapaSinConexion.borrar(ctx) }
                        mapaBytes = withContext(Dispatchers.IO) { MapaSinConexion.bytesGuardados(ctx) }
                    }
                }) { Text(Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen")) }
            },
            dismissButton = {
                TextButton(onClick = { borrarMapas = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun ExtrasTitulo(titulo: String, sub: String) {
    Column {
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(sub, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ExtrasFilaMedida(m: Medida, onBorrar: () -> Unit) {
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, glow = 0f, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(exFecha(m.fecha), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    exKg(m.kg) + (m.cinturaCm?.let {
                        " · " + Idioma.tr("cintura", "waist", "cintura", "taille", "girovita", "Taille") + " " + exCm(it)
                    } ?: ""),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            PandaGlassPill(text = Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen"), onClick = onBorrar)
        }
    }
}

/** Linea de las ultimas medidas (ya ordenadas por fecha) con tres guias horizontales. */
@Composable
private fun ExtrasGrafica(medidas: List<Medida>, color: Color) {
    val guia = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val margen = 8.dp.toPx()
        val ancho = size.width - margen * 2
        val alto = size.height - margen * 2
        val min = medidas.minOf { it.kg }
        val max = medidas.maxOf { it.kg }
        for (i in 0..2) {
            val y = margen + alto * i / 2f
            drawLine(guia, Offset(margen, y), Offset(size.width - margen, y), strokeWidth = 1.dp.toPx())
        }
        val puntos = medidas.mapIndexed { i, m ->
            val fx = if (medidas.size == 1) 0.5f else i / (medidas.size - 1).toFloat()
            val fy = if (max - min < 1e-6) 0.5f else ((m.kg - min) / (max - min)).toFloat()
            Offset(margen + ancho * fx, margen + alto * (1f - fy))
        }
        val camino = Path()
        puntos.forEachIndexed { i, p -> if (i == 0) camino.moveTo(p.x, p.y) else camino.lineTo(p.x, p.y) }
        drawPath(camino, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        puntos.forEach { drawCircle(color, radius = 3.5.dp.toPx(), center = it) }
    }
}

/** Tarjeta de Inicio: ultimo peso (y cambio) y acceso a Extras. */
@Composable
fun ExtrasHomeCard(onOpen: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val entradas by app.peso.entradas.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val azul = PandaFitTheme.colors.distance
    val ultima = entradas.lastOrNull()
    val cambio = Peso.cambio(entradas)
    PandaGlassCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(azul.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { PandaGlyphIcon(PandaGlyph.CURVA, MaterialTheme.colorScheme.surface, principal = azul, size = 28.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Idioma.tr("Peso, CSV y copias", "Weight, CSV and backups", "Peso, CSV e cópias", "Poids, CSV et sauvegardes", "Peso, CSV e copie", "Gewicht, CSV und Sicherungen"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (ultima == null) {
                        Idioma.tr(
                            "Apunta tu peso, exporta tus datos y guarda copias", "Log your weight, export your data and keep backups",
                            "Anote seu peso, exporte seus dados e guarde cópias", "Notez votre poids, exportez vos données et gardez des sauvegardes",
                            "Annota il tuo peso, esporta i dati e tieni delle copie", "Gewicht eintragen, Daten exportieren und Sicherungen behalten"
                        )
                    } else {
                        Idioma.tr("Último peso", "Latest weight", "Último peso", "Dernier poids", "Ultimo peso", "Letztes Gewicht") + ": " +
                            exKg(ultima.kg) + (cambio?.let { " (" + exCambio(it) + ")" } ?: "")
                    },
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Text(stringResource(R.string.action_see), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = lima)
        }
    }
}

/**
 * 0.2.8: registro de errores local. Nada sale solo del telefono: el usuario
 * lo copia y lo pega donde quiera (por ejemplo, para que se lo revisen).
 */
@Composable
private fun RegistroErroresCard() {
    val ctx = LocalContext.current
    val lima = MaterialTheme.colorScheme.primary
    var texto by remember { mutableStateOf(com.pandafit.app.data.RegistroErrores.leer(ctx)) }
    var aviso by remember { mutableStateOf<String?>(null) }
    val n = com.pandafit.app.data.RegistroErrores.cuantos(texto)
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExtrasTitulo(
                Idioma.tr("Registro de errores", "Error log", "Registro de erros", "Journal des erreurs", "Registro errori", "Fehlerprotokoll"),
                Idioma.tr(
                    "Si la app se cierra o algo falla, queda apuntado aquí. No se envía a nadie: cópialo y pásalo tú.",
                    "If the app closes or something fails, it's noted here. It's never sent: copy it and share it yourself.",
                    "Se o app fechar ou algo falhar, fica anotado aqui. Não é enviado: copie e envie você.",
                    "Si l'app se ferme ou si quelque chose échoue, c'est noté ici. Rien n'est envoyé : copie-le toi-même.",
                    "Se l'app si chiude o qualcosa non va, resta annotato qui. Non viene inviato: copialo tu.",
                    "Wenn die App abstürzt oder etwas schiefgeht, steht es hier. Nichts wird gesendet: kopiere es selbst."
                )
            )
            Text(
                if (n == 0) Idioma.tr("Sin errores guardados.", "No errors saved.", "Nenhum erro salvo.", "Aucune erreur enregistrée.", "Nessun errore salvato.", "Keine Fehler gespeichert.")
                else "$n " + Idioma.tr("errores guardados", "errors saved", "erros salvos", "erreurs enregistrées", "errori salvati", "Fehler gespeichert"),
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            if (n > 0) {
                Text(
                    texto.trim().lines().takeLast(4).joinToString("\n"),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PandaGlassPill(
                        text = Idioma.tr("Copiar", "Copy", "Copiar", "Copier", "Copia", "Kopieren"),
                        onClick = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("Panda Fit", texto))
                            aviso = Idioma.tr("Copiado. Pégalo en el chat.", "Copied. Paste it in the chat.", "Copiado. Cole no chat.", "Copié. Colle-le dans le chat.", "Copiato. Incollalo nella chat.", "Kopiert. Füge es im Chat ein.")
                        },
                        modifier = Modifier.weight(1f),
                        selected = true,
                        accent = lima
                    )
                    PandaGlassPill(
                        text = Idioma.tr("Borrar", "Clear", "Apagar", "Effacer", "Cancella", "Löschen"),
                        onClick = {
                            com.pandafit.app.data.RegistroErrores.borrar(ctx)
                            texto = ""
                            aviso = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            aviso?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

// ---------------------------------------------------------------- utilidades

/** "78,5" o "78.5" -> 78.5; null si esta vacio o no es un numero. */
private fun exNumero(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

/** Deja solo cifras y un separador decimal (como mucho 6 caracteres). */
private fun exSoloNumero(s: String): String {
    var separador = false
    return buildString {
        s.forEach { c ->
            if (c.isDigit()) {
                append(c)
            } else if ((c == '.' || c == ',') && !separador) {
                separador = true
                append(c)
            }
        }
    }.take(6)
}

private fun exRedondear(d: Double): Double = (d * 10).roundToInt() / 10.0

/** Bytes -> "12,3 MB" ("…" mientras se calcula). */
private fun exMb(bytes: Long): String =
    if (bytes < 0) "…" else String.format(Locale.getDefault(), "%.1f MB", bytes / 1_048_576.0)

private fun exKg(d: Double): String = String.format(Locale.getDefault(), "%.1f kg", d)

private fun exCm(d: Double): String =
    if (d == Math.floor(d)) String.format(Locale.getDefault(), "%.0f cm", d) else String.format(Locale.getDefault(), "%.1f cm", d)

private fun exCambio(d: Double): String = String.format(Locale.getDefault(), "%+.1f kg", d)

private fun exFecha(f: String): String = runCatching {
    LocalDate.parse(f).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
}.getOrDefault(f)

private fun exMomento(ms: Long): String = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ms))

/** "PandaFit-copia-2026-12-01.json" -> "1 dic 2026". */
private fun exFechaCopia(f: File): String = exFecha(f.name.removePrefix("PandaFit-copia-").removeSuffix(".json"))

/** Copia el archivo a cache/compartir/ (lo unico que expone el FileProvider) y abre el selector. */
private fun exCompartirCopia(ctx: Context, f: File) {
    val dir = File(ctx.cacheDir, "compartir").apply { mkdirs() }
    val destino = File(dir, f.name)
    f.copyTo(destino, overwrite = true)
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.compartir", destino)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, f.name)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(Intent.createChooser(envio, f.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
