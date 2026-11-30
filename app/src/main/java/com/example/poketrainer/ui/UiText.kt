package com.example.poketrainer.ui

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

// el ViewModel arma el texto con el id de strings.xml y la pantalla lo convierte,
// asi el ViewModel nunca necesita un Context
sealed interface UiText {
    data class Plain(val value: String) : UiText
    data class Res(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Plural(@param:PluralsRes val id: Int, val count: Int, val args: List<Any> = emptyList()) : UiText

    @Composable
    fun asString(): String = when (this) {
        is Plain -> value
        is Res -> stringResource(id, *args.toTypedArray())
        is Plural -> pluralStringResource(id, count, *args.toTypedArray())
    }

    // para cuando no estas en un @Composable, por ejemplo al mostrar un Snackbar
    fun asString(resources: Resources): String = when (this) {
        is Plain -> value
        is Res -> resources.getString(id, *args.toTypedArray())
        is Plural -> resources.getQuantityString(id, count, *args.toTypedArray())
    }
}
