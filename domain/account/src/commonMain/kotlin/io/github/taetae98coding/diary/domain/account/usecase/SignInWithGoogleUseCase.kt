package io.github.taetae98coding.diary.domain.account.usecase

import dev.zacsweers.metro.Inject
import io.github.taetae98coding.diary.core.model.authentication.GoogleCredential
import io.github.taetae98coding.diary.core.model.authentication.LoginProvider
import io.github.taetae98coding.diary.domain.account.repository.LoginProviderRepository
import io.github.taetae98coding.diary.domain.account.repository.SessionRepository
import io.github.taetae98coding.diary.domain.core.UseCase
import io.github.taetae98coding.diary.logger.console.api.ConsoleLog
import io.github.taetae98coding.diary.logger.core.DiaryLogger
import io.github.taetae98coding.diary.logger.crashlytics.api.logCrashlyticsFailure
import kotlinx.coroutines.CancellationException

@Inject
public class SignInWithGoogleUseCase internal constructor(
    private val sessionRepository: SessionRepository,
    private val loginProviderRepository: LoginProviderRepository,
) : UseCase<GoogleCredential, Unit>() {
    override suspend fun execute(parameter: GoogleCredential) {
        sessionRepository.create(credential = parameter)
        // 세션 설정까지 끝난 로그인은 수단 기록에 실패해도 성공으로 처리한다.
        try {
            loginProviderRepository.set(provider = LoginProvider.GOOGLE)
        } catch (exception: CancellationException) {
            throw exception
        } catch (throwable: Throwable) {
            DiaryLogger.log(log = ConsoleLog(tag = FEATURE_NAME, message = "로그인 수단 기록 실패", throwable = throwable))
        }
    }

    override fun onFailure(throwable: Throwable) {
        DiaryLogger.logCrashlyticsFailure(name = FEATURE_NAME, throwable = throwable)
    }
}

private const val FEATURE_NAME = "SignInWithGoogleUseCase"
