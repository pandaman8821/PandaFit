// ============================================================================
//  Panda Fit - Version038Test.kt
//  0.3.8: copia mas completa, voces que siguen vivas y fotos con DeepSeek.
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.AiJson
import com.pandafit.app.ai.AiProvider
import com.pandafit.app.ai.AiRequest
import com.pandafit.app.ai.FotoComida
import com.pandafit.app.ai.GeminiTurn
import com.pandafit.app.ai.ImagenIA
import com.pandafit.app.ai.VozPanda
import com.pandafit.app.data.Ayuno
import com.pandafit.app.data.CopiaSeguridad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Version038Test {

    @Test
    fun `la copia lleva ayunos, recuerdos e inicio pero no el chat`() {
        listOf("panda_ayuno", "panda_memoria", "panda_inicio", "panda_comidas").forEach { assertTrue(it, CopiaSeguridad.incluye(it)) }
        assertFalse(CopiaSeguridad.incluye("panda_bloqueo"))
        assertTrue(CopiaSeguridad.privada("panda_memoria", "chat"))
        assertFalse(CopiaSeguridad.privada("panda_memoria", "recuerdos"))
    }

    @Test
    fun `solo se reanuda un ayuno reciente`() {
        val h = 3_600_000L
        val ahora = 1_800_000_000_000L
        assertTrue(Ayuno.reanudable(ahora - 5 * h, ahora))
        assertFalse(Ayuno.reanudable(ahora - 24 * h, ahora))
        assertFalse(Ayuno.reanudable(0L, ahora))
        assertFalse(Ayuno.reanudable(ahora + h, ahora))
    }

    @Test
    fun `ninguna voz que se apaga`() {
        assertEquals(listOf("gemini-3.8-flash-tts", "gemini-3.8-flash-lite-tts"), VozPanda.MODELOS_GEMINI_TTS)
    }

    @Test
    fun `foto con deepseek`() {
        assertEquals(AiProvider.DEEPSEEK, FotoComida.elegir(AiProvider.DEEPSEEK) { true })
        assertEquals(AiProvider.DEEPSEEK, FotoComida.elegir(AiProvider.GEMINI) { it == AiProvider.DEEPSEEK })
        assertEquals(AiProvider.GEMINI, FotoComida.elegir(AiProvider.DEEPSEEK) { it == AiProvider.GEMINI })
        assertNull(FotoComida.elegir(AiProvider.DEEPSEEK) { false })
        assertEquals("deepseek-flash", FotoComida.modeloParaFoto(AiProvider.DEEPSEEK))
        assertNull(FotoComida.modeloParaFoto(AiProvider.GEMINI))
        val json = AiJson.openAiPayload(
            AiRequest("s", listOf(GeminiTurn(true, "plato")), rapido = true, imagen = ImagenIA("image/jpeg", "QUJD")),
            "deepseek-flash", stream = false
        )
        assertTrue(json.contains("\"type\":\"image_url\"") && json.contains("data:image/jpeg;base64,QUJD"))
    }
}
