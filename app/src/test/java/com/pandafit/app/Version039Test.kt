// ============================================================================
//  Panda Fit - Version039Test.kt
//  0.3.9: chat mas rapido (sin razonar antes de contestar).
// ============================================================================
package com.pandafit.app

import com.pandafit.app.ai.AiHttp
import com.pandafit.app.ai.AiJson
import com.pandafit.app.ai.AiProvider
import com.pandafit.app.ai.AiRequest
import com.pandafit.app.ai.AiUiState
import com.pandafit.app.ai.GeminiTurn
import com.pandafit.app.data.model.ChatMessage
import com.pandafit.app.data.model.ChatRole
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

class Version039Test {

    private val charla = AiRequest("sys", listOf(GeminiTurn(true, "hola")), rapido = true, inmediata = true)

    @Test
    fun `deepseek no razona en la charla rapida`() {
        val json = AiJson.openAiPayload(charla, "deepseek-flash", stream = true)
        assertTrue(json.contains("\"thinking\":{\"type\":\"disabled\"}"))
        assertFalse(json.contains("reasoning_effort"))
        // Comidas y menus (rapido, no inmediata) siguen pensando un poco; el detallado, normal.
        val comida = AiJson.openAiPayload(charla.copy(inmediata = false), "deepseek-flash", stream = false)
        assertTrue(comida.contains("\"reasoning_effort\":\"low\"") && !comida.contains("thinking"))
        val detallado = AiJson.openAiPayload(charla.copy(rapido = false, inmediata = false), "deepseek-flash", true)
        assertFalse(detallado.contains("thinking") || detallado.contains("reasoning_effort"))
        // OpenAI no conoce "thinking".
        assertFalse(AiJson.openAiPayload(charla, "gpt-6.2-sol", true).contains("thinking"))
    }

    @Test
    fun `gemini minimal solo donde se admite`() {
        listOf("gemini-helium", "gemini-3.6-flash", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")
            .forEach { assertEquals(it, "minimal", AiJson.nivelPensarGemini(it, true, true)) }
        listOf("gemini-3.8-flash", "gemini-4-neon", "gemini-4-hydrogen", "gemini-4-carbon", "gemini-3.1-pro-preview")
            .forEach { assertEquals(it, "low", AiJson.nivelPensarGemini(it, true, true)) }
    }

    @Test
    fun `claude guarda las instrucciones en la charla`() {
        assertTrue(AiJson.claudePayload(charla, "claude-sonnet-5-6", true).contains("\"cache_control\":{\"type\":\"ephemeral\"}"))
        assertFalse(AiJson.claudePayload(charla.copy(inmediata = false), "claude-sonnet-5-6", true).contains("cache_control"))
    }

    @Test
    fun `cada proveedor tiene su servidor`() {
        AiProvider.entries.forEach { assertTrue(it.servidor.startsWith("https://") && it.servidor.endsWith("/")) }
    }

    @Test
    fun `pensando desaparece cuando empieza la respuesta`() {
        val mio = ChatMessage(id = "1", role = ChatRole.USER, text = "hola")
        val suyo = ChatMessage(id = "2", role = ChatRole.ASSISTANT, text = "", isStreaming = true)
        assertTrue(AiUiState(messages = listOf(mio), isThinking = true).mostrarPensando)
        assertFalse(AiUiState(messages = listOf(mio, suyo), isThinking = true).mostrarPensando)
        assertFalse(AiUiState(messages = listOf(mio)).mostrarPensando)
    }

    /** Dos mensajes seguidos van por la MISMA conexion y no se pierde ningun trozo. */
    @Test
    fun `la conexion se reutiliza y llegan todos los trozos`() {
        val servidor = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
        val conexiones = java.util.concurrent.atomic.AtomicInteger()
        val cuerpo = (1..500).joinToString("") { "data: {\"choices\":[{\"delta\":{\"content\":\"$it \"}}]}\n\n" } + "data: [DONE]\n\n"
        thread(isDaemon = true) {
            runCatching {
                while (true) {
                    val s = servidor.accept()
                    conexiones.incrementAndGet()
                    thread(isDaemon = true) {
                        runCatching {
                            val entrada = s.getInputStream().buffered()
                            while (true) {
                                var largo = 0
                                var hay = false
                                while (true) {
                                    val linea = StringBuilder()
                                    var c = entrada.read()
                                    if (c < 0) return@runCatching
                                    while (c != '\n'.code) { linea.append(c.toChar()); c = entrada.read() }
                                    val texto = linea.toString().trim()
                                    if (texto.isEmpty()) { if (hay) break else continue }
                                    hay = true
                                    if (texto.startsWith("Content-Length:", true)) largo = texto.substringAfter(":").trim().toInt()
                                }
                                repeat(largo) { entrada.read() }
                                val salida = s.getOutputStream()
                                salida.write(("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream\r\nContent-Length: ${cuerpo.length}\r\n\r\n" + cuerpo).toByteArray())
                                salida.flush()
                            }
                        }
                    }
                }
            }
        }
        val url = "http://127.0.0.1:${servidor.localPort}/chat"
        val esperado = (1..500).joinToString("") { "$it " }
        repeat(2) {
            val trozos = runBlocking { AiHttp.streamSse(url, emptyMap(), "{}", AiJson::extractOpenAiDelta).toList() }
            assertEquals(esperado, trozos.joinToString(""))
        }
        servidor.close()
        assertEquals(1, conexiones.get())
    }
}
