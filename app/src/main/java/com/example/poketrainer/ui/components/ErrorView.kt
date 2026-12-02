package com.example.poketrainer.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.poketrainer.R
import com.example.poketrainer.ui.UiText
import com.example.poketrainer.ui.theme.PokeTrainerTheme

// message es el de UiState.Error. normalmente onAction vuelve a cargar,
// pero en un 404 pasa actionLabel = R.string.action_back y onAction = regresar
@Composable
fun ErrorView(
    message: UiText,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    @StringRes actionLabel: Int = R.string.action_retry,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(64.dp),
        )
        Text(
            text = message.asString(),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(onClick = onAction) {
            Text(stringResource(actionLabel))
        }
    }
}

@Preview(showBackground = true, heightDp = 320)
@Composable
private fun ErrorViewPreview() {
    PokeTrainerTheme {
        ErrorView(message = UiText.Res(R.string.error_sin_conexion), onAction = {})
    }
}
