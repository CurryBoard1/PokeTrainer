package com.example.poketrainer.ui.screens.pokemon

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.PokemonDto
import com.example.poketrainer.ui.components.ConfirmDialog
import com.example.poketrainer.ui.components.ErrorView
import com.example.poketrainer.ui.components.LevelBadge
import com.example.poketrainer.ui.components.LoadingView
import com.example.poketrainer.ui.components.PokemonSprite
import com.example.poketrainer.ui.components.TypeChipRow
import com.example.poketrainer.ui.theme.PokeTrainerTheme

// tipos que salen como chips para no escribirlos a mano
private val SuggestedTypes = listOf("fire", "water", "grass", "electric", "normal", "psychic", "bug", "poison", "flying")

// editId = null es Capturar. onSaved recibe el id del pokemon guardado
@Composable
fun PokemonFormScreen(
    editId: Int?,
    onClose: () -> Unit,
    onSaved: (Int) -> Unit,
    viewModel: PokemonFormViewModel = viewModel(factory = PokemonFormViewModel.factory(editId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedPokemonId) {
        val id = state.savedPokemonId
        if (id != null) onSaved(id)
    }
    LaunchedEffect(state.mustClose) {
        if (state.mustClose) onClose()
    }

    PokemonFormContent(
        state = state,
        onClose = onClose,
        onRetryLoad = { if (editId != null) viewModel.loadPokemon(editId) },
        onNombreChange = viewModel::onNombreChange,
        onTipoChange = viewModel::onTipoChange,
        onNivelChange = viewModel::onNivelChange,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonFormContent(
    state: PokemonFormUiState,
    onClose: () -> Unit,
    onRetryLoad: () -> Unit,
    onNombreChange: (String) -> Unit,
    onTipoChange: (String) -> Unit,
    onNivelChange: (Int) -> Unit,
    onSave: () -> Unit,
) {
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    val hasChanges = state.isEdit && state.hasChanges
    // la X, el boton atras y el gesto pasan por aqui
    val tryClose: () -> Unit = {
        if (hasChanges) {
            showDiscard = true
        } else {
            onClose()
        }
    }
    BackHandler(enabled = hasChanges) { showDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isEdit) R.string.form_edit_title else R.string.form_capture_title))
                },
                navigationIcon = {
                    IconButton(onClick = tryClose) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.form_close))
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoadingPokemon -> LoadingView(Modifier.padding(padding))
            state.loadError != null -> ErrorView(
                message = state.loadError,
                // si ya no existe (404) no tiene caso reintentar
                onAction = if (state.loadErrorCode == 404) onClose else onRetryLoad,
                actionLabel = if (state.loadErrorCode == 404) R.string.action_back else R.string.action_retry,
                modifier = Modifier.padding(padding),
            )
            else -> FormFields(
                state = state,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
                onNombreChange = onNombreChange,
                onTipoChange = onTipoChange,
                onNivelChange = onNivelChange,
                onSave = onSave,
            )
        }
    }

    if (showDiscard) {
        ConfirmDialog(
            icon = Icons.Outlined.Edit,
            title = stringResource(R.string.form_discard_title),
            text = stringResource(R.string.form_discard_text),
            confirmLabel = stringResource(R.string.form_discard_confirm),
            onConfirm = {
                showDiscard = false
                onClose()
            },
            onDismiss = { showDiscard = false },
        )
    }
}

