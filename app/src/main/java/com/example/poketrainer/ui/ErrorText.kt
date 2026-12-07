package com.example.poketrainer.ui

import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.UNEXPECTED_ERROR

// mensajes de la tabla 4.2. el 401 del login ("Credenciales incorrectas")
// lo maneja la pantalla de login aparte
fun ApiResult.Error.toMessage(): String = when (code) {
    null -> "Sin conexión con el servidor. Revisa tu red o la URL."
    401 -> "Sesión expirada, inicia sesión de nuevo"
    403 -> "No tienes permiso para esta acción"
    404 -> "No encontrado"
    422 -> message ?: "Revisa los datos del formulario"
    429 -> "Demasiados intentos, espera un minuto"
    UNEXPECTED_ERROR -> "Algo salió mal, intenta de nuevo"
    else -> "Error del servidor ($code)"
}

fun ApiResult.Error.toUiState(): UiState.Error = UiState.Error(toMessage(), code)
