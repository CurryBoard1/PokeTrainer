package com.example.poketrainer.ui.screens.trainers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.local.TokenManager
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.data.repository.TrainerRepository
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainerListViewModel(
    private val repository: TrainerRepository,
    tokenManager: TokenManager,
    pokemonRepository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<TrainerDto>>>(UiState.Loading)

    // extra: busqueda por nombre o region (se filtra aqui, sin llamar a la api)
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val uiState: StateFlow<UiState<List<TrainerDto>>> =
        combine(_uiState, _query) { state, query ->
            val text = query.trim()
            if (state is UiState.Success && text.isNotEmpty()) {
                UiState.Success(
                    state.data.filter {
                        it.name.contains(text, ignoreCase = true) || it.region.contains(text, ignoreCase = true)
                    },
                )
            } else {
                state
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    // extra: paginacion de 15 en 15
    private var currentPage = 1
    private var lastPage = 1
    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    // mi id, para ponerle la etiqueta "Tu" a mi tarjeta
    val myId: StateFlow<Int?> = tokenManager.trainerId
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        load()
        // si capturo o libero un pokemon cambia mi conteo, entonces se recarga
        viewModelScope.launch {
            pokemonRepository.changes.collect { fetch() }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            fetch()
        }
    }

    // pull to refresh
    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            fetch()
            _isRefreshing.value = false
        }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun loadMore() {
        if (_uiState.value !is UiState.Success) return
        if (_isLoadingMore.value || currentPage >= lastPage) return
        _isLoadingMore.value = true
        viewModelScope.launch {
            val result = repository.getTrainers(page = currentPage + 1)
            if (result is ApiResult.Success) {
                currentPage = result.data.meta.currentPage
                lastPage = result.data.meta.lastPage
                _uiState.update { state ->
                    if (state is UiState.Success) {
                        UiState.Success((state.data + result.data.data).distinctBy { it.id })
                    } else {
                        state
                    }
                }
            }
            _isLoadingMore.value = false
        }
    }

    private suspend fun fetch() {
        when (val result = repository.getTrainers(page = 1)) {
            is ApiResult.Success -> {
                currentPage = result.data.meta.currentPage
                lastPage = result.data.meta.lastPage
                _uiState.value = UiState.Success(result.data.data)
            }
            is ApiResult.Error -> {
                // si ya habia lista no se borra por un error al recargar
                if (_uiState.value !is UiState.Success) _uiState.value = result.toUiState()
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerListViewModel(
                    app.container.trainerRepository,
                    app.container.tokenManager,
                    app.container.pokemonRepository,
                )
            }
        }
    }
}
