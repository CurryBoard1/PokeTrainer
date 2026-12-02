package com.example.poketrainer.ui.screens.pokemon

import com.example.poketrainer.ui.UiText
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// Capturar se cierra al guardar (replaceTop) y Editar regresa con goBack,
// asi que su Snackbar ("¡Capturaste a X!", "Cambios guardados") lo tiene que
// mostrar el Detalle. El formulario deja el mensaje aqui y el Detalle lo lee.
// replay = 1 para que no se pierda si el Detalle todavia no empieza a escuchar
object PokemonMessages {
    private val _messages = MutableSharedFlow<UiText>(replay = 1, extraBufferCapacity = 1)
    val messages: SharedFlow<UiText> = _messages.asSharedFlow()

    fun send(message: UiText) {
        _messages.tryEmit(message)
    }

    // el Detalle lo llama despues de mostrarlo, para que no salga otra vez al rotar
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun clear() = _messages.resetReplayCache()
}
