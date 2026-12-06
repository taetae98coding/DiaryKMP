package io.github.taetae98coding.diary.library.usernotifications

import io.github.taetae98coding.diary.library.objc.ObjCBlock
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.nsString
import io.github.taetae98coding.diary.library.objc.send
import io.github.taetae98coding.diary.library.objc.sendLong
import io.github.taetae98coding.diary.library.objc.sendVoid
import io.github.taetae98coding.diary.library.objc.sendVoidLong
import io.github.taetae98coding.diary.library.objc.utf8String
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.foreign.MemorySegment
import kotlin.coroutines.resume

private const val APP_BUNDLE_SUFFIX = ".app"

/**
 * macOS 알림 센터(UNUserNotificationCenter)로 알림 허용을 읽고 요청하며 알림을 보낸다.
 *
 * 알림 센터는 `.app` 번들로 패키징된 앱에서만 쓸 수 있고, 번들 밖(Gradle로 실행한 java 프로세스)에서 부르면
 * 처리되지 않은 objc 예외로 프로세스가 중단된다. java 실행 파일도 내장 Info.plist로 번들 식별자를 가지므로
 * 식별자가 아니라 주 번들이 `.app`인지로 가린다. [isAvailable]이 false이면 모든 호출은 시스템을 부르지 않고
 * 허용되지 않은 것처럼 끝난다.
 */
public object UserNotificationCenter {
    public val isAvailable: Boolean by lazy {
        ObjCRuntime.withAutoreleasePool {
            ObjCRuntime
                .objcClass("NSBundle")
                .send(ObjCRuntime.selector("mainBundle"))
                .send(ObjCRuntime.selector("bundlePath"))
                .utf8String()
                .endsWith(APP_BUNDLE_SUFFIX)
        }
    }

    // completion handler는 임의의 스레드에서 호출된다.
    public suspend fun authorizationStatus(): UNAuthorizationStatus {
        if (!isAvailable) return UNAuthorizationStatus.DENIED

        return suspendCancellableCoroutine { continuation ->
            val completion =
                ObjCBlock.createObject { settings ->
                    val rawValue = settings.sendLong(ObjCRuntime.selector("authorizationStatus"))

                    if (continuation.isActive) continuation.resume(unAuthorizationStatus(rawValue))
                }

            ObjCRuntime.withAutoreleasePool {
                currentNotificationCenter().sendVoid(ObjCRuntime.selector("getNotificationSettingsWithCompletionHandler:"), completion)
            }
        }
    }

    // 이미 결정된 뒤에는 시스템이 요청을 표시하지 않고 결정된 결과를 그대로 전달한다.
    public suspend fun requestAuthorization(options: Set<UNAuthorizationOption>): Boolean {
        if (!isAvailable) return false

        return suspendCancellableCoroutine { continuation ->
            // completion handler는 (BOOL, NSError *)를 받지만, 뒤의 인자는 호출 규약상 BOOL만 받는 블록이 무시해도 안전하다.
            val completion = ObjCBlock.createBoolean { isGranted -> if (continuation.isActive) continuation.resume(isGranted) }

            ObjCRuntime.withAutoreleasePool {
                currentNotificationCenter().sendVoidLong(
                    ObjCRuntime.selector("requestAuthorizationWithOptions:completionHandler:"),
                    options.rawValue(),
                    completion,
                )
            }
        }
    }

    /**
     * 알림을 바로 보낸다. 같은 [identifier]의 알림이 남아 있으면 새 알림이 그 자리를 대신한다.
     * [userInfo]는 알림을 선택했을 때 [UserNotificationOpenHandler]가 다시 읽는다.
     */
    public fun post(
        identifier: String,
        title: String,
        body: String,
        userInfo: Map<String, String>,
    ) {
        if (!isAvailable) return

        ObjCRuntime.withAutoreleasePool {
            val content =
                userNotificationsClass("UNMutableNotificationContent")
                    .send(ObjCRuntime.selector("alloc"))
                    .send(ObjCRuntime.selector("init"))

            content.sendVoid(ObjCRuntime.selector("setTitle:"), nsString(title))
            if (body.isNotEmpty()) content.sendVoid(ObjCRuntime.selector("setBody:"), nsString(body))
            content.sendVoid(ObjCRuntime.selector("setUserInfo:"), nsDictionary(userInfo))

            val request =
                userNotificationsClass("UNNotificationRequest").send(
                    ObjCRuntime.selector("requestWithIdentifier:content:trigger:"),
                    nsString(identifier),
                    content,
                    MemorySegment.NULL,
                )

            currentNotificationCenter().sendVoid(ObjCRuntime.selector("addNotificationRequest:withCompletionHandler:"), request, MemorySegment.NULL)
            content.sendVoid(ObjCRuntime.selector("release"))
        }
    }

    private fun nsDictionary(map: Map<String, String>): MemorySegment {
        val dictionary = ObjCRuntime.objcClass("NSMutableDictionary").send(ObjCRuntime.selector("dictionary"))

        map.forEach { (key, value) -> dictionary.sendVoid(ObjCRuntime.selector("setObject:forKey:"), nsString(value), nsString(key)) }

        return dictionary
    }
}
