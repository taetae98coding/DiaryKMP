package io.github.taetae98coding.diary.feature.login.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import io.github.taetae98coding.diary.compose.credential.PlatformSignInState
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsException
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsUserCancelException
import io.github.taetae98coding.diary.compose.credential.google.GoogleCredentialsException
import io.github.taetae98coding.diary.compose.credential.google.GoogleCredentialsUserCancelException
import io.github.taetae98coding.diary.core.model.authentication.AppleCredential
import io.github.taetae98coding.diary.core.model.authentication.GoogleCredential
import io.github.taetae98coding.diary.domain.account.usecase.SignInWithAppleUseCase
import io.github.taetae98coding.diary.domain.account.usecase.SignInWithGoogleUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
internal class LoginHomeViewModel(
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val signInWithAppleUseCase: SignInWithAppleUseCase,
) : ViewModel() {
    val uiState: StateFlow<LoginHomeUiState>
        field = MutableStateFlow(LoginHomeUiState())

    private val _effect = Channel<LoginHomeEffect>(Channel.BUFFERED)
    val effect: Flow<LoginHomeEffect> = _effect.receiveAsFlow()

    private val platformSignInState = PlatformSignInState()

    fun signInWithGoogle(platformSignIn: suspend () -> GoogleCredential) {
        startPlatformSignIn {
            try {
                val credential = platformSignInState.signIn(platformSignIn)
                signIn { signInWithGoogleUseCase(parameter = credential) }
            } catch (_: GoogleCredentialsUserCancelException) {
            } catch (_: GoogleCredentialsException) {
                _effect.send(LoginHomeEffect.SignInFailed)
            }
        }
    }

    fun signInWithApple(platformSignIn: suspend () -> AppleCredential) {
        startPlatformSignIn {
            try {
                val credential = platformSignInState.signIn(platformSignIn)
                signIn { signInWithAppleUseCase(parameter = credential) }
            } catch (_: AppleCredentialsUserCancelException) {
            } catch (_: AppleCredentialsException) {
                _effect.send(LoginHomeEffect.SignInFailed)
            }
        }
    }

    private fun startPlatformSignIn(block: suspend () -> Unit) {
        if (uiState.value.isInProgress) return

        viewModelScope.launch { block() }
    }

    private fun signIn(request: suspend () -> Result<Unit>) {
        if (uiState.value.isInProgress) return

        viewModelScope.launch {
            uiState.update { state -> state.copy(isInProgress = true) }
            try {
                request()
                    .onSuccess { _effect.send(LoginHomeEffect.SignInSucceeded) }
                    .onFailure { _effect.send(LoginHomeEffect.SignInFailed) }
            } finally {
                uiState.update { state -> state.copy(isInProgress = false) }
            }
        }
    }
}
