package com.example.poketrainer.ui.screens.pokemon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.R
import com.example.poketrainer.data.ApiResult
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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PokemonListViewModel(private val repository: PokemonRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<PokemonDto>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<PokemonDto>>> = _uiState.asStateFlow()

    // el total viene de meta.total, no del tamaño de la lista,
    // porque cuando entre la paginacion solo se carga la primera pagina
    private val _total = MutableStateFlow(0)
    val total: StateFlow<Int> = _total.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // mensajes de una sola vez para el Snackbar
    private val _messages = MutableSharedFlow<UiText>()
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    init {
        load()
        // esta pantalla sigue viva atras de Capturar y Editar, asi se entera de los cambios
        viewModelScope.launch {
            repository.changes.collect { change ->
                when (change) {
                    is PokemonChange.Saved -> fetch()
                    is PokemonChange.Released -> removeLocal(change.id)
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            fetch()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            fetch()
            _isRefreshing.value = false
        }
    }

    fun release(pokemon: PokemonDto) {
        viewModelScope.launch {
            when (val result = repository.delete(pokemon.id)) {
                // no se quita aqui: llega PokemonChange.Released y removeLocal lo hace
                is ApiResult.Success -> _messages.emit(UiText.Res(R.string.team_released, listOf(pokemon.nombre)))
                is ApiResult.Error -> _messages.emit(result.toUiText())
            }
        }
    }

    private suspend fun fetch() {
        when (val result = repository.getMyPokemon(page = 1)) {
            is ApiResult.Success -> {
                _uiState.value = UiState.Success(result.data.data)
                _total.value = result.data.meta.total
            }
            is ApiResult.Error -> {
                // si ya habia lista no se borra por un error al recargar
                if (_uiState.value !is UiState.Success) {
                    _uiState.value = result.toUiState()
                } else {
                    _messages.emit(result.toUiText())
                }
            }
        }
    }

    private fun removeLocal(id: Int) {
        _uiState.update { state ->
            if (state is UiState.Success) UiState.Success(state.data.filterNot { it.id == id }) else state
        }
        _total.update { (it - 1).coerceAtLeast(0) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonListViewModel(app.container.pokemonRepository)
            }
        }
    }
}
