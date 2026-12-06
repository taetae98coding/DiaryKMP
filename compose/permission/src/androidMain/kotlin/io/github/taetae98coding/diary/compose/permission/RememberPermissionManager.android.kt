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

// 요청은 composition이 소유한 launcher로만 시작할 수 있으므로 launcher 배선을 이 클래스 안에 둔다.
private class AndroidPermissionPlatform(
    private val context: Context,
    requestStore: PermissionRequestStore,
) : PermissionPlatform {
    var launcher: ActivityResultLauncher<Array<String>>? = null

    private val pendingResultMap = requestStore.pendingResultMap

    override suspend fun readIsGranted(permission: Permission): Boolean = context.isPermissionGranted(permission)

    override suspend fun requestPermission(permission: Permission): PermissionResult {
        val result =
            pendingResultMap[permission] ?: CompletableDeferred<Map<String, Boolean>>().also { deferred ->
                pendingResultMap[permission] = deferred
                checkNotNull(launcher).launch(permission.toAndroidPermissionList().toTypedArray())
            }

        return if (result.await().any { entry -> entry.value }) {
            PermissionResult.GRANTED
        } else {
            PermissionResult.DENIED
        }
    }

    // 시스템은 어느 권한의 결과인지 알려 주지 않으므로 돌려받은 권한 이름으로 요청을 되찾는다.
    fun onRequestResult(result: Map<String, Boolean>) {
        val permission =
            Permission.entries.firstOrNull { permission ->
                permission.toAndroidPermissionList().any { name -> name in result }
            } ?: return

        pendingResultMap.remove(permission)?.complete(result)
    }
}

// 시스템 권한 요청은 화면이 다시 만들어져도 응답을 기다리는 진행 중인 처리이므로, 다시 만들어진 화면의 launcher가 받은 응답을
// 같은 요청을 다시 기다리는 호출자에게 넘기도록 응답을 기다리는 요청을 화면 재생성보다 오래 남는 ViewModel에 둔다.
internal class PermissionRequestStore : ViewModel() {
    val pendingResultMap: MutableMap<Permission, CompletableDeferred<Map<String, Boolean>>> = mutableMapOf()
}
