package io.github.taetae98coding.diary.core.permission

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// rememberPermissionManager()가 화면마다 플랫폼을 새로 만들므로, 서로 다른 화면이 함께 요청해도 하나씩 띄우도록 차례를 프로세스에 하나만 둔다.
// Mutex는 기다린 순서대로 차례를 넘긴다. Android는 화면이 다시 만들어져도 차례가 이어져야 해서 launcher의 응답으로 차례를 따로 넘긴다.
private val requestTurn = Mutex()

// 요청한 화면이 사라져도 띄운 시스템 요청은 남으므로, 다음 요청이 겹쳐 뜨지 않게 응답을 받을 때까지 차례를 쥔다.
internal suspend fun PermissionPlatform.requestInTurn(
    permission: Permission,
    request: suspend () -> PermissionResult,
): PermissionResult =
    requestTurn.withLock {
        withContext(NonCancellable) {
            if (readIsGranted(permission)) PermissionResult.ALREADY_GRANTED else request()
        }
    }
