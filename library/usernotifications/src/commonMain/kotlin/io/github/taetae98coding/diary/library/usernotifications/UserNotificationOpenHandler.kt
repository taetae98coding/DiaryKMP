package io.github.taetae98coding.diary.library.usernotifications

import io.github.taetae98coding.diary.library.objc.ObjCBlockCall
import io.github.taetae98coding.diary.library.objc.ObjCMethod
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.nsString
import io.github.taetae98coding.diary.library.objc.send
import io.github.taetae98coding.diary.library.objc.sendBoolean
import io.github.taetae98coding.diary.library.objc.sendVoid
import io.github.taetae98coding.diary.library.objc.utf8String
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

// UNNotificationPresentationOptionList, UNNotificationPresentationOptionBanner.
private const val PRESENTATION_OPTION_LIST = 1L shl 3
private const val PRESENTATION_OPTION_BANNER = 1L shl 4

// 대리 메서드는 객체 셋을 받고 반환하지 않는다: self, _cmd, center, 알림 또는 응답, completion handler.
private const val DELEGATE_METHOD_TYPE_ENCODING = "v@:@@@?"

/**
 * 알림 센터의 대리 객체를 맡아, 앱이 앞에 있어도 알림을 배너로 표시하고 사용자가 알림을 선택하면
 * 알림의 userInfo에서 [userInfoKey]의 값을 꺼내 [onOpen]으로 넘긴다. 요청 식별자가 [listOnlyIdentifierSet]에 있는 알림은
 * 앱이 앞에 있을 때 배너 없이 알림 센터에만 남긴다.
 *
 * 시스템은 앱이 실행을 마치기 전에 대리 객체가 있어야 알림을 선택해 앱을 시작한 응답을 전달하므로,
 * 앱 창을 만들기 전에 [install]을 한 번 부른다.
 */
public object UserNotificationOpenHandler {
    @Volatile
    private var userInfoKey: String = ""

    @Volatile
    private var onOpen: (String) -> Unit = {}

    @Volatile
    private var listOnlyIdentifierSet: Set<String> = emptySet()

    // 알림 센터는 대리 객체를 약하게 참조하므로 프로세스가 끝날 때까지 해제하지 않는다.
    private var delegate: MemorySegment? = null

    private val delegateClass: MemorySegment by lazy(::createDelegateClass)

    @Synchronized
    public fun install(
        userInfoKey: String,
        listOnlyIdentifierSet: Set<String>,
        onOpen: (String) -> Unit,
    ) {
        this.userInfoKey = userInfoKey
        this.listOnlyIdentifierSet = listOnlyIdentifierSet
        this.onOpen = onOpen

        if (delegate != null || !UserNotificationCenter.isAvailable) return

        ObjCRuntime.withAutoreleasePool {
            val instance = delegateClass.send(ObjCRuntime.selector("alloc")).send(ObjCRuntime.selector("init"))

            currentNotificationCenter().sendVoid(ObjCRuntime.selector("setDelegate:"), instance)
            delegate = instance
        }
    }

    // MethodHandles.lookup()은 호출한 클래스의 private 접근 권한만 가지므로, 대리 메서드와 같은 클래스인 이 메서드 본문에서 lookup을 만든다.
    private fun createDelegateClass(): MemorySegment {
        val lookup = MethodHandles.lookup()
        val methodType =
            MethodType.methodType(
                Void.TYPE,
                MemorySegment::class.java,
                MemorySegment::class.java,
                MemorySegment::class.java,
                MemorySegment::class.java,
                MemorySegment::class.java,
            )
        val descriptor =
            FunctionDescriptor.ofVoid(
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
            )

        return ObjCRuntime.allocateClass(
            superclassName = "NSObject",
            name = "DiaryUserNotificationCenterDelegate",
            methodList =
                listOf(
                    ObjCMethod(
                        selector = ObjCRuntime.selector("userNotificationCenter:willPresentNotification:withCompletionHandler:"),
                        implementation = ObjCRuntime.upcallStub(handle = lookup.bind(this, "willPresentNotification", methodType), descriptor = descriptor),
                        typeEncoding = DELEGATE_METHOD_TYPE_ENCODING,
                    ),
                    ObjCMethod(
                        selector = ObjCRuntime.selector("userNotificationCenter:didReceiveNotificationResponse:withCompletionHandler:"),
                        implementation = ObjCRuntime.upcallStub(handle = lookup.bind(this, "didReceiveNotificationResponse", methodType), descriptor = descriptor),
                        typeEncoding = DELEGATE_METHOD_TYPE_ENCODING,
                    ),
                ),
        )
    }

    // 네이티브 프레임으로 예외가 전파되면 JVM이 중단되므로 여기서 모두 삼킨다.
    @Suppress("unused", "UnusedParameter")
    private fun willPresentNotification(
        self: MemorySegment,
        command: MemorySegment,
        center: MemorySegment,
        notification: MemorySegment,
        completionHandler: MemorySegment,
    ) {
        runCatchingUncaught {
            val identifier = ObjCRuntime.withAutoreleasePool { notification.requestIdentifier() }

            ObjCBlockCall.callLong(block = completionHandler, value = presentationOptions(requestIdentifier = identifier, listOnlyIdentifierSet = listOnlyIdentifierSet))
        }
    }

    // 선택한 알림을 앱이 처리한 뒤 completion handler를 반드시 불러야 시스템이 응답 처리를 끝낸다.
    @Suppress("unused", "UnusedParameter")
    private fun didReceiveNotificationResponse(
        self: MemorySegment,
        command: MemorySegment,
        center: MemorySegment,
        response: MemorySegment,
        completionHandler: MemorySegment,
    ) {
        runCatchingUncaught { ObjCRuntime.withAutoreleasePool { response.userInfoValue(key = userInfoKey) }?.let(onOpen) }
        runCatchingUncaught { ObjCBlockCall.callVoid(block = completionHandler) }
    }

    private fun MemorySegment.requestIdentifier(): String =
        send(ObjCRuntime.selector("request"))
            .send(ObjCRuntime.selector("identifier"))
            .takeIf { identifier -> !identifier.isNil() }
            ?.utf8String()
            .orEmpty()

    private fun MemorySegment.userInfoValue(key: String): String? {
        val value =
            send(ObjCRuntime.selector("notification"))
                .send(ObjCRuntime.selector("request"))
                .send(ObjCRuntime.selector("content"))
                .send(ObjCRuntime.selector("userInfo"))
                .send(ObjCRuntime.selector("objectForKey:"), nsString(key))

        return value.takeIf { !it.isNil() && it.sendBoolean(ObjCRuntime.selector("isKindOfClass:"), ObjCRuntime.objcClass("NSString")) }?.utf8String()
    }

    private inline fun runCatchingUncaught(block: () -> Unit) {
        try {
            block()
        } catch (throwable: Throwable) {
            Thread.currentThread().uncaughtExceptionHandler?.uncaughtException(Thread.currentThread(), throwable)
        }
    }
}

internal fun presentationOptions(
    requestIdentifier: String,
    listOnlyIdentifierSet: Set<String>,
): Long =
    if (requestIdentifier in listOnlyIdentifierSet) {
        PRESENTATION_OPTION_LIST
    } else {
        PRESENTATION_OPTION_LIST or PRESENTATION_OPTION_BANNER
    }
