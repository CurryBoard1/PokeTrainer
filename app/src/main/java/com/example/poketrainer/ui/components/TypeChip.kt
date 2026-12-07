package com.example.poketrainer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.poketrainer.ui.theme.PokeTrainerTheme

@Composable
fun TypeChip(type: String, modifier: Modifier = Modifier) {
    val known = PokemonType.fromApi(type)
    val background = known?.color ?: UnknownTypeColor
    // en los tipos claritos (electrico, hielo...) el blanco casi no se ve
    val textColor = if (background.luminance() > 0.5f) Color(0xFF1C1B1F) else Color.White

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = background,
        contentColor = textColor,
    ) {
        Text(
            text = if (known != null) stringResource(known.label) else type,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

// un chip por cada tipo, pasale pokemon.tipos que ya viene separado
@Composable
fun TypeChipRow(tipos: List<String>, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tipos.forEach { TypeChip(it) }
    }
}

@Preview(showBackground = true)
@Composable
private fun TypeChipPreview() {
    PokeTrainerTheme {
        TypeChipRow(listOf("grass", "poison", "electric", "inventado"), Modifier.padding(8.dp))
    }
}
