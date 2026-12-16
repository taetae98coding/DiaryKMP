package io.github.taetae98coding.diary.feature.file.ui

import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.navigation.isListDetailPane
import io.github.taetae98coding.diary.feature.file.api.FileAddNavKey
import io.github.taetae98coding.diary.feature.file.api.FileDetailNavKey
import io.github.taetae98coding.diary.feature.file.api.FileHomeNavKey

internal fun List<ScreenNavKey>.isFileListDetailPane(key: ScreenNavKey): Boolean =
    isListDetailPane(
        key = key,
        homeKey = FileHomeNavKey,
        isDetailPaneKey = ScreenNavKey::isFileDetailPaneKey,
    )

internal fun List<ScreenNavKey>.isFileAddOnDetailPane(): Boolean {
    val key = lastOrNull() ?: return false

    return key == FileHomeNavKey || (key == FileAddNavKey && isFileListDetailPane(key))
}

internal fun ScreenNavKey.isFileDetailPaneKey(): Boolean = this is FileAddNavKey || this is FileDetailNavKey
