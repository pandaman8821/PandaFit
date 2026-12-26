// ============================================================================
//  Panda Fit - CopiaSeguridad.kt
//  v26: COPIA DE SEGURIDAD en un archivo .json que el usuario guarda donde
//  quiera (Drive, Descargas, WhatsApp a si mismo...) y RESTAURACION en otro
//  movil. Incluye: metas y perfil, archivo de dias, entrenamientos, medallas,
//  el dia de hoy, el sueno guardado y (0.3.8) ayunos, recuerdos del asistente
//  y orden del Inicio.
//  NO incluye: la conversacion del chat, claves de IA (van cifradas con una llave que solo existe en este
//  telefono), la direccion de la pulsera ni identificadores.
//
//  0.3.4: el archivo de dias vive en la base de datos (Room). La copia lo
//  sigue guardando en "panda_archivo" -> "dias" (MISMO formato que antes, asi
//  las copias viejas y nuevas valen en cualquier version). Al restaurar se
//  escribe ese texto y se desmarca "migrado_room": al reiniciar, la app lo
//  vuelve a pasar a la base de datos (lo restaurado gana dia a dia).
//  0.3.5: lo mismo para comidas ("panda_comidas" -> "lista"), peso
//  ("panda_peso" -> "entradas") y entrenos ("panda_entrenos" -> "sesiones").
// ============================================================================
package com.pandafit.app.data

import android.content.Context
import android.net.Uri
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put

object CopiaSeguridad {

    /** Archivos de preferencias que forman parte de la copia. */
    private val ARCHIVOS = listOf(
        SharedPreferencesHelper.PREFS_NAME, "panda_archivo", "panda_entrenos", "panda_logros",
        "panda_dia", "panda_sueno", "panda_avisos", "panda_peso",
        // 0.2.5: comidas, retos con amigos y ajuste del mapa sin conexion.
        "panda_comidas", "panda_retos", "panda_mapa",
        // 0.3.8: ayunos, lo que el asistente recuerda de ti y el orden del Inicio.
        "panda_ayuno", "panda_memoria", "panda_inicio"
    )

    /** 0.3.8: que archivos entran en la copia (para las pruebas). */
    internal fun incluye(archivo: String): Boolean = archivo in ARCHIVOS

    /** 0.3.8: la conversacion del chat no sale en la copia (solo los recuerdos). */
    internal fun privada(archivo: String, clave: String): Boolean = archivo == "panda_memoria" && clave == "chat"

    /** Claves que NUNCA salen en la copia (secretas o ligadas a este movil). */
    fun excluida(clave: String): Boolean =
        clave.startsWith("clave_api_") || clave == "gemini_api_key_cifrada" ||
            clave.startsWith("ultima_banda_ble") || clave == "id_usuario_anonimo"

    private const val K_MIGRADO = com.pandafit.app.data.db.MigracionPrefs.K_MIGRADO

    /** Archivos cuya lista vive en la base de datos -> clave del texto en la copia. */
    private val EN_BASE_DE_DATOS = mapOf(
        "panda_archivo" to "dias",
        "panda_comidas" to Comidas.K,
        "panda_peso" to Peso.K,
        "panda_entrenos" to WorkoutHistory.K
    )

    fun crear(context: Context): String {
        // Las listas salen de la base de datos (el texto de las preferencias es un respaldo viejo).
        val app = context.applicationContext as com.pandafit.app.PandaFitApplication
        val listas = mapOf(
            "panda_archivo" to app.archivo.exportar(),
            "panda_comidas" to app.comidas.exportar(),
            "panda_peso" to app.peso.exportar(),
            "panda_entrenos" to app.workoutHistory.exportar()
        )
        val raiz = buildJsonObject {
            put("app", "PandaFit")
            put("formato", 1)
            put("creada", System.currentTimeMillis())
            put("archivos", buildJsonObject {
                ARCHIVOS.forEach { nombre ->
                    val prefs = context.getSharedPreferences(nombre, Context.MODE_PRIVATE)
                    put(nombre, buildJsonObject {
                        val claveLista = EN_BASE_DE_DATOS[nombre]
                        if (claveLista != null) put(claveLista, valor(listas.getValue(nombre))!!)
                        prefs.all.forEach { (k, v) ->
                            if (excluida(k) || privada(nombre, k) || v == null || k == claveLista || k == K_MIGRADO) return@forEach
                            put(k, valor(v) ?: return@forEach)
                        }
                    })
                }
            })
        }
        return raiz.toString()
    }

