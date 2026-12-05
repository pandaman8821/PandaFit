// ============================================================================
//  Panda Fit - RegistroErrores.kt
//  0.2.8: REGISTRO DE ERRORES LOCAL. Guarda en el telefono (files/errores.txt)
//  los cierres inesperados y algunos fallos capturados, con la version de la
//  app y de Android. NUNCA se envia solo: el usuario lo copia desde Extras y
//  lo pega donde quiera. Se queda con los ultimos ~40 KB.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object RegistroErrores {

    private const val ARCHIVO = "errores.txt"
    const val MAX_BYTES = 40_000

    private fun archivo(c: Context) = File(c.applicationContext.filesDir, ARCHIVO)

    /** Engancha el registro a los cierres inesperados (y deja seguir al gestor de Android). */
    fun instalar(context: Context) {
        val app = context.applicationContext
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { hilo, e ->
            runCatching { anotar(app, "CIERRE (hilo ${hilo.name})", e) }
            anterior?.uncaughtException(hilo, e)
        }
    }

    /** Apunta un fallo. [donde] = que se estaba haciendo. */
    fun anotar(context: Context, donde: String, e: Throwable? = null, detalle: String? = null) {
        runCatching {
            val f = archivo(context)
            val previo = if (f.exists()) f.readText() else ""
            val nuevo = previo + entrada(donde, e, detalle, version(context), dispositivo())
            f.writeText(recortar(nuevo))
        }
    }

    fun leer(context: Context): String = runCatching { archivo(context).takeIf { it.exists() }?.readText() }.getOrNull().orEmpty()

    fun borrar(context: Context) {
        runCatching { archivo(context).delete() }
    }

    /** Numero de entradas guardadas. */
    fun cuantos(texto: String): Int = texto.lines().count { it.startsWith("=== ") }

    /** Texto de una entrada (funcion pura, se prueba sin telefono). */
    fun entrada(
        donde: String, e: Throwable?, detalle: String?, version: String,
        dispositivo: String = "", cuando: LocalDateTime = LocalDateTime.now()
    ): String =
        buildString {
            appendLine("=== " + cuando.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " · " + donde)
            appendLine(("App $version · " + dispositivo).trim().removeSuffix("·").trim())
            detalle?.let { appendLine(it.take(2_000)) }
            e?.let {
                val sw = StringWriter()
                it.printStackTrace(PrintWriter(sw))
                // Solo las primeras lineas de la pila: suficiente para ver donde fallo.
                appendLine(sw.toString().lines().take(40).joinToString("\n"))
            }
            appendLine()
        }

    /** Deja solo el final si se pasa de [MAX_BYTES], empezando en una entrada completa. */
    fun recortar(texto: String, max: Int = MAX_BYTES): String {
        if (texto.length <= max) return texto
        val cola = texto.takeLast(max)
        val i = cola.indexOf("=== ")
        return if (i >= 0) cola.substring(i) else cola
    }

    private fun dispositivo(): String = runCatching {
        "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}"
    }.getOrDefault("")

    private fun version(c: Context): String = runCatching {
        c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "?"
    }.getOrDefault("?")
}
