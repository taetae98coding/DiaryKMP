package io.github.taetae98coding.diary.core.datastore.impl

import okio.FileSystem

// okio는 FileSystem.SYSTEM을 JVM·native 소스셋에만 선언해 Android·JVM·iOS가 함께 쓰는 commonMain 메타데이터 컴파일에서는 보이지 않는다.
internal expect fun systemFileSystem(): FileSystem
