package io.github.taetae98coding.diary.feature.file.ui.saver

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.model.file.DownloadedFile
import io.github.taetae98coding.diary.feature.file.ui.picker.FilePickerDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<FileSaverFactory>())
internal class JvmFileSaverFactory(
    @FilePickerDispatcher private val dispatcher: CoroutineDispatcher,
) : FileSaverFactory {
    @Composable
    override fun rememberFileSaver(onResult: (FileSaveResult) -> Unit): FileSaver {
        val coroutineScope = rememberCoroutineScope()
        val latestOnResult by rememberUpdatedState(onResult)

        return remember(dispatcher, coroutineScope) {
            JvmFileSaver(
                dispatcher = dispatcher,
                coroutineScope = coroutineScope,
                onResult = { result -> latestOnResult(result) },
            )
        }
    }
}

internal class JvmFileSaver(
    private val dispatcher: CoroutineDispatcher,
    private val coroutineScope: CoroutineScope,
    private val onResult: (FileSaveResult) -> Unit,
) : FileSaver {
    // 모달 대화상자는 닫힐 때까지 호출한 스레드를 막는다. Compose 디스패처가 코루틴을 실행하는 도중에 띄우면
    // 중첩 이벤트 루프가 그 디스패처를 재진입해 실행 목록을 깨뜨리므로, 별도 스레드에서 열고 EDT는 그대로 둔다.
    override fun save(file: DownloadedFile) {
        coroutineScope.launch {
            val destination = withContext(dispatcher) { pick(name = file.name) }

            onResult(if (destination == null) FileSaveResult.Cancelled(file = file) else FileSaveResult.Picked(file = file, destination = destination))
        }
    }

    private fun pick(name: String): String? {
        // 소유 창 없이 여는 파일 선택 창은 Frame 오버로드로만 만들 수 있어 타입을 명시한다.
        val dialog =
            FileDialog(null as Frame?, "", FileDialog.SAVE)
                .apply {
                    file = name
                    isVisible = true
                }

        return dialog.file?.let { chosen -> File(dialog.directory, chosen).absolutePath }
    }
}
