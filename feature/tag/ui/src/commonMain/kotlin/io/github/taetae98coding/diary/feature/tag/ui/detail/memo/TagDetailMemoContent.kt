package io.github.taetae98coding.diary.feature.tag.ui.detail.memo

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.core.button.ListEntryButton
import io.github.taetae98coding.diary.feature.core.memo.EntityDetailMemoConnector
import io.github.taetae98coding.diary.feature.tag.ui.Res
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTabState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.rememberTagDetailTabLifecycleOwner
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_memo_empty_description
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_memo_empty_title
import io.github.taetae98coding.diary.feature.tag.ui.tag_detail_memo_finished_list_action_label
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun TagDetailMemoContent(
    id: Uuid,
    viewModelStoreProvider: ViewModelStoreProvider,
    navigateToMemoDetail: (Uuid) -> Unit,
    navigateToMemoFinishedList: () -> Unit,
    scopeUiState: StateFlow<TagDetailScopeUiState>,
    tabState: TagDetailTabState,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val viewModelStoreOwner = rememberViewModelStoreOwner(key = TagDetailTab.MEMO, provider = viewModelStoreProvider)
    val lifecycleOwner = rememberTagDetailTabLifecycleOwner(tab = TagDetailTab.MEMO, tabState = tabState)

    CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelStoreOwner, LocalLifecycleOwner provides lifecycleOwner) {
        val memoViewModel = assistedMetroViewModel<TagDetailMemoViewModel, TagDetailMemoViewModel.Factory> { extras -> create(tagId = id, scopeUiState = scopeUiState, savedStateHandle = extras.createSavedStateHandle()) }
        val scopeUiState by memoViewModel.scopeUiState.collectAsStateWithLifecycle()
        EntityDetailMemoConnector(
            memoViewModel = memoViewModel,
            syncViewModel = metroViewModel(),
            navigateToMemoDetail = navigateToMemoDetail,
            emptyTitle = stringResource(Res.string.tag_detail_memo_empty_title),
            emptyDescription = stringResource(Res.string.tag_detail_memo_empty_description),
            modifier = modifier,
            snackbarHostState = snackbarHostState,
            filterProvider = { scopeUiState.scope },
            trailing = {
                ListEntryButton(
                    onClick = navigateToMemoFinishedList,
                    label = stringResource(Res.string.tag_detail_memo_finished_list_action_label),
                )
            },
        )
    }
}
