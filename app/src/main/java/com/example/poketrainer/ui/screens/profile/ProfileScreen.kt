package com.example.poketrainer.ui.screens.profile

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poketrainer.R
import com.example.poketrainer.data.remote.dto.TrainerDto
import com.example.poketrainer.ui.components.ConfirmDialog
import com.example.poketrainer.ui.components.ErrorView
import com.example.poketrainer.ui.components.InitialsAvatar
import com.example.poketrainer.ui.components.LoadingView
import com.example.poketrainer.ui.components.RegionDropdown
import com.example.poketrainer.ui.theme.PokeTrainerTheme

// la palabra que hay que escribir para poder borrar la cuenta
private const val DELETE_WORD = "ELIMINAR"

@Composable
fun ProfileScreen(
    onSessionClosed: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(state.sessionClosed) {
        if (state.sessionClosed) {
            // Toast porque la pantalla se va y un Snackbar ya no se veria en el login
            if (state.accountDeleted) {
                Toast.makeText(context, R.string.profile_deleted, Toast.LENGTH_LONG).show()
            }
            onSessionClosed()
        }
    }

    ProfileContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onRetry = viewModel::load,
        onNameChange = viewModel::onNameChange,
        onEmailChange = viewModel::onEmailChange,
        onRegionChange = viewModel::onRegionChange,
        onSave = viewModel::save,
        onLogout = viewModel::logout,
        onDeleteAccount = viewModel::deleteAccount,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileContent(
    state: ProfileUiState,
    snackbarHostState: SnackbarHostState,
    onRetry: () -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onSave: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                actions = {
                    IconButton(onClick = { confirmLogout = true }) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = stringResource(R.string.profile_logout))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            state.isLoading -> LoadingView(Modifier.padding(padding))
            state.loadError != null -> ErrorView(state.loadError, onAction = onRetry, modifier = Modifier.padding(padding))
            state.trainer != null -> ProfileForm(
                state = state,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
                onNameChange = onNameChange,
                onEmailChange = onEmailChange,
                onRegionChange = onRegionChange,
                onSave = onSave,
                onLogoutClick = { confirmLogout = true },
                onDeleteClick = { confirmDelete = true },
            )
        }
    }

    if (confirmLogout) {
        ConfirmDialog(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = stringResource(R.string.profile_logout_title),
            text = stringResource(R.string.profile_logout_text),
            confirmLabel = stringResource(R.string.profile_logout),
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
            onDismiss = { confirmLogout = false },
        )
    }

    if (confirmDelete) {
        DeleteAccountDialog(
            onConfirm = {
                confirmDelete = false
                onDeleteAccount()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ProfileForm(
    state: ProfileUiState,
    modifier: Modifier,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onSave: () -> Unit,
    onLogoutClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val trainer = state.trainer ?: return
    val enabled = !state.isSaving
    val nameError = state.fieldErrors["name"]
    val emailError = state.fieldErrors["email"]
    val regionError = state.fieldErrors["region"]

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialsAvatar(
                name = trainer.name,
                size = 64.dp,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
            Column(Modifier.padding(start = 16.dp)) {
                Text(trainer.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(R.string.profile_summary, trainer.email, state.pokemonCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.field_name)) },
            singleLine = true,
            enabled = enabled,
            isError = nameError != null,
            supportingText = if (nameError != null) {
                { Text(nameError) }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.field_email)) },
            singleLine = true,
            enabled = enabled,
            isError = emailError != null,
            supportingText = if (emailError != null) {
                { Text(emailError) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        RegionDropdown(
            selected = state.region,
            onSelected = onRegionChange,
            enabled = enabled,
            errorText = regionError,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = onSave,
            enabled = enabled && state.hasChanges,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.form_save_button))
            }
        }
        state.errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        OutlinedButton(onClick = onLogoutClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.profile_logout))
        }

        DangerZone(enabled = enabled, onDeleteClick = onDeleteClick)
    }
}

@Composable
private fun DangerZone(enabled: Boolean, onDeleteClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        colors = CardDefaults.outlinedCardColors(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.profile_danger_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Text(stringResource(R.string.profile_danger_text), style = MaterialTheme.typography.bodyMedium)
            TextButton(
                onClick = onDeleteClick,
                enabled = enabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(R.string.profile_delete))
            }
        }
    }
}

// el boton de eliminar solo se activa cuando escriben ELIMINAR tal cual
@Composable
private fun DeleteAccountDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    ConfirmDialog(
        icon = Icons.Outlined.DeleteForever,
        title = stringResource(R.string.profile_delete_title),
        text = stringResource(R.string.profile_delete_text),
        confirmLabel = stringResource(R.string.profile_delete_confirm),
        confirmEnabled = typed == DELETE_WORD,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        extraContent = {
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                placeholder = { Text(stringResource(R.string.profile_delete_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        },
    )
}

@Preview(showSystemUi = true)
@Composable
private fun ProfilePreview() {
    val trainer = TrainerDto(1, "Ash Ketchum", "ash@example.com", "Kanto", pokemonCount = 6)
    PokeTrainerTheme {
        ProfileContent(
            state = ProfileUiState(
                trainer = trainer,
                name = trainer.name,
                email = trainer.email,
                region = "Johto",
                isLoading = false,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onRetry = {}, onNameChange = {}, onEmailChange = {}, onRegionChange = {},
            onSave = {}, onLogout = {}, onDeleteAccount = {},
        )
    }
}
