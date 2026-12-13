package io.github.taetae98coding.diary.feature.tag.ui.link

import io.github.taetae98coding.diary.core.model.tag.Tag

internal data class TagLinkInputUiState(
    val linkedTagList: List<Tag> = emptyList(),
    val appliedQuery: String = "",
)
