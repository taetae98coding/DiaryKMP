@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.tag.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.performKeyInput
import androidx.lifecycle.SavedStateHandle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.paging.PagingData
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailFocusNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_DETAIL_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_PLACE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_WEB_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.FIRST_TAG_ID
import io.github.taetae98coding.diary.feature.tag.ui.detail.TAG_TITLE
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScreenTestHost
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceMapViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.prepareTagDetailTabViewModels
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.screenTestViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.selectTagDetailTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetail
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetailUiState
import io.github.taetae98coding.diary.feature.tag.ui.home.TagHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.tag.ui.home.TagHomeScaffoldFilterUiState
import io.github.taetae98coding.diary.feature.tag.ui.home.TagHomeScreen
import io.github.taetae98coding.diary.feature.tag.ui.home.TagHomeViewModel
import io.github.taetae98coding.diary.feature.tag.ui.home.screenTestSyncViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

internal class TagHomeDetailShortcutHost(
    private val composeRule: ComposeContentTestRule,
) {
    var tagAddCount = 0
        private set
    var memoAddCount = 0
        private set
    var webAddCount = 0
        private set
    var placeAddCount = 0
        private set

    private val listDetailBackStack = mutableStateListOf<Any>(TagHomeTestKey, TagDetailTestKey)

    fun setTagHomeWithDetail(
        isDetailVisible: State<Boolean> = mutableStateOf(true),
        isListAddVisible: State<Boolean> = isDetailVisible,
    ) {
        val viewModels = prepareViewModels()

        composeRule.setContent {
            TagDetailScreenTestHost {
                Row {
                    TagHome(
                        viewModels = viewModels,
                        isListAddVisibleProvider = { isListAddVisible.value },
                        modifier = Modifier.weight(1F).fillMaxHeight(),
                    )
                    if (isDetailVisible.value) {
                        TagDetail(viewModels = viewModels, modifier = Modifier.weight(1F).fillMaxHeight())
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    fun setTagHomeWithDetailInListDetailScene(restorationTester: StateRestorationTester = StateRestorationTester(composeRule)) {
        val viewModels = prepareViewModels()

        restorationTester.setContent {
            TagDetailScreenTestHost {
                val holder = rememberListDetailPlaceholderStateHolder()

                CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
                    NavDisplay(
                        backStack = listDetailBackStack,
                        sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                        entryDecorators =
                            listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberListDetailPlaceholderNavEntryDecorator(holder),
                                rememberListDetailFocusNavEntryDecorator(holder),
                            ),
                        entryProvider =
                            entryProvider {
                                entry<TagHomeTestKey>(metadata = ListDetailSceneStrategy.listPane(sceneKey = TagHomeTestKey)) {
                                    TagHome(viewModels = viewModels, isListAddVisibleProvider = { true })
                                }
                                entry<TagDetailTestKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = TagHomeTestKey)) {
                                    TagDetail(viewModels = viewModels)
                                }
                                entry<OtherTagDetailTestKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = TagHomeTestKey)) {
                                    TagDetail(viewModels = viewModels)
                                }
                                entry<OtherScreenTestKey> { Text(text = OTHER_SCREEN_TEXT) }
                            },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    fun openOtherTagDetail() {
        composeRule.runOnIdle { listDetailBackStack.add(OtherTagDetailTestKey) }
        composeRule.waitForIdle()
    }

    fun openOtherScreen() {
        composeRule.runOnIdle { listDetailBackStack.add(OtherScreenTestKey) }
        composeRule.waitForIdle()
    }

    fun navigateBack() {
        composeRule.runOnIdle { listDetailBackStack.removeLastOrNull() }
        composeRule.waitForIdle()
    }

    private fun prepareViewModels(): HostViewModels {
        prepareTagDetailTabViewModels()

        return HostViewModels(
            tagHomeViewModel = tagHomeViewModel(),
            detailViewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            placeMapViewModel = mockk<TagDetailPlaceMapViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(TagDetailPlaceUiState.Loading) },
        )
    }

    @Composable
    private fun TagHome(
        viewModels: HostViewModels,
        isListAddVisibleProvider: () -> Boolean,
        modifier: Modifier = Modifier,
    ) {
        TagHomeScreen(
            navigateToAdd = { tagAddCount += 1 },
            navigateToDetail = {},
            navigateToFilter = {},
            navigateToFinishedList = {},
            navigateToSearch = {},
            componentVisibleProvider = { TagHomeScaffoldComponentVisible(isAddButtonVisible = isListAddVisibleProvider()) },
            gridState = rememberLazyGridState(),
            tagViewModel = viewModels.tagHomeViewModel,
            syncViewModel = screenTestSyncViewModel(),
            modifier = modifier,
        )
    }

    @Composable
    private fun TagDetail(
        viewModels: HostViewModels,
        modifier: Modifier = Modifier,
    ) {
        TagDetailScreen(
            navigateUp = {},
            navigateToTagAdd = {},
            navigateToDetail = {},
            navigateToMemoAdd = { memoAddCount += 1 },
            navigateToMemoDetail = {},
            navigateToMemoFinishedList = {},
            navigateToWebAdd = { webAddCount += 1 },
            navigateToWebDetail = {},
            navigateToPlaceAdd = { placeAddCount += 1 },
            navigateToPlaceDetail = {},
            navigateToContactAdd = {},
            navigateToContactDetail = {},
            navigateToChecklistAdd = {},
            navigateToChecklistDetail = {},
            navigateToMusicAdd = {},
            navigateToMusicDetail = {},
            navigateToQrAdd = {},
            navigateToQrDetail = {},
            id = FIRST_TAG_ID,
            tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
            componentVisibleProvider = { TagDetailScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
            detailViewModel = viewModels.detailViewModel,
            scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
            placeMapViewModel = viewModels.placeMapViewModel,
            modifier = modifier,
            navigateToDDayAdd = {},
            navigateToDDayDetail = {},
            navigateToRoutineAdd = {},
            navigateToRoutineDetail = {},
            navigateToRoutineFinishedList = {},
        )
    }

    private fun tagHomeViewModel(): TagHomeViewModel {
        val viewModel = mockk<TagHomeViewModel>()
        every { viewModel.sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.TITLE))
        every { viewModel.tagPagingData } returns MutableStateFlow(PagingData.empty())
        every { viewModel.effect } returns emptyFlow()
        every { viewModel.filterUiState } returns MutableStateFlow(TagHomeScaffoldFilterUiState(isLoaded = true))
        return viewModel
    }
}

private class HostViewModels(
    val tagHomeViewModel: TagHomeViewModel,
    val detailViewModel: TagDetailViewModel,
    val placeMapViewModel: TagDetailPlaceMapViewModel,
)

private data object TagHomeTestKey

private data object TagDetailTestKey

private data object OtherTagDetailTestKey

private data object OtherScreenTestKey

private const val OTHER_SCREEN_TEXT = "OtherScreen"

internal fun SemanticsNodeInteraction.performAddShortcut() {
    performKeyInput {
        keyDown(Key.MetaLeft)
        keyDown(Key.A)
        keyUp(Key.A)
        keyUp(Key.MetaLeft)
    }
}
