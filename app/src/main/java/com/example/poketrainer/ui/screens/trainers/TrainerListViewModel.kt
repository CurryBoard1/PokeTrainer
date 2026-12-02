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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrainerListViewModel(
    private val repository: TrainerRepository,
    tokenManager: TokenManager,
    pokemonRepository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<TrainerDto>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<TrainerDto>>> = _uiState.asStateFlow()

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

    private suspend fun fetch() {
        when (val result = repository.getTrainers(page = 1)) {
            is ApiResult.Success -> _uiState.value = UiState.Success(result.data.data)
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
