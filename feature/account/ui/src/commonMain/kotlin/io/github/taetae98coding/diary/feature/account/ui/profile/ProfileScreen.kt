package io.github.taetae98coding.diary.feature.account.ui.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsManager

@Composable
internal fun ProfileScreen(
    navigateUp: () -> Unit,
    navigateToProfileImageEdit: () -> Unit,
    appleCredentialsManager: AppleCredentialsManager,
    accountViewModel: ProfileAccountViewModel,
    deleteViewModel: ProfileDeleteViewModel,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val deleteUiState by deleteViewModel.uiState.collectAsStateWithLifecycle()

    ProfileGuestEffect(navigateUp = navigateUp, accountUiState = accountViewModel.uiState)
    ProfileDeleteEffect(
        requestAppleAuthorization = { deleteViewModel.authorizeApple(platformSignIn = appleCredentialsManager::signIn) },
        snackbarHostState = snackbarHostState,
        effect = deleteViewModel.effect,
    )

    ProfileScaffold(
        onEvent = { event ->
            when (event) {
                is ProfileScaffoldEvent.ClickNavigateUp -> navigateUp()
                is ProfileScaffoldEvent.ClickChangeProfileImage -> navigateToProfileImageEdit()
                is ProfileScaffoldEvent.ClickDeleteAccount -> deleteViewModel.showConfirm()
                is ProfileScaffoldEvent.CancelDeleteAccount -> deleteViewModel.dismissConfirm()
                is ProfileScaffoldEvent.ConfirmDeleteAccount -> deleteViewModel.confirmDelete()
            }
        },
        modifier = modifier,
        deleteUiStateProvider = { deleteUiState },
        snackbarHostState = snackbarHostState,
    )
}
