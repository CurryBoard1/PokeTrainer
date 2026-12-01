package com.example.poketrainer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CatchingPokemon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.poketrainer.R
import com.example.poketrainer.ui.theme.PokeTrainerTheme

// para liberar, cerrar sesion, descartar cambios y eliminar cuenta.
// extraContent es para el campo de "ELIMINAR" del perfil
@Composable
fun ConfirmDialog(
    icon: ImageVector,
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    extraContent: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(icon, contentDescription = null) },
        title = { Text(title) },
        text = {
            if (extraContent == null) {
                Text(text)
            } else {
                Column {
                    Text(text)
                    extraContent()
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = confirmEnabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Preview
@Composable
private fun ConfirmDialogPreview() {
    PokeTrainerTheme {
        ConfirmDialog(
            icon = Icons.Outlined.CatchingPokemon,
            title = "¿Liberar a Bulbasaur?",
            text = "Ya no va a estar en tu equipo.",
            confirmLabel = "Liberar",
            onConfirm = {},
            onDismiss = {},
        )
    }
}