    private fun valor(v: Any): JsonObject? = when (v) {
        is String -> buildJsonObject { put("t", "s"); put("v", v) }
        is Int -> buildJsonObject { put("t", "i"); put("v", v) }
        is Long -> buildJsonObject { put("t", "l"); put("v", v) }
        is Float -> buildJsonObject { put("t", "f"); put("v", v) }
        is Boolean -> buildJsonObject { put("t", "b"); put("v", v) }
        is Set<*> -> buildJsonObject {
            put("t", "set")
            put("v", JsonArray(v.filterIsInstance<String>().map { JsonPrimitive(it) }))
        }
        else -> null
    }

    /** Escribe la copia en el archivo elegido por el usuario. */
    fun guardarEn(context: Context, uri: Uri) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(crear(context).toByteArray()) }
            ?: error(com.pandafit.app.ai.Idioma.tr("No se pudo abrir el archivo", "Couldn't open the file", "Não foi possível abrir o arquivo", "Impossible d'ouvrir le fichier", "Impossibile aprire il file", "Datei konnte nicht geöffnet werden"))
    }

    /**
     * Restaura una copia. Devuelve el numero de datos restaurados.
     * Lanza una excepcion con mensaje claro si el archivo no es una copia valida.
     */
    fun restaurarDe(context: Context, uri: Uri): Int {
        val texto = context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
            ?: error(com.pandafit.app.ai.Idioma.tr("No se pudo leer el archivo", "Couldn't read the file", "Não foi possível ler o arquivo", "Impossible de lire le fichier", "Impossibile leggere il file", "Datei konnte nicht gelesen werden"))
        return restaurar(context, texto)
    }

    fun restaurar(context: Context, texto: String): Int {
        val raiz = runCatching { Json.parseToJsonElement(texto).jsonObject }.getOrNull()
        require(raiz != null && raiz["app"]?.jsonPrimitive?.content == "PandaFit") { com.pandafit.app.ai.Idioma.tr("Ese archivo no es una copia de Panda Fit.", "That file isn't a Panda Fit backup.", "Esse arquivo não é um backup do Panda Fit.", "Ce fichier n'est pas une sauvegarde Panda Fit.", "Questo file non è un backup di Panda Fit.", "Diese Datei ist keine Panda-Fit-Sicherung.") }
        val archivos = raiz["archivos"]?.jsonObject ?: error(com.pandafit.app.ai.Idioma.tr("La copia está vacía.", "The backup is empty.", "O backup está vazio.", "La sauvegarde est vide.", "Il backup è vuoto.", "Die Sicherung ist leer."))
        var total = 0
        archivos.forEach { (nombre, contenido) ->
            if (nombre !in ARCHIVOS) return@forEach
            val editor = context.getSharedPreferences(nombre, Context.MODE_PRIVATE).edit()
            contenido.jsonObject.forEach { (k, e) ->
                if (excluida(k) || privada(nombre, k) || k == K_MIGRADO) return@forEach
                val o = e.jsonObject
                val v = o["v"] ?: return@forEach
                // Un ayuno a medias de una copia vieja no se reanuda (contaria dias enteros).
                if (nombre == Ayuno.PREFS && k == Ayuno.K_INICIO &&
                    !Ayuno.reanudable(v.jsonPrimitive.long, System.currentTimeMillis())) return@forEach
                when (o["t"]?.jsonPrimitive?.content) {
                    "s" -> editor.putString(k, v.jsonPrimitive.content)
                    "i" -> editor.putInt(k, v.jsonPrimitive.int)
                    "l" -> editor.putLong(k, v.jsonPrimitive.long)
                    "f" -> editor.putFloat(k, v.jsonPrimitive.float)
                    "b" -> editor.putBoolean(k, v.jsonPrimitive.boolean)
                    "set" -> editor.putStringSet(k, v.jsonArray.map { it.jsonPrimitive.content }.toSet())
                    else -> return@forEach
                }
                total++
            }
            // Listas restauradas: que se pasen a la base de datos al reiniciar.
            if (nombre in EN_BASE_DE_DATOS) editor.putBoolean(K_MIGRADO, false)
            editor.commit()
        }
        return total
    }
}
