package io.github.taetae98coding.diary.library.usernotifications

// UserNotifications 헤더가 정한 UNAuthorizationOptions의 비트 값.
public enum class UNAuthorizationOption(
    internal val rawValue: Long,
) {
    BADGE(rawValue = 1L shl 0),
    SOUND(rawValue = 1L shl 1),
    ALERT(rawValue = 1L shl 2),
}

internal fun Set<UNAuthorizationOption>.rawValue(): Long = fold(0L) { rawValue, option -> rawValue or option.rawValue }
