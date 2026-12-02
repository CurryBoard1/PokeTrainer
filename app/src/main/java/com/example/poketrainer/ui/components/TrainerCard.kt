package com.example.poketrainer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.ui.theme.PokeTrainerTheme

private const val MAX_MINI_SPRITES = 4

@Composable
fun TrainerCard(
    trainer: TrainerDto,
    isMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val team = trainer.pokemon.orEmpty()
    val count = trainer.pokemonCount ?: team.size

    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(trainer.name, size = 44.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = trainer.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isMe) YouLabel(Modifier.padding(start = 8.dp))
                }
                Text(
                    text = stringResource(R.string.trainer_summary, trainer.region, count),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (count == 0) {
                    Text(
                        text = stringResource(R.string.trainer_no_pokemon),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (team.isNotEmpty()) {
                    MiniTeam(team, total = count)
                }
            }
        }
    }
}

@Composable
private fun MiniTeam(team: List<PokemonDto>, total: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        team.take(MAX_MINI_SPRITES).forEach {
            PokemonSprite(it.spriteUrl, contentDescription = it.nombre, size = 32.dp)
        }
        val rest = total - MAX_MINI_SPRITES
        if (rest > 0) {
            Text(
                text = stringResource(R.string.more_count, rest),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// circulo con las iniciales, tambien se usa en el detalle del entrenador.
// en Mi perfil va en primary, por eso se puede cambiar el color
@Composable
fun InitialsAvatar(
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondary,
    contentColor: Color = MaterialTheme.colorScheme.onSecondary,
) {
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = if (size >= 64.dp) MaterialTheme.typography.headlineSmall
                else MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
fun YouLabel(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text = stringResource(R.string.trainer_you),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TrainerCardPreview() {
    val team = (1..6).map {
        PokemonDto(id = it, userId = 1, nombre = "Poke $it", tipo = "normal", nivel = 5, spriteUrl = null)
    }
    PokeTrainerTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TrainerCard(
                trainer = TrainerDto(1, "Ash Ketchum", "ash@example.com", "Kanto", 6, team),
                isMe = true,
                onClick = {},
            )
            TrainerCard(
                trainer = TrainerDto(2, "Misty", "misty@example.com", "Kanto", 0, emptyList()),
                isMe = false,
                onClick = {},
            )
        }
    }
}
