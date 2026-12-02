package com.example.poketrainer.ui.screens.trainers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.R
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.local.TokenManager
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.data.repository.TrainerRepository
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// el equipo viene adentro del entrenador (trainer.pokemon)
class TrainerDetailViewModel(
    private val id: Int,
    private val repository: TrainerRepository,
    tokenManager: TokenManager,
    pokemonRepository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<TrainerDto>>(UiState.Loading)
    val uiState: StateFlow<UiState<TrainerDto>> = _uiState.asStateFlow()

    // true si estoy viendo mi propio perfil, para el boton "Editar perfil"
    val isMe: StateFlow<Boolean> = tokenManager.trainerId
        .map { it == id }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        load()
        // si edito o libero uno de mis pokemon desde aqui, se actualiza el equipo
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

    private suspend fun fetch() {
        when (val result = repository.getTrainer(id)) {
            is ApiResult.Success -> _uiState.value = UiState.Success(result.data)
            is ApiResult.Error -> {
                if (_uiState.value is UiState.Success) return
                _uiState.value = if (result.code == 404) {
                    UiState.Error(UiText.Res(R.string.trainer_not_found), 404)
                } else {
                    result.toUiState()
                }
            }
        }
    }

    companion object {
        fun factory(id: Int) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                TrainerDetailViewModel(
                    id = id,
                    repository = app.container.trainerRepository,
                    tokenManager = app.container.tokenManager,
                    pokemonRepository = app.container.pokemonRepository,
                )
            }
        }
    }
}
