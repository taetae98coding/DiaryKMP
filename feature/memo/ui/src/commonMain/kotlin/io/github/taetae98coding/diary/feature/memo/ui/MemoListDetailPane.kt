package io.github.taetae98coding.diary.feature.memo.ui

import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoHomeNavKey

internal fun List<ScreenNavKey>.findMemoDetailPaneListKey(
    key: ScreenNavKey,
    isListKey: (ScreenNavKey) -> Boolean,
): ScreenNavKey? {
    val index = lastIndexOf(key)
    if (index < 0 || !key.isMemoDetailPaneKey()) return null

    return subList(0, index)
        .lastOrNull { belowKey -> !belowKey.isMemoDetailPaneKey() }
        ?.takeIf(isListKey)
}

private fun ScreenNavKey.isMemoDetailPaneKey(): Boolean = topLevelListKey == MemoHomeNavKey
