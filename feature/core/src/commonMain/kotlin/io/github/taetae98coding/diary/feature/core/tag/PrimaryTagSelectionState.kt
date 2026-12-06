@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.core.tag

import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.tag.primary.PrimaryTagInputUiState
import io.github.taetae98coding.diary.core.model.tag.Tag
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

public class PrimaryTagSelectionState(
    savedStateHandle: SavedStateHandle,
    initialPrimaryTagId: Uuid?,
    getSelectedTag: (tagIdSet: Set<Uuid>) -> Flow<Result<List<Tag>>>,
) {
    private val tagIdList = savedStateHandle.getMutableStateFlow(key = KEY_TAG_ID_LIST, initialValue = listOfNotNull(initialPrimaryTagId?.toString()))
    private val primaryTagId = savedStateHandle.getMutableStateFlow(key = KEY_PRIMARY_TAG_ID, initialValue = initialPrimaryTagId?.toString())

    public val selection: PrimaryTagSelectionUiState
        get() = selection(tagIdList = tagIdList.value, primaryTagId = primaryTagId.value)

    public val selectionUiState: Flow<PrimaryTagSelectionUiState> = combine(tagIdList, primaryTagId, ::selection)

    private val selectedTagList: Flow<List<Tag>> =
        selectionUiState
            .map { value -> value.tagIdSet }
            .flatMapLatest { tagIdSet -> getSelectedTag(tagIdSet) }
            .map { result -> result.getOrNull().orEmpty() }

    public val uiState: Flow<PrimaryTagInputUiState> =
        combine(selectedTagList, selectionUiState) { selectedTagList, selection ->
            PrimaryTagInputUiState(
                selectedTagList = selectedTagList,
                primaryTagId = selection.primaryTagId?.takeIf { tagId -> selectedTagList.any { tag -> tag.id == tagId } },
            )
        }

    public fun selectTag(tagId: Uuid) {
        tagIdList.update { value -> value.plusDistinct(tagId) }
    }

    public fun unselectTag(tagId: Uuid) {
        tagIdList.update { value -> value - tagId.toString() }
        primaryTagId.update { value -> value?.takeIf { primaryTagId -> primaryTagId != tagId.toString() } }
    }

    public fun selectPrimaryTag(tagId: Uuid) {
        tagIdList.update { value -> value.plusDistinct(tagId) }
        primaryTagId.value = tagId.toString()
    }

    public fun unselectPrimaryTag() {
        primaryTagId.value = null
    }

    private companion object {
        const val KEY_TAG_ID_LIST = "primaryTagSelection.tagIdList"
        const val KEY_PRIMARY_TAG_ID = "primaryTagSelection.primaryTagId"
    }
}

private fun selection(
    tagIdList: List<String>,
    primaryTagId: String?,
): PrimaryTagSelectionUiState =
    PrimaryTagSelectionUiState(
        tagIdSet = tagIdList.mapTo(linkedSetOf(), Uuid::parse),
        primaryTagId = primaryTagId?.let(Uuid::parse),
    )

private fun List<String>.plusDistinct(id: Uuid): List<String> {
    val value = id.toString()

    return if (value in this) this else this + value
}
