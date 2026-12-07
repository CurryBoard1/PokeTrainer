package com.example.poketrainer.ui.screens.pokemon

// Capturar se cierra al guardar y Editar regresa al Detalle, asi que su Snackbar
// ("¡Capturaste a X!", "Cambios guardados") lo tiene que mostrar el Detalle.
// el formulario deja el mensaje aqui y el Detalle lo muestra y lo borra
object PokemonMessages {
    var pending: String? = null
}
