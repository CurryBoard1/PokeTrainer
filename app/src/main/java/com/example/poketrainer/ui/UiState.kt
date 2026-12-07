package com.example.poketrainer.ui

// para las pantallas que cargan datos (listas y detalles).
// los formularios llevan su propia data class con los campos
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val code: Int? = null) : UiState<Nothing>
}
