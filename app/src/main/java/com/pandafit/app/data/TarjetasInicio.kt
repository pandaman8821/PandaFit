// ============================================================================
//  Panda Fit - TarjetasInicio.kt
//  0.3.2: QUE TARJETAS SE VEN EN INICIO Y EN QUE ORDEN. El usuario las ordena
//  y oculta desde "Personalizar Inicio". La cabecera, el resumen y la pulsera
//  van siempre arriba. Se guarda en prefs "panda_inicio".
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import com.pandafit.app.ai.Idioma
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TarjetaInicio {
    CLIMA, RECUPERACION, PASOS, SUENO, AGUA, COMIDAS, ZONAS, PRESION, SPO2, PULSO_DIA,
    EJERCICIO, LOGROS, EXTRAS, RELOJ, COMPARTIR, ASISTENTE, HEALTH_CONNECT, CONSEJO;

    fun nombre(): String = when (this) {
        CLIMA -> Idioma.tr("Tiempo", "Weather", "Tempo", "Météo", "Meteo", "Wetter")
        RECUPERACION -> Idioma.tr("Recuperación", "Recovery", "Recuperação", "Récupération", "Recupero", "Erholung")
        PASOS -> Idioma.tr("Pasos", "Steps", "Passos", "Pas", "Passi", "Schritte")
        SUENO -> Idioma.tr("Sueño", "Sleep", "Sono", "Sommeil", "Sonno", "Schlaf")
        AGUA -> Idioma.tr("Hidratación", "Hydration", "Hidratação", "Hydratation", "Idratazione", "Trinken")
        COMIDAS -> Idioma.tr("Comidas", "Meals", "Refeições", "Repas", "Pasti", "Mahlzeiten")
        ZONAS -> Idioma.tr("Zonas de pulso", "Heart zones", "Zonas de frequência", "Zones cardiaques", "Zone cardiache", "Pulszonen")
        PRESION -> Idioma.tr("Presión arterial", "Blood pressure", "Pressão arterial", "Tension", "Pressione", "Blutdruck")
        SPO2 -> Idioma.tr("Oxígeno (SpO2)", "Oxygen (SpO2)", "Oxigênio (SpO2)", "Oxygène (SpO2)", "Ossigeno (SpO2)", "Sauerstoff (SpO2)")
        PULSO_DIA -> Idioma.tr("Pulso del día", "Heart rate today", "Frequência do dia", "Pouls du jour", "Battito del giorno", "Puls heute")
        EJERCICIO -> Idioma.tr("Ejercicio", "Exercise", "Exercício", "Exercice", "Esercizio", "Training")
        LOGROS -> Idioma.tr("Logros", "Achievements", "Conquistas", "Succès", "Traguardi", "Erfolge")
        EXTRAS -> Idioma.tr("Peso, CSV y copias", "Weight, CSV and backups", "Peso, CSV e cópias", "Poids, CSV et sauvegardes", "Peso, CSV e copie", "Gewicht, CSV, Backups")
        RELOJ -> Idioma.tr("Tu reloj", "Your watch", "Seu relógio", "Ta montre", "Il tuo orologio", "Deine Uhr")
        COMPARTIR -> Idioma.tr("Compartir resultados", "Share results", "Compartilhar resultados", "Partager", "Condividi risultati", "Ergebnisse teilen")
        ASISTENTE -> Idioma.tr("Asistente y sincronizar", "Assistant and sync", "Assistente e sincronizar", "Assistant et synchro", "Assistente e sincronizza", "Assistent und Sync")
        HEALTH_CONNECT -> "Health Connect"
        CONSEJO -> Idioma.tr("Consejos del día", "Today's tips", "Dicas do dia", "Conseils du jour", "Consigli del giorno", "Tipps des Tages")
    }
}

data class ConfigInicio(val orden: List<TarjetaInicio>, val ocultas: Set<TarjetaInicio>) {
    val visibles: List<TarjetaInicio> get() = orden.filter { it !in ocultas }
}

object TarjetasInicio {

    private const val PREFS = "panda_inicio"
    private const val K_ORDEN = "orden"
    private const val K_OCULTAS = "ocultas"

    val ORDEN_DEFECTO: List<TarjetaInicio> = TarjetaInicio.entries.toList()

    /** Orden guardado + las tarjetas nuevas al final; ignora nombres que ya no existen. Funcion pura. */
    fun leerOrden(texto: String?, libre: Boolean): List<TarjetaInicio> {
        val guardadas = texto.orEmpty().split(',').mapNotNull { n -> TarjetaInicio.entries.firstOrNull { it.name == n.trim() } }.distinct()
        val todas = guardadas + ORDEN_DEFECTO.filter { it !in guardadas }
        return if (libre) todas.filter { it != TarjetaInicio.COMIDAS } else todas
    }

    fun leerOcultas(texto: String?): Set<TarjetaInicio> =
        texto.orEmpty().split(',').mapNotNull { n -> TarjetaInicio.entries.firstOrNull { it.name == n.trim() } }.toSet()

    /** Mueve la tarjeta de [desde] una posicion arriba (-1) o abajo (+1). Funcion pura. */
    fun mover(lista: List<TarjetaInicio>, t: TarjetaInicio, delta: Int): List<TarjetaInicio> {
        val i = lista.indexOf(t)
        val j = i + delta
        if (i < 0 || j !in lista.indices) return lista
        return lista.toMutableList().also { it[i] = lista[j]; it[j] = t }
    }

    private val _config = MutableStateFlow<ConfigInicio?>(null)

    fun config(c: Context): StateFlow<ConfigInicio?> {
        if (_config.value == null) {
            val p = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            _config.value = ConfigInicio(
                leerOrden(p.getString(K_ORDEN, null), com.pandafit.app.servicios.ServiciosSabor.LIBRE),
                leerOcultas(p.getString(K_OCULTAS, null))
            )
        }
        return _config.asStateFlow()
    }

    fun guardar(c: Context, nueva: ConfigInicio) {
        _config.value = nueva
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(K_ORDEN, nueva.orden.joinToString(",") { it.name })
            .putString(K_OCULTAS, nueva.ocultas.joinToString(",") { it.name })
            .apply()
    }

    fun restablecer(c: Context) =
        guardar(c, ConfigInicio(leerOrden(null, com.pandafit.app.servicios.ServiciosSabor.LIBRE), emptySet()))
}
