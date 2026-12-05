// ============================================================================
//  Panda Fit - ExportarCsv.kt
//  0.2.4: EXPORTAR A CSV (Excel, Hojas de calculo...) el archivo de dias y los
//  entrenamientos. Se escribe en cache/compartir/ y se comparte con la app que
//  el usuario elija (permiso temporal, como el GPX).
// ============================================================================
package com.pandafit.app.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.pandafit.app.data.Comida
import com.pandafit.app.data.Medida
import com.pandafit.app.data.ResumenDia
import com.pandafit.app.data.model.WorkoutSession
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportarCsv {

    /** Escapa un valor para CSV: entre comillas si lleva coma, comillas o salto de linea. */
    fun escapar(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    private fun linea(vararg campos: Any?): String =
        campos.joinToString(",") { escapar(it?.toString() ?: "") }

    private fun dec(d: Double): String = String.format(Locale.US, "%.2f", d)

    fun csvDias(dias: List<ResumenDia>): String = buildString {
        appendLine(linea("fecha", "pasos", "metaPasos", "km", "kcal", "pulsoMedio", "pulsoMin", "pulsoMax", "spo2", "vasosAgua", "suenoMin"))
        dias.sortedBy { it.fecha }.forEach { d ->
            appendLine(
                linea(
                    d.fecha, d.pasos, d.metaPasos, dec(d.km), d.kcal, d.pulsoMedio, d.pulsoMin, d.pulsoMax,
                    d.spo2, d.vasosAgua, d.sueno?.dormidoMin ?: ""
                )
            )
        }
    }

    fun csvEntrenos(sesiones: List<WorkoutSession>): String = buildString {
        val f = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        appendLine(linea("fechaHora", "tipo", "duracionMin", "pasos", "km", "kcal", "pulsoMedio", "pulsoMax"))
        sesiones.sortedBy { it.startedAt }.forEach { s ->
            appendLine(
                linea(
                    f.format(Date(s.startedAt)), s.type, dec(s.durationSeconds / 60.0), s.steps,
                    dec(s.distanceKm), s.caloriesKcal, s.avgHeartRate, s.maxHeartRate
                )
            )
        }
    }

    /** 0.2.10: comidas apuntadas (una fila por comida). */
    fun csvComidas(comidas: List<Comida>): String = buildString {
        appendLine(linea("fecha", "hora", "momento", "plato", "kcal", "proteinasG", "carbohidratosG", "grasasG"))
        comidas.sortedBy { it.id }.forEach { c ->
            appendLine(linea(c.fecha, c.hora, c.tipoReal().name.lowercase(), c.plato, c.kcal, c.proteinasG, c.carbohidratosG, c.grasasG))
        }
    }

    /** 0.2.10: peso y cintura por dia. */
    fun csvPeso(medidas: List<Medida>): String = buildString {
        appendLine(linea("fecha", "kg", "cinturaCm"))
        medidas.sortedBy { it.fecha }.forEach { m -> appendLine(linea(m.fecha, dec(m.kg), m.cinturaCm?.let { dec(it) })) }
    }

    /** Guarda el CSV en cache/compartir/ y abre el selector para compartirlo. */
    fun compartir(context: Context, nombre: String, texto: String) {
        val dir = File(context.cacheDir, "compartir").apply { mkdirs() }
        val f = File(dir, nombre)
        // BOM UTF-8 para que Excel muestre bien tildes y enes.
        f.writeBytes(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + texto.toByteArray())
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.compartir", f)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, nombre)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(envio, nombre).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