@Composable
private fun FormFields(
    state: PokemonFormUiState,
    modifier: Modifier,
    onNombreChange: (String) -> Unit,
    onTipoChange: (String) -> Unit,
    onNivelChange: (Int) -> Unit,
    onSave: () -> Unit,
) {
    val enabled = !state.isLoading
    val modified = stringResource(R.string.form_modified)
    val nombreError = state.fieldErrors["nombre"]
    val tipoError = state.fieldErrors["tipo"]
    val nivelError = state.fieldErrors["nivel"]
    // abajo del campo sale el error y si no hay, "Modificado" cuando se cambio
    val nombreSupport = nombreError ?: if (state.nombreChanged) modified else null
    val tipoSupport = tipoError ?: if (state.tipoChanged) modified else null

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PreviewCard(state)

        OutlinedTextField(
            value = state.nombre,
            onValueChange = onNombreChange,
            label = { Text(stringResource(R.string.form_name)) },
            singleLine = true,
            enabled = enabled,
            isError = nombreError != null,
            supportingText = if (nombreSupport != null) {
                { Text(nombreSupport) }
            } else {
                null
            },
            trailingIcon = {
                if (state.nombre.isNotEmpty() && enabled) {
                    IconButton(onClick = { onNombreChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.form_clear))
                    }
                }
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )

        if (!state.isEdit) PokeApiNotice()

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.tipo,
                onValueChange = onTipoChange,
                label = { Text(stringResource(R.string.form_type)) },
                placeholder = { Text(stringResource(R.string.form_type_hint)) },
                singleLine = true,
                enabled = enabled,
                isError = tipoError != null,
                supportingText = if (tipoSupport != null) {
                    { Text(tipoSupport) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SuggestedTypes.forEach { type ->
                    SuggestionChip(onClick = { onTipoChange(type) }, label = { Text(type) }, enabled = enabled)
                }
            }
        }

        LevelSection(state, enabled, nivelError, onNivelChange)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onSave,
                enabled = enabled && (!state.isEdit || state.hasChanges),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                if (state.isLoading) {
                    // capturar puede tardar unos segundos porque el server consulta pokeapi
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(if (state.isEdit) R.string.form_save_button else R.string.form_capture_button))
                }
            }
            if (state.isEdit && state.hasChanges) {
                Text(
                    text = pluralStringResource(R.plurals.form_pending_changes, state.changesCount, state.changesCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// se va actualizando mientras escribes
@Composable
private fun PreviewCard(state: PokemonFormUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // al capturar todavia no hay sprite, sale la pokebola
            PokemonSprite(state.original?.spriteUrl, contentDescription = null, size = 72.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = state.nombre.ifBlank { stringResource(R.string.form_name) },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.nombre.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                )
                val tipos = state.tipo.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (tipos.isNotEmpty()) TypeChipRow(tipos)
            }
            LevelBadge(state.nivel)
        }
    }
}

@Composable
private fun PokeApiNotice() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null)
            Text(stringResource(R.string.form_pokeapi_info), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// capturar: solo el slider. editar: tarjeta con slider y botones -1 / +1 / +5
@Composable
private fun LevelSection(
    state: PokemonFormUiState,
    enabled: Boolean,
    error: String?,
    onNivelChange: (Int) -> Unit,
) {
    val content = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.form_level),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                val original = state.original
                if (original != null && state.nivelChanged) {
                    LevelBadge(stringResource(R.string.form_level_change, original.nivel, state.nivel))
                } else {
                    LevelBadge(state.nivel)
                }
            }
            Slider(
                value = state.nivel.toFloat(),
                onValueChange = { onNivelChange(it.toInt()) },
                valueRange = MIN_LEVEL.toFloat()..MAX_LEVEL.toFloat(),
                steps = MAX_LEVEL - MIN_LEVEL - 1,
                enabled = enabled,
            )
            if (state.isEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-1, 1, 5).forEach { delta ->
                        OutlinedButton(
                            onClick = { onNivelChange(state.nivel + delta) },
                            enabled = enabled && (state.nivel + delta) in MIN_LEVEL..MAX_LEVEL,
                        ) {
                            Text(if (delta > 0) "+$delta" else "$delta")
                        }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }

    if (state.isEdit) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Box(Modifier.padding(16.dp)) { content() }
        }
    } else {
        content()
    }
}

@Preview(showSystemUi = true)
@Composable
private fun CapturePreview() {
    PokeTrainerTheme {
        PokemonFormContent(
            state = PokemonFormUiState(nombre = "Pikachu", tipo = "electric", nivel = 12),
            onClose = {}, onRetryLoad = {}, onNombreChange = {}, onTipoChange = {}, onNivelChange = {}, onSave = {},
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun EditPreview() {
    val original = PokemonDto(1, 1, "Bulbasaur", "grass,poison", 5, null)
    PokeTrainerTheme {
        PokemonFormContent(
            state = PokemonFormUiState(isEdit = true, original = original, nombre = "Bulbasaur", tipo = "grass,poison", nivel = 16),
            onClose = {}, onRetryLoad = {}, onNombreChange = {}, onTipoChange = {}, onNivelChange = {}, onSave = {},
        )
    }
}
