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
import com.example.poketrainer.data.remote.dto.StorePokemonRequest
import com.example.poketrainer.data.remote.dto.UpdatePokemonRequest
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val MIN_LEVEL = 1
const val MAX_LEVEL = 100

// el mismo estado sirve para capturar y para editar.
// en editar, original es el pokemon como venia de la api y con eso se sabe que cambio
data class PokemonFormUiState(
    val isEdit: Boolean = false,
    val nombre: String = "",
    val tipo: String = "",
    val nivel: Int = MIN_LEVEL,
    val original: PokemonDto? = null,
    val isLoadingPokemon: Boolean = false, // solo editar: esperando el GET
    val loadError: UiText? = null,
    val loadErrorCode: Int? = null,
    val isLoading: Boolean = false, // guardando
    val errorMessage: UiText? = null,
    val fieldErrors: Map<String, UiText> = emptyMap(),
    val savedPokemonId: Int? = null,
    val mustClose: Boolean = false, // 403 al editar
) {
    val nombreChanged: Boolean get() = original != null && nombre.trim() != original.nombre
    val tipoChanged: Boolean get() = original != null && tipo.trim() != original.tipo
    val nivelChanged: Boolean get() = original != null && nivel != original.nivel
    val changesCount: Int get() = listOf(nombreChanged, tipoChanged, nivelChanged).count { it }
    val hasChanges: Boolean get() = changesCount > 0
}

class PokemonFormViewModel(
    private val repository: PokemonRepository,
    private val editId: Int?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PokemonFormUiState(isEdit = editId != null))
    val uiState: StateFlow<PokemonFormUiState> = _uiState.asStateFlow()

    init {
        if (editId != null) loadPokemon(editId)
    }

    fun loadPokemon(id: Int) {
        _uiState.update { it.copy(isLoadingPokemon = true, loadError = null) }
        viewModelScope.launch {
            when (val result = repository.getPokemon(id)) {
                is ApiResult.Success -> {
                    val p = result.data
                    _uiState.update {
                        it.copy(isLoadingPokemon = false, original = p, nombre = p.nombre, tipo = p.tipo, nivel = p.nivel)
                    }
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoadingPokemon = false, loadError = result.toUiText(), loadErrorCode = result.code)
                }
            }
        }
    }

    fun onNombreChange(value: String) = edit("nombre") { it.copy(nombre = value) }
    fun onTipoChange(value: String) = edit("tipo") { it.copy(tipo = value) }
    fun onNivelChange(value: Int) = edit("nivel") { it.copy(nivel = value.coerceIn(MIN_LEVEL, MAX_LEVEL)) }

    // al escribir en un campo se le quita su error
    private fun edit(field: String, change: (PokemonFormUiState) -> PokemonFormUiState) {
        _uiState.update { change(it).copy(fieldErrors = it.fieldErrors - field, errorMessage = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isLoading) return
        if (state.isEdit && !state.hasChanges) return

        val nombre = state.nombre.trim()
        val tipo = state.tipo.trim()
        val errors = mutableMapOf<String, UiText>()
        if (nombre.isEmpty()) {
            errors["nombre"] = UiText.Res(R.string.error_pokemon_nombre_vacio)
        } else if (nombre.length > 255) {
            errors["nombre"] = UiText.Res(R.string.error_nombre_largo)
        }
        if (tipo.isEmpty()) errors["tipo"] = UiText.Res(R.string.error_tipo_vacio)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            if (editId == null) create(nombre, tipo, state.nivel) else update(editId, state, nombre, tipo)
        }
    }

    private suspend fun create(nombre: String, tipo: String, nivel: Int) {
        when (val result = repository.create(StorePokemonRequest(nombre, tipo, nivel))) {
            is ApiResult.Success -> {
                val p = result.data
                // si pokeapi conoce al pokemon el server cambia el tipo por el real
                val tipoCambio = !p.tipo.equals(tipo, ignoreCase = true)
                val msg = if (tipoCambio) R.string.msg_captured_type_updated else R.string.msg_captured
                PokemonMessages.send(UiText.Res(msg, listOf(p.nombre)))
                _uiState.update { it.copy(isLoading = false, savedPokemonId = p.id) }
            }
            is ApiResult.Error -> showError(result)
        }
    }

    private suspend fun update(id: Int, state: PokemonFormUiState, nombre: String, tipo: String) {
        // solo lo que cambio; lo demas va en null y gson no lo manda
        val body = UpdatePokemonRequest(
            nombre = nombre.takeIf { state.nombreChanged },
            tipo = tipo.takeIf { state.tipoChanged },
            nivel = state.nivel.takeIf { state.nivelChanged },
        )
        when (val result = repository.update(id, body)) {
            is ApiResult.Success -> {
                PokemonMessages.send(UiText.Res(R.string.msg_changes_saved))
                _uiState.update { it.copy(isLoading = false, savedPokemonId = id) }
            }
            is ApiResult.Error -> {
                if (result.code == 403) {
                    PokemonMessages.send(UiText.Res(R.string.error_editar_ajeno))
                    _uiState.update { it.copy(isLoading = false, mustClose = true) }
                } else {
                    showError(result)
                }
            }
        }
    }

    // 422: cada mensaje va debajo de su campo (nombre, tipo, nivel)
    private fun showError(result: ApiResult.Error) {
        val fieldErrors = result.fieldErrors
            .mapNotNull { (campo, mensajes) -> mensajes.firstOrNull()?.let { campo to UiText.Plain(it) } }
            .toMap()
        _uiState.update {
            it.copy(
                isLoading = false,
                fieldErrors = fieldErrors,
                errorMessage = if (fieldErrors.isNotEmpty()) null else result.toUiText(),
            )
        }
    }

    companion object {
        // editId = null para capturar
        fun factory(editId: Int?) = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                PokemonFormViewModel(app.container.pokemonRepository, editId)
            }
        }
    }
}
