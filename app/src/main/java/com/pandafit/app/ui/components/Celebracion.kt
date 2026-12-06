// ============================================================================
//  Panda Fit - Celebracion.kt
//  0.3.2: CELEBRACION AL LOGRAR UNA META (pasos, agua, ayuno...). Confeti de
//  colores que cae + el panda con el mensaje, unos 2,5 s, encima de todo.
//  Cada meta se celebra como mucho UNA vez al dia (o por ayuno).
// ============================================================================
package com.pandafit.app.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pandafit.app.R
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.LocalDate
import kotlin.math.sin
import kotlin.random.Random

object Celebraciones {
    private val _eventos = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val eventos: SharedFlow<String> = _eventos.asSharedFlow()

    /** Lanza la celebracion ya (sin control de repeticion). */
    fun lanzar(texto: String) {
        _eventos.tryEmit(texto)
    }

    /**
     * Celebra [clave] una sola vez por [marca] (por defecto, el dia de hoy).
     * Devuelve true si se lanzo.
     */
    fun unaVez(c: Context, clave: String, texto: String, marca: String = LocalDate.now().toString()): Boolean {
        val p = c.applicationContext.getSharedPreferences("panda_celebraciones", Context.MODE_PRIVATE)
        if (p.getString(clave, null) == marca) return false
        p.edit().putString(clave, marca).apply()
        lanzar(texto)
        return true
    }
}

private data class Papelito(val x: Float, val vel: Float, val giro: Float, val tam: Float, val color: Color, val fase: Float)

/** Capa que se pone encima de toda la app (en el NavHost). */
@Composable
fun CelebracionOverlay() {
    var texto by remember { mutableStateOf<String?>(null) }
    var ronda by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        Celebraciones.eventos.collect {
            texto = it
            ronda++
        }
    }
    val actual = texto ?: return
    val colores = listOf(
        MaterialTheme.colorScheme.primary, Color(0xFFFFB547), Color(0xFF5AC8FA),
        Color(0xFFFF6B8B), Color(0xFFB18CFF), Color.White
    )
    val papeles = remember(ronda) {
        List(70) {
            Papelito(
                x = Random.nextFloat(), vel = 0.55f + Random.nextFloat() * 0.6f, giro = Random.nextFloat() * 720f - 360f,
                tam = 6f + Random.nextFloat() * 8f, color = colores[it % colores.size], fase = Random.nextFloat() * 6.28f
            )
        }
    }
    val progreso = remember(ronda) { Animatable(0f) }
    var verTarjeta by remember(ronda) { mutableStateOf(false) }
    LaunchedEffect(ronda) {
        verTarjeta = true
        progreso.animateTo(1f, tween(2600, easing = LinearEasing))
        verTarjeta = false
        kotlinx.coroutines.delay(250)
        texto = null
    }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val p = progreso.value
            papeles.forEach { pa ->
                val y = -40f + (size.height + 80f) * (p * pa.vel * 1.4f).coerceAtMost(1.2f)
                val x = size.width * pa.x + sin(pa.fase + p * 9f) * 28f
                rotate(pa.giro * p, pivot = Offset(x, y)) {
                    drawRect(pa.color, topLeft = Offset(x, y), size = Size(pa.tam, pa.tam * 0.6f), alpha = (1.4f - p).coerceIn(0f, 1f))
                }
            }
        }
        AnimatedVisibility(
            visible = verTarjeta,
            enter = scaleIn(initialScale = 0.6f) + fadeIn(),
            exit = scaleOut(targetScale = 0.9f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                Modifier
                    .padding(32.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(painterResource(R.drawable.panda_cara), contentDescription = null, modifier = Modifier.size(84.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    actual, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center
                )
            }
        }
    }
}
