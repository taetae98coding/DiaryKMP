package io.github.taetae98coding.diary.compose.credential

import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job

// 새 흐름을 열면 진행 중이던 흐름을 취소해, 결과를 받는 흐름이 언제나 가장 최근에 연 하나가 되게 한다.
public class PlatformSignInState {
    private var signInJob: Job? = null

    public suspend fun <T> signIn(block: suspend () -> T): T {
        val job = currentCoroutineContext().job
        signInJob?.cancel()
        signInJob = job

        return try {
            block()
        } finally {
            if (signInJob === job) signInJob = null
        }
    }

    public fun cancel() {
        signInJob?.cancel()
    }
}
