package io.github.taetae98coding.diary.feature.tag.ui.detail.scope

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.github.taetae98coding.diary.library.coroutines.flow.WhileUiSubscribed
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.uuid.Uuid

@AssistedInject
internal class TagDetailScopeViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(TagDetailScopeViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): TagDetailScopeViewModel = create(savedStateHandle = extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): TagDetailScopeViewModel
    }

    private val scopeName = savedStateHandle.getMutableStateFlow(key = SCOPE_KEY, initialValue = TagScope.SELF.name)

    val uiState: StateFlow<TagDetailScopeUiState> =
        scopeName
            .map { name -> TagDetailScopeUiState(scope = name.toTagScope()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileUiSubscribed,
                initialValue = TagDetailScopeUiState(scope = scopeName.value.toTagScope()),
            )

    fun select(scope: TagScope) {
        scopeName.value = scope.name
    }
}

// 목록에서 다른 태그를 고르면 같은 entry가 대상만 바꿔 이어지므로, 대상 id로만 키를 정하면 돌아온 대상이 이전 방문의
// ViewModel을 다시 쓴다. 대상에 들어올 때마다 새 키를 만들고 저장 상태에 남겨, 재생성과 종료 뒤 복원에서만 같은 ViewModel을 되찾는다.
@Composable
internal fun rememberTagDetailScopeViewModelKey(id: Uuid): String = key(id) { rememberSaveable { "TagDetailScopeViewModel:${Uuid.random()}" } }

private const val SCOPE_KEY = "scope"

private fun String.toTagScope(): TagScope = TagScope.entries.firstOrNull { scope -> scope.name == this } ?: TagScope.SELF
