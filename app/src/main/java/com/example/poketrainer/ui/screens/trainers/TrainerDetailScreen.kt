package com.example.poketrainer.ui.screens.trainers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.components.ErrorView
import com.example.poketrainer.ui.components.InitialsAvatar
import com.example.poketrainer.ui.components.LevelBadge
import com.example.poketrainer.ui.components.LoadingView
import com.example.poketrainer.ui.components.PokemonSprite
import com.example.poketrainer.ui.formatMonthYear
import com.example.poketrainer.ui.theme.PokeTrainerTheme

@Composable
fun TrainerDetailScreen(
    id: Int,
    onBack: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
    viewModel: TrainerDetailViewModel = viewModel(factory = TrainerDetailViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isMe by viewModel.isMe.collectAsStateWithLifecycle()

    TrainerDetailContent(
        state = state,
        isMe = isMe,
        onBack = onBack,
        onRetry = viewModel::load,
        onPokemonClick = onPokemonClick,
        onEditProfile = onEditProfile,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerDetailContent(
    state: UiState<TrainerDto>,
    isMe: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    // el nombre solo sale cuando ya cargo
                    val name = (state as? UiState.Success)?.data?.name.orEmpty()
                    Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        when (state) {
            UiState.Loading -> LoadingView(Modifier.padding(padding))
            is UiState.Error -> {
                // en un 404 el boton es para regresar, en lo demas para reintentar
                val notFound = state.code == 404
                ErrorView(
                    message = state.message,
                    onAction = if (notFound) onBack else onRetry,
                    actionLabel = if (notFound) R.string.action_back else R.string.action_retry,
                    modifier = Modifier.padding(padding),
                )
            }
            is UiState.Success -> TrainerDetailGrid(
                trainer = state.data,
                isMe = isMe,
                contentPadding = padding,
                onPokemonClick = onPokemonClick,
                onEditProfile = onEditProfile,
            )
        }
    }
}

@Composable
private fun TrainerDetailGrid(
    trainer: TrainerDto,
    isMe: Boolean,
    contentPadding: PaddingValues,
    onPokemonClick: (Int) -> Unit,
    onEditProfile: () -> Unit,
) {
    val team = trainer.pokemon.orEmpty()

    // 2 columnas; el encabezado ocupa la fila completa con GridItemSpan(maxLineSpan)
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            TrainerHeader(trainer = trainer, total = trainer.pokemonCount ?: team.size, isMe = isMe, onEditProfile = onEditProfile)
        }
        if (team.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.trainer_no_pokemon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(team, key = { it.id }) { pokemon ->
            TeamMemberCard(pokemon = pokemon, onClick = { onPokemonClick(pokemon.id) })
        }
    }
}

@Composable
private fun TrainerHeader(trainer: TrainerDto, total: Int, isMe: Boolean, onEditProfile: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InitialsAvatar(name = trainer.name, size = 88.dp)
        Spacer(Modifier.height(12.dp))
        Text(trainer.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        AssistChip(
            onClick = {},
            label = { Text(trainer.region) },
            leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = colors.secondary) },
        )
        Spacer(Modifier.height(12.dp))

        // tarjeta partida en dos: total de pokemon y desde cuando es entrenador
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Stat(
                    value = total.toString(),
                    label = stringResource(R.string.trainer_pokemon_label),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(Modifier.height(40.dp), color = colors.outlineVariant)
                Stat(
                    value = formatMonthYear(trainer.createdAt).ifEmpty { "-" },
                    label = stringResource(R.string.trainer_since_label),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (isMe) {
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onEditProfile) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.trainer_edit_profile))
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.trainer_team),
            style = MaterialTheme.typography.titleMedium,
            color = colors.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// tarjeta chiquita del equipo: sprite de 96dp, nombre y nivel
@Composable
private fun TeamMemberCard(pokemon: PokemonDto, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PokemonSprite(pokemon.spriteUrl, contentDescription = pokemon.nombre, size = 96.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = pokemon.nombre,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            LevelBadge(level = pokemon.nivel)
        }
    }
}

@Preview(showSystemUi = true)
@Composable
private fun TrainerDetailPreview() {
    val team = listOf(
        PokemonDto(1, 1, "Pikachu", "electric", 25, null),
        PokemonDto(2, 1, "Charmander", "fire", 12, null),
        PokemonDto(3, 1, "Bulbasaur", "grass,poison", 10, null),
    )
    PokeTrainerTheme {
        TrainerDetailContent(
            state = UiState.Success(
                TrainerDto(1, "Ash Ketchum", "ash@example.com", "Kanto", 3, team, createdAt = "2026-11-24T18:00:00+00:00"),
            ),
            isMe = true,
            onBack = {},
            onRetry = {},
            onPokemonClick = {},
            onEditProfile = {},
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun TrainerNotFoundPreview() {
    PokeTrainerTheme {
        TrainerDetailContent(
            state = UiState.Error(UiText.Res(R.string.trainer_not_found), 404),
            isMe = false,
            onBack = {},
            onRetry = {},
            onPokemonClick = {},
            onEditProfile = {},
        )
    }
}
