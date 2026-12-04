package com.example.poketrainer.ui.screens.trainers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.components.EmptyView
import com.example.poketrainer.ui.components.ErrorView
import com.example.poketrainer.ui.components.LoadingView
import com.example.poketrainer.ui.components.TrainerCard
import com.example.poketrainer.ui.theme.PokeTrainerTheme
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun TrainerListScreen(
    onTrainerClick: (Int) -> Unit,
    viewModel: TrainerListViewModel = viewModel(factory = TrainerListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val myId by viewModel.myId.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()

    TrainerListContent(
        state = state,
        myId = myId,
        isRefreshing = isRefreshing,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::load,
        onTrainerClick = onTrainerClick,
        query = query,
        onQueryChange = viewModel::onQueryChange,
        isLoadingMore = isLoadingMore,
        onLoadMore = viewModel::loadMore,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerListContent(
    state: UiState<List<TrainerDto>>,
    myId: Int?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onTrainerClick: (Int) -> Unit,
    query: String = "",
    onQueryChange: (String) -> Unit = {},
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.trainers_title)) }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            // extra: barra de busqueda, filtra por nombre o region
            DockedSearchBar(
                inputField = {
                    SearchBarDefaults.InputField(
                        query = query,
                        onQueryChange = onQueryChange,
                        onSearch = { focusManager.clearFocus() },
                        expanded = false,
                        onExpandedChange = {},
                        placeholder = { Text(stringResource(R.string.trainers_search_hint)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.trainers_search_clear))
                                }
                            }
                        } else {
                            null
                        },
                    )
                },
                expanded = false,
                onExpandedChange = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                content = {},
            )
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (state) {
                    UiState.Loading -> LoadingView()
                    is UiState.Error -> ErrorView(message = state.message, onAction = onRetry)
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            val message = if (query.isBlank()) {
                                stringResource(R.string.trainers_empty)
                            } else {
                                stringResource(R.string.trainers_no_results, query.trim())
                            }
                            EmptyView(message = message)
                        } else {
                            // cuando faltan 3 para el final se pide la siguiente pagina
                            val listState = rememberLazyListState()
                            val currentOnLoadMore by rememberUpdatedState(onLoadMore)
                            LaunchedEffect(listState) {
                                snapshotFlow {
                                    val info = listState.layoutInfo
                                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
                                }
                                    .distinctUntilChanged()
                                    .collect { nearEnd -> if (nearEnd) currentOnLoadMore() }
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(state.data, key = { it.id }) { trainer ->
                                    TrainerCard(
                                        trainer = trainer,
                                        isMe = trainer.id == myId,
                                        onClick = { onTrainerClick(trainer.id) },
                                    )
                                }
                                if (isLoadingMore) {
                                    item(key = "cargando-mas") {
                                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(Modifier.size(28.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showSystemUi = true)
@Composable
private fun TrainerListPreview() {
    PokeTrainerTheme {
        TrainerListContent(
            state = UiState.Success(
                listOf(
                    TrainerDto(1, "Ash Ketchum", "ash@example.com", "Kanto", 3),
                    TrainerDto(2, "Misty", "misty@example.com", "Kanto", 0),
                    TrainerDto(3, "Brock", "brock@example.com", "Johto", 1),
                ),
            ),
            myId = 1,
            isRefreshing = false,
            onRefresh = {},
            onRetry = {},
            onTrainerClick = {},
        )
    }
}
