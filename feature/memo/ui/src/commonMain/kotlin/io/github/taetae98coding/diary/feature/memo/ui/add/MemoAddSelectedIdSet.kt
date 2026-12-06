package io.github.taetae98coding.diary.feature.memo.ui.add

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

internal class MemoAddSelectedIdSet(
    savedStateHandle: SavedStateHandle,
    key: String,
    initialId: Uuid?,
) {
    private val idList = savedStateHandle.getMutableStateFlow(key = key, initialValue = listOfNotNull(initialId?.toString()))

    val value: Set<Uuid>
        get() = idList.value.toUuidSet()

    val flow: Flow<Set<Uuid>> = idList.map { value -> value.toUuidSet() }

    fun add(id: Uuid) {
        val value = id.toString()

        idList.update { list -> if (value in list) list else list + value }
    }

    fun remove(id: Uuid) {
        idList.update { list -> list - id.toString() }
    }
}

private fun List<String>.toUuidSet(): Set<Uuid> = mapTo(linkedSetOf(), Uuid::parse)
