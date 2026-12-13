package io.github.taetae98coding.diary.library.appkit

import io.github.taetae98coding.diary.library.objc.AppKitRect
import io.github.taetae98coding.diary.library.objc.ObjCFramework
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.nsString
import io.github.taetae98coding.diary.library.objc.release
import io.github.taetae98coding.diary.library.objc.send
import io.github.taetae98coding.diary.library.objc.sendBoolean
import io.github.taetae98coding.diary.library.objc.sendVoid
import io.github.taetae98coding.diary.library.objc.toSegment
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.concurrent.ConcurrentHashMap

private const val APPKIT_PATH = "/System/Library/Frameworks/AppKit.framework/AppKit"

// NSRectEdgeMinY. contentView는 좌하단 원점이라 기준 사각형의 아래쪽에 메뉴를 붙인다.
private const val PREFERRED_EDGE_MIN_Y = 1L

private val msgSendShowRelativeToRect =
    ObjCRuntime.msgSendHandle(
        FunctionDescriptor.ofVoid(
            ValueLayout.ADDRESS,
            ValueLayout.ADDRESS,
            ObjCRuntime.cgRectLayout,
            ValueLayout.ADDRESS,
            ValueLayout.JAVA_LONG,
        ),
    )

public sealed interface AppKitSharingItem {
    public data class Text(
        val value: String,
    ) : AppKitSharingItem

    public data class File(
        val path: String,
    ) : AppKitSharingItem
}

public fun interface AppKitSharingSession {
    public fun close()
}

public enum class AppKitSharingOutcome {
    // 사용자가 서비스를 골랐다.
    CHOSEN,

    // 사용자가 서비스를 고르지 않고 메뉴를 닫았다.
    DISMISSED,

    // 메뉴를 열지 못했다.
    FAILED,
}

// 공유 메뉴를 띄우는 경계. 메뉴의 응답을 제어해 결과를 확인할 수 있도록 인터페이스로 둔다.
public interface AppKitSharingMenu {
    public fun show(
        nsWindowHandle: Long,
        anchor: AppKitRect,
        itemList: List<AppKitSharingItem>,
        subject: String,
        onFinish: (AppKitSharingOutcome) -> Unit,
    ): AppKitSharingSession
}

/**
 * NSSharingServicePicker로 macOS 공유 메뉴를 띄운다. AppKit 객체는 메인 스레드에서만 다루므로 모든 호출을
 * [ObjCRuntime.performOnMainThread]로 넘긴다.
 */
public object AppKitSharingServicePicker : AppKitSharingMenu {
    private val pendingPickers = ConcurrentHashMap<Long, PendingPicker>()

    private val delegateClass: MemorySegment by lazy(::createDelegateClass)

    /**
     * [nsWindowHandle] 창의 contentView 좌표계에서 [anchor]를 가리키며 공유 메뉴를 띄우고, 결과를 [onFinish]로 한 번 알린다.
     */
    override fun show(
        nsWindowHandle: Long,
        anchor: AppKitRect,
        itemList: List<AppKitSharingItem>,
        subject: String,
        onFinish: (AppKitSharingOutcome) -> Unit,
    ): AppKitSharingSession {
        val session = PickerSession()

        ObjCRuntime.performOnMainThread {
            try {
                showOnMainThread(nsWindowHandle = nsWindowHandle, anchor = anchor, itemList = itemList, subject = subject, session = session, onFinish = onFinish)
            } catch (throwable: Throwable) {
                // 메뉴를 열기 전에 실패하면 delegate가 불리지 않으므로 여기서 열지 못했다고 알린다.
                onFinish(AppKitSharingOutcome.FAILED)
                throw throwable
            }
        }

        return session
    }

    private fun showOnMainThread(
        nsWindowHandle: Long,
        anchor: AppKitRect,
        itemList: List<AppKitSharingItem>,
        subject: String,
        session: PickerSession,
        onFinish: (AppKitSharingOutcome) -> Unit,
    ) {
        ObjCFramework.load(APPKIT_PATH)
        val contentView = MemorySegment.ofAddress(nsWindowHandle).send(ObjCRuntime.selector("contentView"))

        when {
            contentView.address() == 0L -> {
                onFinish(AppKitSharingOutcome.FAILED)
                return
            }

            session.isClosed -> {
                onFinish(AppKitSharingOutcome.DISMISSED)
                return
            }

            else -> Unit
        }

        val picker =
            ObjCRuntime
                .objcClass("NSSharingServicePicker")
                .send(ObjCRuntime.selector("alloc"))
                .send(ObjCRuntime.selector("initWithItems:"), sharingItemArray(itemList = itemList))
        val delegate = delegateClass.send(ObjCRuntime.selector("alloc")).send(ObjCRuntime.selector("init"))

        pendingPickers[delegate.address()] = PendingPicker(picker = picker, subject = subject, onFinish = onFinish)
        session.picker = picker
        picker.sendVoid(ObjCRuntime.selector("setDelegate:"), delegate)

        Arena.ofConfined().use { arena ->
            msgSendShowRelativeToRect.invoke(
                picker,
                ObjCRuntime.selector("showRelativeToRect:ofView:preferredEdge:"),
                anchor.toSegment(arena),
                contentView,
                PREFERRED_EDGE_MIN_Y,
            )
        }
    }

