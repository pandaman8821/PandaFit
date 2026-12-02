// ============================================================================
//  Panda Fit - RetosAmigosScreen.kt
//  0.2.5: RETOS CON AMIGOS (sin servidor). Crear un reto y mandar su codigo,
//  pegar codigos (retos o avances de amigos), ver la tabla de cada reto y
//  mandar tu avance. Se entra desde Logros.
// ============================================================================
package com.pandafit.app.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.R
import com.pandafit.app.ai.Idioma
import com.pandafit.app.data.AvanceAmigo
import com.pandafit.app.data.CodigoPandaRetos
import com.pandafit.app.data.RetoAmigos
import com.pandafit.app.data.RetoGuardado
import com.pandafit.app.data.RetosAmigos
import com.pandafit.app.data.TipoRetoAmigos
import com.pandafit.app.ui.components.PandaGlassCard
import com.pandafit.app.ui.components.PandaGlassPill
import com.pandafit.app.ui.components.PandaGlassTextField
import com.pandafit.app.ui.components.PandaProgressBar
import com.pandafit.app.ui.theme.PandaFitTheme
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RetosAmigosScreen(onBack: () -> Unit) {
    val app = remember { PandaFitApplication.get() }
    val ctx = LocalContext.current
    val retos by app.retosAmigos.retos.collectAsStateWithLifecycle()
    val dias by app.archivo.dias.collectAsStateWithLifecycle()
    val sesiones by app.workoutHistory.sesiones.collectAsStateWithLifecycle()
    val lima = MaterialTheme.colorScheme.primary
    val tokens = PandaFitTheme.colors
    val nf = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    val hoy = remember { LocalDate.now() }

    var apodo by remember { mutableStateOf(app.retosAmigos.apodo) }
    var tipo by remember { mutableStateOf(TipoRetoAmigos.PASOS) }
    var duracion by remember { mutableIntStateOf(7) }
    var nombre by remember { mutableStateOf("") }
    var pegado by remember { mutableStateOf("") }
    var aviso by remember { mutableStateOf<String?>(null) }
    var borrarId by remember { mutableStateOf<String?>(null) }

    val guardarApodo: () -> Unit = {
        app.retosAmigos.apodo = apodo
        apodo = app.retosAmigos.apodo
        aviso = Idioma.tr("Apodo guardado.", "Nickname saved.", "Apelido salvo.", "Pseudo enregistré.", "Soprannome salvato.", "Spitzname gespeichert.")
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
                            Idioma.tr("Retos con amigos", "Challenges with friends", "Desafios com amigos", "Défis entre amis", "Sfide con gli amici", "Challenges mit Freunden"),
                            style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr(
                                "Sin cuentas ni servidores: todo va por código.", "No accounts or servers: it all goes by code.",
                                "Sem contas nem servidores: tudo vai por código.", "Sans compte ni serveur : tout passe par un code.",
                                "Niente account né server: tutto passa da un codice.", "Ohne Konten und Server: alles läuft über einen Code."
                            ),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    PandaGlassPill(text = stringResource(R.string.action_back), onClick = onBack)
                }
            }

            // ------------------------------------------------------------ APODO
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Idioma.tr("Tu apodo", "Your nickname", "Seu apelido", "Ton pseudo", "Il tuo soprannome", "Dein Spitzname"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr(
                                "Es lo único que ven tus amigos, junto a tu cifra.", "It's the only thing your friends see, next to your number.",
                                "É a única coisa que seus amigos veem, junto com seu número.", "C'est la seule chose que voient tes amis, avec ton chiffre.",
                                "È l'unica cosa che vedono i tuoi amici, insieme al tuo numero.", "Das ist das Einzige, was deine Freunde sehen – neben deiner Zahl."
                            ),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            PandaGlassTextField(
                                value = apodo,
                                onValueChange = { apodo = it.take(20) },
                                modifier = Modifier.weight(1f),
                                placeholder = "Panda",
                                imeAction = ImeAction.Done,
                                onImeAction = guardarApodo
                            )
                            PandaGlassPill(
                                text = Idioma.tr("Guardar", "Save", "Salvar", "Enregistrer", "Salva", "Speichern"),
                                onClick = guardarApodo,
                                accent = lima
                            )
                        }
                    }
                }
            }

            // ------------------------------------------------------------ CREAR
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Idioma.tr("Crear un reto", "Create a challenge", "Criar um desafio", "Créer un défi", "Crea una sfida", "Challenge erstellen"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        listOf(
                            listOf(TipoRetoAmigos.PASOS, TipoRetoAmigos.KM),
                            listOf(TipoRetoAmigos.ENTRENOS, TipoRetoAmigos.DIAS_META)
                        ).forEach { fila ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                fila.forEach { t ->
                                    PandaGlassPill(
                                        text = rtNombreTipo(t),
                                        onClick = { tipo = t },
                                        modifier = Modifier.weight(1f),
                                        selected = tipo == t,
                                        accent = lima
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 7, 14, 30).forEach { d ->
                                PandaGlassPill(
                                    text = "$d " + Idioma.tr("d", "d", "d", "j", "g", "T"),
                                    onClick = { duracion = d },
                                    modifier = Modifier.weight(1f),
                                    selected = duracion == d,
                                    accent = tokens.distance
                                )
                            }
                        }
                        PandaGlassTextField(
                            value = nombre,
                            onValueChange = { nombre = it.take(40) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = Idioma.tr("Nombre (opcional)", "Name (optional)", "Nome (opcional)", "Nom (facultatif)", "Nome (facoltativo)", "Name (optional)"),
                            imeAction = ImeAction.Done
                        )
                        Text(
                            Idioma.tr("Objetivo", "Goal", "Meta", "Objectif", "Obiettivo", "Ziel") + ": " +
                                nf.format(RetosAmigos.objetivoSugerido(tipo, duracion)) + " " + rtUnidad(tipo) + " · " +
                                duracion + " " + Idioma.tr("días", "days", "dias", "jours", "giorni", "Tage"),
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        PandaGlassPill(
                            text = Idioma.tr("Crear e invitar", "Create and invite", "Criar e convidar", "Créer et inviter", "Crea e invita", "Erstellen und einladen"),
                            onClick = {
                                val reto = RetosAmigos.nuevo(tipo, duracion, nombre, app.retosAmigos.apodo)
                                app.retosAmigos.unirse(reto)
                                nombre = ""
                                aviso = Idioma.tr(
                                    "Reto creado. Manda el mensaje a tus amigos.", "Challenge created. Send the message to your friends.",
                                    "Desafio criado. Mande a mensagem para seus amigos.", "Défi créé. Envoie le message à tes amis.",
                                    "Sfida creata. Manda il messaggio ai tuoi amici.", "Challenge erstellt. Schick die Nachricht an deine Freunde."
                                )
                                runCatching { rtCompartir(ctx, rtInvitacion(reto, nf)) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            selected = true,
                            accent = lima
                        )
                    }
                }
            }

            // ------------------------------------------------------------ PEGAR
            item {
                PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            Idioma.tr("Pegar un código", "Paste a code", "Colar um código", "Coller un code", "Incolla un codice", "Code einfügen"),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            Idioma.tr(
                                "Copia el mensaje entero que te mandó tu amigo (reto o avance) y pégalo aquí.",
                                "Copy the whole message your friend sent you (challenge or progress) and paste it here.",
                                "Copie a mensagem inteira que seu amigo mandou (desafio ou progresso) e cole aqui.",
                                "Copie le message entier que ton ami t'a envoyé (défi ou progression) et colle-le ici.",
                                "Copia tutto il messaggio che ti ha mandato il tuo amico (sfida o progressi) e incollalo qui.",
                                "Kopiere die ganze Nachricht deines Freundes (Challenge oder Fortschritt) und füge sie hier ein."
                            ),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PandaGlassTextField(
                            value = pegado,
                            onValueChange = { pegado = it.take(5_000) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "PANDA-RETO:…",
                            imeAction = ImeAction.Done,
                            onImeAction = { aviso = rtProcesar(app, pegado) }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PandaGlassPill(
                                text = Idioma.tr("Pegar", "Paste", "Colar", "Coller", "Incolla", "Einfügen"),
                                onClick = {
                                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                                    val texto = runCatching {
                                        cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                                    }.getOrNull().orEmpty()
                                    pegado = texto.take(5_000)
                                    aviso = rtProcesar(app, texto)
                                },
                                modifier = Modifier.weight(1f),
                                selected = true,
                                accent = lima
                            )
                            PandaGlassPill(
                                text = Idioma.tr("Usar lo escrito", "Use typed text", "Usar o texto", "Utiliser le texte", "Usa il testo", "Text verwenden"),
                                onClick = { aviso = rtProcesar(app, pegado) },
                                modifier = Modifier.weight(1f),
                                accent = tokens.distance
                            )
                        }
                        aviso?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // ------------------------------------------------------------ MIS RETOS
            if (retos.isEmpty()) {
                item {
                    Text(
                        Idioma.tr(
                            "Aún no tienes retos. Crea uno o pega el código que te pasen.",
                            "No challenges yet. Create one or paste the code you're sent.",
                            "Você ainda não tem desafios. Crie um ou cole o código que te mandarem.",
                            "Pas encore de défis. Crée-en un ou colle le code qu'on t'envoie.",
                            "Non hai ancora sfide. Creane una o incolla il codice che ti mandano.",
                            "Noch keine Challenges. Erstelle eine oder füge den Code ein, den du bekommst."
                        ),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(retos.asReversed(), key = { "reto-" + it.reto.id }) { g ->
                val propio = remember(g.reto, dias, sesiones) { RetosAmigos.valor(g.reto, dias, sesiones) }
                RtTarjetaReto(
                    g = g,
                    propio = propio,
                    apodo = app.retosAmigos.apodo,
                    nf = nf,
                    hoy = hoy,
                    onAvance = {
                        val avance = AvanceAmigo(g.reto.id, app.retosAmigos.apodo, propio, System.currentTimeMillis())
                        runCatching {
                            rtCompartir(
                                ctx,
                                Idioma.tr(
                                    "Mi avance en «{t}»: {v}. Pégalo en Panda Fit > Logros > Retos con amigos:",
                                    "My progress in \"{t}\": {v}. Paste it in Panda Fit > Achievements > Challenges with friends:",
                                    "Meu progresso em «{t}»: {v}. Cole no Panda Fit > Conquistas > Desafios com amigos:",
                                    "Ma progression dans « {t} » : {v}. Colle-la dans Panda Fit > Succès > Défis entre amis :",
                                    "I miei progressi in «{t}»: {v}. Incollali in Panda Fit > Traguardi > Sfide con gli amici:",
                                    "Mein Fortschritt in „{t}“: {v}. Füge ihn in Panda Fit > Erfolge > Challenges mit Freunden ein:"
                                ).replace("{t}", rtTitulo(g.reto)).replace("{v}", nf.format(propio) + " " + rtUnidad(g.reto.tipo)) +
                                    "\n\n" + RetosAmigos.codigo(avance)
                            )
                        }
                    },
                    onInvitar = { runCatching { rtCompartir(ctx, rtInvitacion(g.reto, nf)) } },
                    onBorrar = { borrarId = g.reto.id }
                )
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    Idioma.tr(
                        "Para ver el avance de tus amigos, ellos te mandan su código con «Mi avance» y tú lo pegas aquí. No hay servidor: nadie más ve vuestros datos.",
                        "To see your friends' progress, they send you their code with \"My progress\" and you paste it here. There's no server: nobody else sees your data.",
                        "Para ver o progresso dos seus amigos, eles te mandam o código com «Meu progresso» e você cola aqui. Não há servidor: ninguém mais vê os dados.",
                        "Pour voir la progression de tes amis, ils t'envoient leur code avec « Ma progression » et tu le colles ici. Pas de serveur : personne d'autre ne voit vos données.",
                        "Per vedere i progressi dei tuoi amici, ti mandano il loro codice con «I miei progressi» e tu lo incolli qui. Nessun server: nessun altro vede i vostri dati.",
                        "Um den Fortschritt deiner Freunde zu sehen, schicken sie dir ihren Code mit „Mein Stand“ und du fügst ihn hier ein. Kein Server: Niemand sonst sieht eure Daten."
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
                Text(Idioma.tr("¿Borrar este reto?", "Delete this challenge?", "Apagar este desafio?", "Supprimer ce défi ?", "Eliminare questa sfida?", "Diese Challenge löschen?"))
            },
            text = {
                Text(
                    Idioma.tr(
                        "Solo se borra de tu teléfono; tus amigos lo siguen teniendo.", "It's only deleted from your phone; your friends keep it.",
                        "Só é apagado do seu telefone; seus amigos continuam com ele.", "Il n'est supprimé que de ton téléphone ; tes amis le gardent.",
                        "Viene eliminata solo dal tuo telefono; i tuoi amici la conservano.", "Sie wird nur auf deinem Handy gelöscht; deine Freunde behalten sie."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    app.retosAmigos.borrar(id)
                    borrarId = null
                }) { Text(Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen")) }
            },
            dismissButton = {
                TextButton(onClick = { borrarId = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun RtTarjetaReto(
    g: RetoGuardado,
    propio: Int,
    apodo: String,
    nf: NumberFormat,
    hoy: LocalDate,
    onAvance: () -> Unit,
    onInvitar: () -> Unit,
    onBorrar: () -> Unit
) {
    val lima = MaterialTheme.colorScheme.primary
    val tokens = PandaFitTheme.colors
    val r = g.reto
    val tabla = RetosAmigos.tabla(g, propio, apodo)
    val terminado = RetosAmigos.terminado(r, hoy)
    PandaGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, glow = 0f, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                rtTitulo(r), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(rtDescripcion(r, nf), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when {
                    terminado -> Idioma.tr("Terminado · ganó {a}", "Finished · {a} won", "Terminado · {a} venceu", "Terminé · {a} a gagné", "Finita · ha vinto {a}", "Beendet · {a} hat gewonnen")
                        .replace("{a}", tabla.first().first)
                    hoy.toString() < r.inicio -> Idioma.tr("Empieza el {f}", "Starts on {f}", "Começa em {f}", "Commence le {f}", "Inizia il {f}", "Beginnt am {f}")
                        .replace("{f}", rtFecha(r.inicio))
                    else -> Idioma.tr("Quedan {n} días", "{n} days left", "Faltam {n} dias", "Encore {n} jours", "Mancano {n} giorni", "Noch {n} Tage")
                        .replace("{n}", RetosAmigos.diasQueQuedan(r, hoy).toString())
                },
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                color = if (terminado) tokens.calories else lima
            )
            tabla.forEachIndexed { i, (nombre, valor, tuyo) ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${i + 1}. " + nombre + if (tuyo) " (" + Idioma.tr("tú", "you", "você", "toi", "tu", "du") + ")" else "",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (tuyo) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            nf.format(valor) + " " + rtUnidad(r.tipo),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    PandaProgressBar(
                        progress = (valor.toFloat() / r.objetivo).coerceIn(0f, 1f),
                        accent = if (tuyo) lima else tokens.distance,
                        height = 8.dp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PandaGlassPill(
                    text = Idioma.tr("Mi avance", "My progress", "Meu progresso", "Ma progression", "I miei progressi", "Mein Stand"),
                    onClick = onAvance, modifier = Modifier.weight(1f), selected = true, accent = lima
                )
                PandaGlassPill(
                    text = Idioma.tr("Invitar", "Invite", "Convidar", "Inviter", "Invita", "Einladen"),
                    onClick = onInvitar, modifier = Modifier.weight(1f), accent = tokens.distance
                )
                PandaGlassPill(
                    text = Idioma.tr("Borrar", "Delete", "Apagar", "Supprimer", "Elimina", "Löschen"),
                    onClick = onBorrar, modifier = Modifier.weight(1f), accent = tokens.heart
                )
            }
        }
    }
}

// ---------------------------------------------------------------- utilidades

private fun rtUnidad(t: TipoRetoAmigos): String = when (t) {
    TipoRetoAmigos.PASOS -> Idioma.tr("pasos", "steps", "passos", "pas", "passi", "Schritte")
    TipoRetoAmigos.KM -> "km"
    TipoRetoAmigos.ENTRENOS -> Idioma.tr("entrenos", "workouts", "treinos", "séances", "allenamenti", "Trainings")
    TipoRetoAmigos.DIAS_META -> Idioma.tr("días con la meta", "goal days", "dias com a meta", "jours d'objectif", "giorni con l'obiettivo", "Zieltage")
}

private fun rtNombreTipo(t: TipoRetoAmigos): String = when (t) {
    TipoRetoAmigos.PASOS -> Idioma.tr("Pasos", "Steps", "Passos", "Pas", "Passi", "Schritte")
    TipoRetoAmigos.KM -> "Km"
    TipoRetoAmigos.ENTRENOS -> Idioma.tr("Entrenos", "Workouts", "Treinos", "Séances", "Allenamenti", "Trainings")
    TipoRetoAmigos.DIAS_META -> Idioma.tr("Días con meta", "Goal days", "Dias com meta", "Jours objectif", "Giorni obiettivo", "Zieltage")
}

private fun rtFecha(f: String): String = runCatching {
    LocalDate.parse(f).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
}.getOrDefault(f)

private fun rtTitulo(r: RetoAmigos): String = r.titulo.ifBlank {
    Idioma.tr("Reto de {c}", "{c}'s challenge", "Desafio de {c}", "Défi de {c}", "Sfida di {c}", "Challenge von {c}")
        .replace("{c}", r.creador.ifBlank { "Panda" })
}

private fun rtDescripcion(r: RetoAmigos, nf: NumberFormat): String =
    nf.format(r.objetivo) + " " + rtUnidad(r.tipo) + " · " + rtFecha(r.inicio) + " – " + rtFecha(r.fin)

private fun rtInvitacion(r: RetoAmigos, nf: NumberFormat): String =
    Idioma.tr(
        "¡Te reto en Panda Fit! {d}. Copia este mensaje entero, abre Panda Fit > Logros > Retos con amigos y toca «Pegar».",
        "I challenge you on Panda Fit! {d}. Copy this whole message, open Panda Fit > Achievements > Challenges with friends and tap \"Paste\".",
        "Te desafio no Panda Fit! {d}. Copie esta mensagem inteira, abra Panda Fit > Conquistas > Desafios com amigos e toque em «Colar».",
        "Je te défie sur Panda Fit ! {d}. Copie tout ce message, ouvre Panda Fit > Succès > Défis entre amis et touche « Coller ».",
        "Ti sfido su Panda Fit! {d}. Copia tutto questo messaggio, apri Panda Fit > Traguardi > Sfide con gli amici e tocca «Incolla».",
        "Ich fordere dich bei Panda Fit heraus! {d}. Kopiere diese ganze Nachricht, öffne Panda Fit > Erfolge > Challenges mit Freunden und tippe auf „Einfügen“."
    ).replace("{d}", rtTitulo(r) + ": " + rtDescripcion(r, nf)) + "\n\n" + RetosAmigos.codigo(r)

private fun rtCompartir(ctx: Context, texto: String) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    ctx.startActivity(Intent.createChooser(envio, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Procesa un texto pegado: se une a los retos y apunta los avances que encuentre. */
private fun rtProcesar(app: PandaFitApplication, texto: String): String {
    val codigos = RetosAmigos.leer(texto)
    if (codigos.isEmpty()) {
        return Idioma.tr(
            "No encontré ningún código de Panda Fit en ese texto.", "I didn't find any Panda Fit code in that text.",
            "Não encontrei nenhum código do Panda Fit nesse texto.", "Je n'ai trouvé aucun code Panda Fit dans ce texte.",
            "Non ho trovato nessun codice Panda Fit in quel testo.", "In diesem Text ist kein Panda-Fit-Code."
        )
    }
    return codigos.map { c ->
        when (c) {
            is CodigoPandaRetos.Reto ->
                if (app.retosAmigos.unirse(c.reto)) {
                    Idioma.tr("Te uniste al reto «{t}».", "You joined the challenge \"{t}\".", "Você entrou no desafio «{t}».",
                        "Tu as rejoint le défi « {t} ».", "Ti sei unito alla sfida «{t}».", "Du bist der Challenge „{t}“ beigetreten.")
                        .replace("{t}", rtTitulo(c.reto))
                } else {
                    Idioma.tr("Ya tenías el reto «{t}».", "You already had the challenge \"{t}\".", "Você já tinha o desafio «{t}».",
                        "Tu avais déjà le défi « {t} ».", "Avevi già la sfida «{t}».", "Du hattest die Challenge „{t}“ schon.")
                        .replace("{t}", rtTitulo(c.reto))
                }
            is CodigoPandaRetos.Avance -> when (app.retosAmigos.apuntarAvance(c.avance)) {
                null -> Idioma.tr(
                    "El avance de {a} es de un reto que no tienes: pega antes el código del reto.",
                    "{a}'s progress is for a challenge you don't have: paste the challenge code first.",
                    "O progresso de {a} é de um desafio que você não tem: cole antes o código do desafio.",
                    "La progression de {a} concerne un défi que tu n'as pas : colle d'abord le code du défi.",
                    "I progressi di {a} sono di una sfida che non hai: incolla prima il codice della sfida.",
                    "Der Fortschritt von {a} gehört zu einer Challenge, die du nicht hast: Füge zuerst ihren Code ein."
                ).replace("{a}", c.avance.apodo)
                false -> Idioma.tr("Ese avance es el tuyo.", "That progress is your own.", "Esse progresso é o seu.",
                    "Cette progression est la tienne.", "Quei progressi sono tuoi.", "Das ist dein eigener Fortschritt.")
                true -> Idioma.tr("Avance de {a} apuntado.", "{a}'s progress saved.", "Progresso de {a} anotado.",
                    "Progression de {a} enregistrée.", "Progressi di {a} salvati.", "Fortschritt von {a} gespeichert.")
                    .replace("{a}", c.avance.apodo)
            }
        }
    }.distinct().joinToString("\n")
}
