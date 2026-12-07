package com.example.poketrainer.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.remote.dto.RegisterRequest
import com.example.poketrainer.data.repository.AuthRepository
import com.example.poketrainer.ui.toMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val region: String = "Kanto",
    val password: String = "",
    val passwordConfirmation: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val isRegistered: Boolean = false,
) {
    val passwordsMatch: Boolean
        get() = passwordConfirmation.isNotEmpty() && password == passwordConfirmation
}

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) = edit("name") { it.copy(name = value) }
    fun onEmailChange(value: String) = edit("email") { it.copy(email = value) }
    fun onRegionChange(value: String) = edit("region") { it.copy(region = value) }
    fun onPasswordChange(value: String) = edit("password") { it.copy(password = value) }
    fun onPasswordConfirmationChange(value: String) =
        edit("password_confirmation") { it.copy(passwordConfirmation = value) }

    // al escribir en un campo se le quita su error
    private fun edit(field: String, change: (RegisterUiState) -> RegisterUiState) {
        _uiState.update { change(it).copy(fieldErrors = it.fieldErrors - field, errorMessage = null) }
    }

    fun register() {
        val state = _uiState.value
        if (state.isLoading) return

        val name = state.name.trim()
        val email = state.email.trim()
        val errors = mutableMapOf<String, String>()
        if (name.isEmpty()) {
            errors["name"] = "Escribe tu nombre"
        } else if (name.length > 255) {
            errors["name"] = "El nombre no puede pasar de 255 caracteres"
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            errors["email"] = "Escribe un email válido"
        }
        if (state.password.length < 8) {
            errors["password"] = "La contraseña debe tener al menos 8 caracteres"
        }
        if (state.password != state.passwordConfirmation) {
            errors["password_confirmation"] = "Las contraseñas no coinciden"
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, errorMessage = null) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            val request = RegisterRequest(
                name = name,
                email = email,
                password = state.password,
                passwordConfirmation = state.passwordConfirmation,
                region = state.region,
            )
            // el repositorio guarda el token igual que en el login
            when (val result = authRepository.register(request)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, isRegistered = true) }
                }
                is ApiResult.Error -> {
                    // 422, ej. "The email has already been taken." debajo del email
                    val fieldErrors = result.fieldErrors
                        .mapNotNull { (campo, mensajes) -> mensajes.firstOrNull()?.let { campo to it } }
                        .toMap()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            fieldErrors = fieldErrors,
                            errorMessage = if (fieldErrors.isNotEmpty()) null else result.toMessage(),
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                RegisterViewModel(app.container.authRepository)
            }
        }
    }
}
