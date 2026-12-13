package io.github.taetae98coding.diary.feature.playlist.ui.home

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.playlist.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import io.mockk.verify
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class PlaylistHomeSortRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-877ba360-f896-4d1d-9348-1c91c9661a71 화면이 재생성되어도 고른 정렬을 유지한다`() {
        val musicList = sortMusicList()
        val viewModel = playlistHomeViewModel(pageMusicUseCase = sortPageMusicUseCase(titleOrderList = musicList))
        val syncViewModel = sortSyncViewModel()
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            DiaryTheme {
                PlaylistHomeScreen(
                    navigateUp = {},
                    navigateToAdd = {},
                    navigateToDetail = {},
                    componentVisibleProvider = { PlaylistHomeScaffoldComponentVisible() },
                    musicViewModel = viewModel,
                    syncViewModel = syncViewModel,
                )
            }
        }
        composeRule.waitUntilMusicCardTitleList(musicList.titleList())
        composeRule.selectSort(label = RECENTLY_UPDATED_SORT_LABEL)
        composeRule.waitUntilMusicCardTitleList(musicList.recentlyUpdatedOrder().titleList())

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitUntilMusicCardTitleList(musicList.recentlyUpdatedOrder().titleList())

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule.onNodeWithText(RECENTLY_UPDATED_SORT_LABEL).assertExists()
        composeRule.musicCardTitleList() shouldBe musicList.recentlyUpdatedOrder().titleList()
    }

    @Test
    fun `TC-ff15c7c9-72fc-41ce-8f6f-cc0d4f27cd40 시스템이 앱을 정리했다가 다시 만들면 고른 정렬을 복원한다`() {
        val musicList = sortMusicList()
        val savedStateHandle = SavedStateHandle()
        var viewModel = playlistHomeViewModel(pageMusicUseCase = sortPageMusicUseCase(titleOrderList = musicList), savedStateHandle = savedStateHandle)
        val syncViewModel = sortSyncViewModel()
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            DiaryTheme {
                PlaylistHomeScreen(
                    navigateUp = {},
                    navigateToAdd = {},
                    navigateToDetail = {},
                    componentVisibleProvider = { PlaylistHomeScaffoldComponentVisible() },
                    musicViewModel = viewModel,
                    syncViewModel = syncViewModel,
                )
            }
        }
        composeRule.waitUntilMusicCardTitleList(musicList.titleList())
        composeRule.selectSort(label = RECENTLY_UPDATED_SORT_LABEL)
        composeRule.waitUntilMusicCardTitleList(musicList.recentlyUpdatedOrder().titleList())

        val restoredPageMusicUseCase = sortPageMusicUseCase(titleOrderList = musicList)
        viewModel =
            playlistHomeViewModel(
                pageMusicUseCase = restoredPageMusicUseCase,
                savedStateHandle = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }),
            )
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitUntilMusicCardTitleList(musicList.recentlyUpdatedOrder().titleList())

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule.onNodeWithText(RECENTLY_UPDATED_SORT_LABEL).assertExists()
        composeRule.musicCardTitleList() shouldBe musicList.recentlyUpdatedOrder().titleList()
        verify { restoredPageMusicUseCase(parameter = ListSort.RECENTLY_UPDATED) }
        verify(exactly = 0) { restoredPageMusicUseCase(parameter = ListSort.TITLE) }
    }
}
