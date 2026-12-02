package com.example.poketrainer.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.R
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.local.TokenManager
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.data.repository.PokemonChange
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.ui.UiState
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.toUiState
import com.example.poketrainer.ui.toUiText
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PokemonDetailViewModel(
    private val id: Int,
    private val repository: PokemonRepository,
    tokenManager: TokenManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<PokemonDto>>(UiState.Loading)
    val uiState: StateFlow<UiState<PokemonDto>> = _uiState.asStateFlow()

    // Editar y Liberar solo salen si el pokemon es del que tiene la sesion
    val isOwner: StateFlow<Boolean> = combine(tokenManager.trainerId, _uiState) { myId, state ->
        state is UiState.Success && state.data.userId == myId
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _messages = MutableSharedFlow<UiText>()
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    // cuando se libera desde aqui la pantalla se cierra
    private val _released = MutableStateFlow(false)
    val released: StateFlow<Boolean> = _released.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            repository.changes.collect { change ->
                if (change is PokemonChange.Saved && change.id == id) fetch()
            }
        }
        // mensajes que dejaron Capturar ("¡Capturaste a X!") o Editar ("Cambios guardados")
        viewModelScope.launch {
            PokemonMessages.messages.collect {
                _messages.emit(it)
                PokemonMessages.clear()
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            fetch()
        }
    }

    fun release() {
        val pokemon = (_uiState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            when (val result = repository.delete(pokemon.id)) {
                // Mi equipo lo quita solo porque escucha PokemonChange.Released
                is ApiResult.Success -> _released.value = true
                // 403 si no es tuyo, sale "No tienes permiso para esta accion"
                is ApiResult.Error -> _messages.emit(result.toUiText())
            }
        }
    }

    private suspend fun fetch() {
        when (val result = repository.getPokemon(id)) {
            is ApiResult.Success -> _uiState.value = UiState.Success(result.data)
            is ApiResult.Error -> {
                if (_uiState.value is UiState.Success) {
                    _messages.emit(result.toUiText())
                    return
                }
                _uiState.value = if (result.code == 404) {
                    UiState.Error(UiText.Res(R.string.detail_not_found), 404)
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
                PokemonDetailViewModel(
                    id = id,
                    repository = app.container.pokemonRepository,
                    tokenManager = app.container.tokenManager,
                )
            }
        }
    }
}
