// ============================================================================
//  Panda Fit - PandaEstados.kt
//  0.3.2: ESTADOS VACIOS Y DE CARGA comunes a toda la app.
//   - EstadoVacio: el panda + un mensaje + un boton, en vez de ver ceros.
//   - Esqueleto: barras grises que "respiran" mientras algo carga.
// ============================================================================
package com.pandafit.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pandafit.app.R

/** Panda + titulo + texto + (opcional) boton. Para listas sin datos todavia. */
@Composable
fun EstadoVacio(
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    boton: String? = null,
    accent: Color = Color.Unspecified,
    onBoton: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.panda_cara),
            contentDescription = null,
            modifier = Modifier.size(64.dp).alpha(0.9f)
        )
        Text(
            titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center
        )
        Text(
            texto, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        if (boton != null) {
            Spacer(Modifier.height(4.dp))
            PandaGlassPill(text = boton, onClick = onBoton, selected = true, accent = accent)
        }
    }
}

/** Bloques grises que laten suavemente mientras algo carga. [anchos] = fraccion del ancho de cada linea. */
@Composable
fun Esqueleto(
    modifier: Modifier = Modifier,
    anchos: List<Float> = listOf(0.45f, 0.9f, 0.7f),
    alto: Dp = 14.dp
) {
    val t = rememberInfiniteTransition(label = "esqueleto")
    val a by t.animateFloat(
        initialValue = 0.35f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse), label = "esqueletoAlfa"
    )
    val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        anchos.forEachIndexed { i, f ->
            androidx.compose.foundation.layout.Box(
                Modifier
                    .fillMaxWidth(f)
                    .height(if (i == 0) alto + 8.dp else alto)
                    .alpha(a)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color)
            )
        }
    }
}
