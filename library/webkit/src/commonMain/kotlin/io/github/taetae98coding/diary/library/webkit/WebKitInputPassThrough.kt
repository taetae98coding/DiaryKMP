package io.github.taetae98coding.diary.library.webkit

import io.github.taetae98coding.diary.library.objc.ObjCFramework
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.send
import io.github.taetae98coding.diary.library.objc.sendBoolean
import io.github.taetae98coding.diary.library.objc.sendVoid
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType

/**
 * 마우스 입력을 뒤의 Compose로 넘길 수 있는 WKWebView 하위 클래스를 만든다.
 * [register]로 붙인 [WebKitInputRoute]가 넘기라고 한 점에서는 `hitTest:`가 nil을 돌려준다. 모든 함수는 메인 스레드에서만 부른다.
 */
internal object WebKitInputPassThrough {
    private val routes = HashMap<Long, WebKitInputRoute>()

    private val hitTestDescriptor =
        FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ObjCRuntime.cgPointLayout)

    private val superHitTest: MethodHandle by lazy {
        ObjCRuntime.methodImplementationHandle(
            objcClass = webKitClass("WKWebView"),
            selector = ObjCRuntime.selector("hitTest:"),
            descriptor = hitTestDescriptor,
        )
    }

    val webViewClass: MemorySegment by lazy(::createWebViewClass)

    fun register(
        webView: MemorySegment,
        route: WebKitInputRoute,
    ) {
        routes[webView.address()] = route
    }

    fun dispose(webView: MemorySegment) {
        routes.remove(webView.address())
    }

    // 키 입력은 hitTest:와 상관없이 first responder로 가므로, 웹뷰가 포커스를 쥐고 있으면 contentView로 넘겨
    // 웹뷰 위에 열린 Compose 레이어가 키 입력을 받게 한다.
    fun resignFirstResponder(webView: MemorySegment) {
        val window = webView.send(ObjCRuntime.selector("window"))

        if (window.address() == MemorySegment.NULL.address()) {
            return
        }

        val firstResponder = window.send(ObjCRuntime.selector("firstResponder"))
        val isWebViewFocused =
            firstResponder.address() != MemorySegment.NULL.address() &&
                firstResponder.sendBoolean(ObjCRuntime.selector("isKindOfClass:"), ObjCRuntime.objcClass("NSView")) &&
                firstResponder.sendBoolean(ObjCRuntime.selector("isDescendantOf:"), webView)

        if (isWebViewFocused) {
            window.sendVoid(ObjCRuntime.selector("makeFirstResponder:"), window.send(ObjCRuntime.selector("contentView")))
        }
    }

    // MethodHandles.lookup()은 호출한 클래스의 private 접근 권한만 가지므로, hitTest와 같은 클래스인 이 메서드 본문에서 lookup을 만든다.
    private fun createWebViewClass(): MemorySegment {
        // 부모 클래스는 WebKit을 적재한 뒤에야 objc 런타임에 등록된다.
        ObjCFramework.load(WEBKIT_PATH)

        return ObjCRuntime.allocateClass(
            superclassName = "WKWebView",
            name = "DiaryWebKitWebView",
            methodSelector = ObjCRuntime.selector("hitTest:"),
            methodImplementation =
                ObjCRuntime.upcallStub(
                    handle =
                        MethodHandles.lookup().bind(
                            this,
                            "hitTest",
                            MethodType.methodType(
                                MemorySegment::class.java,
                                MemorySegment::class.java,
                                MemorySegment::class.java,
                                MemorySegment::class.java,
                            ),
                        ),
                    descriptor = hitTestDescriptor,
                ),
            methodTypeEncoding = "@@:{CGPoint=dd}",
        )
    }

    // AppKit이 메인 스레드에서 호출한다. 네이티브 프레임으로 예외가 전파되면 JVM이 중단되므로 여기서 모두 삼킨다.
    // 판정하지 못하면 nil을 돌려 입력을 contentView로 보낸다. 웹뷰 영역 밖의 점으로도 불리므로 웹뷰 자신을 돌려주면
    // 창 전체의 입력을 웹뷰가 가로챈다.
    @Suppress("unused")
    private fun hitTest(
        self: MemorySegment,
        command: MemorySegment,
        point: MemorySegment,
    ): MemorySegment =
        try {
            val passesThrough =
                routes[self.address()]?.passesInputThrough(
                    x = point.get(ValueLayout.JAVA_DOUBLE, 0L),
                    y = point.get(ValueLayout.JAVA_DOUBLE, Double.SIZE_BYTES.toLong()),
                ) == true

            if (passesThrough) {
                MemorySegment.NULL
            } else {
                superHitTest.invoke(self, command, point) as MemorySegment
            }
        } catch (throwable: Throwable) {
            Thread.currentThread().uncaughtExceptionHandler?.uncaughtException(Thread.currentThread(), throwable)
            MemorySegment.NULL
        }
}
