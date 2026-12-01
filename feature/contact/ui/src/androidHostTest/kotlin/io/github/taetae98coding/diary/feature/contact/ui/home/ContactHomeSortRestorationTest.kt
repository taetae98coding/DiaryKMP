package io.github.taetae98coding.diary.feature.contact.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.contact.ContactFilter
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.domain.contact.usecase.DeleteContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.PageContactUseCase
import io.github.taetae98coding.diary.domain.contact.usecase.RestoreContactUseCase
import io.github.taetae98coding.diary.feature.contact.ui.refreshableList
import io.github.taetae98coding.diary.feature.contact.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class ContactHomeSortRestorationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-fcbd2e9d-128a-4043-a329-ea2a7f63f1c4 시스템이 앱을 정리했다가 다시 만들면 고른 정렬과 보던 목록 위치를 복원한다`() {
        val nameOrderList =
            List(RESTORATION_CONTACT_COUNT) { index ->
                testContact(name = "연락처-${index.toString().padStart(length = 2, padChar = '0')}-${Arb.string().next()}")
            }
        val recentOrderList = nameOrderList.reversed()
        val pageContactUseCase = mockk<PageContactUseCase>()
        every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.NAME, filter = ContactFilter())) } returns
            flowOf(Result.success(contactPagingDataOf(nameOrderList)))
        every { pageContactUseCase(parameter = PageContactUseCase.Parameter(sort = ListSort.RECENTLY_UPDATED, filter = ContactFilter())) } returns
            flowOf(Result.success(contactPagingDataOf(recentOrderList)))
        val syncViewModel = mockk<SyncRefreshViewModel>()
        every { syncViewModel.uiState } returns MutableStateFlow(SyncRefreshUiState())
        justRun { syncViewModel.refresh() }
        val savedStateHandle = SavedStateHandle()
        var viewModel = contactHomeViewModel(pageContactUseCase = pageContactUseCase, savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)

        restorationTester.setContent {
            DiaryTheme {
                ContactHomeScreen(
                    navigateUp = {},
                    navigateToAdd = {},
                    navigateToDetail = {},
                    componentVisibleProvider = { ContactHomeScaffoldComponentVisible() },
                    contactViewModel = viewModel,
                    syncViewModel = syncViewModel,
                )
            }
        }
        waitUntilNameExists(
            nameOrderList
                .first()
                .contact.detail.name,
        )
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        waitUntilNameExists(
            recentOrderList
                .first()
                .contact.detail.name,
        )
        composeRule.refreshableList().performScrollToIndex(RESTORATION_SCROLL_INDEX)
        composeRule.onNodeWithText(recentOrderList[RESTORATION_SCROLL_INDEX].contact.detail.name).assertIsDisplayed()

        // 시스템이 앱을 정리하면 ViewModel은 사라지고 저장해 둔 상태만 새 ViewModel에 넘어온다.
        viewModel =
            contactHomeViewModel(
                pageContactUseCase = pageContactUseCase,
                savedStateHandle = SavedStateHandle(savedStateHandle.keys().associateWith { key -> savedStateHandle.get<Any?>(key) }),
            )
        restorationTester.emulateSavedInstanceStateRestore()
        waitUntilNameExists(recentOrderList[RESTORATION_SCROLL_INDEX].contact.detail.name)

        viewModel.sortUiState.value shouldBe ListSortUiState(sort = ListSort.RECENTLY_UPDATED)
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertIsDisplayed()
        composeRule.onNodeWithText(recentOrderList[RESTORATION_SCROLL_INDEX].contact.detail.name).assertIsDisplayed()
        composeRule
            .onNodeWithText(
                recentOrderList
                    .first()
                    .contact.detail.name,
            ).assertDoesNotExist()
    }

    private fun contactHomeViewModel(
        pageContactUseCase: PageContactUseCase,
        savedStateHandle: SavedStateHandle,
    ): ContactHomeViewModel =
        ContactHomeViewModel(
            savedStateHandle = savedStateHandle,
            pageContactUseCase = pageContactUseCase,
            deleteContactUseCase = mockk<DeleteContactUseCase>(),
            restoreContactUseCase = mockk<RestoreContactUseCase>(),
        )

    private fun waitUntilNameExists(name: String) {
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val RESTORATION_CONTACT_COUNT = 60
        const val RESTORATION_SCROLL_INDEX = 50
        const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        const val DEFAULT_SORT_DESCRIPTION = "List sort"
        const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
    }
}
