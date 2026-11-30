package com.example.poketrainer.ui.screens.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.poketrainer.PokeTrainerApp
import com.example.poketrainer.R
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.repository.AuthRepository
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null, // 401, 429 o sin internet
    val fieldErrors: Map<String, UiText> = emptyMap(), // "email" / "password"
    val isLoggedIn: Boolean = false, // cuando es true la pantalla navega
)

class LoginViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, fieldErrors = it.fieldErrors - "email", errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, fieldErrors = it.fieldErrors - "password", errorMessage = null) }
    }

    fun login() {
        val state = _uiState.value
        // si ya esta cargando no se manda otra vez (doble toque)
        if (state.isLoading) return

        // primero se valida aqui, sin llamar a la API
        val email = state.email.trim()
        val errors = mutableMapOf<String, UiText>()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            errors["email"] = UiText.Res(R.string.error_email_invalido)
        }
        if (state.password.isEmpty()) {
            errors["password"] = UiText.Res(R.string.error_password_vacia)
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, errorMessage = null) }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            when (val result = authRepository.login(email, state.password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, isLoggedIn = true) }
                }
                is ApiResult.Error -> {
                    // 422: los errores van debajo de cada campo
                    val fieldErrors = result.fieldErrors
                        .mapNotNull { (campo, mensajes) -> mensajes.firstOrNull()?.let { campo to UiText.Plain(it) } }
                        .toMap()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = loginMessage(result, fieldErrors.isNotEmpty()),
                            fieldErrors = fieldErrors,
                        )
                    }
                }
            }
        }
    }

    // en el login un 401 no es sesion expirada, es correo o contraseña mal
    private fun loginMessage(error: ApiResult.Error, hasFieldErrors: Boolean): UiText? = when {
        error.code == 401 -> error.message?.let { UiText.Plain(it) } ?: UiText.Res(R.string.error_credenciales)
        error.code == 422 && hasFieldErrors -> null // ya salen en cada campo
        else -> error.toUiText()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeTrainerApp
                LoginViewModel(app.container.authRepository)
            }
        }
    }
}
