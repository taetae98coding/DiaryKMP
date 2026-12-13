package io.github.taetae98coding.diary.compose.permission

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.taetae98coding.diary.core.permission.Permission
import io.github.taetae98coding.diary.core.permission.PermissionManager
import io.github.taetae98coding.diary.core.permission.PermissionPlatform
import io.github.taetae98coding.diary.core.permission.PermissionResult
import io.github.taetae98coding.diary.core.permission.isPermissionGranted
import io.github.taetae98coding.diary.core.permission.toAndroidPermissionList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred

@Composable
public actual fun rememberPermissionManager(): PermissionManager {
    val context = LocalContext.current
    val requestStore = viewModel { PermissionRequestStore() }
    val platform = remember(context, requestStore) { AndroidPermissionPlatform(context = context, requestStore = requestStore) }
    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions(),
            onResult = platform::onRequestResult,
        )

    SideEffect(platform, launcher) {
        platform.launcher = launcher
    }

    return remember(platform) { PermissionManager(platform = platform) }
}

// 시스템은 진행 중인 권한 요청이 있으면 새 요청을 표시하지 않고 빈 결과를 돌려준다. 앱 시작 때 알림 권한과 첫 화면의 위치 권한처럼
// 서로 다른 화면이 함께 요청해도 모두 표시되도록, 프로세스 전체에서 마지막으로 띄운 요청이 응답을 받은 뒤에 다음 요청을 띄운다.
// 차례는 요청한 코루틴이 아니라 띄운 요청의 응답으로 끝나므로, 응답을 기다리던 화면이 다시 만들어져도 다음 요청이 앞질러 뜨지 않는다.
// 요청과 응답은 모두 메인 스레드에서 오가므로 잠금 없이 읽고 쓴다.
private var launchedResult: Deferred<Map<String, Boolean>>? = null

// 요청은 composition이 소유한 launcher로만 시작할 수 있으므로 launcher 배선을 이 클래스 안에 둔다.
private class AndroidPermissionPlatform(
    private val context: Context,
    private val requestStore: PermissionRequestStore,
) : PermissionPlatform {
    var launcher: ActivityResultLauncher<Array<String>>? = null

    private val pendingResultMap = requestStore.pendingResultMap

    override suspend fun readIsGranted(permission: Permission): Boolean = context.isPermissionGranted(permission)

    override suspend fun requestPermission(permission: Permission): PermissionResult = pendingResultMap[permission]?.await()?.toPermissionResult() ?: requestInTurn(permission = permission)

    private suspend fun requestInTurn(permission: Permission): PermissionResult {
        var previous = launchedResult
        while (previous != null && previous.isActive) {
            previous.join()
            previous = launchedResult
        }

        if (context.isPermissionGranted(permission)) return PermissionResult.ALREADY_GRANTED

        val deferred = CompletableDeferred<Map<String, Boolean>>()
        pendingResultMap[permission] = deferred
        launchedResult = deferred
        requestStore.launchedPermission = permission
        checkNotNull(launcher).launch(permission.toAndroidPermissionList().toTypedArray())

        return deferred.await().toPermissionResult()
    }

    // 시스템은 어느 권한의 결과인지 알려 주지 않으므로 돌려받은 권한 이름으로 요청을 되찾는다.
    // 요청을 표시하지 못해 권한 이름 없이 빈 결과가 오면 마지막으로 띄운 요청의 결과로 보아 거부로 끝낸다.
    fun onRequestResult(result: Map<String, Boolean>) {
        val permission =
            Permission.entries.firstOrNull { permission ->
                permission.toAndroidPermissionList().any { name -> name in result }
            } ?: requestStore.launchedPermission ?: return

        pendingResultMap.remove(permission)?.complete(result)
    }
}

private fun Map<String, Boolean>.toPermissionResult(): PermissionResult =
    if (any { entry -> entry.value }) {
        PermissionResult.GRANTED
    } else {
        PermissionResult.DENIED
    }

// 시스템 권한 요청은 화면이 다시 만들어져도 응답을 기다리는 진행 중인 처리이므로, 다시 만들어진 화면의 launcher가 받은 응답을
// 같은 요청을 다시 기다리는 호출자에게 넘기도록 응답을 기다리는 요청을 화면 재생성보다 오래 남는 ViewModel에 둔다.
internal class PermissionRequestStore : ViewModel() {
    val pendingResultMap: MutableMap<Permission, CompletableDeferred<Map<String, Boolean>>> = mutableMapOf()
    var launchedPermission: Permission? = null

    // 응답을 받기 전에 화면이 사라지면 그 응답은 오지 않으므로, 차례를 기다리는 다른 화면의 요청이 막히지 않게 끝낸다.
    override fun onCleared() {
        pendingResultMap.values.forEach { deferred -> deferred.cancel() }
        pendingResultMap.clear()
    }
}
