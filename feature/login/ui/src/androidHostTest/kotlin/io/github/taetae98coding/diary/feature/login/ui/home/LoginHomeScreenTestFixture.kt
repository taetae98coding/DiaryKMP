package io.github.taetae98coding.diary.feature.login.ui.home

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsException
import io.github.taetae98coding.diary.compose.credential.apple.AppleCredentialsManager
import io.github.taetae98coding.diary.compose.credential.google.GoogleCredentialsException
import io.github.taetae98coding.diary.compose.credential.google.GoogleCredentialsManager
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.testing.authentication.googleCredentialIdToken
import io.github.taetae98coding.diary.domain.account.usecase.SignInWithAppleUseCase
import io.github.taetae98coding.diary.domain.account.usecase.SignInWithGoogleUseCase
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

internal const val DEFAULT_GOOGLE_BUTTON_DESCRIPTION: String = "Sign in with Google"
internal const val DEFAULT_APPLE_BUTTON_DESCRIPTION: String = "Sign in with Apple"
internal const val DEFAULT_SIGN_IN_FAILED_MESSAGE: String = "Sign-in failed."
internal const val DEFAULT_NAVIGATE_UP_DESCRIPTION: String = "Navigate up"
internal const val KOREAN_GOOGLE_BUTTON_DESCRIPTION: String = "Google로 로그인"
internal const val KOREAN_APPLE_BUTTON_DESCRIPTION: String = "Apple로 로그인"
internal const val KOREAN_SIGN_IN_FAILED_MESSAGE: String = "로그인에 실패했습니다."

internal fun screenTestViewModel(
    effect: Flow<LoginHomeEffect> = emptyFlow(),
    uiState: MutableStateFlow<LoginHomeUiState> = MutableStateFlow(LoginHomeUiState()),
): LoginHomeViewModel {
    val viewModel = mockk<LoginHomeViewModel>(relaxUnitFun = true)
    every { viewModel.uiState } returns uiState
    every { viewModel.effect } returns effect
    return viewModel
}

// 플랫폼 로그인 흐름은 ViewModel이 진행하므로, 흐름을 확인하는 화면 테스트는 UseCase만 바꿔 끼운 실제 ViewModel을 쓴다.
internal class LoginHomeTestFixture(
    googleResult: suspend () -> Result<Unit> = { Result.success(Unit) },
    appleResult: suspend () -> Result<Unit> = { Result.success(Unit) },
) {
    val googleUseCase: SignInWithGoogleUseCase = mockk()
    val appleUseCase: SignInWithAppleUseCase = mockk()

    init {
        coEvery { googleUseCase(parameter = any()) } coAnswers { googleResult() }
        coEvery { appleUseCase(parameter = any()) } coAnswers { appleResult() }
    }

    val viewModel: LoginHomeViewModel = LoginHomeViewModel(signInWithGoogleUseCase = googleUseCase, signInWithAppleUseCase = appleUseCase)
}

internal fun mockGoogleCredentialsManager(): GoogleCredentialsManager = mockk()

internal fun mockAppleCredentialsManager(): AppleCredentialsManager = mockk()

internal fun ComposeContentTestRule.setLoginHomeScreen(
    viewModel: LoginHomeViewModel,
    googleCredentialsManager: GoogleCredentialsManager = mockk(),
    appleCredentialsManager: AppleCredentialsManager = mockk(),
    navigateUp: () -> Unit = {},
) {
    setContent {
        DiaryTheme {
            LoginHomeScreen(
                navigateUp = navigateUp,
                viewModel = viewModel,
                googleCredentialsManager = googleCredentialsManager,
                appleCredentialsManager = appleCredentialsManager,
            )
        }
    }
}

internal fun ComposeContentTestRule.assertGoogleCredentialFailureMessage(
    buttonDescription: String,
    expectedMessage: String,
) {
    val fixture = LoginHomeTestFixture()
    val googleCredentialsManager = mockGoogleCredentialsManager()
    coEvery { googleCredentialsManager.signIn() } throws GoogleCredentialsException()
    setLoginHomeScreen(viewModel = fixture.viewModel, googleCredentialsManager = googleCredentialsManager)

    onNodeWithContentDescription(buttonDescription).performClick()
    waitForIdle()

    coVerify(exactly = 1) { googleCredentialsManager.signIn() }
    onNodeWithText(expectedMessage).assertExists()
    onNodeWithContentDescription(buttonDescription).assertExists()
}

internal fun ComposeContentTestRule.assertAppleCredentialFailureMessage(
    buttonDescription: String,
    expectedMessage: String,
) {
    val fixture = LoginHomeTestFixture()
    val appleCredentialsManager = mockAppleCredentialsManager()
    coEvery { appleCredentialsManager.signIn() } throws AppleCredentialsException()
    setLoginHomeScreen(viewModel = fixture.viewModel, appleCredentialsManager = appleCredentialsManager)

    onNodeWithContentDescription(buttonDescription).performClick()
    waitForIdle()

    coVerify(exactly = 1) { appleCredentialsManager.signIn() }
    onNodeWithText(expectedMessage).assertExists()
    onNodeWithContentDescription(buttonDescription).assertExists()
}

internal fun ComposeContentTestRule.assertAppSignInFailureMessage(
    buttonDescription: String,
    expectedMessage: String,
) {
    val credential = Arb.googleCredentialIdToken().next()
    val fixture = LoginHomeTestFixture(googleResult = { Result.failure(IllegalStateException("sign in")) })
    val googleCredentialsManager = mockGoogleCredentialsManager()
    coEvery { googleCredentialsManager.signIn() } returns credential
    setLoginHomeScreen(viewModel = fixture.viewModel, googleCredentialsManager = googleCredentialsManager)

    onNodeWithContentDescription(buttonDescription).performClick()
    waitForIdle()

    coVerify(exactly = 1) { fixture.googleUseCase(parameter = credential) }
    onNodeWithText(expectedMessage).assertExists()
    onNodeWithContentDescription(buttonDescription).assertExists()
}

internal fun ComposeContentTestRule.assertNoAppSignInRequest(
    buttonDescription: String,
    googleFailure: Throwable = GoogleCredentialsException(),
    appleFailure: Throwable = AppleCredentialsException(),
) {
    val fixture = LoginHomeTestFixture()
    val googleCredentialsManager = mockGoogleCredentialsManager()
    val appleCredentialsManager = mockAppleCredentialsManager()
    coEvery { googleCredentialsManager.signIn() } throws googleFailure
    coEvery { appleCredentialsManager.signIn() } throws appleFailure
    setLoginHomeScreen(
        viewModel = fixture.viewModel,
        googleCredentialsManager = googleCredentialsManager,
        appleCredentialsManager = appleCredentialsManager,
    )

    onNodeWithContentDescription(buttonDescription).performClick()
    waitForIdle()

    coVerify(exactly = 0) { fixture.googleUseCase(parameter = any()) }
    coVerify(exactly = 0) { fixture.appleUseCase(parameter = any()) }
}
