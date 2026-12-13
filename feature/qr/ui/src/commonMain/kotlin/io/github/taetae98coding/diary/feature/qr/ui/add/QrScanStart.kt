package io.github.taetae98coding.diary.feature.qr.ui.add

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import io.github.taetae98coding.diary.core.permission.Permission
import io.github.taetae98coding.diary.core.permission.PermissionManager
import io.github.taetae98coding.diary.core.permission.PermissionResult
import kotlinx.coroutines.flow.StateFlow

internal suspend fun startQrScan(
    permissionManager: PermissionManager,
    requiresCameraPermission: Boolean,
    onGranted: () -> Unit,
    onDenied: () -> Unit,
) {
    if (!requiresCameraPermission) {
        onGranted()
        return
    }

    when (permissionManager.request(Permission.CAMERA)) {
        PermissionResult.ALREADY_GRANTED, PermissionResult.GRANTED -> onGranted()
        PermissionResult.DENIED -> onDenied()
    }
}

internal interface QrScanWaitingOwner {
    val isScanWaiting: StateFlow<Boolean>

    fun markScanWaiting()

    fun clearScanWaiting()
}

@Stable
internal class QrScanStarter(
    private val permissionManager: PermissionManager,
    private val waitingOwner: QrScanWaitingOwner,
    private val requiresCameraPermission: Boolean,
) {
    private var isStarting = false

    suspend fun startIfIdle(
        onGranted: () -> Unit,
        onDenied: () -> Unit,
    ) {
        if (isStarting) return

        start(onGranted = onGranted, onDenied = onDenied)
    }

    // 앞선 화면이 응답을 기다리다 다시 만들어졌으면, 같은 요청의 응답을 이어서 기다린다.
    suspend fun resumeIfWaiting(
        onGranted: () -> Unit,
        onDenied: () -> Unit,
    ) {
        if (isStarting || !waitingOwner.isScanWaiting.value) return

        start(onGranted = onGranted, onDenied = onDenied)
    }

    private suspend fun start(
        onGranted: () -> Unit,
        onDenied: () -> Unit,
    ) {
        isStarting = true
        waitingOwner.markScanWaiting()
        // 취소는 화면이 다시 만들어지는 것일 수 있으므로 기다리던 기록을 남기고, 응답을 받았을 때만 지운다.
        try {
            startQrScan(
                permissionManager = permissionManager,
                requiresCameraPermission = requiresCameraPermission,
                onGranted = {
                    waitingOwner.clearScanWaiting()
                    onGranted()
                },
                onDenied = {
                    waitingOwner.clearScanWaiting()
                    onDenied()
                },
            )
        } finally {
            isStarting = false
        }
    }
}

@Composable
internal fun rememberQrScanStarter(
    permissionManager: PermissionManager,
    waitingOwner: QrScanWaitingOwner,
    requiresCameraPermission: Boolean,
): QrScanStarter =
    remember(permissionManager, waitingOwner, requiresCameraPermission) {
        QrScanStarter(permissionManager = permissionManager, waitingOwner = waitingOwner, requiresCameraPermission = requiresCameraPermission)
    }
