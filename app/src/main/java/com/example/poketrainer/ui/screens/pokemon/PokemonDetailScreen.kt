package com.example.poketrainer.ui.screens.pokemon

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.components.ConfirmDialog
import com.example.poketrainer.ui.components.ErrorView
import com.example.poketrainer.ui.components.InitialsAvatar
import com.example.poketrainer.ui.components.LoadingView
import com.example.poketrainer.ui.components.PokemonSprite
import com.example.poketrainer.ui.components.TypeChipRow
import com.example.poketrainer.ui.components.typeColor
import com.example.poketrainer.ui.formatDate
import com.example.poketrainer.ui.theme.PokeTrainerTheme

@Composable
fun PokemonDetailScreen(
    id: Int,
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
    onTrainerClick: (Int) -> Unit,
    viewModel: PokemonDetailViewModel = viewModel(factory = PokemonDetailViewModel.factory(id)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isOwner by viewModel.isOwner.collectAsStateWithLifecycle()
    val released by viewModel.released.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    // el mensaje que dejo Capturar o Editar al cerrarse
    LaunchedEffect(Unit) {
        val pending = PokemonMessages.pending
        if (pending != null) {
            PokemonMessages.pending = null
            snackbarHostState.showSnackbar(pending)
        }
    }
    LaunchedEffect(released) {
        if (released) onBack()
    }

    PokemonDetailContent(
        state = state,
        isOwner = isOwner,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRetry = viewModel::load,
        onEdit = onEdit,
        onRelease = viewModel::release,
        onTrainerClick = onTrainerClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonDetailContent(
    state: UiState<PokemonDto>,
    isOwner: Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEdit: (Int) -> Unit,
    onRelease: () -> Unit,
    onTrainerClick: (Int) -> Unit,
) {
    var confirmRelease by rememberSaveable { mutableStateOf(false) }
    val pokemon = if (state is UiState.Success) state.data else null

    // sin topBar en el Scaffold: el encabezado de color va detras de la barra
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
        ) {
            when (state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorView(
                    message = state.message,
                    onAction = if (state.code == 404) onBack else onRetry,
                    actionLabel = if (state.code == 404) R.string.action_back else R.string.action_retry,
                )
                is UiState.Success -> DetailBody(state.data, onTrainerClick)
            }

            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (isOwner && pokemon != null) {
                        IconButton(onClick = { onEdit(pokemon.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.detail_edit))
                        }
                        IconButton(onClick = { confirmRelease = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.detail_release))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        }
    }

    if (confirmRelease && pokemon != null) {
        ConfirmDialog(
            icon = Icons.Outlined.CatchingPokemon,
            title = stringResource(R.string.team_release_title, pokemon.nombre),
            text = stringResource(R.string.team_release_text),
            confirmLabel = stringResource(R.string.team_release_confirm),
            onConfirm = {
                confirmRelease = false
                onRelease()
            },
            onDismiss = { confirmRelease = false },
        )
    }
}

@Composable
private fun DetailBody(pokemon: PokemonDto, onTrainerClick: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(pokemon)
        LevelCard(pokemon.nivel, Modifier.padding(horizontal = 16.dp))
        InfoCard(pokemon, onTrainerClick, Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(8.dp))
    }
}

// degradado con el color del primer tipo, de 20 % a 10 %
@Composable
private fun Header(pokemon: PokemonDto) {
    val color = typeColor(pokemon.tipos.firstOrNull().orEmpty())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(color.copy(alpha = 0.2f), color.copy(alpha = 0.1f))),
                RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
            )
            .statusBarsPadding()
            .padding(top = 56.dp, bottom = 24.dp), // 56 = alto del TopAppBar que va encima
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(168.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PokemonSprite(pokemon.spriteUrl, contentDescription = pokemon.nombre, size = 140.dp)
            }
        }
        Text(
            text = pokemon.nombre,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        TypeChipRow(pokemon.tipos)
    }
}

@Composable
private fun LevelCard(nivel: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.detail_level),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.detail_level_value, nivel), style = MaterialTheme.typography.titleMedium)
            }
            LinearProgressIndicator(progress = { nivel / 100f }, modifier = Modifier.fillMaxWidth())
        }
    }
}

// el entrenador solo viene en GET pokemons/{id}; si no viene se ocultan esas filas
@Composable
private fun InfoCard(pokemon: PokemonDto, onTrainerClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val trainer = pokemon.trainer
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        if (trainer != null) {
            ListItem(
                headlineContent = { Text(trainer.name) },
                overlineContent = { Text(stringResource(R.string.detail_trainer)) },
                leadingContent = { InitialsAvatar(trainer.name, size = 40.dp) },
                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                modifier = Modifier.clickable { onTrainerClick(pokemon.userId) },
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(trainer.region) },
                overlineContent = { Text(stringResource(R.string.field_region)) },
                leadingContent = { Icon(Icons.Outlined.Place, contentDescription = null) },
            )
            HorizontalDivider()
        }
        ListItem(
            headlineContent = { Text(formatDate(pokemon.createdAt)) },
            overlineContent = { Text(stringResource(R.string.detail_captured)) },
            leadingContent = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun PokemonDetailPreview() {
    val trainer = TrainerDto(1, "Ash Ketchum", "ash@example.com", "Kanto")
    PokeTrainerTheme {
        PokemonDetailContent(
            state = UiState.Success(
                PokemonDto(1, 1, "Bulbasaur", "grass,poison", 16, null, trainer, "2026-11-24T18:00:00+00:00"),
            ),
            isOwner = true,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {}, onRetry = {}, onEdit = {}, onRelease = {}, onTrainerClick = {},
        )
    }
}
