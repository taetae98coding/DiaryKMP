package io.github.taetae98coding.diary.library.objc

import java.lang.foreign.MemorySegment

// 새로 만드는 objc 클래스에 더할 메서드 하나. implementation은 ObjCRuntime.upcallStub으로 만든 함수 포인터다.
public data class ObjCMethod(
    val selector: MemorySegment,
    val implementation: MemorySegment,
    val typeEncoding: String,
)
