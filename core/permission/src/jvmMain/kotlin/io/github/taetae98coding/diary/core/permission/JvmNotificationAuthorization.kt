package io.github.taetae98coding.diary.core.permission

import io.github.taetae98coding.diary.library.usernotifications.UNAuthorizationOption
import io.github.taetae98coding.diary.library.usernotifications.UNAuthorizationStatus
import io.github.taetae98coding.diary.library.usernotifications.UserNotificationCenter

internal interface JvmNotificationAuthorization {
    suspend fun status(): UNAuthorizationStatus

    suspend fun requestAuthorization(options: Set<UNAuthorizationOption>): Boolean
}

internal object UserNotificationsAuthorization : JvmNotificationAuthorization {
    override suspend fun status(): UNAuthorizationStatus = UserNotificationCenter.authorizationStatus()

    override suspend fun requestAuthorization(options: Set<UNAuthorizationOption>): Boolean = UserNotificationCenter.requestAuthorization(options = options)
}
