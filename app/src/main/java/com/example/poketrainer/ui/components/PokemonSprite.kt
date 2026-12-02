package com.example.poketrainer.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.poketrainer.ui.theme.PokeTrainerTheme

@Composable
fun PokemonSprite(
    spriteUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    if (spriteUrl.isNullOrBlank()) {
        PokeballPlaceholder(modifier.size(size))
        return
    }
    SubcomposeAsyncImage(
        model = spriteUrl,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
        loading = { PokeballPlaceholder(Modifier.padding(size / 6)) },
        error = { PokeballPlaceholder(Modifier.padding(size / 6)) },
    )
}

@Preview(showBackground = true)
@Composable
private fun PokemonSpritePreview() {
    PokeTrainerTheme {
        PokemonSprite(spriteUrl = null, contentDescription = null)
    }
}
