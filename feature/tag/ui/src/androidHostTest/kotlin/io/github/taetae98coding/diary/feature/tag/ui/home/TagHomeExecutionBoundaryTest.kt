package io.github.taetae98coding.diary.feature.tag.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.core.testing.tag.tagDetail
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.tag.usecase.GetTopLevelTagFilterUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageFilteredTagUseCase
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.tag.ui.list.tagPagingDataOf
import io.github.taetae98coding.diary.feature.tag.ui.refreshableList
import io.github.taetae98coding.diary.feature.tag.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Instant
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class TagHomeExecutionBoundaryTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-958b9fa4-e244-4be6-86d5-865a55ca9637 태그를 선택하면 그 태그의 TagDetail 화면으로 이동한다`() {
        val tagList = tagList()
        val navigatedIdList = mutableListOf<Uuid>()
        val viewModel = screenTestViewModel(tagList = tagList)
        composeRule.setContent { Home(viewModel = viewModel, navigateToDetail = navigatedIdList::add) }

        composeRule.onNodeWithText(tagList.first().detail.title).performClick()
        composeRule.waitForIdle()

        navigatedIdList shouldBe listOf(tagList.first().id)
    }

    @Test
    fun `TC-b7ed17a2-e9cb-4646-b39d-886539897d9d 화면이 회전하거나 재생성되어도 필터 선택, 정렬 선택과 보던 자리가 그대로다`() {
        val tagList = tagList()
        val viewModel =
            screenTestViewModel(
                tagList = tagList,
                sort = ListSort.RECENTLY_UPDATED,
                filterUiState = TagHomeScaffoldFilterUiState(isLoaded = true, isApplied = true),
            )
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent { Home(viewModel = viewModel) }
        scrollList()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule
            .onNodeWithContentDescription(DEFAULT_FILTER_BUTTON_DESCRIPTION)
            .assert(hasStateDescription(DEFAULT_FILTER_APPLIED_STATE_DESCRIPTION))
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        assertScrolledPosition(tagList)
    }

    @Test
    fun `TC-e529ef26-70d6-44c1-b03c-764878963d12 시스템이 앱을 정리한 뒤 다시 만들면 필터 선택은 이어지고 고른 정렬과 보던 위치가 복원된다`() {
        val tagList = tagList()
        val savedStateHandle = SavedStateHandle()
        var nextViewModel = savedStateViewModel(tagList = tagList, savedStateHandle = savedStateHandle)
        val restorationTester = StateRestorationTester(composeRule)
        // 시스템이 앱을 정리하면 ViewModel도 사라지므로, 복원으로 컴포지션을 다시 만들 때만 저장된 값으로 만든 새 ViewModel을 받게 한다.
        restorationTester.setContent {
            val viewModel = remember { nextViewModel }
            Home(viewModel = viewModel)
        }
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(tagList.first().detail.title).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription(DEFAULT_SORT_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(DEFAULT_SORT_SHEET_TITLE).fetchSemanticsNodes().isEmpty()
        }
        scrollList()
        val restoredRequestedSortList = mutableListOf<ListSort>()
        nextViewModel = savedStateViewModel(tagList = tagList, savedStateHandle = savedStateHandle.restored(), requestedSortList = restoredRequestedSortList)

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule
            .onNodeWithContentDescription(DEFAULT_FILTER_BUTTON_DESCRIPTION)
            .assert(hasStateDescription(DEFAULT_FILTER_APPLIED_STATE_DESCRIPTION))
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertDoesNotExist()
        assertScrolledPosition(tagList)
        restoredRequestedSortList.distinct() shouldBe listOf(ListSort.RECENTLY_UPDATED)
    }

    @Test
    fun `TC-987559f4-437f-45bc-b7cb-cb03fb99eed7 앱을 다시 실행하면 필터 선택은 이어지고 정렬은 처음으로 돌아가며 목록은 맨 위부터 보인다`() {
        val tagList = tagList()
        val filterUiState = TagHomeScaffoldFilterUiState(isLoaded = true, isApplied = true)
        var nextViewModel = screenTestViewModel(tagList = tagList, sort = ListSort.RECENTLY_UPDATED, filterUiState = filterUiState)
        var launchCount by mutableIntStateOf(0)
        // 앱을 다시 실행하면 저장된 화면 상태와 ViewModel이 모두 사라지므로, 새 ViewModel로 저장 상태 없이 화면을 다시 구성한다.
        composeRule.setContent {
            key(launchCount) {
                val viewModel = remember { nextViewModel }
                Home(viewModel = viewModel)
            }
        }
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertExists()
        scrollList()
        // 필터 선택은 기기에 저장된 값으로 다시 조회되므로 새 ViewModel도 켜진 선택을 받는다.
        nextViewModel = screenTestViewModel(tagList = tagList, filterUiState = filterUiState)

        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()

        composeRule
            .onNodeWithContentDescription(DEFAULT_FILTER_BUTTON_DESCRIPTION)
            .assert(hasStateDescription(DEFAULT_FILTER_APPLIED_STATE_DESCRIPTION))
        composeRule.onNodeWithText(DEFAULT_TITLE_SORT).assertExists()
        composeRule.onNodeWithText(DEFAULT_RECENTLY_UPDATED_SORT).assertDoesNotExist()
        composeRule.onNodeWithText(tagList.first().detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(tagList[SCROLLED_INDEX].detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-16593ef2-28c2-4a39-aad2-b5d4b44f99e5 앱이 백그라운드에 다녀와도 보던 자리가 그대로다`() {
        val tagList = tagList()
        val viewModel = screenTestViewModel(tagList = tagList)
        composeRule.setContent { Home(viewModel = viewModel) }
        scrollList()

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        assertScrolledPosition(tagList)
    }

    @Test
    fun `TC-298d209f-8f5c-4c93-b7e9-e052715b4efa 태그 상세, 검색이나 완료된 태그 확인에 다녀와도 보던 자리가 그대로다`() {
        val tagList = tagList()
        val viewModel = screenTestViewModel(tagList = tagList)
        var isTagHomeOnTop by mutableStateOf(true)
        composeRule.setContent {
            // 내비게이션이 뒤에 쌓인 화면을 컴포지션에서 내리고 저장 상태만 보관하는 것을 그대로 따른다.
            val saveableStateHolder = rememberSaveableStateHolder()
            if (isTagHomeOnTop) {
                saveableStateHolder.SaveableStateProvider(key = TAG_HOME_ENTRY_KEY) {
                    Home(viewModel = viewModel)
                }
            }
        }
        scrollList()

        composeRule.runOnIdle { isTagHomeOnTop = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isTagHomeOnTop = true }
        composeRule.waitForIdle()

        assertScrolledPosition(tagList)
    }

    @Test
    fun `TC-8539bb12-6399-48db-b8a6-8c1c82893c30 화면에 들어오거나 다른 화면에서 돌아오는 것만으로는 새로고침하지 않는다`() {
        val viewModel = screenTestViewModel(tagList = tagList())
        val syncViewModel = screenTestSyncViewModel()
        var isTagHomeOnTop by mutableStateOf(true)
        composeRule.setContent {
            // 내비게이션이 뒤에 쌓인 화면을 컴포지션에서 내리고 저장 상태만 보관하는 것을 그대로 따른다.
            val saveableStateHolder = rememberSaveableStateHolder()
            if (isTagHomeOnTop) {
                saveableStateHolder.SaveableStateProvider(key = TAG_HOME_ENTRY_KEY) {
                    Home(viewModel = viewModel, syncViewModel = syncViewModel)
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnIdle { isTagHomeOnTop = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isTagHomeOnTop = true }
        composeRule.waitForIdle()

        verify(exactly = 0) { syncViewModel.refresh() }
    }

    @Composable
    private fun Home(
        viewModel: TagHomeViewModel,
        navigateToDetail: (Uuid) -> Unit = {},
        syncViewModel: SyncRefreshViewModel = screenTestSyncViewModel(),
    ) {
        DiaryTheme {
            TagHomeScreen(
                navigateToAdd = {},
                navigateToDetail = navigateToDetail,
                navigateToFilter = {},
                navigateToFinishedList = {},
                navigateToSearch = {},
                gridState = rememberLazyGridState(),
                tagViewModel = viewModel,
                syncViewModel = syncViewModel,
                componentVisibleProvider = { TagHomeScaffoldComponentVisible() },
            )
        }
    }

    private fun scrollList() {
        composeRule.waitForIdle()
        composeRule.refreshableList().performScrollToIndex(SCROLLED_INDEX)
        composeRule.waitForIdle()
    }

    private fun assertScrolledPosition(tagList: List<Tag>) {
        composeRule.onNodeWithText(tagList[SCROLLED_INDEX].detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(tagList.first().detail.title).assertDoesNotExist()
    }

    private fun screenTestViewModel(
        tagList: List<Tag>,
        sort: ListSort = ListSort.TITLE,
        filterUiState: TagHomeScaffoldFilterUiState = TagHomeScaffoldFilterUiState(isLoaded = true),
    ): TagHomeViewModel {
        val viewModel = mockk<TagHomeViewModel>(relaxed = true)
        every { viewModel.sortUiState } returns MutableStateFlow(ListSortUiState(sort = sort))
        every { viewModel.tagPagingData } returns MutableStateFlow(tagPagingDataOf(tagList))
        every { viewModel.effect } returns emptyFlow()
        every { viewModel.filterUiState } returns MutableStateFlow(filterUiState)
        return viewModel
    }

    // 필터 선택은 기기에 저장된 값이라 새 ViewModel도 켜진 선택을 다시 조회한다.
    private fun savedStateViewModel(
        tagList: List<Tag>,
        savedStateHandle: SavedStateHandle,
        requestedSortList: MutableList<ListSort> = mutableListOf(),
    ): TagHomeViewModel {
        val getTopLevelTagFilterUseCase = mockk<GetTopLevelTagFilterUseCase>()
        every { getTopLevelTagFilterUseCase() } returns flowOf(Result.success(true))
        val pageFilteredTagUseCase = mockk<PageFilteredTagUseCase>()
        every { pageFilteredTagUseCase(parameter = any()) } answers {
            requestedSortList += firstArg<ListSort>()
            flowOf(Result.success(tagPagingDataOf(tagList)))
        }

        return TagHomeViewModel(
            savedStateHandle = savedStateHandle,
            getTopLevelTagFilterUseCase = getTopLevelTagFilterUseCase,
            pageFilteredTagUseCase = pageFilteredTagUseCase,
            finishTagUseCase = mockk(relaxed = true),
            restartTagUseCase = mockk(relaxed = true),
            deleteTagUseCase = mockk(relaxed = true),
            restoreTagUseCase = mockk(relaxed = true),
        )
    }

    // 시스템이 앱을 정리하면 SavedStateHandle도 저장된 값만 남긴 새 인스턴스로 다시 만들어진다.
    private fun SavedStateHandle.restored(): SavedStateHandle = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private fun tagList(): List<Tag> {
        val titlePrefix = Arb.alphanumericString(prefix = "TagHomeTag").next()

        return List(TAG_COUNT) { index -> tag(title = "${titlePrefix}Index$index") }
    }

    private fun tag(title: String): Tag =
        Arb
            .tag()
            .next()
            .copy(
                detail = Arb.tagDetail().next().copy(emoji = "", title = title),
                updatedAt = Arb.secondPrecisionInstant().next(),
                createdAt = Arb.secondPrecisionInstant().next(),
            )

    private companion object {
        private const val TAG_HOME_ENTRY_KEY = "TagHome"
        private const val TAG_COUNT = 60
        private const val SCROLLED_INDEX = 50
        private const val DEFAULT_FILTER_BUTTON_DESCRIPTION = "Filter"
        private const val DEFAULT_FILTER_APPLIED_STATE_DESCRIPTION = "Filter applied"
        private const val DEFAULT_RECENTLY_UPDATED_SORT = "Recently updated"
        private const val DEFAULT_TITLE_SORT = "Title"
        private const val DEFAULT_SORT_DESCRIPTION = "List sort"
        private const val DEFAULT_SORT_SHEET_TITLE = "Sort"
        private const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
    }
}
