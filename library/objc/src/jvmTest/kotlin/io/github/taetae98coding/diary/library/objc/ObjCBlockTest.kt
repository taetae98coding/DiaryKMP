package io.github.taetae98coding.diary.library.objc

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.ValueLayout

class ObjCBlockTest :
    FunSpec({
        test("블록의 invoke 포인터를 호출하면 등록한 콜백이 한 번만 실행된다") {
            var invokeCount = 0
            val block = ObjCBlock.create { invokeCount += 1 }
            val invoke =
                Linker
                    .nativeLinker()
                    .downcallHandle(ObjCBlock.invokeAddress(block), FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))

            invoke.invoke(block)
            invoke.invoke(block)

            invokeCount shouldBe 1
        }

        test("BOOL 블록의 invoke 포인터를 호출하면 전달한 값으로 등록한 콜백이 한 번만 실행된다") {
            listOf(true, false).forEach { value ->
                val receivedList = mutableListOf<Boolean>()
                val block = ObjCBlock.createBoolean { received -> receivedList += received }
                val invoke =
                    Linker
                        .nativeLinker()
                        .downcallHandle(ObjCBlock.invokeAddress(block), FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_BOOLEAN))

                invoke.invoke(block, value)
                invoke.invoke(block, !value)

                receivedList shouldBe listOf(value)
            }
        }

        // 정수 블록을 만드는 수단이 없어, 정수 1을 BOOL 레지스터의 참으로 받는 BOOL 블록으로 호출을 확인한다.
        test("받은 블록을 정수 하나와 함께 호출할 수 있다") {
            val receivedList = mutableListOf<Boolean>()
            val block = ObjCBlock.createBoolean { received -> receivedList += received }

            ObjCBlockCall.callLong(block = block, value = 1L)

            receivedList shouldBe listOf(true)
        }

        test("받은 인자 없는 블록을 호출할 수 있다") {
            var invokeCount = 0
            val block = ObjCBlock.create { invokeCount += 1 }

            ObjCBlockCall.callVoid(block = block)

            invokeCount shouldBe 1
        }

        test("블록은 전역 블록 클래스를 isa로 가진다") {
            val block = ObjCBlock.create {}

            block.reinterpret(ValueLayout.ADDRESS.byteSize()).get(ValueLayout.ADDRESS, 0L).address() shouldBe
                ObjCRuntime.concreteGlobalBlock.address()
        }
    })
