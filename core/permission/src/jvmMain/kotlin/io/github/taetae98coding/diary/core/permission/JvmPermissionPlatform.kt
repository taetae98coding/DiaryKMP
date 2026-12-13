package io.github.taetae98coding.diary.core.permission

import io.github.taetae98coding.diary.library.avfoundation.AVAuthorizationStatus
import io.github.taetae98coding.diary.library.usernotifications.UNAuthorizationOption
import io.github.taetae98coding.diary.library.usernotifications.UNAuthorizationStatus

public class JvmPermissionPlatform internal constructor(
    private val cameraAuthorization: JvmCameraAuthorization,
    private val notificationAuthorization: JvmNotificationAuthorization,
) : PermissionPlatform {
    public constructor() : this(cameraAuthorization = AVFoundationCameraAuthorization, notificationAuthorization = UserNotificationsAuthorization)

    override suspend fun readIsGranted(permission: Permission): Boolean =
        when (permission) {
            Permission.CAMERA -> cameraAuthorization.status() == AVAuthorizationStatus.AUTHORIZED
            Permission.NOTIFICATION -> notificationAuthorization.status() == UNAuthorizationStatus.AUTHORIZED
            Permission.LOCATION -> false
        }

    override suspend fun requestPermission(permission: Permission): PermissionResult =
        when (permission) {
            Permission.CAMERA -> requestInTurn(permission = permission, request = ::requestCameraPermission)
            Permission.NOTIFICATION -> requestInTurn(permission = permission, request = ::requestNotificationPermission)
            Permission.LOCATION -> PermissionResult.DENIED
        }

    // 이미 결정된 뒤에는 시스템이 요청을 표시하지 않으므로, 결정되지 않았을 때만 요청한다.
    private suspend fun requestCameraPermission(): PermissionResult =
        if (cameraAuthorization.status() == AVAuthorizationStatus.NOT_DETERMINED && cameraAuthorization.requestAccess()) {
            PermissionResult.GRANTED
        } else {
            PermissionResult.DENIED
        }

    private suspend fun requestNotificationPermission(): PermissionResult =
        if (
            notificationAuthorization.status() == UNAuthorizationStatus.NOT_DETERMINED &&
            notificationAuthorization.requestAuthorization(options = setOf(UNAuthorizationOption.ALERT))
        ) {
            PermissionResult.GRANTED
        } else {
            PermissionResult.DENIED
        }
}
