@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.feature.tag.ui.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.contact.TagDetailContactViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.memo.TagDetailMemoViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.music.TagDetailMusicViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.place.TagDetailPlaceViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.web.TagDetailWebViewModel
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.uuid.Uuid

class TagDetailTabSortRestorationTest : FunSpec() {
    private lateinit var mainDispatcher: TestDispatcher

    init {
        beforeTest {
            mainDispatcher = StandardTestDispatcher()
            Dispatchers.setMain(mainDispatcher)
        }

        afterTest {
            Dispatchers.resetMain()
        }

        tabCaseList().forEach { tabCase ->
            test("TC-34a5cc4d-c14d-4fbc-8739-b315c5213c28 ${tabCase.name} 탭에서 고른 정렬은 시스템이 앱을 정리했다가 다시 만들어도 복원된다") {
                runTest(mainDispatcher) {
                    val tagId = Arb.kotlinUuid().next()
                    val savedStateHandle = SavedStateHandle()
                    val before = tabCase.create(tagId, savedStateHandle)
                    before.select(tabCase.sort)

                    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
                    val restored = tabCase.create(tagId, SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }))

                    restored.sortUiState.test {
                        advanceUntilIdle()
                        expectMostRecentItem() shouldBe ListSortUiState(sort = tabCase.sort)
                    }
                }
            }
        }
    }

    private class SortTarget(
        val sortUiState: StateFlow<ListSortUiState>,
        val select: (ListSort) -> Unit,
    )

    private class TabCase(
        val name: String,
        val sort: ListSort,
        val create: (tagId: Uuid, savedStateHandle: SavedStateHandle) -> SortTarget,
    )

    private fun tabCaseList(): List<TabCase> =
        listOf(
            TabCase(name = "메모", sort = ListSort.TITLE) { tagId, savedStateHandle ->
                TagDetailMemoViewModel(
                    tagId = tagId,
                    scopeUiState = MutableStateFlow(TagDetailScopeUiState()),
                    savedStateHandle = savedStateHandle,
                    pageTagMemoUseCase = mockk(relaxed = true),
                    finishMemoUseCase = mockk(relaxed = true),
                    restartMemoUseCase = mockk(relaxed = true),
                    deleteMemoUseCase = mockk(relaxed = true),
                    restoreMemoUseCase = mockk(relaxed = true),
                ).let { viewModel -> SortTarget(sortUiState = viewModel.sortUiState, select = viewModel::select) }
            },
            TabCase(name = "웹", sort = ListSort.RECENTLY_UPDATED) { tagId, savedStateHandle ->
                TagDetailWebViewModel(
                    tagId = tagId,
                    scopeUiState = MutableStateFlow(TagDetailScopeUiState()),
                    savedStateHandle = savedStateHandle,
                    pageTagWebUseCase = mockk(relaxed = true),
                    deleteWebUseCase = mockk(relaxed = true),
                    restoreWebUseCase = mockk(relaxed = true),
                ).let { viewModel -> SortTarget(sortUiState = viewModel.sortUiState, select = viewModel::select) }
            },
            TabCase(name = "장소", sort = ListSort.RECENTLY_UPDATED) { tagId, savedStateHandle ->
                TagDetailPlaceViewModel(
                    tagId = tagId,
                    scopeUiState = MutableStateFlow(TagDetailScopeUiState()),
                    savedStateHandle = savedStateHandle,
                    getTagPlaceListUseCase = mockk(relaxed = true),
                    pageTagPlaceUseCase = mockk(relaxed = true),
                    deletePlaceUseCase = mockk(relaxed = true),
                    restorePlaceUseCase = mockk(relaxed = true),
                ).let { viewModel -> SortTarget(sortUiState = viewModel.sortUiState, select = viewModel::select) }
            },
            TabCase(name = "연락처", sort = ListSort.RECENTLY_UPDATED) { tagId, savedStateHandle ->
                TagDetailContactViewModel(
                    tagId = tagId,
                    scopeUiState = MutableStateFlow(TagDetailScopeUiState()),
                    savedStateHandle = savedStateHandle,
                    pageContactUseCase = mockk(relaxed = true),
                    deleteContactUseCase = mockk(relaxed = true),
                    restoreContactUseCase = mockk(relaxed = true),
                ).let { viewModel -> SortTarget(sortUiState = viewModel.sortUiState, select = viewModel::select) }
            },
            TabCase(name = "곡", sort = ListSort.RECENTLY_UPDATED) { tagId, savedStateHandle ->
                TagDetailMusicViewModel(
                    tagId = tagId,
                    scopeUiState = MutableStateFlow(TagDetailScopeUiState()),
                    savedStateHandle = savedStateHandle,
                    pageMusicUseCase = mockk(relaxed = true),
                    deleteMusicUseCase = mockk(relaxed = true),
                    restoreMusicUseCase = mockk(relaxed = true),
                ).let { viewModel -> SortTarget(sortUiState = viewModel.sortUiState, select = viewModel::select) }
            },
        )
}
