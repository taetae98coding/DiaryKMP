package io.github.taetae98coding.diary.feature.memo.ui.web

import io.github.taetae98coding.diary.core.model.web.Web

internal data class MemoWebInputUiState(
    val selectedWebList: List<Web> = emptyList(),
    val appliedQuery: String = "",
)
