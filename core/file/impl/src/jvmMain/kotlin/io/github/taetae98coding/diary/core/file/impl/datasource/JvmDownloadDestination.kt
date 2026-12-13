package io.github.taetae98coding.diary.core.file.impl.datasource

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.io.RawSink
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

// 저장 창은 고른 곳을 파일 경로로 돌려준다.
@Inject
@ContributesBinding(AppScope::class)
internal class JvmDownloadDestination : DownloadDestination {
    override fun openSink(destination: String): RawSink = SystemFileSystem.sink(Path(destination))

    override fun delete(destination: String) {
        SystemFileSystem.delete(Path(destination), mustExist = false)
    }
}
