package io.github.taetae98coding.diary.feature.account.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import io.github.taetae98coding.diary.core.model.file.FileUri

@Stable
internal interface PhotoPicker {
    fun open()
}

// 사진을 고르지 않고 닫으면 결과를 전달하지 않는다.
internal sealed interface PhotoPickResult {
    data class Picked(
        val uri: FileUri,
    ) : PhotoPickResult

    // 사진을 골랐지만 선택 도구가 그 사진을 앱이 읽을 수 있는 곳으로 넘겨주지 못했다.
    data object Unreadable : PhotoPickResult
}

internal interface PhotoPickerFactory {
    @Composable
    fun rememberPhotoPicker(onPick: (PhotoPickResult) -> Unit): PhotoPicker
}
