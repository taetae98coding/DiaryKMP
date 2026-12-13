package io.github.taetae98coding.diary.feature.account.ui.photo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.github.taetae98coding.diary.core.model.file.FileUri

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<PhotoPickerFactory>())
internal class AndroidPhotoPickerFactory : PhotoPickerFactory {
    @Composable
    override fun rememberPhotoPicker(onPick: (PhotoPickResult) -> Unit): PhotoPicker {
        val latestOnPick by rememberUpdatedState(onPick)
        val launcher =
            rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia()) { uri ->
                uri?.let { value -> latestOnPick(PhotoPickResult.Picked(uri = FileUri(value.toString()))) }
            }

        return remember(launcher) { AndroidPhotoPicker(launcher = launcher) }
    }
}

private class AndroidPhotoPicker(
    private val launcher: ActivityResultLauncher<PickVisualMediaRequest>,
) : PhotoPicker {
    override fun open() {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}
