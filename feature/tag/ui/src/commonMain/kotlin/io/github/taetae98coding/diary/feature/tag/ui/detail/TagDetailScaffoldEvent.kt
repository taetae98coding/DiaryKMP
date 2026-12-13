package io.github.taetae98coding.diary.feature.tag.ui.detail

import io.github.taetae98coding.diary.core.model.tag.TagScope

internal sealed interface TagDetailScaffoldEvent {
    data object ClickNavigateUp : TagDetailScaffoldEvent

    data object ClickFinish : TagDetailScaffoldEvent

    data object ClickRestart : TagDetailScaffoldEvent

    data object ClickDelete : TagDetailScaffoldEvent

    data object ClickScope : TagDetailScaffoldEvent

    data class SelectScope(
        val scope: TagScope,
    ) : TagDetailScaffoldEvent
}
