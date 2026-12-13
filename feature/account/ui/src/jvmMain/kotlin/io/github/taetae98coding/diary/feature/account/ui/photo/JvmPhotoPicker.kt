package io.github.taetae98coding.diary.feature.account.ui.photo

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
import io.github.taetae98coding.diary.core.model.file.FileUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.FilenameFilter

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<PhotoPickerFactory>())
internal class JvmPhotoPickerFactory(
    @PhotoPickerDispatcher private val dispatcher: CoroutineDispatcher,
) : PhotoPickerFactory {
    @Composable
    override fun rememberPhotoPicker(onPick: (PhotoPickResult) -> Unit): PhotoPicker {
        val coroutineScope = rememberCoroutineScope()
        val latestOnPick by rememberUpdatedState(onPick)

        return remember(dispatcher, coroutineScope) {
            JvmPhotoPicker(
                dispatcher = dispatcher,
                coroutineScope = coroutineScope,
                onPick = { result -> latestOnPick(result) },
            )
        }
    }
}

internal class JvmPhotoPicker(
    private val dispatcher: CoroutineDispatcher,
    private val coroutineScope: CoroutineScope,
    private val onPick: (PhotoPickResult) -> Unit,
) : PhotoPicker {
    // 모달 대화상자는 닫힐 때까지 호출한 스레드를 막는다. Compose 디스패처가 코루틴을 실행하는 도중에 띄우면
    // 중첩 이벤트 루프가 그 디스패처를 재진입해 실행 목록을 깨뜨리므로, 별도 스레드에서 열고 EDT는 그대로 둔다.
    override fun open() {
        coroutineScope.launch {
            withContext(dispatcher) { pick() }?.let { uri -> onPick(PhotoPickResult.Picked(uri = uri)) }
        }
    }

    private fun pick(): FileUri? {
        // 소유 창 없이 여는 파일 선택 창은 Frame 오버로드로만 만들 수 있어 타입을 명시한다.
        val dialog =
            FileDialog(null as Frame?, "", FileDialog.LOAD)
                .apply {
                    filenameFilter = IMAGE_FILENAME_FILTER
                    isVisible = true
                }

        return dialog.files.firstOrNull()?.let { file -> FileUri(file.toURI().toString()) }
    }

    private companion object {
        private val IMAGE_SUFFIX_LIST =
            listOf(".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp", ".heic", ".heif", ".avif", ".tif", ".tiff")

        private val IMAGE_FILENAME_FILTER =
            FilenameFilter { _, name ->
                IMAGE_SUFFIX_LIST.any { suffix -> name.endsWith(suffix, ignoreCase = true) }
            }
    }
}
