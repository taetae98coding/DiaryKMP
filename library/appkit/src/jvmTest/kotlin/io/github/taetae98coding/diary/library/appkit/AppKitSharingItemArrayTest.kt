package io.github.taetae98coding.diary.library.appkit

import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.objc.ObjCRuntime
import io.github.taetae98coding.diary.library.objc.send
import io.github.taetae98coding.diary.library.objc.sendBoolean
import io.github.taetae98coding.diary.library.objc.sendLong
import io.github.taetae98coding.diary.library.objc.utf8String
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import java.lang.foreign.MemorySegment

class AppKitSharingItemArrayTest : FunSpec() {
    init {
        test("글은 NSString으로, 파일은 같은 경로의 파일 URL로 넘긴 순서대로 담는다") {
            val text = Arb.alphanumericString(prefix = "Text").next()
            val path = "/tmp/share/${Arb.alphanumericString(prefix = "File").next()}.ics"

            ObjCRuntime.withAutoreleasePool {
                val array = sharingItemArray(itemList = listOf(AppKitSharingItem.File(path = path), AppKitSharingItem.Text(value = text)))

                array.sendLong(ObjCRuntime.selector("count")) shouldBe 2L

                val file = array.objectAt(index = 0L)
                file.isKindOf(className = "NSURL") shouldBe true
                file.sendBoolean(ObjCRuntime.selector("isFileURL")) shouldBe true
                file.send(ObjCRuntime.selector("path")).utf8String() shouldBe path

                val string = array.objectAt(index = 1L)
                string.isKindOf(className = "NSString") shouldBe true
                string.utf8String() shouldBe text
            }
        }

        test("넘긴 항목이 없으면 빈 배열이다") {
            ObjCRuntime.withAutoreleasePool {
                sharingItemArray(itemList = emptyList()).sendLong(ObjCRuntime.selector("count")) shouldBe 0L
            }
        }
    }

    private fun MemorySegment.objectAt(index: Long): MemorySegment = send(ObjCRuntime.selector("objectAtIndex:"), index)

    private fun MemorySegment.isKindOf(className: String): Boolean = sendBoolean(ObjCRuntime.selector("isKindOfClass:"), ObjCRuntime.objcClass(className))
}
