package io.github.taetae98coding.diary.feature.file.ui.detail

import io.github.taetae98coding.diary.core.model.file.DownloadedFile

internal sealed interface FileDetailEffect {
    data object TitleBlank : FileDetailEffect

    data object NameBlank : FileDetailEffect

    data object NameTooLong : FileDetailEffect

    data object UpdateSucceeded : FileDetailEffect

    data object UpdateFailed : FileDetailEffect

    data class RequestSave(
        val file: DownloadedFile,
    ) : FileDetailEffect

    data object DownloadSucceeded : FileDetailEffect

    data object SaveLocationFailed : FileDetailEffect

    data object DownloadFailed : FileDetailEffect
}
