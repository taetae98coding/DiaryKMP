package io.github.taetae98coding.diary.library.usernotifications

import io.github.taetae98coding.diary.library.objc.ObjCFramework
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.send
import java.lang.foreign.MemorySegment

private const val USER_NOTIFICATIONS_PATH = "/System/Library/Frameworks/UserNotifications.framework/UserNotifications"

internal fun userNotificationsClass(name: String): MemorySegment {
    ObjCFramework.load(USER_NOTIFICATIONS_PATH)

    return ObjCRuntime.objcClass(name)
}

internal fun currentNotificationCenter(): MemorySegment = userNotificationsClass("UNUserNotificationCenter").send(ObjCRuntime.selector("currentNotificationCenter"))

internal fun MemorySegment.isNil(): Boolean = address() == 0L
