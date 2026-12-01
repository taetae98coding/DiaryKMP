package io.github.taetae98coding.diary.feature.tag.ui.detail.web

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.paging.compose.collectAsLazyPagingItems
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.web.WebListEvent
import io.github.taetae98coding.diary.compose.web.WebListUndoSnackbarEffect
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeEffect
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeState
import io.github.taetae98coding.diary.feature.tag.ui.detail.tab.TagDetailTab
import kotlin.uuid.Uuid

@Composable
internal fun TagDetailWebContent(
    id: Uuid,
    viewModelStoreProvider: ViewModelStoreProvider,
    navigateToWebDetail: (Uuid) -> Unit,
    scopeState: TagDetailScopeState,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val viewModelStoreOwner = rememberViewModelStoreOwner(key = TagDetailTab.WEB, provider = viewModelStoreProvider)

    CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelStoreOwner) {
        val webViewModel = assistedMetroViewModel<TagDetailWebViewModel, TagDetailWebViewModel.Factory> { extras -> create(tagId = id, savedStateHandle = extras.createSavedStateHandle()) }
        val syncViewModel = metroViewModel<SyncRefreshViewModel>()
        val syncUiState by syncViewModel.uiState.collectAsStateWithLifecycle()
        val webPagingItems = webViewModel.webPagingData.collectAsLazyPagingItems()
        val sortUiState by webViewModel.sortUiState.collectAsStateWithLifecycle()
        val scopeUiState by webViewModel.scopeUiState.collectAsStateWithLifecycle()
        val sortSheetState = rememberDialogState()

        WebListUndoSnackbarEffect(
            onRestore = webViewModel::restore,
            effect = webViewModel.effect,
            snackbarHostState = snackbarHostState,
        )

        TagDetailScopeEffect(
            onSelect = { scope -> webViewModel.select(scope = scope) },
            state = scopeState,
        )

        TagDetailWebTab(
            onEvent = { event ->
                when (event) {
                    is TagDetailWebContentEvent.Refresh -> syncViewModel.refresh()
                    is TagDetailWebContentEvent.ClickSort -> sortSheetState.show()
                    is TagDetailWebContentEvent.SelectSort -> webViewModel.select(sort = event.sort)
                }
            },
            onWebListEvent = { event ->
                when (event) {
                    is WebListEvent.ClickWeb -> navigateToWebDetail(event.id)
                    is WebListEvent.SwipeDelete -> webViewModel.delete(id = event.id)
                }
            },
            modifier = modifier,
            sortSheetState = sortSheetState,
            webPagingItems = webPagingItems,
            isRefreshingProvider = { syncUiState.isRefreshing },
            sortProvider = { sortUiState.sort },
            scopeProvider = { scopeUiState.scope },
        )
    }
}
