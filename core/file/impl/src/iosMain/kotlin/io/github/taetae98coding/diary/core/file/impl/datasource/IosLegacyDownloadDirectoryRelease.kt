package io.github.taetae98coding.diary.core.file.impl.datasource

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

// 이전 버전이 받아 둔 폴더 허락은 북마크로 다운로드 위치 설정에 함께 기록되어, 그 설정을 지우면 함께 사라진다.
@Inject
@ContributesBinding(AppScope::class)
internal class IosLegacyDownloadDirectoryRelease : LegacyDownloadDirectoryRelease {
    override suspend fun release(): Unit = Unit
}
