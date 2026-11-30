// ============================================================================
//  Panda Fit - ExportarGpx.kt
//  0.2.1: exporta la ruta GPS de un entrenamiento como archivo GPX 1.1
//  (Strava, Komoot, Garmin Connect, OsmAnd, OpenStreetMap...). Se genera en el
//  telefono y se abre el menu de compartir: la app no sube nada por su cuenta.
//  El historial guarda hasta 200 puntos por sesion: la ruta sale simplificada.
// ============================================================================
package com.pandafit.app.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pandafit.app.R
import com.pandafit.app.data.model.WorkoutSession
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object ExportarGpx {

    private val ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC)

    /** Tipo de actividad GPX (Strava entiende running, walking, cycling...). */
    fun tipoGpx(tipo: String): String {
        val t = tipo.lowercase(Locale.ROOT)
        return when {
            t.contains("carrera") || t.contains("correr") || t.contains("run") || t.contains("trote") -> "running"
            t.contains("bici") || t.contains("cicl") || t.contains("bike") || t.contains("cycl") -> "cycling"
            t.contains("senderismo") || t.contains("hik") || t.contains("montaña") -> "hiking"
            t.contains("camin") || t.contains("walk") || t.contains("paseo") -> "walking"
            else -> "fitness"
        }
    }

    private fun escapar(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    /** Texto GPX de la sesion, o null si no tiene ruta (menos de 2 puntos). Funcion pura. */
    fun gpx(sesion: WorkoutSession, nombre: String = sesion.type): String? {
        val puntos = sesion.trackPoints.filter { it.lat in -90.0..90.0 && it.lon in -180.0..180.0 && !(it.lat == 0.0 && it.lon == 0.0) }
        if (puntos.size < 2) return null
        return buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<gpx version=\"1.1\" creator=\"Panda Fit\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
            append("  <metadata><name>").append(escapar(nombre)).append("</name><time>")
                .append(ISO.format(Instant.ofEpochMilli(sesion.startedAt))).append("</time></metadata>\n")
            append("  <trk>\n    <name>").append(escapar(nombre)).append("</name>\n")
            append("    <type>").append(tipoGpx(sesion.type)).append("</type>\n    <trkseg>\n")
            for (p in puntos) {
                append("      <trkpt lat=\"").append(String.format(Locale.US, "%.7f", p.lat))
                    .append("\" lon=\"").append(String.format(Locale.US, "%.7f", p.lon)).append("\">")
                if (p.altitude != 0.0) append("<ele>").append(String.format(Locale.US, "%.1f", p.altitude)).append("</ele>")
                append("<time>").append(ISO.format(Instant.ofEpochMilli(p.timestamp))).append("</time></trkpt>\n")
            }
            append("    </trkseg>\n  </trk>\n</gpx>\n")
        }
    }

    /** Nombre de archivo seguro: PandaFit-Carrera-2026-11-30.gpx */
    fun nombreArchivo(sesion: WorkoutSession): String {
        val fecha = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm").withZone(java.time.ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(sesion.startedAt))
        val tipo = java.text.Normalizer.normalize(sesion.type, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("[^A-Za-z0-9]+"), "-").trim('-').ifBlank { "entreno" }
        return "PandaFit-$tipo-$fecha.gpx"
    }

    /** Crea el .gpx y abre "Compartir". Devuelve false si la sesion no tiene ruta. */
    fun compartir(context: Context, sesion: WorkoutSession, nombre: String = sesion.type): Boolean {
        val texto = gpx(sesion, nombre) ?: return false
        val carpeta = File(context.cacheDir, "compartir").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivo(sesion))
        archivo.writeText(texto, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.compartir", archivo)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "application/gpx+xml"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, archivo.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(envio, context.getString(R.string.gpx_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return true
    }
}
