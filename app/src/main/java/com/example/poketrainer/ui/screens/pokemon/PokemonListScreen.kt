package com.example.poketrainer.ui.screens.pokemon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.components.ConfirmDialog
import com.example.poketrainer.ui.components.EmptyView
import com.example.poketrainer.ui.components.ErrorView
import com.example.poketrainer.ui.components.LoadingView
import com.example.poketrainer.ui.components.PokemonCard
import com.example.poketrainer.ui.theme.PokeTrainerTheme

@Composable
fun PokemonListScreen(
    onPokemonClick: (Int) -> Unit,
    onCaptureClick: () -> Unit,
    viewModel: PokemonListViewModel = viewModel(factory = PokemonListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val total by viewModel.total.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.asString(resources)) }
    }

    PokemonListContent(
        state = state,
        total = total,
        isRefreshing = isRefreshing,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::load,
        onPokemonClick = onPokemonClick,
        onCaptureClick = onCaptureClick,
        onRelease = viewModel::release,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonListContent(
    state: UiState<List<PokemonDto>>,
    total: Int,
    isRefreshing: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    onCaptureClick: () -> Unit,
    onRelease: (PokemonDto) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val listState = rememberLazyListState()
    // el FAB se hace chico en cuanto bajas en la lista
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    // el pokemon que se deslizo y espera confirmacion
    var toRelease by remember { mutableStateOf<PokemonDto?>(null) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.team_title))
                        if (state is UiState.Success) {
                            Text(
                                text = pluralStringResource(R.plurals.team_count, total, total),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.team_refresh))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCaptureClick,
                expanded = fabExpanded,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.team_capture)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            when (state) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorView(message = state.message, onAction = onRetry)
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        EmptyView(message = stringResource(R.string.team_empty), onAction = onCaptureClick)
                    } else {
                        TeamList(
                            team = state.data,
                            listState = listState,
                            onPokemonClick = onPokemonClick,
                            onSwipeRelease = { toRelease = it },
                        )
                    }
                }
            }
        }
    }

    toRelease?.let { pokemon ->
        ConfirmDialog(
            icon = Icons.Outlined.CatchingPokemon,
            title = stringResource(R.string.team_release_title, pokemon.nombre),
            text = stringResource(R.string.team_release_text),
            confirmLabel = stringResource(R.string.team_release_confirm),
            onConfirm = {
                onRelease(pokemon)
                toRelease = null
            },
            onDismiss = { toRelease = null },
        )
    }
}

@Composable
private fun TeamList(
    team: List<PokemonDto>,
    listState: LazyListState,
    onPokemonClick: (Int) -> Unit,
    onSwipeRelease: (PokemonDto) -> Unit,
) {
    LazyColumn(
        state = listState,
        // abajo se deja espacio para que el FAB no tape la ultima tarjeta
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(team, key = { it.id }) { pokemon ->
            SwipeToReleaseItem(pokemon, onPokemonClick, onSwipeRelease)
        }
    }
}

@Composable
private fun SwipeToReleaseItem(
    pokemon: PokemonDto,
    onPokemonClick: (Int) -> Unit,
    onSwipeRelease: (PokemonDto) -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()

    // al deslizar se abre el dialogo y la tarjeta regresa a su lugar.
    // si confirman, el ViewModel la quita de la lista
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onSwipeRelease(pokemon)
            dismissState.reset()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        PokemonCard(pokemon = pokemon, onClick = { onPokemonClick(pokemon.id) })
    }
}

@Preview(showSystemUi = true)
@Composable
private fun PokemonListPreview() {
    PokeTrainerTheme {
        PokemonListContent(
            state = UiState.Success(
                listOf(
                    PokemonDto(1, 1, "Bulbasaur", "grass,poison", 16, null),
                    PokemonDto(2, 1, "Charmander", "fire", 8, null),
                    PokemonDto(3, 1, "Pikachu", "electric", 25, null),
                ),
            ),
            total = 3,
            isRefreshing = false,
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onRetry = {},
            onPokemonClick = {},
            onCaptureClick = {},
            onRelease = {},
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun PokemonListEmptyPreview() {
    PokeTrainerTheme {
        PokemonListContent(
            state = UiState.Success(emptyList()),
            total = 0,
            isRefreshing = false,
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onRetry = {},
            onPokemonClick = {},
            onCaptureClick = {},
            onRelease = {},
        )
    }
}
