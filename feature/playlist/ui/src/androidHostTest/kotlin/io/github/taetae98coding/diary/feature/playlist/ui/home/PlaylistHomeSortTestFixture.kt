package io.github.taetae98coding.diary.feature.playlist.ui.home

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.music.MUSIC_CARD_TEST_TAG
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.playlist.Music
import io.github.taetae98coding.diary.domain.playlist.usecase.DeleteMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.PageMusicUseCase
import io.github.taetae98coding.diary.domain.playlist.usecase.RestoreMusicUseCase
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Duration.Companion.seconds

internal const val LIST_SORT_DESCRIPTION = "List sort"
internal const val SORT_SHEET_TITLE = "Sort"
internal const val TITLE_SORT_LABEL = "Title"
internal const val RECENTLY_UPDATED_SORT_LABEL = "Recently updated"
internal const val DEFAULT_SORT_LABEL = "Default"

private const val SORT_LIST_TIMEOUT_MILLIS = 5_000L
private val SORT_MUSIC_TITLE_LIST = listOf("SortMusicAlpha", "SortMusicBravo", "SortMusicCharlie")

// 제목 오름차순으로 놓으면 수정 시각이 이른 곡부터 놓이도록 만들어, 두 정렬의 순서가 서로 반대가 되게 한다.
internal fun sortMusicList(): List<Music> {
    val updatedAt = Arb.secondPrecisionInstant().next()

    return SORT_MUSIC_TITLE_LIST.mapIndexed { index, title -> testMusic(title = title).copy(updatedAt = updatedAt + index.seconds) }
}

internal fun List<Music>.recentlyUpdatedOrder(): List<Music> = sortedByDescending { music -> music.updatedAt }

internal fun List<Music>.titleList(): List<String> = map { music -> music.detail.title }

internal fun sortPageMusicUseCase(titleOrderList: List<Music>): PageMusicUseCase {
    val pageMusicUseCase = mockk<PageMusicUseCase>()
    every { pageMusicUseCase(parameter = ListSort.TITLE) } returns flowOf(Result.success(musicPagingDataOf(titleOrderList)))
    every { pageMusicUseCase(parameter = ListSort.RECENTLY_UPDATED) } returns
        flowOf(Result.success(musicPagingDataOf(titleOrderList.recentlyUpdatedOrder())))

    return pageMusicUseCase
}

internal fun playlistHomeViewModel(
    pageMusicUseCase: PageMusicUseCase,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
): PlaylistHomeViewModel =
    PlaylistHomeViewModel(
        savedStateHandle = savedStateHandle,
        pageMusicUseCase = pageMusicUseCase,
        deleteMusicUseCase = mockk<DeleteMusicUseCase>(),
        restoreMusicUseCase = mockk<RestoreMusicUseCase>(),
    )

internal fun sortSyncViewModel(): SyncRefreshViewModel =
    mockk<SyncRefreshViewModel>(relaxed = true) {
        every { uiState } returns MutableStateFlow(SyncRefreshUiState())
    }

internal fun SemanticsNodeInteractionsProvider.musicCardTitleList(): List<String> =
    onAllNodes(hasTestTag(MUSIC_CARD_TEST_TAG))
        .fetchSemanticsNodes()
        .mapNotNull { node ->
            node.config
                .getOrElse(SemanticsProperties.Text) { emptyList() }
                .firstOrNull()
                ?.text
        }

internal fun ComposeTestRule.waitUntilMusicCardTitleList(titleList: List<String>) {
    waitUntil(timeoutMillis = SORT_LIST_TIMEOUT_MILLIS) { musicCardTitleList() == titleList }
}

internal fun ComposeTestRule.openSortSheet() {
    onNodeWithContentDescription(LIST_SORT_DESCRIPTION).performClick()
    waitForIdle()
}

internal fun ComposeTestRule.selectSort(label: String) {
    openSortSheet()
    onNode(hasText(label) and isSelectable()).performClick()
    waitUntil(timeoutMillis = SORT_LIST_TIMEOUT_MILLIS) { onAllNodesWithText(SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty() }
}
