package io.github.taetae98coding.diary.feature.memo.ui.home

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.runtime.retain.retainRetainedValuesStoreRegistry
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.list.ListSort
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.memo.memoDetail
import io.github.taetae98coding.diary.feature.core.list.ListSortUiState
import io.github.taetae98coding.diary.feature.memo.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.library.fixture.secondPrecisionInstant
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// 단축키는 초점이 있는 요소와 그 조상만 받으므로, 화면을 누르지 않은 채 단축키가 동작하면 화면이 스스로 초점을 다시 둔 것이다.
@RunWith(RobolectricTestRunner::class)
class MemoHomeShortcutFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val viewModel = memoHomeViewModel()
    private var navigateToAddCount = 0

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-b29fbbea-b551-458a-ab4b-bb0908878360 다른 화면에서 돌아온 뒤 Cmd A 단축키를 입력하면 바로 메모 추가 화면으로 한 번 이동한다`() {
        val isShown = mutableStateOf(true)
        composeRule.setContent {
            // 내비게이션이 뒤에 쌓인 화면을 컴포지션에서 내리고 저장 상태와 유지 값만 보관하는 것을 그대로 따른다.
            val saveableStateHolder = rememberSaveableStateHolder()
            val retainedValuesStoreRegistry = retainRetainedValuesStoreRegistry()

            if (isShown.value) {
                retainedValuesStoreRegistry.LocalRetainedValuesStoreProvider(MEMO_HOME_ENTRY_KEY) {
                    saveableStateHolder.SaveableStateProvider(key = MEMO_HOME_ENTRY_KEY) { MemoHomeContent() }
                }
            }
        }
        waitUntilMemoIsShown()

        composeRule.runOnIdle { isShown.value = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isShown.value = true }
        waitUntilMemoIsShown()
        performAddShortcut()

        navigateToAddCount shouldBe 1
    }

    @Test
    fun `TC-01672317-11a4-42c3-8b48-f5806b696548 화면이 다시 만들어진 뒤 Cmd A 단축키를 입력하면 바로 메모 추가 화면으로 한 번 이동한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        // 화면 재생성은 유지 값을 남기므로, 유지 값 저장소를 복원 범위 밖에 둔다.
        val retainedValuesStore = ManagedRetainedValuesStore()
        restorationTester.setContent {
            LocalRetainedValuesStoreProvider(store = retainedValuesStore) { MemoHomeContent() }
        }
        waitUntilMemoIsShown()

        restorationTester.emulateSavedInstanceStateRestore()
        waitUntilMemoIsShown()
        performAddShortcut()

        navigateToAddCount shouldBe 1
    }

    @Composable
    private fun MemoHomeContent() {
        DiaryTheme {
            MemoHomeScreen(
                navigateToAdd = { navigateToAddCount += 1 },
                navigateToDetail = {},
                navigateToFilter = {},
                navigateToFinishedList = {},
                navigateToSearch = {},
                listState = rememberLazyListState(),
                memoViewModel = viewModel,
                syncViewModel = screenTestSyncViewModel(),
                componentVisibleProvider = { MemoHomeScaffoldComponentVisible() },
            )
        }
    }

    private fun waitUntilMemoIsShown() {
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(MEMO_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun performAddShortcut() {
        composeRule.onRoot().performKeyInput {
            keyDown(Key.MetaLeft)
            keyDown(Key.A)
            keyUp(Key.A)
            keyUp(Key.MetaLeft)
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        const val MEMO_TITLE = "MemoHomeShortcutFocusTitle"
        const val MEMO_HOME_ENTRY_KEY = "MemoHome"

        fun memoHomeViewModel(): MemoHomeViewModel {
            val memo =
                Arb
                    .memo()
                    .next()
                    .copy(
                        detail = Arb.memoDetail().next().copy(title = MEMO_TITLE),
                        updatedAt = Arb.secondPrecisionInstant().next(),
                        createdAt = Arb.secondPrecisionInstant().next(),
                    )

            return mockk<MemoHomeViewModel>(relaxed = true) {
                every { sortUiState } returns MutableStateFlow(ListSortUiState(sort = ListSort.DEFAULT))
                every { memoPagingData } returns MutableStateFlow(memoPagingDataOf(itemList = listOf(MemoListItem.Content(memo = memo))))
                every { filterUiState } returns MutableStateFlow(MemoHomeScaffoldFilterUiState())
                every { effect } returns emptyFlow()
            }
        }
    }
}
