@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.memo.ui.home

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailFocusNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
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
import org.robolectric.annotation.Config

// 초점이 놓이는지는 목록·상세 배치 공통 처리와 MemoHome의 단축키 처리기가 정하므로, 상세 영역의 메모 상세와 메모 추가는 내용 없이 자리만 대신한다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h800dp")
class MemoListDetailShortcutFocusTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val backStack = mutableStateListOf<Any>(MemoHomeKey, MemoDetailKey)
    private val viewModel = memoHomeViewModel()
    private var navigateToAddCount = 0

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-235c795b-d77c-4bc4-aff0-bf4f9a9909ba 초점이 있던 상세 영역의 메모 추가를 뒤로 닫으면 Cmd A 단축키로 바로 메모 추가를 한 번 실행한다`() {
        backStack.add(MemoAddKey)
        setMemoListDetail()
        composeRule.onNodeWithTag(ADD_INPUT_TAG).performClick()
        composeRule.onNodeWithTag(ADD_INPUT_TAG).assertIsFocused()

        composeRule.runOnIdle { backStack.removeLastOrNull() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MEMO_DETAIL_CONTENT).assertExists()
        performAddShortcut()

        navigateToAddCount shouldBe 1
    }

    @Test
    fun `TC-62276181-a9c2-4a3f-917a-7537ecd99a14 상세 영역의 메모 상세에 초점을 둔 채 화면이 다시 만들어지면 Cmd A 단축키로 바로 메모 추가를 한 번 실행한다`() {
        val restorationTester = StateRestorationTester(composeRule)
        setMemoListDetail(restorationTester = restorationTester)
        composeRule.onNodeWithTag(MEMO_DETAIL_ITEM_TAG).requestFocus()
        composeRule.onNodeWithTag(MEMO_DETAIL_ITEM_TAG).assertIsFocused()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MEMO_DETAIL_CONTENT).assertExists()
        performAddShortcut()

        navigateToAddCount shouldBe 1
    }

    private fun setMemoListDetail(restorationTester: StateRestorationTester = StateRestorationTester(composeRule)) {
        restorationTester.setContent {
            val holder = rememberListDetailPlaceholderStateHolder()

            CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
                DiaryTheme {
                    NavDisplay(
                        backStack = backStack,
                        sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                        entryDecorators =
                            listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberListDetailPlaceholderNavEntryDecorator(holder),
                                rememberListDetailFocusNavEntryDecorator(holder),
                            ),
                        entryProvider =
                            entryProvider {
                                entry<MemoHomeKey>(metadata = ListDetailSceneStrategy.listPane(sceneKey = MemoHomeKey)) { MemoHomeContent() }
                                entry<MemoDetailKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = MemoHomeKey)) { MemoDetailContent() }
                                entry<MemoAddKey>(metadata = ListDetailSceneStrategy.detailPane(sceneKey = MemoHomeKey)) {
                                    BasicTextField(state = rememberTextFieldState(), modifier = Modifier.testTag(ADD_INPUT_TAG))
                                }
                            },
                    )
                }
            }
        }
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(MEMO_TITLE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Composable
    private fun MemoDetailContent() {
        Column {
            Text(text = MEMO_DETAIL_CONTENT)
            Box(
                modifier =
                    Modifier
                        .size(10.dp)
                        .testTag(MEMO_DETAIL_ITEM_TAG)
                        .focusable(),
            )
        }
    }

    @Composable
    private fun MemoHomeContent() {
        MemoHomeScreen(
            navigateToAdd = { navigateToAddCount += 1 },
            navigateToDetail = {},
            navigateToFilter = {},
            navigateToFinishedList = {},
            navigateToSearch = {},
            listState = rememberLazyListState(),
            memoViewModel = viewModel,
            syncViewModel = screenTestSyncViewModel(),
            componentVisibleProvider = { MemoHomeScaffoldComponentVisible(isAddButtonVisible = backStack.lastOrNull() != MemoAddKey) },
        )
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

    private data object MemoHomeKey

    private data object MemoDetailKey

    private data object MemoAddKey

    private companion object {
        const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L
        const val MEMO_TITLE = "MemoListDetailShortcutFocusTitle"
        const val MEMO_DETAIL_CONTENT = "MemoDetailContent"
        const val ADD_INPUT_TAG = "MemoAddInput"
        const val MEMO_DETAIL_ITEM_TAG = "MemoDetailItem"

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
