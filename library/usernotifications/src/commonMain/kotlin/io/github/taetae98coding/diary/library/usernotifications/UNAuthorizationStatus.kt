package io.github.taetae98coding.diary.library.usernotifications

public enum class UNAuthorizationStatus {
    NOT_DETERMINED,
    DENIED,
    AUTHORIZED,
}

// UserNotifications 헤더가 정한 UNAuthorizationStatus의 NSInteger 값.
private const val NOT_DETERMINED_RAW_VALUE = 0L
private const val AUTHORIZED_RAW_VALUE = 2L
private const val PROVISIONAL_RAW_VALUE = 3L
private const val EPHEMERAL_RAW_VALUE = 4L

internal fun unAuthorizationStatus(rawValue: Long): UNAuthorizationStatus =
    when (rawValue) {
        NOT_DETERMINED_RAW_VALUE -> UNAuthorizationStatus.NOT_DETERMINED
        AUTHORIZED_RAW_VALUE, PROVISIONAL_RAW_VALUE, EPHEMERAL_RAW_VALUE -> UNAuthorizationStatus.AUTHORIZED
        else -> UNAuthorizationStatus.DENIED
    }
