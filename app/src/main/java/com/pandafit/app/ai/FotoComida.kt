// ============================================================================
//  Panda Fit - FotoComida.kt
//  0.2.5: ESTIMAR UNA COMIDA CON FOTO (solo version completa). La foto se
//  reduce a 1024 px (JPEG) y se manda UNA vez a la IA del usuario que vea
//  imagenes: la activa si es Gemini, OpenAI o Claude; si es DeepSeek (no ve
//  imagenes) se usa otra de esas que tenga clave guardada. La foto no se
//  guarda en ningun sitio.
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

    private val QUE_VEN = listOf(AiProvider.GEMINI, AiProvider.OPENAI, AiProvider.CLAUDE)

    /** La IA que se usara (null si no hay clave de ninguna que vea imagenes). */
    fun proveedor(app: PandaFitApplication): AiProvider? =
        (listOf(app.preferences.aiProvider) + QUE_VEN).distinct()
            .firstOrNull { it in QUE_VEN && !app.preferences.getApiKey(it).isNullOrBlank() }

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
                "Para estimar con foto hace falta una clave de Gemini, OpenAI o Claude (DeepSeek no ve imágenes). Añádela en los ajustes del asistente.",
                "Photo estimates need a Gemini, OpenAI or Claude key (DeepSeek can't see images). Add it in the assistant settings.",
                "Para estimar com foto é preciso uma chave do Gemini, OpenAI ou Claude (o DeepSeek não vê imagens). Adicione-a nos ajustes do assistente.",
                "Pour estimer avec une photo, il faut une clé Gemini, OpenAI ou Claude (DeepSeek ne voit pas les images). Ajoutez-la dans les réglages de l'assistant.",
                "Per stimare con una foto serve una chiave di Gemini, OpenAI o Claude (DeepSeek non vede le immagini). Aggiungila nelle impostazioni dell'assistente.",
                "Für Foto-Schätzungen brauchst du einen Gemini-, OpenAI- oder Claude-Schlüssel (DeepSeek sieht keine Bilder). Füge ihn in den Assistent-Einstellungen hinzu."
            )
        )
        val peticion = AiRequest(
            systemInstruction = Comidas.sistema(),
            turns = listOf(GeminiTurn(fromUser = true, text = Comidas.promptFoto(detalle))),
            temperature = 0.2f,
            maxOutputTokens = 4_000,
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
