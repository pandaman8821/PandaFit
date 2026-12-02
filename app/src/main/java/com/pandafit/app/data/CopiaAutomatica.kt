// ============================================================================
//  Panda Fit - CopiaAutomatica.kt
//  0.2.4: COPIA AUTOMATICA SEMANAL. Al abrir la app, si nunca se hizo copia o
//  han pasado 7 dias o mas desde la ultima, se guarda una copia (la misma que
//  CopiaSeguridad: sin claves de IA ni identificadores) en la carpeta privada
//  de la app (Android/data/com.pandafit.app/files/copias/). Se guardan las 4
//  ultimas; las mas antiguas se borran solas.
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CopiaAutomatica {

    private const val PREFS = "panda_copia_auto"
    private const val K_ULTIMA = "ultima"
    private const val PREFIJO = "PandaFit-copia-"
    const val MAX_COPIAS = 4
    const val SEMANA_MS = 7L * 24 * 60 * 60 * 1000

    /** true si nunca se hizo copia (ultima == 0) o han pasado 7 dias o mas. Funcion pura. */
    fun toca(ultima: Long, ahora: Long): Boolean = ultima == 0L || ahora - ultima >= SEMANA_MS

    /** Se llama al arrancar la app: hace la copia solo si toca. */
    fun siToca(context: Context) {
        if (toca(ultima(context), System.currentTimeMillis())) hacerAhora(context)
    }

    /** Momento (ms) de la ultima copia automatica o manual. 0 si nunca. */
    fun ultima(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(K_ULTIMA, 0L)

    private fun carpeta(context: Context): File =
        (context.getExternalFilesDir("copias") ?: File(context.filesDir, "copias")).apply { mkdirs() }

    /** Hace la copia ya (sustituye la del mismo dia) y deja solo las 4 ultimas. */
    @Synchronized
    fun hacerAhora(context: Context): File {
        val ahora = System.currentTimeMillis()
        val nombre = PREFIJO + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ahora)) + ".json"
        val archivo = File(carpeta(context), nombre)
        archivo.writeText(CopiaSeguridad.crear(context))
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(K_ULTIMA, ahora).apply()
        listar(context).drop(MAX_COPIAS).forEach { runCatching { it.delete() } }
        return archivo
    }

    /** Copias guardadas, la mas reciente primero. */
    fun listar(context: Context): List<File> =
        carpeta(context).listFiles()
            ?.filter { it.isFile && it.name.startsWith(PREFIJO) && it.name.endsWith(".json") }
            ?.sortedByDescending { it.name }
            .orEmpty()
}
