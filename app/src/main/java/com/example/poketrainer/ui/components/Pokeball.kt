package com.example.poketrainer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.poketrainer.ui.theme.PokeTrainerTheme

// pokebola dibujada para el splash, el encabezado del login y EmptyView.
// en el splash va asi: Pokeball(Modifier.padding(24.dp)) dentro del Surface blanco
@Composable
fun Pokeball(
    modifier: Modifier = Modifier,
    topColor: Color = MaterialTheme.colorScheme.primary,
    bottomColor: Color = Color.White,
    lineColor: Color = Color(0xFF222222),
) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        val line = r * 0.12f
        val topLeft = Offset(center.x - r, center.y - r)
        val box = Size(r * 2, r * 2)

        drawArc(topColor, 180f, 180f, useCenter = true, topLeft = topLeft, size = box)
        drawArc(bottomColor, 0f, 180f, useCenter = true, topLeft = topLeft, size = box)
        drawRect(
            lineColor,
            topLeft = Offset(center.x - r, center.y - line / 2),
            size = Size(r * 2, line),
        )
        drawCircle(lineColor, radius = r - line / 2, style = Stroke(line))
        drawCircle(lineColor, radius = r * 0.32f)
        drawCircle(bottomColor, radius = r * 0.2f)
    }
}

// cuando un pokemon no tiene sprite: pokebola gris con el borde punteado
@Composable
fun PokeballPlaceholder(modifier: Modifier = Modifier) {
    val gray = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val r = size.minDimension / 2
        val line = r * 0.08f
        drawCircle(
            gray,
            radius = r - line,
            style = Stroke(
                width = line,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.25f, r * 0.15f)),
            ),
        )
        drawLine(gray, Offset(center.x - r + line, center.y), Offset(center.x + r - line, center.y), line)
        drawCircle(gray, radius = r * 0.28f, style = Stroke(line))
    }
}

@Preview(showBackground = true)
@Composable
private fun PokeballPreview() {
    PokeTrainerTheme {
        Row(Modifier.padding(8.dp)) {
            Pokeball(Modifier.size(72.dp))
            PokeballPlaceholder(Modifier.padding(start = 16.dp).size(72.dp))
        }
    }
}
