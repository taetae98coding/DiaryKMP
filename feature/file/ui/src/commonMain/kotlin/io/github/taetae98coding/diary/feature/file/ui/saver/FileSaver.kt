package io.github.taetae98coding.diary.feature.file.ui.saver

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import io.github.taetae98coding.diary.core.model.file.DownloadedFile

@Stable
internal interface FileSaver {
    fun save(file: DownloadedFile)
}

internal sealed interface FileSaveResult {
    val file: DownloadedFile

    // 저장 창이 고른 곳만 알려 주면 앱이 그곳에 쓴다.
    data class Picked(
        override val file: DownloadedFile,
        val destination: String,
    ) : FileSaveResult

    // 저장 창이 고른 곳에 직접 저장했다.
    data class Saved(
        override val file: DownloadedFile,
    ) : FileSaveResult

    data class Cancelled(
        override val file: DownloadedFile,
    ) : FileSaveResult
}

// 결과는 save를 부른 코루틴이 아니라 onResult로 전달한다. 저장 창이 열린 동안 화면이 다시 만들어지면
// 기다리던 코루틴은 사라지지만, 다시 만들어진 화면의 onResult는 결과를 받을 수 있기 때문이다.
internal interface FileSaverFactory {
    @Composable
    fun rememberFileSaver(onResult: (FileSaveResult) -> Unit): FileSaver
}
