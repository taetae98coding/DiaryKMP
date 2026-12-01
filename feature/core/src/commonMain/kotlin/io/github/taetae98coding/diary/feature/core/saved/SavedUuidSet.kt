package io.github.taetae98coding.diary.feature.core.saved

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.uuid.Uuid

// SavedStateHandle은 iOS·JVM에서 Uuid와 Set을 받지 않으므로 문자열 목록으로 저장한다.
public class SavedUuidSet(
    savedStateHandle: SavedStateHandle,
    key: String,
    initialValue: Set<Uuid> = emptySet(),
) {
    private val idList: MutableStateFlow<List<String>> =
        savedStateHandle.getMutableStateFlow(key = key, initialValue = initialValue.map(Uuid::toString))

    public val value: Set<Uuid>
        get() = idList.value.toUuidSet()

    public val flow: Flow<Set<Uuid>> = idList.map { list -> list.toUuidSet() }

    public fun update(transform: (Set<Uuid>) -> Set<Uuid>) {
        idList.update { list -> transform(list.toUuidSet()).map(Uuid::toString) }
    }

    private fun List<String>.toUuidSet(): Set<Uuid> = mapNotNullTo(LinkedHashSet()) { value -> Uuid.parseOrNull(value) }
}