    // 메뉴가 열린 동안 호출자가 공유를 그만두면 메뉴를 닫는다. close는 macOS 13부터 있어 없으면 사용자가 닫을 때까지 둔다.
    private class PickerSession : AppKitSharingSession {
        @Volatile
        var isClosed: Boolean = false

        var picker: MemorySegment? = null

        override fun close() {
            isClosed = true

            ObjCRuntime.performOnMainThread {
                val picker = picker ?: return@performOnMainThread
                if (picker.sendBoolean(ObjCRuntime.selector("respondsToSelector:"), ObjCRuntime.selector("close"))) {
                    picker.sendVoid(ObjCRuntime.selector("close"))
                }
            }
        }
    }

    private class PendingPicker(
        val picker: MemorySegment,
        val subject: String,
        val onFinish: (AppKitSharingOutcome) -> Unit,
    )

    // MethodHandles.lookup()은 호출한 클래스의 private 접근 권한만 가지므로 didChooseSharingService와 같은 클래스에서 만든다.
    private fun createDelegateClass(): MemorySegment =
        ObjCRuntime.allocateClass(
            superclassName = "NSObject",
            name = "DiarySharingServicePickerDelegate",
            methodSelector = ObjCRuntime.selector("sharingServicePicker:didChooseSharingService:"),
            methodImplementation =
                ObjCRuntime.upcallStub(
                    handle =
                        MethodHandles.lookup().bind(
                            this,
                            "didChooseSharingService",
                            MethodType.methodType(
                                Void.TYPE,
                                MemorySegment::class.java,
                                MemorySegment::class.java,
                                MemorySegment::class.java,
                                MemorySegment::class.java,
                            ),
                        ),
                    descriptor = FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
                ),
            methodTypeEncoding = "v@:@@",
        )

    // objc 런타임이 메인 스레드에서 호출한다. 서비스를 고르지 않고 닫으면 service가 nil이다.
    // 네이티브 프레임으로 예외가 전파되면 JVM이 중단되므로 여기서 모두 삼킨다.
    @Suppress("unused", "UnusedParameter")
    private fun didChooseSharingService(
        self: MemorySegment,
        command: MemorySegment,
        picker: MemorySegment,
        service: MemorySegment,
    ) {
        try {
            val pending = pendingPickers.remove(self.address()) ?: return
            val isServiceChosen = service.address() != 0L

            // 메일처럼 제목을 받는 서비스에 공유 제목을 넘긴다. 서비스가 실행되기 전에 불리므로 여기서 정한다.
            if (isServiceChosen && pending.subject.isNotEmpty()) {
                service.sendVoid(ObjCRuntime.selector("setSubject:"), nsString(pending.subject))
            }

            pending.onFinish(if (isServiceChosen) AppKitSharingOutcome.CHOSEN else AppKitSharingOutcome.DISMISSED)

            // 자기 delegate 메서드 안에서 picker를 해제하지 않도록 다음 차례로 미룬다.
            ObjCRuntime.performOnMainThread {
                pending.picker.release()
                self.release()
            }
        } catch (throwable: Throwable) {
            Thread.currentThread().uncaughtExceptionHandler?.uncaughtException(Thread.currentThread(), throwable)
        }
    }
}

// initWithItems:가 받는 배열. 글은 NSString, 파일은 파일 URL로 넘긴다.
internal fun sharingItemArray(itemList: List<AppKitSharingItem>): MemorySegment {
    val array = ObjCRuntime.objcClass("NSMutableArray").send(ObjCRuntime.selector("array"))

    itemList.forEach { item ->
        val value =
            when (item) {
                is AppKitSharingItem.Text -> nsString(item.value)
                is AppKitSharingItem.File -> ObjCRuntime.objcClass("NSURL").send(ObjCRuntime.selector("fileURLWithPath:"), nsString(item.path))
            }

        array.sendVoid(ObjCRuntime.selector("addObject:"), value)
    }

    return array
}
