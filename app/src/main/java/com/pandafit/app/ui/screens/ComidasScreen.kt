// ============================================================================
//  Panda Fit - ComidasScreen.kt
//  0.2.5: COMIDAS (solo version completa). Haz una foto (o elige una de la
//  galeria) y la IA estima el plato y las kcal; revisas la cifra y la guardas.
//  Tambien se puede apuntar a mano. La foto se borra en cuanto se ha leido.
//
//  0.2.7: pantalla rehecha:
//    * Resumen con anillo de kcal frente a una META diaria que eliges (- / +)
//      y barras de proteinas, carbohidratos y grasas del dia.
//    * Una sola tarjeta "Anadir comida" con el momento del dia (desayuno,
//      almuerzo, merienda, cena; se elige solo por la hora), foto y a mano.
//    * "Recientes": repite un plato en un toque (rellena el formulario).
//    * Hoy agrupado por momento del dia, con subtotales y macros.
//    * Ultimos dias con una barra frente a la meta.
// ============================================================================
package com.pandafit.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.pandafit.app.data.TipoComida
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

// Colores de los macros (fijos para que se reconozcan siempre igual).
private val COLOR_PROTEINA = Color(0xFF4ADE80)
private val COLOR_CARBOS = Color(0xFF60A5FA)
private val COLOR_GRASA = Color(0xFFF472B6)

private fun txtProteinas() = Idioma.tr("Proteínas", "Protein", "Proteínas", "Protéines", "Proteine", "Eiweiß")
private fun txtCarbos() = Idioma.tr("Carbohidratos", "Carbs", "Carboidratos", "Glucides", "Carboidrati", "Kohlenhydrate")
private fun txtGrasas() = Idioma.tr("Grasas", "Fat", "Gorduras", "Lipides", "Grassi", "Fett")
private fun txtComidas() = Idioma.tr("comidas", "meals", "refeições", "repas", "pasti", "Mahlzeiten")

