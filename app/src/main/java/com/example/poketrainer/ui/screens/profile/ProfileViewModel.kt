package com.example.poketrainer.ui.screens.profile

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.R
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.data.remote.dto.UpdateTrainerRequest
import com.example.poketrainer.data.repository.AuthRepository
import com.example.poketrainer.data.repository.PokemonRepository
import com.example.poketrainer.data.repository.TrainerRepository
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.toUiText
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
    val loadError: UiText? = null,
    val isSaving: Boolean = false,
    val fieldErrors: Map<String, UiText> = emptyMap(),
    val errorMessage: UiText? = null,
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

    private val _messages = MutableSharedFlow<UiText>()
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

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
                    _uiState.update { it.copy(isLoading = false, loadError = result.toUiText()) }
                }
            }
        }
    }

    fun onNameChange(value: String) = edit("name") { it.copy(name = value) }
    fun onEmailChange(value: String) = edit("email") { it.copy(email = value) }
    fun onRegionChange(value: String) = edit("region") { it.copy(region = value) }

    private fun edit(field: String, change: (ProfileUiState) -> ProfileUiState) {
        _uiState.update { change(it).copy(fieldErrors = it.fieldErrors - field, errorMessage = null) }
    }

    fun save() {
        val state = _uiState.value
        val trainer = state.trainer ?: return
        if (state.isSaving || !state.hasChanges) return

        val name = state.name.trim()
        val email = state.email.trim()
        val errors = mutableMapOf<String, UiText>()
        if (name.isEmpty()) errors["name"] = UiText.Res(R.string.error_nombre_vacio)
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) errors["email"] = UiText.Res(R.string.error_email_invalido)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        // solo lo que cambio, lo demas va en null y gson no lo manda
        val body = UpdateTrainerRequest(
            name = name.takeIf { state.nameChanged },
            email = email.takeIf { state.emailChanged },
            region = state.region.takeIf { state.regionChanged },
        )
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = trainerRepository.update(trainer.id, body)) {
                is ApiResult.Success -> {
                    val t = result.data
                    _uiState.update {
                        it.copy(trainer = t, name = t.name, email = t.email, region = t.region, isSaving = false)
                    }
                    _messages.emit(UiText.Res(R.string.msg_changes_saved))
                }
                is ApiResult.Error -> {
                    // 422, ej. "The email has already been taken." debajo del email
                    val fieldErrors = result.fieldErrors
                        .mapNotNull { (campo, mensajes) -> mensajes.firstOrNull()?.let { campo to UiText.Plain(it) } }
                        .toMap()
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            fieldErrors = fieldErrors,
                            errorMessage = if (fieldErrors.isNotEmpty()) null else result.toUiText(),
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
                    _messages.emit(result.toUiText())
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
