package io.github.taetae98coding.diary.feature.file.ui.saver

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.model.file.DownloadedFile

// 시스템이 이름 뒤에 확장자를 덧붙이지 않도록 형식을 알 수 없는 일반 파일로 만든다.
private const val SAVE_MIME_TYPE = "application/octet-stream"

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<FileSaverFactory>())
internal class AndroidFileSaverFactory : FileSaverFactory {
    @Composable
    override fun rememberFileSaver(onResult: (FileSaveResult) -> Unit): FileSaver {
        val latestOnResult by rememberUpdatedState(onResult)
        // 저장 창이 열린 동안 Activity가 다시 만들어져도 어느 파일을 저장하려던 것인지 알도록 저장 상태에 둔다.
        val pendingState = rememberSaveable(saver = PendingFileSaver) { mutableStateOf<DownloadedFile?>(null) }
        val launcher =
            rememberLauncherForActivityResult(contract = ActivityResultContracts.CreateDocument(SAVE_MIME_TYPE)) { uri ->
                val file = pendingState.value ?: return@rememberLauncherForActivityResult

                pendingState.value = null
                latestOnResult(if (uri == null) FileSaveResult.Cancelled(file = file) else FileSaveResult.Picked(file = file, destination = uri.toString()))
            }

        return remember(launcher, pendingState) { AndroidFileSaver(launcher = launcher, pendingState = pendingState) }
    }
}

private class AndroidFileSaver(
    private val launcher: ActivityResultLauncher<String>,
    private val pendingState: MutableState<DownloadedFile?>,
) : FileSaver {
    override fun save(file: DownloadedFile) {
        pendingState.value = file
        launcher.launch(file.name)
    }
}

private val PendingFileSaver =
    listSaver<MutableState<DownloadedFile?>, String>(
        save = { state -> state.value?.let { file -> listOf(file.path, file.name) }.orEmpty() },
        restore = { list -> mutableStateOf(if (list.size == 2) DownloadedFile(path = list[0], name = list[1]) else null) },
    )
