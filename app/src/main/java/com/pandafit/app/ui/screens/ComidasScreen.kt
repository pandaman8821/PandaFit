// ============================================================================
//  Panda Fit - ComidasScreen.kt
//  0.2.5: COMIDAS (solo version completa). Haz una foto (o elige una de la
//  galeria) y la IA estima el plato y las kcal; revisas la cifra y la guardas.
//  Tambien se puede apuntar a mano. Lista de hoy y totales de los ultimos dias.
//  La foto se borra en cuanto se ha leido: no se guarda.
// ============================================================================
package com.pandafit.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.pandafit.app.ai.FotoComida
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.Comida
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.EstimacionComida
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
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ComidasScreen(onBack: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val entradas by app.comidas.entradas.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val tokens = PandaFitTheme.colors
    val nf = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val hoy = remember { LocalDate.now() }
    val proveedor = remember { FotoComida.proveedor(app) }

    var detalle by remember { mutableStateOf("") }
    var analizando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var estimacion by remember { mutableStateOf<EstimacionComida?>(null) }
    var platoTexto by remember { mutableStateOf("") }
    var kcalTexto by remember { mutableStateOf("") }
    var borrarId by remember { mutableStateOf<Long?>(null) }

    val fotoArchivo = remember { File(File(ctx.cacheDir, "compartir").apply { mkdirs() }, "comida.jpg") }
    val fotoUri = remember { FileProvider.getUriForFile(ctx, "${ctx.packageName}.compartir", fotoArchivo) }

    val analizar: (Uri) -> Unit = { uri ->
        if (!analizando) {
            analizando = true
            aviso = null
            estimacion = null
            scope.launch {
                val r = runCatching {
                    val jpeg = withContext(Dispatchers.IO) { FotoComida.prepararFoto(ctx, uri) }
                    FotoComida.estimar(app, jpeg, detalle)
                }
                runCatching { fotoArchivo.delete() }
                analizando = false
                r.onSuccess { e ->
                    estimacion = e
                    platoTexto = e.plato
                    kcalTexto = e.kcal.toString()
                }.onFailure {
                    aviso = it.message ?: Idioma.tr(
                        "No se pudo estimar la comida.", "Couldn't estimate the meal.", "Não foi possível estimar a refeição.",
                        "Impossible d'estimer le repas.", "Impossibile stimare il pasto.", "Mahlzeit konnte nicht geschätzt werden."
                    )
                }
            }
        }
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) analizar(fotoUri) }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) analizar(uri) }

    val guardar: () -> Unit = guardar@{
        val kcal = kcalTexto.trim().toIntOrNull()
        val plato = platoTexto.trim()
        if (plato.isEmpty() || kcal == null || kcal !in 1..5_000) {
            aviso = Idioma.tr(
                "Escribe el plato y unas kcal válidas (de 1 a 5000).", "Enter the dish and valid kcal (1 to 5000).",
                "Escreva o prato e kcal válidas (de 1 a 5000).", "Indique le plat et des kcal valides (de 1 à 5000).",
                "Scrivi il piatto e kcal valide (da 1 a 5000).", "Gib das Gericht und gültige kcal ein (1 bis 5000)."
            )
            return@guardar
        }
        val ahora = LocalDateTime.now()
        val e = estimacion
        app.comidas.anadir(
            Comida(
                id = System.currentTimeMillis(),
                fecha = ahora.toLocalDate().toString(),
                hora = String.format(Locale.US, "%02d:%02d", ahora.hour, ahora.minute),
                plato = plato.take(80),
                kcal = kcal,
                proteinasG = e?.proteinasG,
                carbohidratosG = e?.carbohidratosG,
                grasasG = e?.grasasG
            )
        )
        estimacion = null
        platoTexto = ""
        kcalTexto = ""
        detalle = ""
        aviso = Idioma.tr("Comida guardada.", "Meal saved.", "Refeição salva.", "Repas enregistré.", "Pasto salvato.", "Mahlzeit gespeichert.")
    }

    val deHoy = Comidas.deDia(entradas, hoy.toString())
    val diasAnteriores = (1..6).map { hoy.minusDays(it.toLong()) }
        .map { d -> d to Comidas.deDia(entradas, d.toString()) }
        .filter { it.second.isNotEmpty() }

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
                            Idioma.tr("Comidas", "Meals", "Refeições", "Repas", "Pasti", "Mahlzeiten"),
                            style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr("Hoy", "Today", "Hoje", "Aujourd'hui", "Oggi", "Heute") + ": " +
                                nf.format(deHoy.sumOf { it.kcal }) + " kcal · " + deHoy.size + " " +
                                Idioma.tr("comidas", "meals", "refeições", "repas", "pasti", "Mahlzeiten"),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PandaGlassPill(text = stringResource(R.string.action_back), onClick = onBack)
                }
            }

            // ------------------------------------------------------------ FOTO
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Idioma.tr("Con foto", "With a photo", "Com foto", "Avec une photo", "Con una foto", "Mit Foto"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (proveedor != null) {
                                Idioma.tr(
                                    "La IA ({p}) mira la foto y estima el plato y las kcal. Tú revisas la cifra antes de guardar.",
                                    "The AI ({p}) looks at the photo and estimates the dish and kcal. You check the number before saving.",
                                    "A IA ({p}) olha a foto e estima o prato e as kcal. Você confere o número antes de salvar.",
                                    "L'IA ({p}) regarde la photo et estime le plat et les kcal. Tu vérifies le chiffre avant d'enregistrer.",
                                    "L'IA ({p}) guarda la foto e stima il piatto e le kcal. Controlli il numero prima di salvare.",
                                    "Die KI ({p}) sieht sich das Foto an und schätzt Gericht und kcal. Du prüfst die Zahl vor dem Speichern."
                                ).replace("{p}", proveedor.displayName)
                            } else {
                                Idioma.tr(
                                    "Para usar la foto hace falta una clave de Gemini, OpenAI o Claude (DeepSeek no ve imágenes). Mientras tanto puedes apuntar a mano.",
                                    "Photos need a Gemini, OpenAI or Claude key (DeepSeek can't see images). Meanwhile you can log by hand.",
                                    "Para usar a foto é preciso uma chave do Gemini, OpenAI ou Claude (o DeepSeek não vê imagens). Enquanto isso, anote à mão.",
                                    "Pour utiliser la photo, il faut une clé Gemini, OpenAI ou Claude (DeepSeek ne voit pas les images). En attendant, note à la main.",
                                    "Per usare la foto serve una chiave di Gemini, OpenAI o Claude (DeepSeek non vede le immagini). Intanto puoi annotare a mano.",
                                    "Für Fotos brauchst du einen Gemini-, OpenAI- oder Claude-Schlüssel (DeepSeek sieht keine Bilder). Bis dahin kannst du von Hand eintragen."
                                )
                            },
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (proveedor != null) {
                            PandaGlassTextField(
                                value = detalle,
                                onValueChange = { detalle = it.take(200) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = Idioma.tr(
                                    "Detalles (opcional): media ración, sin azúcar…", "Details (optional): half portion, no sugar…",
                                    "Detalhes (opcional): meia porção, sem açúcar…", "Détails (facultatif) : demi-portion, sans sucre…",
                                    "Dettagli (facoltativo): mezza porzione, senza zucchero…", "Details (optional): halbe Portion, ohne Zucker…"
                                ),
                                imeAction = ImeAction.Done
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PandaGlassPill(
                                    text = Idioma.tr("Hacer foto", "Take photo", "Tirar foto", "Prendre une photo", "Scatta foto", "Foto machen"),
                                    onClick = {
                                        if (!analizando) runCatching { camara.launch(fotoUri) }.onFailure {
                                            aviso = Idioma.tr(
                                                "No hay una app de cámara disponible.", "No camera app available.", "Nenhum app de câmera disponível.",
                                                "Aucune app d'appareil photo disponible.", "Nessuna app fotocamera disponibile.", "Keine Kamera-App verfügbar."
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    selected = true,
                                    accent = lima
                                )
                                PandaGlassPill(
                                    text = Idioma.tr("Galería", "Gallery", "Galeria", "Galerie", "Galleria", "Galerie"),
                                    onClick = {
                                        if (!analizando) galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f),
                                    accent = tokens.distance
                                )
                            }
                            if (analizando) {
                                Text(
                                    Idioma.tr("Mirando la foto…", "Looking at the photo…", "Olhando a foto…", "Analyse de la photo…", "Sto guardando la foto…", "Foto wird angesehen…"),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------------------ REVISAR / A MANO
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (estimacion != null) Idioma.tr("Revisa y guarda", "Check and save", "Confira e salve", "Vérifie et enregistre", "Controlla e salva", "Prüfen und speichern")
                            else Idioma.tr("Apuntar a mano", "Log by hand", "Anotar à mão", "Noter à la main", "Annota a mano", "Von Hand eintragen"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PandaGlassTextField(
                                value = platoTexto,
                                onValueChange = { platoTexto = it.take(80) },
                                modifier = Modifier.weight(2f),
                                placeholder = Idioma.tr("Plato", "Dish", "Prato", "Plat", "Piatto", "Gericht"),
                                imeAction = ImeAction.Next
                            )
                            PandaGlassTextField(
                                value = kcalTexto,
                                onValueChange = { v -> kcalTexto = v.filter { it.isDigit() }.take(4) },
                                modifier = Modifier.weight(1f),
                                placeholder = "kcal",
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                                onImeAction = guardar
                            )
                        }
                        estimacion?.let { e ->
                            val macros = listOfNotNull(
                                e.proteinasG?.let { Idioma.tr("Proteínas", "Protein", "Proteínas", "Protéines", "Proteine", "Eiweiß") + " $it g" },
                                e.carbohidratosG?.let { Idioma.tr("Carbohidratos", "Carbs", "Carboidratos", "Glucides", "Carboidrati", "Kohlenhydrate") + " $it g" },
                                e.grasasG?.let { Idioma.tr("Grasas", "Fat", "Gorduras", "Lipides", "Grassi", "Fett") + " $it g" }
                            )
                            if (macros.isNotEmpty()) {
                                Text(macros.joinToString(" · "), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                            e.nota?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PandaGlassPill(
                                text = Idioma.tr("Guardar", "Save", "Salvar", "Enregistrer", "Salva", "Speichern"),
                                onClick = guardar,
                                modifier = Modifier.weight(1f),
                                selected = true,
                                accent = lima
                            )
                            if (estimacion != null) {
                                PandaGlassPill(
                                    text = Idioma.tr("Descartar", "Discard", "Descartar", "Ignorer", "Scarta", "Verwerfen"),
                                    onClick = {
                                        estimacion = null
                                        platoTexto = ""
                                        kcalTexto = ""
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        aviso?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // ------------------------------------------------------------ HOY
            if (deHoy.isNotEmpty()) {
                item {
                    Text(
                        Idioma.tr("Hoy", "Today", "Hoje", "Aujourd'hui", "Oggi", "Heute"),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(deHoy.asReversed(), key = { "comida-" + it.id }) { c ->
                    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, glow = 0f, padding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.hora, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    c.plato + " · " + nf.format(c.kcal) + " kcal",
                                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            PandaGlassPill(
                                text = Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen"),
                                onClick = { borrarId = c.id }
                            )
                        }
                    }
                }
            }

            // ------------------------------------------------------------ DIAS ANTERIORES
            if (diasAnteriores.isNotEmpty()) {
                item {
                    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                Idioma.tr("Días anteriores", "Previous days", "Dias anteriores", "Jours précédents", "Giorni precedenti", "Vorherige Tage"),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                            )
                            val formato = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
                            diasAnteriores.forEach { (d, lista) ->
                                Row {
                                    Text(
                                        d.format(formato), modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        nf.format(lista.sumOf { it.kcal }) + " kcal (" + lista.size + ")",
                                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    Idioma.tr(
                        "La foto solo se envía a tu IA para estimar y se borra enseguida. Las kcal son aproximadas.",
                        "The photo is only sent to your AI for the estimate and deleted right away. Calories are approximate.",
                        "A foto só é enviada à sua IA para a estimativa e é apagada logo em seguida. As kcal são aproximadas.",
                        "La photo est seulement envoyée à ton IA pour l'estimation, puis supprimée aussitôt. Les kcal sont approximatives.",
                        "La foto viene inviata solo alla tua IA per la stima e cancellata subito. Le kcal sono approssimative.",
                        "Das Foto geht nur für die Schätzung an deine KI und wird sofort gelöscht. Die kcal sind ungefähr."
                    ),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    borrarId?.let { id ->
        AlertDialog(
            onDismissRequest = { borrarId = null },
            title = {
                Text(Idioma.tr("¿Borrar esta comida?", "Delete this meal?", "Apagar esta refeição?", "Supprimer ce repas ?", "Eliminare questo pasto?", "Diese Mahlzeit löschen?"))
            },
            confirmButton = {
                TextButton(onClick = {
                    app.comidas.borrar(id)
                    borrarId = null
                }) { Text(Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen")) }
            },
            dismissButton = {
                TextButton(onClick = { borrarId = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

/** Tarjeta de Inicio (solo version completa): kcal apuntadas hoy y acceso a Comidas. */
@Composable
fun ComidasHomeCard(onOpen: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val entradas by app.comidas.entradas.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val ambar = PandaFitTheme.colors.calories
    val nf = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val deHoy = Comidas.deDia(entradas, LocalDate.now().toString())
    PandaGlassCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(ambar.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { PandaGlyphIcon(PandaGlyph.SALUD, MaterialTheme.colorScheme.surface, principal = ambar, size = 28.dp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Idioma.tr("Comidas", "Meals", "Refeições", "Repas", "Pasti", "Mahlzeiten"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (deHoy.isEmpty()) {
                        Idioma.tr(
                            "Haz una foto y la IA estima las kcal", "Take a photo and the AI estimates the kcal",
                            "Tire uma foto e a IA estima as kcal", "Prends une photo et l'IA estime les kcal",
                            "Scatta una foto e l'IA stima le kcal", "Mach ein Foto und die KI schätzt die kcal"
                        )
                    } else {
                        Idioma.tr("Hoy", "Today", "Hoje", "Aujourd'hui", "Oggi", "Heute") + ": " + nf.format(deHoy.sumOf { it.kcal }) +
                            " kcal · " + deHoy.size + " " + Idioma.tr("comidas", "meals", "refeições", "repas", "pasti", "Mahlzeiten")
                    },
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Text(stringResource(R.string.action_see), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = lima)
        }
    }
}
