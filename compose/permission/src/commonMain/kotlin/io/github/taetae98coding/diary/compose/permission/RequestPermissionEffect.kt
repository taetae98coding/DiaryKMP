package io.github.taetae98coding.diary.compose.permission

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import io.github.taetae98coding.diary.core.permission.Permission
import io.github.taetae98coding.diary.core.permission.PermissionManager
import io.github.taetae98coding.diary.core.permission.PermissionResult

@Composable
public fun RequestPermissionEffect(
    permission: Permission,
    onResult: (PermissionResult) -> Unit,
    permissionManager: PermissionManager = rememberPermissionManager(),
) {
    val currentOnResult by rememberUpdatedState(onResult)
    var isAnswered by retain(permission) { mutableStateOf(false) }

    // 응답을 받기 전에 화면이 다시 만들어지면 같은 요청을 다시 기다린다. 이미 띄운 요청은 다시 띄우지 않고 그 응답을 받는다.
    LaunchedEffect(permissionManager, permission) {
        if (isAnswered) return@LaunchedEffect

        val result = permissionManager.request(permission)
        isAnswered = true
        currentOnResult(result)
    }
}
