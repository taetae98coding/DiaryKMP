package io.github.taetae98coding.diary.feature.account.ui.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.github.taetae98coding.diary.compose.credential.PlatformSignInState
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsException
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsUserCancelException
import io.github.taetae98coding.diary.compose.credential.apple.AppleSignInResult
import io.github.taetae98coding.diary.core.model.authentication.AppleAuthorization
import io.github.taetae98coding.diary.domain.account.usecase.CheckAppleReauthenticationRequiredUseCase
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.sync.usecase.DeleteAccountUseCase
import io.github.taetae98coding.diary.logger.console.api.ConsoleLog
import io.github.taetae98coding.diary.logger.core.DiaryLogger
import io.github.taetae98coding.diary.logger.crashlytics.api.CrashlyticsLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
internal class ProfileDeleteViewModel(
    @Assisted private val savedStateHandle: SavedStateHandle,
    private val checkAppleReauthenticationRequiredUseCase: CheckAppleReauthenticationRequiredUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(ProfileDeleteViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): ProfileDeleteViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): ProfileDeleteViewModel
    }

    val uiState: StateFlow<ProfileDeleteUiState>
        field =
        MutableStateFlow(
            ProfileDeleteUiState(isConfirmVisible = savedStateHandle[KEY_IS_CONFIRM_VISIBLE] ?: false),
        )

    private val _effect = Channel<ProfileDeleteEffect>(Channel.BUFFERED)
    val effect: Flow<ProfileDeleteEffect> = _effect.receiveAsFlow()

    private var isDeleting = false

    private val platformSignInState = PlatformSignInState()
    private var appleAuthorizationJob: Job? = null

    fun showConfirm() {
        if (uiState.value.isInProgress) return

        updateConfirmVisible(isConfirmVisible = true)
    }

    fun dismissConfirm() {
        if (uiState.value.isInProgress) return

        appleAuthorizationJob?.cancel()
        updateConfirmVisible(isConfirmVisible = false)
    }

    // Apple 재인증 동안에는 다이얼로그를 진행 중으로 두지 않으므로, 판정이 끝나면 요청만 보내고 진행 중을 푼다.
    fun confirmDelete() {
        if (uiState.value.isInProgress) return
        appleAuthorizationJob?.cancel()
        uiState.update { state -> state.copy(isInProgress = true) }
        saveConfirmVisible()

        viewModelScope.launch {
            try {
                checkAppleReauthenticationRequiredUseCase()
                    .onSuccess { isRequired ->
                        if (isRequired) {
                            // Apple 로그인 흐름 중 앱이 다시 시작되면 흐름이 중단되므로, 종료 뒤 복원할 때는 다이얼로그를 닫힌 상태로 둔다.
                            // 흐름이 끝나 다시 판단하거나 탈퇴를 요청하면 saveConfirmVisible이 열린 상태로 되돌린다.
                            savedStateHandle[KEY_IS_CONFIRM_VISIBLE] = false
                            _effect.send(ProfileDeleteEffect.RequestAppleAuthorization)
                        } else {
                            isDeleting = true
                            try {
                                deleteAccountUseCase(parameter = null).onFailure { fail() }
                            } finally {
                                isDeleting = false
                            }
                        }
                    }.onFailure { fail() }
            } finally {
                endProgress()
            }
        }
    }

    // 요청을 받기 전에 다이얼로그가 닫혔으면 흐름을 열지 않는다. 새 흐름을 열거나 탈퇴를 다시 고르면 이전 흐름은 취소되어 결과를 반영하지 않는다.
    fun authorizeApple(platformSignIn: suspend () -> AppleSignInResult) {
        if (!uiState.value.isConfirmVisible) return

        appleAuthorizationJob?.cancel()
        appleAuthorizationJob =
            viewModelScope.launch {
                val authorization =
                    try {
                        platformSignInState.signIn(platformSignIn).authorization
                    } catch (_: AppleCredentialsUserCancelException) {
                        endAppleAuthorization()
                        return@launch
                    } catch (exception: AppleCredentialsException) {
                        reportAppleReauthenticationFailure(throwable = exception)
                        failAppleAuthorizationWithoutCode()
                        return@launch
                    }

                if (authorization == null) {
                    failAppleAuthorizationWithoutCode()
                } else {
                    delete(appleAuthorization = authorization)
                }
            }
    }

    fun delete(appleAuthorization: AppleAuthorization) {
        if (isDeleting) return
        isDeleting = true
        uiState.update { state -> state.copy(isInProgress = true) }
        saveConfirmVisible()

        viewModelScope.launch {
            try {
                deleteAccountUseCase(parameter = appleAuthorization).onFailure { fail() }
            } finally {
                isDeleting = false
                endProgress()
            }
        }
    }

    // Apple 재인증이 인가 코드 없이 끝나면 탈퇴 대기로 돌아간다.
    fun endAppleAuthorization() {
        if (isDeleting) return

        endProgress()
        updateConfirmVisible(isConfirmVisible = false)
    }

    fun failAppleAuthorizationWithoutCode() {
        endAppleAuthorization()
        viewModelScope.launch { _effect.send(ProfileDeleteEffect.DeleteFailed) }
    }

    private suspend fun fail() {
        updateConfirmVisible(isConfirmVisible = false)
        _effect.send(ProfileDeleteEffect.DeleteFailed)
    }

    private fun endProgress() {
        uiState.update { state -> state.copy(isInProgress = false) }
    }

    private fun saveConfirmVisible() {
        savedStateHandle[KEY_IS_CONFIRM_VISIBLE] = uiState.value.isConfirmVisible
    }

    private fun updateConfirmVisible(isConfirmVisible: Boolean) {
        savedStateHandle[KEY_IS_CONFIRM_VISIBLE] = isConfirmVisible
        uiState.update { state -> state.copy(isConfirmVisible = isConfirmVisible) }
    }

    private companion object {
        const val KEY_IS_CONFIRM_VISIBLE = "isConfirmVisible"
    }
}

private const val APPLE_REAUTHENTICATION = "AppleReauthentication"

// Apple 재인증은 UseCase 밖의 플랫폼 로그인 흐름이라 UseCase가 남기는 실패 로그를 같은 형식으로 직접 남긴다.
// 배포 빌드의 난독화로 바뀌지 않도록 기능 이름은 클래스 이름이 아니라 고정된 문자열로 담는다.
private fun reportAppleReauthenticationFailure(throwable: Throwable) {
    DiaryLogger.log(log = ConsoleLog(tag = APPLE_REAUTHENTICATION, message = "실패", throwable = throwable))
    DiaryLogger.log(log = CrashlyticsLog(message = "$APPLE_REAUTHENTICATION 실패", throwable = throwable))
}
