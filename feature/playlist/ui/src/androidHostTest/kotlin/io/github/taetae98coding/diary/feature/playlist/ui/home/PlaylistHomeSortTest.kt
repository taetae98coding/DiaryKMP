package io.github.taetae98coding.diary.feature.playlist.ui.home

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.empty.DIARY_EMPTY_BOX_TEST_TAG
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.playlist.Music
import io.github.taetae98coding.diary.domain.playlist.usecase.PageMusicUseCase
import io.github.taetae98coding.diary.feature.playlist.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class PlaylistHomeSortTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-38048bb0-70cf-4cbf-9dad-cd106f80dbe3 목록 위에 현재 정렬을 표시한다`() {
        setPlaylistHomeScaffold(musicPagingData = musicPagingDataOf(sortMusicList()))

        composeRule.onNodeWithContentDescription(LIST_SORT_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithText(TITLE_SORT_LABEL).assertExists()
    }

    @Test
    fun `TC-56c5e5bb-1bda-49fd-b7a2-be9ebc30bb34 정렬 컨트롤을 누르면 고를 수 있는 정렬이 나타난다`() {
        val musicList = sortMusicList()
        setPlaylistHomeScreen(pageMusicUseCase = sortPageMusicUseCase(titleOrderList = musicList))
        composeRule.waitUntilMusicCardTitleList(musicList.titleList())

        composeRule.openSortSheet()

        composeRule.onNodeWithText(SORT_SHEET_TITLE).assertExists()
        composeRule.onNode(hasText(TITLE_SORT_LABEL) and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText(RECENTLY_UPDATED_SORT_LABEL) and isSelectable()).assertIsNotSelected()
        composeRule.onNodeWithText(DEFAULT_SORT_LABEL).assertDoesNotExist()
    }

    @Test
    fun `TC-ec08b8c3-eb5d-4909-b250-05cb03314a7d 최근 수정순을 고르면 목록이 수정 시각 내림차순으로 바뀐다`() {
        val musicList = sortMusicList()
        setPlaylistHomeScreen(pageMusicUseCase = sortPageMusicUseCase(titleOrderList = musicList))
        composeRule.waitUntilMusicCardTitleList(musicList.titleList())

        composeRule.selectSort(label = RECENTLY_UPDATED_SORT_LABEL)
        composeRule.waitUntilMusicCardTitleList(musicList.recentlyUpdatedOrder().titleList())

        composeRule.onNodeWithText(SORT_SHEET_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(RECENTLY_UPDATED_SORT_LABEL).assertExists()
        composeRule.onNodeWithText(TITLE_SORT_LABEL).assertDoesNotExist()
        composeRule.musicCardTitleList() shouldBe musicList.recentlyUpdatedOrder().titleList()
    }

    @Test
    fun `TC-45d9ba5d-d195-4b4e-beb6-42953f6c755e 지금 선택된 정렬을 다시 골라도 순서가 바뀌지 않는다`() {
        val musicList = sortMusicList()
        val pageMusicUseCase = sortPageMusicUseCase(titleOrderList = musicList)
        setPlaylistHomeScreen(pageMusicUseCase = pageMusicUseCase)
        composeRule.waitUntilMusicCardTitleList(musicList.titleList())

        composeRule.selectSort(label = TITLE_SORT_LABEL)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(SORT_SHEET_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(TITLE_SORT_LABEL).assertExists()
        composeRule.musicCardTitleList() shouldBe musicList.titleList()
        verify(exactly = 0) { pageMusicUseCase(parameter = ListSort.RECENTLY_UPDATED) }
    }

    @Test
    fun `TC-805714d4-a3d1-437a-8352-516d96b3b02c 목록을 처음 준비하는 동안에는 정렬 컨트롤이 표시되지 않는다`() {
        setPlaylistHomeScaffold(musicPagingData = loadingMusicPagingData())

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(LIST_SORT_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-805714d4-a3d1-437a-8352-516d96b3b02c 곡이 없어 빈 상태이면 정렬 컨트롤이 표시되지 않는다`() {
        setPlaylistHomeScaffold(musicPagingData = musicPagingDataOf(emptyList()))

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertExists()
        composeRule.onNodeWithContentDescription(LIST_SORT_DESCRIPTION).assertDoesNotExist()
    }

    private fun setPlaylistHomeScaffold(musicPagingData: PagingData<Music>) {
        val musicPagingDataFlow = MutableStateFlow(musicPagingData)

        composeRule.setContent {
            DiaryTheme {
                PlaylistHomeScaffold(
                    onEvent = {},
                    onMusicListEvent = {},
                    musicPagingItems = musicPagingDataFlow.collectAsLazyPagingItems(),
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun setPlaylistHomeScreen(pageMusicUseCase: PageMusicUseCase) {
        val viewModel = playlistHomeViewModel(pageMusicUseCase = pageMusicUseCase)
        val syncViewModel = sortSyncViewModel()

        composeRule.setContent {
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
        composeRule.waitForIdle()
    }
}
