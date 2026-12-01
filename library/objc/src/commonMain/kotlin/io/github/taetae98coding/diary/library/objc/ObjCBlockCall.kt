package io.github.taetae98coding.diary.library.objc

import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.util.concurrent.ConcurrentHashMap

/**
 * 시스템이 대리 메서드에 넘긴 completion handler 블록(`void (^)(void)`, `void (^)(NSUInteger)`)을 호출한다.
 * 블록의 invoke 함수 포인터마다 호출 핸들을 한 번만 만든다.
 */
public object ObjCBlockCall {
    private val voidHandles = ConcurrentHashMap<Long, MethodHandle>()
    private val longHandles = ConcurrentHashMap<Long, MethodHandle>()

    public fun callVoid(block: MemorySegment) {
        val invokeAddress = ObjCBlock.invokeAddress(block)

        voidHandles
            .getOrPut(invokeAddress.address()) { Linker.nativeLinker().downcallHandle(invokeAddress, FunctionDescriptor.ofVoid(ValueLayout.ADDRESS)) }
            .invoke(block)
    }

    public fun callLong(
        block: MemorySegment,
        value: Long,
    ) {
        val invokeAddress = ObjCBlock.invokeAddress(block)

        longHandles
            .getOrPut(invokeAddress.address()) {
                Linker.nativeLinker().downcallHandle(invokeAddress, FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG))
            }.invoke(block, value)
    }
}
