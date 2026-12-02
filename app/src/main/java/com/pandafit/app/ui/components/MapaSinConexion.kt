// ============================================================================
//  Panda Fit - MapaSinConexion.kt
//  0.2.5: MAPA SIN CONEXION. Las baldosas de OpenStreetMap que ya has visto se
//  guardan en el telefono (cache de osmdroid) y valen 30 dias sin volver a
//  pedirlas: sin internet, el mapa de tus zonas y rutas se sigue viendo.
//  La politica de OpenStreetMap PROHIBE descargar zonas por adelantado
//  ("prefetch"), asi que solo se guarda lo que ya has mirado.
//  Opcion "solo mapas guardados": el mapa no descarga nada (no gasta datos).
// ============================================================================
package com.pandafit.app.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.modules.SqlTileWriter

object MapaSinConexion {

    private const val PREFS = "panda_mapa"
    private const val K_SOLO = "solo_guardados"
    const val DIAS_VALIDEZ = 30L

    fun soloGuardados(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_SOLO, false)

    fun setSoloGuardados(ctx: Context, valor: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_SOLO, valor).apply()
    }

    /** Prepara osmdroid: identificacion de la app (politica de OSM) y cache de 30 dias. */
    fun configurar(ctx: Context) {
        Configuration.getInstance().apply {
            load(ctx, ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
            // Politica de OpenStreetMap: identificar la app (sin datos personales).
            userAgentValue = "PandaFit/" + ctx.packageName
            expirationOverrideDuration = DIAS_VALIDEZ * 24 * 60 * 60 * 1000
        }
    }

    fun hayInternet(ctx: Context): Boolean = runCatching {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(true)

    /** Espacio que ocupan los mapas guardados (bytes). */
    fun bytesGuardados(ctx: Context): Long = runCatching {
        configurar(ctx)
        Configuration.getInstance().osmdroidTileCache.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)

    /** Borra los mapas guardados. */
    fun borrar(ctx: Context): Boolean = runCatching {
        configurar(ctx)
        SqlTileWriter().purgeCache()
    }.getOrDefault(false)
}
