package com.example.poketrainer.ui

import com.example.poketrainer.R
import com.example.poketrainer.data.ApiResult
import com.example.poketrainer.data.UNEXPECTED_ERROR

// mensajes de la tabla 4.2. el 401 del login ("Credenciales incorrectas")
// lo maneja la pantalla de login aparte
fun ApiResult.Error.toUiText(): UiText = when (code) {
    null -> UiText.Res(R.string.error_sin_conexion)
    401 -> UiText.Res(R.string.error_sesion_expirada)
    403 -> UiText.Res(R.string.error_sin_permiso)
    404 -> UiText.Res(R.string.error_no_encontrado)
    422 -> message?.let { UiText.Plain(it) } ?: UiText.Res(R.string.error_revisa_datos)
    429 -> UiText.Res(R.string.error_demasiados_intentos)
    UNEXPECTED_ERROR -> UiText.Res(R.string.error_inesperado)
    else -> UiText.Res(R.string.error_servidor, listOf(code))
}

fun ApiResult.Error.toUiState(): UiState.Error = UiState.Error(toUiText(), code)
