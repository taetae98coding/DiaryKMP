package io.github.taetae98coding.diary.core.file.impl.datasource

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.io.RawSink
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

// 내보내기 창이 고른 곳에 직접 사본을 만들므로 앱이 고른 곳에 쓰는 일은 없다. 경로를 받으면 그 경로에 쓴다.
@Inject
@ContributesBinding(AppScope::class)
internal class IosDownloadDestination : DownloadDestination {
    override fun openSink(destination: String): RawSink = SystemFileSystem.sink(Path(destination))

    override fun delete(destination: String) {
        SystemFileSystem.delete(Path(destination), mustExist = false)
    }
}
