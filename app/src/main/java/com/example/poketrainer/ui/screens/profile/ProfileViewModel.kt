package com.example.poketrainer.ui.screens.profile

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.remote.dto.UpdateTrainerRequest
import com.example.poketrainer.data.repository.AuthRepository
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.data.repository.TrainerRepository
import com.example.poketrainer.ui.toMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val trainer: TrainerDto? = null,
    val name: String = "",
    val email: String = "",
    val region: String = "",
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val errorMessage: String? = null,
    val sessionClosed: Boolean = false,
    val accountDeleted: Boolean = false,
) {
    val nameChanged: Boolean get() = trainer != null && name.trim() != trainer.name
    val emailChanged: Boolean get() = trainer != null && email.trim() != trainer.email
    val regionChanged: Boolean get() = trainer != null && region != trainer.region
    val hasChanges: Boolean get() = nameChanged || emailChanged || regionChanged
    val pokemonCount: Int get() = trainer?.pokemonCount ?: trainer?.pokemon?.size ?: 0
}

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val trainerRepository: TrainerRepository,
    pokemonRepository: PokemonRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        load()
        // si capturo o libero cambia el "N Pokemon" del encabezado
        viewModelScope.launch {
            pokemonRepository.changes.collect { fetch(resetForm = false) }
        }
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch { fetch(resetForm = true) }
    }

    // resetForm = false para no borrar lo que el usuario esta escribiendo
    private suspend fun fetch(resetForm: Boolean) {
        val id = authRepository.trainerId.first() ?: return
        when (val result = trainerRepository.getTrainer(id)) {
            is ApiResult.Success -> {
                val t = result.data
                _uiState.update {
                    if (resetForm) {
                        it.copy(trainer = t, name = t.name, email = t.email, region = t.region, isLoading = false)
                    } else {
                        it.copy(trainer = t, isLoading = false)
                    }
                }
            }
            is ApiResult.Error -> {
                if (_uiState.value.trainer == null) {
                    _uiState.update { it.copy(isLoading = false, loadError = result.toMessage()) }
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, fieldErrors = it.fieldErrors - "name", errorMessage = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, fieldErrors = it.fieldErrors - "email", errorMessage = null) }
    }

    fun onRegionChange(value: String) {
        _uiState.update { it.copy(region = value, fieldErrors = it.fieldErrors - "region", errorMessage = null) }
    }

    fun save() {
        val state = _uiState.value
        val trainer = state.trainer ?: return
        if (state.isSaving || !state.hasChanges) return

        val name = state.name.trim()
        val email = state.email.trim()
        val errors = mutableMapOf<String, String>()
        if (name.isEmpty()) errors["name"] = "Escribe tu nombre"
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) errors["email"] = "Escribe un email válido"
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        // solo lo que cambio, lo demas va en null y gson no lo manda
        val body = UpdateTrainerRequest(
            name = if (state.nameChanged) name else null,
            email = if (state.emailChanged) email else null,
            region = if (state.regionChanged) state.region else null,
        )
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = trainerRepository.update(trainer.id, body)) {
                is ApiResult.Success -> {
                    val t = result.data
                    _uiState.update {
                        it.copy(trainer = t, name = t.name, email = t.email, region = t.region, isSaving = false)
                    }
                    _messages.emit("Cambios guardados")
                }
                is ApiResult.Error -> {
                    // 422, ej. "The email has already been taken." debajo del email
                    val fieldErrors = mutableMapOf<String, String>()
                    for (campo in listOf("name", "email", "region")) {
                        val mensaje = result.fieldError(campo)
                        if (mensaje != null) fieldErrors[campo] = mensaje
                    }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            fieldErrors = fieldErrors,
                            errorMessage = if (fieldErrors.isNotEmpty()) null else result.toMessage(),
                        )
                    }
                }
            }
        }
    }

    // el repositorio borra el token aunque la peticion falle (sin internet)
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { it.copy(sessionClosed = true) }
        }
    }

    fun deleteAccount() {
        val id = _uiState.value.trainer?.id ?: return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = authRepository.deleteAccount(id)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSaving = false, accountDeleted = true, sessionClosed = true)
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(isSaving = false) }
                    _messages.emit(result.toMessage())
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                ProfileViewModel(
                    app.container.authRepository,
                    app.container.trainerRepository,
                    app.container.pokemonRepository,
                )
            }
        }
    }
}
