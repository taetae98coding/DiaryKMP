package io.github.taetae98coding.diary.library.webkit

import io.github.taetae98coding.diary.library.objc.ObjCBlockCall
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.release
import io.github.taetae98coding.diary.library.objc.send
import io.github.taetae98coding.diary.library.objc.utf8String
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.concurrent.ConcurrentHashMap

// WebKit의 WKNavigationActionPolicy 열거값이다.
private const val POLICY_CANCEL = 0L
private const val POLICY_ALLOW = 1L

/**
 * WKNavigationDelegate의 이동 판정 메서드를 구현하는 objc 인스턴스로, 이동할 주소마다 [shouldCancel]에 취소할지 묻는다.
 * [shouldCancel]은 메인 스레드에서 불린다. [create]로 만들고 [dispose]로 해제하며, 둘 다 메인 스레드에서만 불러야 한다.
 */
internal class WebKitNavigationDelegate private constructor(
    val pointer: MemorySegment,
    private val shouldCancel: (url: String) -> Boolean,
) {
    fun dispose() {
        registry.remove(pointer.address())
        pointer.release()
    }

    private fun policyFor(navigationAction: MemorySegment): Long {
        val url = navigationAction.send(ObjCRuntime.selector("request")).send(ObjCRuntime.selector("URL"))

        if (url.address() == MemorySegment.NULL.address()) {
            return POLICY_ALLOW
        }

        return if (shouldCancel(url.send(ObjCRuntime.selector("absoluteString")).utf8String())) POLICY_CANCEL else POLICY_ALLOW
    }

    companion object {
        private val registry = ConcurrentHashMap<Long, WebKitNavigationDelegate>()

        private val delegateClass: MemorySegment by lazy(::createDelegateClass)

        fun create(shouldCancel: (url: String) -> Boolean): WebKitNavigationDelegate {
            val pointer = delegateClass.send(ObjCRuntime.selector("alloc")).send(ObjCRuntime.selector("init"))
            val delegate = WebKitNavigationDelegate(pointer = pointer, shouldCancel = shouldCancel)

            registry[pointer.address()] = delegate

            return delegate
        }

        // MethodHandles.lookup()은 호출한 클래스의 private 접근 권한만 가지므로,
        // decidePolicyForNavigationAction과 같은 클래스인 이 메서드 본문에서 lookup을 만든다.
        private fun createDelegateClass(): MemorySegment =
            ObjCRuntime.allocateClass(
                superclassName = "NSObject",
                name = "DiaryWebKitNavigationDelegate",
                methodSelector = ObjCRuntime.selector("webView:decidePolicyForNavigationAction:decisionHandler:"),
                methodImplementation =
                    ObjCRuntime.upcallStub(
                        handle =
                            MethodHandles.lookup().bind(
                                this,
                                "decidePolicyForNavigationAction",
                                MethodType.methodType(
                                    Void.TYPE,
                                    MemorySegment::class.java,
                                    MemorySegment::class.java,
                                    MemorySegment::class.java,
                                    MemorySegment::class.java,
                                    MemorySegment::class.java,
                                ),
                            ),
                        descriptor =
                            FunctionDescriptor.ofVoid(
                                ValueLayout.ADDRESS,
                                ValueLayout.ADDRESS,
                                ValueLayout.ADDRESS,
                                ValueLayout.ADDRESS,
                                ValueLayout.ADDRESS,
                            ),
                    ),
                methodTypeEncoding = "v@:@@@?",
            )

        // objc 런타임이 메인 스레드에서 호출한다. WebKit은 판정 처리기가 불리지 않으면 예외를 던지므로 판정에 실패해도 이동을 허용한다고 답하고,
        // 네이티브 프레임으로 예외가 전파되면 JVM이 중단되므로 여기서 모두 삼킨다.
        @Suppress("unused", "UnusedParameter")
        private fun decidePolicyForNavigationAction(
            self: MemorySegment,
            command: MemorySegment,
            webView: MemorySegment,
            navigationAction: MemorySegment,
            decisionHandler: MemorySegment,
        ) {
            val policy =
                try {
                    registry[self.address()]?.policyFor(navigationAction) ?: POLICY_ALLOW
                } catch (throwable: Throwable) {
                    Thread.currentThread().uncaughtExceptionHandler?.uncaughtException(Thread.currentThread(), throwable)
                    POLICY_ALLOW
                }

            ObjCBlockCall.callLong(block = decisionHandler, value = policy)
        }
    }
}