@Composable
fun ComidasScreen(onBack: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val entradas by app.comidas.entradas.collectAsStateWithLifecycle()
    val meta by app.comidas.meta.collectAsStateWithLifecycle()
    val factorProteina by app.comidas.factorProteina.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val tokens = PandaFitTheme.colors
    val ambar = tokens.calories
    val nf = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val hoy = remember { LocalDate.now() }
    val proveedor = remember { FotoComida.proveedor(app) }
    // 0.3.6: IA para calcular las kcal de lo que se escribe a mano (vale cualquiera con clave).
    val proveedorTexto = remember { FotoComida.proveedorTexto(app) }
    var calculando by remember { mutableStateOf(false) }

    var detalle by remember { mutableStateOf("") }
    var analizando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var estimacion by remember { mutableStateOf<EstimacionComida?>(null) }
    var platoTexto by remember { mutableStateOf("") }
    var kcalTexto by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf(TipoComida.porHora(LocalDateTime.now().hour)) }
    var borrarId by remember { mutableStateOf<Long?>(null) }
    var producto by remember { mutableStateOf<com.pandafit.app.data.ProductoOFF?>(null) }
    var gramosTexto by remember { mutableStateOf("") }
    var buscandoCodigo by remember { mutableStateOf(false) }
    var recordatorios by remember { mutableStateOf(com.pandafit.app.data.RecordatoriosComida.activos(ctx)) }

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
                    com.pandafit.app.data.RegistroErrores.anotar(ctx, "Comidas: estimar foto", it)
                    aviso = it.message ?: Idioma.tr(
                        "No se pudo estimar la comida.", "Couldn't estimate the meal.", "Não foi possível estimar a refeição.",
                        "Impossible d'estimer le repas.", "Impossibile stimare il pasto.", "Mahlzeit konnte nicht geschätzt werden."
                    )
                }
            }
        }
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) analizar(fotoUri) }
    // 0.2.9: el escaner de codigos declara el permiso de CAMARA y, desde entonces,
    // Android exige tenerlo concedido tambien para la foto con la app de camara.
    val sinCamara = Idioma.tr(
        "No hay una app de cámara disponible.", "No camera app available.", "Nenhum app de câmera disponível.",
        "Aucune app d'appareil photo disponible.", "Nessuna app fotocamera disponibile.", "Keine Kamera-App verfügbar."
    )
    val permisoCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) runCatching { camara.launch(fotoUri) }.onFailure { aviso = sinCamara }
        else aviso = Idioma.tr(
            "Sin permiso de cámara no se puede hacer la foto.", "Without camera permission the photo can't be taken.",
            "Sem permissão de câmera não dá para tirar a foto.", "Sans l'autorisation caméra, impossible de prendre la photo.",
            "Senza il permesso della fotocamera non si può scattare.", "Ohne Kamera-Berechtigung geht kein Foto."
        )
    }
    val hacerFoto: () -> Unit = {
        if (!analizando) {
            val concedido = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (concedido) runCatching { camara.launch(fotoUri) }.onFailure { aviso = sinCamara }
            else permisoCamara.launch(android.Manifest.permission.CAMERA)
        }
    }

    // 0.2.9: codigo de barras -> Open Food Facts.
    val aplicarGramos: (String) -> Unit = { t ->
        gramosTexto = t.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
        producto?.paraGramos(gramosTexto.replace(',', '.').toDoubleOrNull() ?: 0.0)?.let { e ->
            estimacion = e
            platoTexto = e.plato
            kcalTexto = e.kcal.toString()
        }
    }
    val buscarCodigo: (String) -> Unit = { codigo ->
        if (!buscandoCodigo) {
            buscandoCodigo = true
            aviso = null
            scope.launch {
                val r = withContext(Dispatchers.IO) {
                    runCatching { com.pandafit.app.data.OpenFoodFacts.buscar(codigo, com.pandafit.app.BuildConfig.VERSION_NAME) }
                }
                buscandoCodigo = false
                r.onSuccess { res ->
                    when (res) {
                        is com.pandafit.app.data.ResultadoOFF.Encontrado -> {
                            producto = res.producto
                            platoTexto = res.producto.nombre.take(80)
                            if (res.producto.kcalPor100() == null) {
                                estimacion = null
                                kcalTexto = ""
                                aviso = Idioma.tr(
                                    "Este producto no trae kcal: escríbelas a mano.", "This product has no kcal: type them in.",
                                    "Este produto não tem kcal: escreva à mão.", "Ce produit n'a pas de kcal : saisis-les.",
                                    "Questo prodotto non ha kcal: scrivile a mano.", "Dieses Produkt hat keine kcal: trag sie selbst ein."
                                )
                            } else {
                                val g = res.producto.porcionG ?: 100.0
                                aplicarGramos(if (g % 1.0 == 0.0) g.toInt().toString() else g.toString())
                            }
                        }
                        com.pandafit.app.data.ResultadoOFF.NoEncontrado -> aviso = Idioma.tr(
                            "Ese código no está en Open Food Facts. Apúntalo a mano.", "That code isn't in Open Food Facts. Log it by hand.",
                            "Esse código não está no Open Food Facts. Anote à mão.", "Ce code n'est pas dans Open Food Facts. Note-le à la main.",
                            "Questo codice non è in Open Food Facts. Annotalo a mano.", "Dieser Code ist nicht in Open Food Facts. Trag es von Hand ein."
                        )
                    }
                }.onFailure {
                    com.pandafit.app.data.RegistroErrores.anotar(ctx, "Comidas: Open Food Facts $codigo", it)
                    aviso = Idioma.tr(
                        "No se pudo consultar el producto. Revisa la conexión.", "Couldn't look up the product. Check your connection.",
                        "Não foi possível consultar o produto. Verifique a conexão.", "Impossible de chercher le produit. Vérifie la connexion.",
                        "Impossibile cercare il prodotto. Controlla la connessione.", "Produkt konnte nicht abgerufen werden. Prüfe die Verbindung."
                    )
                }
            }
        }
    }
    val escaner = rememberLauncherForActivityResult(com.journeyapps.barcodescanner.ScanContract()) { r ->
        val c = r.contents?.trim()
        when {
            c == null -> Unit
            com.pandafit.app.data.OpenFoodFacts.codigoValido(c) -> buscarCodigo(c)
            else -> aviso = Idioma.tr(
                "Eso no parece el código de un producto.", "That doesn't look like a product code.", "Isso não parece um código de produto.",
                "Ça ne ressemble pas à un code produit.", "Non sembra il codice di un prodotto.", "Das sieht nicht nach einem Produktcode aus."
            )
        }
    }
    val escanear: () -> Unit = {
        if (!buscandoCodigo) runCatching {
            escaner.launch(
                com.journeyapps.barcodescanner.ScanOptions()
                    .setDesiredBarcodeFormats(com.journeyapps.barcodescanner.ScanOptions.PRODUCT_CODE_TYPES)
                    .setPrompt(
                        Idioma.tr(
                            "Apunta al código de barras del envase", "Point at the barcode on the package", "Aponte para o código de barras da embalagem",
                            "Vise le code-barres de l'emballage", "Inquadra il codice a barre della confezione", "Richte die Kamera auf den Barcode"
                        )
                    )
                    .setBeepEnabled(false)
                    .setOrientationLocked(false)
            )
        }.onFailure { aviso = sinCamara }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) analizar(uri) }

    // 0.3.6: "2 panes, un vaso de jugo y una sopa" -> kcal y macros estimados por la IA.
    val calcular: () -> Unit = calcular@{
        val texto = platoTexto.trim()
        if (calculando) return@calcular
        if (texto.isEmpty()) {
            aviso = Idioma.tr(
                "Escribe primero qué comiste, por ejemplo: 2 panes y un vaso de jugo.",
                "First write what you ate, e.g.: 2 slices of bread and a glass of juice.",
                "Escreva primeiro o que comeu, por exemplo: 2 pães e um copo de suco.",
                "Écris d'abord ce que tu as mangé, par ex. : 2 pains et un verre de jus.",
                "Scrivi prima cosa hai mangiato, ad es.: 2 panini e un bicchiere di succo.",
                "Schreib zuerst, was du gegessen hast, z. B.: 2 Brötchen und ein Glas Saft."
            )
            return@calcular
        }
        calculando = true
        aviso = null
        scope.launch {
            val r = runCatching { FotoComida.estimarTexto(app, texto) }
            calculando = false
            r.onSuccess { e ->
                // Se respeta lo que escribio el usuario; si es muy largo, el resumen de la IA.
                val plato = if (texto.length <= 80) texto else e.plato
                estimacion = e.copy(plato = plato)
                platoTexto = plato
                kcalTexto = e.kcal.toString()
                aviso = Idioma.tr(
                    "Cifra aproximada: revísala y pulsa Guardar.", "Approximate number: check it and tap Save.",
                    "Número aproximado: confira e toque em Salvar.", "Chiffre approximatif : vérifie-le et appuie sur Enregistrer.",
                    "Numero approssimativo: controllalo e tocca Salva.", "Ungefährer Wert: prüfe ihn und tippe auf Speichern."
                )
            }.onFailure {
                com.pandafit.app.data.RegistroErrores.anotar(ctx, "Comidas: estimar texto", it)
                aviso = it.message ?: Idioma.tr(
                    "No se pudo calcular la comida.", "Couldn't calculate the meal.", "Não foi possível calcular a refeição.",
                    "Impossible de calculer le repas.", "Impossibile calcolare il pasto.", "Mahlzeit konnte nicht berechnet werden."
                )
            }
        }
    }

    val limpiar: () -> Unit = {
        producto = null
        gramosTexto = ""
        estimacion = null
        platoTexto = ""
        kcalTexto = ""
        detalle = ""
    }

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
        val e = estimacion?.takeIf { it.plato.equals(plato, ignoreCase = true) || it.kcal == kcal }
        app.comidas.anadir(
            Comida(
                id = System.currentTimeMillis(),
                fecha = ahora.toLocalDate().toString(),
                hora = String.format(Locale.US, "%02d:%02d", ahora.hour, ahora.minute),
                plato = plato.take(80),
                kcal = kcal,
                proteinasG = e?.proteinasG,
                carbohidratosG = e?.carbohidratosG,
                grasasG = e?.grasasG,
                tipo = tipo.name
            )
        )
        limpiar()
        aviso = Idioma.tr("Comida guardada.", "Meal saved.", "Refeição salva.", "Repas enregistré.", "Pasto salvato.", "Mahlzeit gespeichert.")
    }

    val deHoy = Comidas.deDia(entradas, hoy.toString())
    val kcalHoy = deHoy.sumOf { it.kcal }
    val macros = Comidas.macrosDia(entradas, hoy.toString())
    val recientes = Comidas.recientes(entradas)
    val diasAnteriores = (1..6).map { hoy.minusDays(it.toLong()) }
        .map { d -> d to Comidas.kcalDia(entradas, d.toString()) }
        .filter { it.second > 0 }

    com.pandafit.app.ui.navigation.PandaScreen(title = null) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ------------------------------------------------------------ CABECERA
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(ambar.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) { PandaGlyphIcon(PandaGlyph.COMIDA, MaterialTheme.colorScheme.surface, principal = ambar, size = 34.dp) }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        Idioma.tr("Comidas", "Meals", "Refeições", "Repas", "Pasti", "Mahlzeiten"),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PandaGlassPill(text = stringResource(R.string.action_back), onClick = onBack)
                }
            }

            // ------------------------------------------------------------ RESUMEN
            item {
                ResumenKcal(
                    kcal = kcalHoy,
                    meta = meta,
                    comidas = deHoy.size,
                    macros = macros,
                    nf = nf,
                    balance = app.balanceHoy(),
                    onMeta = { app.comidas.fijarMeta(it) },
                    factorProteina = factorProteina,
                    metaProteina = Comidas.metaProteina(app.peso.entradas.value.lastOrNull()?.kg ?: app.preferences.userWeightKg, factorProteina),
                    onFactorProteina = { app.comidas.fijarFactorProteina(it) }
                )
            }

            // ------------------------------------------------------------ ANADIR
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (estimacion != null) Idioma.tr("Revisa y guarda", "Check and save", "Confira e salve", "Vérifie et enregistre", "Controlla e salva", "Prüfen und speichern")
                            else Idioma.tr("Añadir comida", "Add a meal", "Adicionar refeição", "Ajouter un repas", "Aggiungi pasto", "Mahlzeit hinzufügen"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        // Momento del dia (se elige solo por la hora; se puede cambiar).
                        // 0.3.2: en varias lineas si no caben (antes se cortaba "Merien...").
                        ChipsTipoComida(tipo, ambar) { tipo = it }

                        if (proveedor != null && estimacion == null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BotonTarjeta(
                                    Idioma.tr("Hacer foto", "Take photo", "Tirar foto", "Prendre une photo", "Scatta foto", "Foto machen"),
                                    PandaGlyph.COMIDA, lima,
                                    onClick = hacerFoto,
                                    modifier = Modifier.weight(1f)
                                )
                                PandaGlassPill(
                                    text = Idioma.tr("Galería", "Gallery", "Galeria", "Galerie", "Galleria", "Galerie"),
                                    onClick = {
                                        if (!analizando) galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(0.8f).height(46.dp),
                                    accent = tokens.distance
                                )
                            }
                            PandaGlassTextField(
                                value = detalle,
                                onValueChange = { detalle = it.take(200) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = Idioma.tr(
                                    "Pista para la IA (opcional): media ración…", "Hint for the AI (optional): half portion…",
                                    "Dica para a IA (opcional): meia porção…", "Indice pour l'IA (facultatif) : demi-portion…",
                                    "Suggerimento per l'IA (facoltativo): mezza porzione…", "Hinweis für die KI (optional): halbe Portion…"
                                ),
                                imeAction = ImeAction.Done
                            )
                            if (analizando) {
                                Text(
                                    Idioma.tr("Mirando la foto…", "Looking at the photo…", "Olhando a foto…", "Analyse de la photo…", "Sto guardando la foto…", "Foto wird angesehen…"),
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = lima)
                            }
                        } else if (proveedor == null) {
                            Text(
                                Idioma.tr(
                                    "Para usar la foto hace falta una clave de Gemini, OpenAI o Claude (DeepSeek no ve imágenes). Mientras tanto puedes apuntar a mano.",
                                    "Photos need a Gemini, OpenAI or Claude key (DeepSeek can't see images). Meanwhile you can log by hand.",
                                    "Para usar a foto é preciso uma chave do Gemini, OpenAI ou Claude (o DeepSeek não vê imagens). Enquanto isso, anote à mão.",
                                    "Pour utiliser la photo, il faut une clé Gemini, OpenAI ou Claude (DeepSeek ne voit pas les images). En attendant, note à la main.",
                                    "Per usare la foto serve una chiave di Gemini, OpenAI o Claude (DeepSeek non vede le immagini). Intanto puoi annotare a mano.",
                                    "Für Fotos brauchst du einen Gemini-, OpenAI- oder Claude-Schlüssel (DeepSeek sieht keine Bilder). Bis dahin kannst du von Hand eintragen."
                                ),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // 0.2.9: codigo de barras (no necesita IA).
                        if (estimacion == null && producto == null) {
                            PandaGlassPill(
                                text = if (buscandoCodigo) {
                                    Idioma.tr("Buscando el producto…", "Looking up the product…", "Procurando o produto…", "Recherche du produit…", "Cerco il prodotto…", "Produkt wird gesucht…")
                                } else {
                                    Idioma.tr("Escanear código de barras", "Scan a barcode", "Escanear código de barras", "Scanner un code-barres", "Scansiona codice a barre", "Barcode scannen")
                                },
                                onClick = escanear,
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                accent = ambar
                            )
                            if (buscandoCodigo) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ambar)
                            SeparadorTexto(Idioma.tr("o a mano", "or by hand", "ou à mão", "ou à la main", "o a mano", "oder von Hand"))
                        }
                        producto?.let { pr -> PanelProducto(pr, gramosTexto, nf, aplicarGramos) }

                        // 0.3.6: el plato ocupa todo el ancho (se puede describir con cantidades)
                        // y, debajo, las kcal y el boton para que las calcule la IA.
                        PandaGlassTextField(
                            value = platoTexto,
                            onValueChange = { platoTexto = it.take(200) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = Idioma.tr(
                                "¿Qué comiste? Ej.: 2 panes, un vaso de jugo", "What did you eat? E.g. 2 slices of bread, a glass of juice",
                                "O que você comeu? Ex.: 2 pães, um copo de suco", "Qu'as-tu mangé ? Ex. : 2 pains, un verre de jus",
                                "Cosa hai mangiato? Es.: 2 panini, un bicchiere di succo", "Was hast du gegessen? Z. B. 2 Brötchen, ein Glas Saft"
                            ),
                            imeAction = ImeAction.Next
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            PandaGlassTextField(
                                value = kcalTexto,
                                onValueChange = { v -> kcalTexto = v.filter { it.isDigit() }.take(4) },
                                modifier = Modifier.weight(1f),
                                placeholder = "kcal",
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                                onImeAction = guardar
                            )
                            if (proveedorTexto != null && producto == null) {
                                PandaGlassPill(
                                    text = if (calculando) Idioma.tr("Calculando…", "Calculating…", "Calculando…", "Calcul…", "Calcolo…", "Berechne…")
                                    else Idioma.tr("Calcular con IA", "Calculate with AI", "Calcular com IA", "Calculer avec l'IA", "Calcola con l'IA", "Mit KI berechnen"),
                                    onClick = calcular,
                                    modifier = Modifier.weight(1.3f).height(46.dp),
                                    accent = lima
                                )
                            }
                        }
                        if (calculando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = lima)
                        estimacion?.let { e ->
                            val chips = listOfNotNull(
                                e.proteinasG?.let { Triple(txtProteinas(), it, COLOR_PROTEINA) },
                                e.carbohidratosG?.let { Triple(txtCarbos(), it, COLOR_CARBOS) },
                                e.grasasG?.let { Triple(txtGrasas(), it, COLOR_GRASA) }
                            )
                            if (chips.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    chips.forEach { (n, g, color) -> ChipMacro(n, g, color, Modifier.weight(1f)) }
                                }
                            }
                            e.nota?.let {
                                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotonTarjeta(
                                Idioma.tr("Guardar", "Save", "Salvar", "Enregistrer", "Salva", "Speichern"),
                                PandaGlyph.COMIDA, ambar, onClick = guardar, modifier = Modifier.weight(1f)
                            )
                            if (estimacion != null || platoTexto.isNotEmpty() || kcalTexto.isNotEmpty()) {
                                PandaGlassPill(
                                    text = Idioma.tr("Descartar", "Discard", "Descartar", "Ignorer", "Scarta", "Verwerfen"),
                                    onClick = { limpiar(); aviso = null },
                                    modifier = Modifier.weight(0.7f).height(46.dp)
                                )
                            }
                        }
                        aviso?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // ------------------------------------------------------------ RECIENTES
            if (recientes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            Idioma.tr("Repetir un plato", "Repeat a dish", "Repetir um prato", "Refaire un plat", "Ripeti un piatto", "Gericht wiederholen"),
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recientes, key = { "rec-" + it.id }) { c ->
                                PandaGlassPill(
                                    text = c.plato.take(22) + " · " + nf.format(c.kcal),
                                    onClick = {
                                        producto = null
                                        platoTexto = c.plato
                                        kcalTexto = c.kcal.toString()
                                        estimacion = EstimacionComida(c.plato, c.kcal, c.proteinasG, c.carbohidratosG, c.grasasG)
                                        aviso = Idioma.tr(
                                            "Revisa la cifra y pulsa Guardar.", "Check the number and tap Save.",
                                            "Confira o número e toque em Salvar.", "Vérifie le chiffre et appuie sur Enregistrer.",
                                            "Controlla il numero e tocca Salva.", "Prüfe die Zahl und tippe auf Speichern."
                                        )
                                    },
                                    accent = ambar
                                )
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------------------ HOY POR MOMENTO
            if (deHoy.isEmpty()) {
                // 0.3.2: estado vacio con el panda.
                item(key = "hoy-vacio") {
                    com.pandafit.app.ui.components.EstadoVacio(
                        titulo = Idioma.tr("Hoy aún no apuntaste comidas", "No meals logged today", "Nenhuma refeição hoje", "Aucun repas noté aujourd'hui", "Nessun pasto oggi", "Heute noch keine Mahlzeiten"),
                        texto = Idioma.tr(
                            "Haz una foto del plato, escanea el código o escribe lo que comiste.",
                            "Snap the dish, scan the barcode or type what you ate.",
                            "Tire foto do prato, escaneie o código ou escreva o que comeu.",
                            "Prends le plat en photo, scanne le code ou écris ce que tu as mangé.",
                            "Fotografa il piatto, scansiona il codice o scrivi cosa hai mangiato.",
                            "Fotografiere das Essen, scanne den Code oder tippe es ein."
                        )
                    )
                }
            }
            if (deHoy.isNotEmpty()) {
                val grupos = deHoy.groupBy { it.tipoReal() }
                TipoComida.entries.forEach { t ->
                    val lista = grupos[t] ?: return@forEach
                    item(key = "grupo-" + t.name) {
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                t.nombre(), modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                nf.format(lista.sumOf { it.kcal }) + " kcal",
                                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ambar
                            )
                        }
                    }
                    items(lista.asReversed(), key = { "comida-" + it.id }) { c ->
                        FilaComida(c, nf, ambar, onBorrar = { borrarId = c.id })
                    }
                }
            } else {
                item {
                    Text(
                        Idioma.tr(
                            "Todavía no apuntaste nada hoy.", "Nothing logged today yet.", "Nada anotado hoje ainda.",
                            "Rien de noté aujourd'hui.", "Ancora niente annotato oggi.", "Heute noch nichts eingetragen."
                        ),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ------------------------------------------------------------ DIAS ANTERIORES
            if (diasAnteriores.isNotEmpty()) {
                item {
                    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                Idioma.tr("Días anteriores", "Previous days", "Dias anteriores", "Jours précédents", "Giorni precedenti", "Vorherige Tage"),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                            )
                            val formato = DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())
                            diasAnteriores.forEach { (d, kcal) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        d.format(formato), modifier = Modifier.width(64.dp),
                                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    BarraMeta(kcal, meta, ambar, Modifier.weight(1f))
                                    Text(
                                        nf.format(kcal), modifier = Modifier.width(56.dp).padding(start = 8.dp),
                                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------------------ 0.3.1: MENU Y AYUNO
            item {
                MenuDiaCard(Comidas.metaProteina(app.peso.entradas.value.lastOrNull()?.kg ?: app.preferences.userWeightKg, factorProteina))
            }
            item { AyunoCard() }

            // ------------------------------------------------------------ RECORDATORIOS
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                Idioma.tr("Recordatorios de comida", "Meal reminders", "Lembretes de refeição", "Rappels de repas", "Promemoria pasti", "Essens-Erinnerungen"),
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                Idioma.tr(
                                    "Solo si no apuntaste: desayuno 9:30, almuerzo 14:00, cena 20:30.",
                                    "Only if you haven't logged it: breakfast 9:30, lunch 14:00, dinner 20:30.",
                                    "Só se você não anotou: café 9:30, almoço 14:00, jantar 20:30.",
                                    "Seulement si tu n'as rien noté : petit-déj 9:30, déjeuner 14:00, dîner 20:30.",
                                    "Solo se non hai annotato: colazione 9:30, pranzo 14:00, cena 20:30.",
                                    "Nur wenn nichts eingetragen ist: Frühstück 9:30, Mittag 14:00, Abend 20:30."
                                ),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = recordatorios,
                            onCheckedChange = {
                                recordatorios = it
                                com.pandafit.app.data.RecordatoriosComida.setActivos(ctx, it)
                            },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = lima
                            )
                        )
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

/** Anillo de kcal frente a la meta, lo que queda, macros del dia y ajuste de la meta. */
@Composable
private fun ResumenKcal(
    kcal: Int,
    meta: Int,
    comidas: Int,
    macros: com.pandafit.app.data.MacrosDia,
    nf: NumberFormat,
    balance: com.pandafit.app.data.Balance,
    onMeta: (Int) -> Unit,
    factorProteina: Float,
    metaProteina: Int,
    onFactorProteina: (Float) -> Unit
) {
    val ambar = PandaFitTheme.colors.calories
    val pasado = kcal > meta
    val colorAnillo = if (pasado) MaterialTheme.colorScheme.error else ambar
    val pista = MaterialTheme.colorScheme.surfaceVariant
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glowAccent = ambar, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxWidth().fillMaxHeight()) {
                        val grosor = 12.dp.toPx()
                        val lado = size.minDimension - grosor
                        val origen = Offset((size.width - lado) / 2f, (size.height - lado) / 2f)
                        drawArc(pista, 0f, 360f, false, origen, Size(lado, lado), style = Stroke(grosor))
                        val f = (kcal.toFloat() / meta).coerceIn(0f, 1f)
                        if (f > 0f) {
                            drawArc(colorAnillo, -90f, 360f * f, false, origen, Size(lado, lado), style = Stroke(grosor, cap = StrokeCap.Round))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(nf.format(kcal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = colorAnillo)
                        Text("/ " + nf.format(meta) + " kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (pasado) Idioma.tr("Te pasaste", "Over by", "Passou", "Dépassé de", "Superato di", "Drüber um")
                        else Idioma.tr("Te quedan", "Left", "Restam", "Il reste", "Restano", "Übrig"),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        nf.format(kotlin.math.abs(meta - kcal)) + " kcal",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "$comidas " + txtComidas() + " " + Idioma.tr("hoy", "today", "hoje", "aujourd'hui", "oggi", "heute"),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    // Ajuste de la meta: - / + de 100 en 100.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val bajar = Idioma.tr("Bajar meta", "Lower goal", "Baixar meta", "Baisser l'objectif", "Abbassa obiettivo", "Ziel senken")
                        val subir = Idioma.tr("Subir meta", "Raise goal", "Subir meta", "Augmenter l'objectif", "Alza obiettivo", "Ziel erhöhen")
                        BotonRedondo("−", bajar) { onMeta(meta - 100) }
                        Text(
                            Idioma.tr("Meta", "Goal", "Meta", "Objectif", "Obiettivo", "Ziel"),
                            modifier = Modifier.padding(horizontal = 10.dp),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface
                        )
                        BotonRedondo("+", subir) { onMeta(meta + 100) }
                    }
                }
            }
            // 0.2.8: balance del dia (comido - gastado hasta ahora).
            FilaBalance(balance, nf)
            // 0.2.10: proteina del dia frente a la meta segun tu peso.
            MetaProteina(macros.proteinasG, metaProteina, factorProteina, onFactorProteina)
            // Macros del dia.
            if (macros.conMacros > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BarraMacro(txtProteinas(), macros.proteinasG, COLOR_PROTEINA, macros, Modifier.weight(1f))
                    BarraMacro(txtCarbos(), macros.carbohidratosG, COLOR_CARBOS, macros, Modifier.weight(1f))
                    BarraMacro(txtGrasas(), macros.grasasG, COLOR_GRASA, macros, Modifier.weight(1f))
                }
            } else {
                Text(
                    Idioma.tr(
                        "Con foto, la IA también calcula proteínas, carbohidratos y grasas.",
                        "With a photo, the AI also works out protein, carbs and fat.",
                        "Com foto, a IA também calcula proteínas, carboidratos e gorduras.",
                        "Avec une photo, l'IA calcule aussi protéines, glucides et lipides.",
                        "Con una foto, l'IA calcola anche proteine, carboidrati e grassi.",
                        "Mit Foto berechnet die KI auch Eiweiß, Kohlenhydrate und Fett."
                    ),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 0.2.9: producto escaneado: kcal por 100 g, porcion y cuantos gramos apuntar. */
@Composable
private fun PanelProducto(pr: com.pandafit.app.data.ProductoOFF, gramos: String, nf: NumberFormat, onGramos: (String) -> Unit) {
    val ctx = LocalContext.current
    val ambar = PandaFitTheme.colors.calories
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(ambar.copy(alpha = 0.10f)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(pr.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
        pr.kcalPor100()?.let { k ->
            Text(
                nf.format(k.toInt()) + " kcal / 100 g" + (pr.porcionTexto?.let { " · " + Idioma.tr("porción", "serving", "porção", "portion", "porzione", "Portion") + ": " + it } ?: ""),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PandaGlassTextField(
                    value = gramos,
                    onValueChange = onGramos,
                    modifier = Modifier.width(110.dp),
                    placeholder = "g",
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                )
                Text(Idioma.tr("gramos (o ml)", "grams (or ml)", "gramas (ou ml)", "grammes (ou ml)", "grammi (o ml)", "Gramm (oder ml)"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val opciones = listOfNotNull(pr.porcionG?.let { it to Idioma.tr("1 porción", "1 serving", "1 porção", "1 portion", "1 porzione", "1 Portion") }, 100.0 to "100 g", 50.0 to "50 g", 250.0 to "250 g")
                items(opciones, key = { it.second }) { (g, t) ->
                    PandaGlassPill(text = t, onClick = { onGramos(if (g % 1.0 == 0.0) g.toInt().toString() else g.toString()) }, accent = ambar)
                }
            }
        }
        Text(
            Idioma.tr(
                "Datos de Open Food Facts (licencia ODbL). Toca para abrir.", "Data from Open Food Facts (ODbL licence). Tap to open.",
                "Dados do Open Food Facts (licença ODbL). Toque para abrir.", "Données Open Food Facts (licence ODbL). Touche pour ouvrir.",
                "Dati di Open Food Facts (licenza ODbL). Tocca per aprire.", "Daten von Open Food Facts (ODbL-Lizenz). Tippen zum Öffnen."
            ),
            modifier = Modifier.clickable {
                runCatching {
                    ctx.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(com.pandafit.app.data.OpenFoodFacts.WEB + "/product/" + pr.codigo))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            },
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary
        )
    }
}

/** 0.2.8: Comido - Gastado = Balance, con el desglose del gasto. */
@Composable
private fun FilaBalance(b: com.pandafit.app.data.Balance, nf: NumberFormat) {
    val ambar = PandaFitTheme.colors.calories
    val verde = MaterialTheme.colorScheme.primary
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CifraBalance(Idioma.tr("Comido", "Eaten", "Comido", "Mangé", "Mangiato", "Gegessen"), nf.format(b.comido), ambar, Modifier.weight(1f))
            Text("−", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CifraBalance(Idioma.tr("Gastado", "Burned", "Gasto", "Dépensé", "Consumato", "Verbraucht"), nf.format(b.gastado), verde, Modifier.weight(1f))
            Text("=", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CifraBalance(
                Idioma.tr("Balance", "Balance", "Saldo", "Bilan", "Bilancio", "Bilanz"),
                (if (b.balance > 0) "+" else "") + nf.format(b.balance),
                MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)
            )
        }
        Text(
            Idioma.tr(
                "Gastado hasta ahora: basal {b} + actividad {a} kcal (estimado).",
                "Burned so far: resting {b} + activity {a} kcal (estimate).",
                "Gasto até agora: basal {b} + atividade {a} kcal (estimativa).",
                "Dépensé jusqu'ici : métabolisme {b} + activité {a} kcal (estimation).",
                "Consumato finora: basale {b} + attività {a} kcal (stima).",
                "Bisher verbraucht: Grundumsatz {b} + Aktivität {a} kcal (geschätzt)."
            ).replace("{b}", nf.format(b.basal)).replace("{a}", nf.format(b.activo)),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CifraBalance(nombre: String, valor: String, color: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(nombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun MetaProteina(gramos: Int, meta: Int, factor: Float, onFactor: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Idioma.tr("Proteína", "Protein", "Proteína", "Protéines", "Proteine", "Eiweiß"),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
            )
            Text("$gramos / $meta g", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = COLOR_PROTEINA)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            if (gramos > 0) {
                Box(Modifier.fillMaxWidth((gramos.toFloat() / meta).coerceIn(0.03f, 1f)).height(8.dp).clip(CircleShape).background(COLOR_PROTEINA))
            }
        }
        // 0.3.1: la etiqueta va encima; en la misma fila el tercer boton no cabia.
        Text(
            Idioma.tr("Meta por kg de peso:", "Goal per kg of weight:", "Meta por kg de peso:", "Objectif par kg :", "Obiettivo per kg:", "Ziel pro kg:"),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Comidas.FACTORES_PROTEINA.forEach { f ->
                PandaGlassPill(
                    text = String.format(Locale.getDefault(), "%.1f g", f),
                    onClick = { onFactor(f) },
                    modifier = Modifier.weight(1f),
                    selected = f == factor,
                    accent = COLOR_PROTEINA
                )
            }
        }
    }
}

/** Barra de un macro: gramos y su parte (en kcal) del total de macros del dia. */
@Composable
private fun BarraMacro(nombre: String, gramos: Int, color: Color, m: com.pandafit.app.data.MacrosDia, modifier: Modifier) {
    // kcal por gramo: proteinas y carbohidratos 4, grasas 9.
    val total = (m.proteinasG * 4 + m.carbohidratosG * 4 + m.grasasG * 9).coerceAtLeast(1)
    val propio = if (color == COLOR_GRASA) gramos * 9 else gramos * 4
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(nombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("$gramos g", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth((propio.toFloat() / total).coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
private fun ChipMacro(nombre: String, gramos: Int, color: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(nombre, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("$gramos g", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

/** Barra horizontal de kcal frente a la meta (roja si se pasa). */
@Composable
private fun BarraMeta(kcal: Int, meta: Int, color: Color, modifier: Modifier) {
    val c = if (kcal > meta) MaterialTheme.colorScheme.error else color
    Box(modifier.height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (kcal > 0) {
            Box(Modifier.fillMaxWidth((kcal.toFloat() / meta).coerceIn(0.03f, 1f)).height(10.dp).clip(CircleShape).background(c))
        }
    }
}

@Composable
private fun BotonRedondo(texto: String, descripcion: String, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClickLabel = descripcion, onClick = onClick)
            .semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center
    ) { Text(texto, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface) }
}

@Composable
private fun SeparadorTexto(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
        Text(texto, modifier = Modifier.padding(horizontal = 10.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.weight(1f).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
    }
}

/** Una comida de hoy: hora, plato, kcal, macros y boton de borrar. */
@Composable
private fun FilaComida(c: Comida, nf: NumberFormat, ambar: Color, onBorrar: () -> Unit) {
    val borrar = Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen")
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp, glow = 0f, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    c.plato, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                val macros = listOfNotNull(
                    c.proteinasG?.let { "P $it g" }, c.carbohidratosG?.let { "C $it g" }, c.grasasG?.let { "G $it g" }
                )
                Text(
                    (listOf(c.hora) + macros).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(nf.format(c.kcal) + " kcal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ambar)
            Spacer(Modifier.width(8.dp))
            BotonRedondo("×", borrar, onBorrar)
        }
    }
}

/**
 * Tarjeta del panel "Hoy" (solo version completa), justo debajo de
 * Hidratacion: kcal de hoy frente a la meta, barra y acceso a Comidas.
 */
@Composable
fun ComidasTodayCard(onOpen: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val entradas by app.comidas.entradas.collectAsStateWithLifecycle()
    val meta by app.comidas.meta.collectAsStateWithLifecycle()
    val ambar = PandaFitTheme.colors.calories
    val nf = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val hoy = LocalDate.now().toString()
    val deHoy = Comidas.deDia(entradas, hoy)
    val kcal = deHoy.sumOf { it.kcal }
    TodayCard(
        icon = PandaGlyph.COMIDA,
        accent = ambar,
        title = Idioma.tr("Comidas", "Meals", "Refeições", "Repas", "Pasti", "Mahlzeiten"),
        value = nf.format(kcal),
        unit = "/ " + nf.format(meta),
        subtitle = if (deHoy.isEmpty()) {
            Idioma.tr("Nada apuntado hoy", "Nothing logged today", "Nada anotado hoje", "Rien de noté aujourd'hui", "Niente annotato oggi", "Heute nichts eingetragen")
        } else {
            "${deHoy.size} " + txtComidas() + " · " + (deHoy.last().plato.take(24))
        },
        subtitleRight = "kcal",
        onClick = onOpen
    ) {
        BarraMeta(kcal, meta, ambar, Modifier.fillMaxWidth())
        // 0.2.8: balance del dia en una linea.
        val b = app.balanceHoy()
        Spacer(Modifier.height(8.dp))
        Text(
            Idioma.tr("Balance de hoy", "Today's balance", "Saldo de hoje", "Bilan du jour", "Bilancio di oggi", "Bilanz heute") + ": " +
                (if (b.balance > 0) "+" else "") + nf.format(b.balance) + " kcal · " +
                Idioma.tr("gastado", "burned", "gasto", "dépensé", "consumato", "verbraucht") + " " + nf.format(b.gastado),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        BotonTarjeta(
            Idioma.tr("Añadir comida", "Add a meal", "Adicionar refeição", "Ajouter un repas", "Aggiungi pasto", "Mahlzeit hinzufügen"),
            PandaGlyph.COMIDA, ambar, onOpen
        )
    }
}

/** 0.3.2: los 4 momentos del dia como pastillas que bajan de linea si no caben. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ChipsTipoComida(tipo: TipoComida, accent: androidx.compose.ui.graphics.Color, onTipo: (TipoComida) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TipoComida.entries.forEach { t ->
            PandaGlassPill(text = t.nombre(), onClick = { onTipo(t) }, selected = t == tipo, accent = accent)
        }
    }
}
