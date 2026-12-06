package io.github.taetae98coding.diary.feature.login.ui.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsManager
import io.github.taetae98coding.diary.compose.credential.google.GoogleCredentialsManager

@Composable
internal fun LoginHomeScreen(
    navigateUp: () -> Unit,
    googleCredentialsManager: GoogleCredentialsManager,
    appleCredentialsManager: AppleCredentialsManager,
    viewModel: LoginHomeViewModel,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LoginHomeScreenEffect(
        effect = viewModel.effect,
        navigateUp = navigateUp,
        snackbarHostState = snackbarHostState,
    )

    LoginHomeScaffold(
        onEvent = { event ->
            when (event) {
                is LoginHomeScaffoldEvent.ClickNavigateUp -> {
                    navigateUp()
                }

                is LoginHomeScaffoldEvent.ClickGoogleSignIn -> {
                    viewModel.signInWithGoogle(platformSignIn = googleCredentialsManager::signIn)
                }

                is LoginHomeScaffoldEvent.ClickAppleSignIn -> {
                    viewModel.signInWithApple(platformSignIn = { appleCredentialsManager.signIn().credential })
                }
            }
        },
        modifier = modifier,
        uiStateProvider = { uiState },
        snackbarHostState = snackbarHostState,
    )
}
