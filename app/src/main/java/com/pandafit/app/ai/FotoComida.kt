// ============================================================================
//  Panda Fit - FotoComida.kt
//  0.2.5: ESTIMAR UNA COMIDA CON FOTO (solo version completa). La foto se
//  reduce a 1024 px (JPEG) y se manda UNA vez a la IA del usuario que vea
//  imagenes: la activa o, si no tiene clave, otra que la tenga. La foto no se
//  guarda en ningun sitio.
//  0.3.8: DeepSeek tambien vale (solo su modelo Flash ve imagenes; V4 Pro no).
//  0.3.6: tambien estima lo que el usuario ESCRIBE que comio ("2 panes, un
//  vaso de jugo"). Para eso vale cualquier IA con clave (DeepSeek incluida).
// ============================================================================
package com.pandafit.app.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.data.Comidas
import com.pandafit.app.data.EstimacionComida
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object FotoComida {

    private val QUE_VEN = listOf(AiProvider.GEMINI, AiProvider.OPENAI, AiProvider.CLAUDE, AiProvider.DEEPSEEK)

    /** 0.3.8: la activa si tiene clave; si no, la primera que la tenga. Funcion pura. */
    internal fun elegir(activa: AiProvider, tieneClave: (AiProvider) -> Boolean): AiProvider? =
        (listOf(activa) + QUE_VEN).distinct().firstOrNull(tieneClave)

    /** 0.3.8: modelo para la foto (null = el elegido). En DeepSeek solo Flash ve imagenes. */
    internal fun modeloParaFoto(p: AiProvider): String? = if (p == AiProvider.DEEPSEEK) "deepseek-flash" else null

    /** La IA que se usara (null si no hay clave de ninguna que vea imagenes). */
    fun proveedor(app: PandaFitApplication): AiProvider? =
        elegir(app.preferences.aiProvider) { !app.preferences.getApiKey(it).isNullOrBlank() }

    /** 0.3.6: IA para estimar texto: la activa o, si no tiene clave, cualquiera que la tenga. */
    fun proveedorTexto(app: PandaFitApplication): AiProvider? =
        (listOf(app.preferences.aiProvider) + AiProvider.entries).distinct()
            .firstOrNull { !app.preferences.getApiKey(it).isNullOrBlank() }

    /** 0.3.6: estima kcal y macros de lo que el usuario escribio. Lanza una excepcion con mensaje claro si falla. */
    suspend fun estimarTexto(app: PandaFitApplication, descripcion: String): EstimacionComida {
        val p = proveedorTexto(app) ?: throw IllegalStateException(
            Idioma.tr(
                "Para calcular con IA hace falta una clave de IA. Añádela en los ajustes del asistente.",
                "Calculating with AI needs an AI key. Add it in the assistant settings.",
                "Para calcular com IA é preciso uma chave de IA. Adicione-a nos ajustes do assistente.",
                "Pour calculer avec l'IA, il faut une clé d'IA. Ajoute-la dans les réglages de l'assistant.",
                "Per calcolare con l'IA serve una chiave IA. Aggiungila nelle impostazioni dell'assistente.",
                "Zum Berechnen mit KI brauchst du einen KI-Schlüssel. Füge ihn in den Assistent-Einstellungen hinzu."
            )
        )
        val peticion = AiRequest(
            systemInstruction = Comidas.sistemaTexto(),
            turns = listOf(GeminiTurn(fromUser = true, text = Comidas.promptTexto(descripcion))),
            temperature = 0.2f,
            maxOutputTokens = 4_000,
            rapido = true
        )
        val texto = app.aiClients.clientFor(p).chat(peticion)
        return Comidas.interpretar(texto) ?: throw IllegalStateException(
            Idioma.tr(
                "La IA no entendió qué comiste. Escríbelo con cantidades, por ejemplo: 2 panes y un vaso de jugo.",
                "The AI didn't understand what you ate. Write it with amounts, e.g.: 2 slices of bread and a glass of juice.",
                "A IA não entendeu o que você comeu. Escreva com quantidades, por exemplo: 2 pães e um copo de suco.",
                "L'IA n'a pas compris ce que tu as mangé. Écris-le avec les quantités, par ex. : 2 pains et un verre de jus.",
                "L'IA non ha capito cosa hai mangiato. Scrivilo con le quantità, ad es.: 2 panini e un bicchiere di succo.",
                "Die KI hat nicht verstanden, was du gegessen hast. Schreib es mit Mengen, z. B.: 2 Brötchen und ein Glas Saft."
            )
        )
    }

    private fun errorFoto(): String = Idioma.tr(
        "No se pudo leer la foto.", "Couldn't read the photo.", "Não foi possível ler a foto.",
        "Impossible de lire la photo.", "Impossibile leggere la foto.", "Foto konnte nicht gelesen werden."
    )

    /** Lee la foto, la reduce a [lado] px como mucho y la devuelve en JPEG. */
    fun prepararFoto(context: Context, uri: Uri, lado: Int = 1024): ByteArray {
        val cr = context.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        val mayor = maxOf(limites.outWidth, limites.outHeight)
        require(mayor > 0) { errorFoto() }
        var muestra = 1
        while (mayor / (muestra * 2) >= lado) muestra *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        val bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: throw IllegalArgumentException(errorFoto())
        val escala = lado.toFloat() / maxOf(bmp.width, bmp.height)
        val final = if (escala < 1f) {
            Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * escala).roundToInt().coerceAtLeast(1),
                (bmp.height * escala).roundToInt().coerceAtLeast(1),
                true
            )
        } else bmp
        return ByteArrayOutputStream().use { out ->
            final.compress(Bitmap.CompressFormat.JPEG, 80, out)
            out.toByteArray()
        }
    }

    /** Manda la foto a la IA y devuelve la estimacion. Si falla, lanza una excepcion con un mensaje claro. */
    suspend fun estimar(app: PandaFitApplication, jpeg: ByteArray, detalle: String): EstimacionComida {
        val p = proveedor(app) ?: throw IllegalStateException(
            Idioma.tr(
                "Para estimar con foto hace falta una clave de Gemini, OpenAI, Claude o DeepSeek. Añádela en los ajustes del asistente.",
                "Photo estimates need a Gemini, OpenAI, Claude or DeepSeek key. Add it in the assistant settings.",
                "Para estimar com foto é preciso uma chave do Gemini, OpenAI, Claude ou DeepSeek. Adicione-a nos ajustes do assistente.",
                "Pour estimer avec une photo, il faut une clé Gemini, OpenAI, Claude ou DeepSeek. Ajoutez-la dans les réglages de l'assistant.",
                "Per stimare con una foto serve una chiave di Gemini, OpenAI, Claude o DeepSeek. Aggiungila nelle impostazioni dell'assistente.",
                "Für Foto-Schätzungen brauchst du einen Gemini-, OpenAI-, Claude- oder DeepSeek-Schlüssel. Füge ihn in den Assistent-Einstellungen hinzu."
            )
        )
        val peticion = AiRequest(
            systemInstruction = Comidas.sistema(),
            turns = listOf(GeminiTurn(fromUser = true, text = Comidas.promptFoto(detalle))),
            temperature = 0.2f,
            maxOutputTokens = 4_000,
            model = modeloParaFoto(p),
            rapido = true,
            imagen = ImagenIA("image/jpeg", Base64.encodeToString(jpeg, Base64.NO_WRAP))
        )
        val texto = app.aiClients.clientFor(p).chat(peticion)
        return Comidas.interpretar(texto) ?: throw IllegalStateException(
            Idioma.tr(
                "La IA no vio comida en la foto. Prueba con otra o apúntala a mano.",
                "The AI didn't see food in the photo. Try another one or log it by hand.",
                "A IA não viu comida na foto. Tente outra ou anote à mão.",
                "L'IA n'a pas vu de nourriture sur la photo. Essaie une autre photo ou note-la à la main.",
                "L'IA non ha visto cibo nella foto. Provane un'altra o annotala a mano.",
                "Die KI hat auf dem Foto kein Essen erkannt. Versuch ein anderes oder trag es von Hand ein."
            )
        )
    }
}
