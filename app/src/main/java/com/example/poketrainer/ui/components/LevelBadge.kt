package com.example.poketrainer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.poketrainer.R
import com.example.poketrainer.ui.theme.PokeTrainerTheme

@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier) {
    LevelBadge(text = stringResource(R.string.level_badge, level), modifier = modifier)
}

// en editar se usa con texto libre, ej. "5 → 16"
@Composable
fun LevelBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LevelBadgePreview() {
    PokeTrainerTheme {
        Column(Modifier.padding(8.dp)) {
            LevelBadge(5)
            LevelBadge("5 → 16", Modifier.padding(top = 8.dp))
        }
    }
}
