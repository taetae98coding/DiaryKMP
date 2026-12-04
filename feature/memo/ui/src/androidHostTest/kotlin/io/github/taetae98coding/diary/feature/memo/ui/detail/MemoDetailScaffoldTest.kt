package io.github.taetae98coding.diary.feature.memo.ui.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.memo.MemoDetail
import io.github.taetae98coding.diary.feature.memo.ui.DEFAULT_MORE_BUTTON_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.KOREAN_MORE_BUTTON_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.form.rememberMemoDetailFormState
import io.github.taetae98coding.diary.feature.memo.ui.gemini.MemoGeminiUiState
import io.github.taetae98coding.diary.feature.memo.ui.onMoreButton
import io.github.taetae98coding.diary.feature.memo.ui.onMoreMenuItem
import io.github.taetae98coding.diary.feature.memo.ui.place.DEFAULT_MAP_DESCRIPTION
import io.github.taetae98coding.diary.feature.memo.ui.tag.tagPagingDataOf
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoDetailScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-3a4b49d6-5255-4631-9372-37346ffe8352 메모 내용이 준비되지 않으면 로딩 상태를 표시한다`() {
        setMemoDetailScaffold(uiStateProvider = { MemoDetailUiState.Loading })

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithText(REMOVED_KOREAN_DEFAULT_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(REMOVED_DEFAULT_TITLE).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onMoreButton().assertDoesNotExist()
    }

    @Test
    fun `TC-a5b42695-8c0a-4596-b535-d9d5cc6846b2 로딩 상태에서는 화면 제목과 작성 도우미·완료·다시 시작·복사·삭제·수정 동작을 제공하지 않는다`() {
        var uiState by mutableStateOf<MemoDetailUiState>(MemoDetailUiState.Loading)
        setMemoDetailScaffold(
            uiStateProvider = { uiState },
            geminiUiStateProvider = { MemoGeminiUiState(isButtonVisible = true) },
        )

        composeRule.onNodeWithText(MEMO_TITLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onMoreButton().assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_GEMINI_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_COPY_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_DELETE_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()

        uiState = memoDetailUiState(detail = memoDetail(MEMO_TITLE))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(MEMO_TITLE).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertExists()
        composeRule.onMoreMenuItem(DEFAULT_GEMINI_BUTTON_DESCRIPTION).assertExists()
        composeRule.onNode(hasText(DEFAULT_COPY_BUTTON_DESCRIPTION) and hasClickAction()).assertExists()
        composeRule.onNode(hasText(DEFAULT_DELETE_BUTTON_DESCRIPTION) and hasClickAction()).assertExists()
    }

    @Test
    fun `TC-e56b13c0-7157-4641-b74c-7a4b0b62ab4a 제목이 조회되면 상단 바에 조회한 제목을 표시한다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE)) })

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
        composeRule.onNodeWithText(MEMO_TITLE).assertExists()
        composeRule.onNodeWithText(REMOVED_DEFAULT_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-90dde206-ef20-4230-b636-ebd7aa0e0a71 화면 상단의 제목은 폭을 넘어도 한 줄에 생략 없이 담긴다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(LONG_MEMO_TITLE)) })

        val textLayoutResults = mutableListOf<TextLayoutResult>()
        composeRule
            .onNodeWithText(text = LONG_MEMO_TITLE, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> val _ = action(textLayoutResults) }
        val textLayoutResult = textLayoutResults.single()

        textLayoutResult.lineCount shouldBe 1
        textLayoutResult.isLineEllipsized(lineIndex = 0) shouldBe false
        textLayoutResult.getLineEnd(lineIndex = 0, visibleEnd = false) shouldBe LONG_MEMO_TITLE.length
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 뒤로가기 버튼 이름은 뒤로가기이다`() {
        setMemoDetailScaffold()

        composeRule.onNodeWithContentDescription(KOREAN_NAVIGATE_UP_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `기본 뒤로가기 버튼 이름은 Navigate up이다`() {
        setMemoDetailScaffold()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-3176086c-a211-477a-a6c6-7bb1a3ee511b 목록과 함께 표시되면 뒤로가기 버튼이 표시되지 않는다`() {
        setMemoDetailScaffold(
            uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE)) },
            componentVisibleProvider = { MemoDetailScaffoldComponentVisible(isNavigateUpButtonVisible = false) },
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithText(MEMO_TITLE).assertExists()
    }

    @Test
    fun `TC-2f2161b0-8611-4832-9213-5fa348e0f5e0 메모 조회가 완료되면 본문에 장소 카드를 표시한다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE)) })

        composeRule.onNodeWithContentDescription(DEFAULT_MAP_DESCRIPTION).assertExists()
    }

    private fun setMemoDetailScaffold(
        uiStateProvider: () -> MemoDetailUiState = { memoDetailUiState() },
        onEvent: (MemoDetailScaffoldEvent) -> Unit = {},
        componentVisibleProvider: () -> MemoDetailScaffoldComponentVisible = { MemoDetailScaffoldComponentVisible() },
        geminiUiStateProvider: () -> MemoGeminiUiState = { MemoGeminiUiState() },
    ) {
        composeRule.setContent {
            DiaryTheme {
                val tagPagingData = remember { MutableStateFlow(tagPagingDataOf(emptyList())) }

                MemoDetailScaffold(
                    state = rememberMemoDetailFormState(initialDetail = MemoDetail.EMPTY),
                    tagPagingItems = tagPagingData.collectAsLazyPagingItems(),
                    uiStateProvider = uiStateProvider,
                    onEvent = onEvent,
                    onFormEvent = {},
                    onTagPickerEvent = {},
                    onWebPickerEvent = {},
                    onContactPickerEvent = {},
                    onPlacePickerEvent = {},
                    onGeminiEvent = {},
                    onGeminiDismissRequest = {},
                    geminiUiStateProvider = geminiUiStateProvider,
                    componentVisibleProvider = componentVisibleProvider,
                )
            }
        }
    }

    public companion object {
        private const val REMOVED_KOREAN_DEFAULT_TITLE = "메모"
        private const val REMOVED_DEFAULT_TITLE = "Memo"
        private const val KOREAN_NAVIGATE_UP_DESCRIPTION = "뒤로가기"
        private const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        private const val MEMO_TITLE = "MemoDetailTitle"
        private val LONG_MEMO_TITLE = "LongMemoDetailTitle".repeat(20)
        private const val DEFAULT_GEMINI_BUTTON_DESCRIPTION = "Write with Gemini"
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoDetailScaffoldActionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `기본 환경 완료되지 않은 메모의 완료 버튼 이름은 Finish memo이다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = false) })

        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `기본 환경 완료된 메모의 완료 버튼 이름은 Restart memo이다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = true) })

        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 완료되지 않은 메모의 완료 버튼 이름은 메모 완료이다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = false) })

        composeRule.onNodeWithContentDescription(KOREAN_FINISH_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 완료된 메모의 완료 버튼 이름은 메모 다시 시작이다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = true) })

        composeRule.onNodeWithContentDescription(KOREAN_RESTART_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `기본 환경 삭제 항목 이름은 Delete memo이다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = false) })

        composeRule.onMoreMenuItem(DEFAULT_DELETE_BUTTON_DESCRIPTION).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 삭제 항목 이름은 메모 삭제이다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = false) })

        composeRule.onMoreMenuItem(text = KOREAN_DELETE_BUTTON_DESCRIPTION, moreButtonDescription = KOREAN_MORE_BUTTON_DESCRIPTION).assertExists()
    }

    private fun setMemoDetailScaffold(uiStateProvider: () -> MemoDetailUiState = { memoDetailUiState() }) {
        composeRule.setContent {
            DiaryTheme {
                val tagPagingData = remember { MutableStateFlow(tagPagingDataOf(emptyList())) }

                MemoDetailScaffold(
                    state = rememberMemoDetailFormState(initialDetail = MemoDetail.EMPTY),
                    tagPagingItems = tagPagingData.collectAsLazyPagingItems(),
                    uiStateProvider = uiStateProvider,
                    onEvent = {},
                    onFormEvent = {},
                    onTagPickerEvent = {},
                    onWebPickerEvent = {},
                    onContactPickerEvent = {},
                    onPlacePickerEvent = {},
                    onGeminiEvent = {},
                    onGeminiDismissRequest = {},
                )
            }
        }
    }

    public companion object {
        private const val KOREAN_FINISH_BUTTON_DESCRIPTION = "메모 완료"
        private const val KOREAN_RESTART_BUTTON_DESCRIPTION = "메모 다시 시작"
        private const val KOREAN_DELETE_BUTTON_DESCRIPTION = "메모 삭제"
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoDetailScaffoldInProgressTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-4b34f908-5548-4b6d-a9db-d7369f056c99 완료를 처리하는 동안 완료 버튼이 진행 표시로 바뀐다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinishInProgress = true) })

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertExists()
        composeRule.onMoreMenuItem(DEFAULT_DELETE_BUTTON_DESCRIPTION).assertIsEnabled()
    }

    @Test
    fun `TC-4b34f908-5548-4b6d-a9db-d7369f056c99 다시 시작을 처리하는 동안 다시 시작 버튼이 진행 표시로 바뀐다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isFinished = true, isFinishInProgress = true) })

        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_RESTART_BUTTON_DESCRIPTION).assertExists()
        composeRule.onMoreMenuItem(DEFAULT_DELETE_BUTTON_DESCRIPTION).assertIsEnabled()
    }

    @Test
    fun `TC-4b34f908-5548-4b6d-a9db-d7369f056c99 삭제를 처리하는 동안 더보기 버튼이 진행 표시로 바뀐다`() {
        setMemoDetailScaffold(uiStateProvider = { memoDetailUiState(detail = memoDetail(MEMO_TITLE), isDeleteInProgress = true) })

        composeRule
            .onNode(
                hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate) and hasAnyAncestor(hasContentDescription(DEFAULT_MORE_BUTTON_DESCRIPTION)),
                useUnmergedTree = true,
            ).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assertIsOff()
        composeRule.onMoreMenuItem(DEFAULT_DELETE_BUTTON_DESCRIPTION).assertIsNotEnabled()
    }

    private fun setMemoDetailScaffold(uiStateProvider: () -> MemoDetailUiState = { memoDetailUiState() }) {
        composeRule.setContent {
            DiaryTheme {
                val tagPagingData = remember { MutableStateFlow(tagPagingDataOf(emptyList())) }

                MemoDetailScaffold(
                    state = rememberMemoDetailFormState(initialDetail = MemoDetail.EMPTY),
                    tagPagingItems = tagPagingData.collectAsLazyPagingItems(),
                    uiStateProvider = uiStateProvider,
                    onEvent = {},
                    onFormEvent = {},
                    onTagPickerEvent = {},
                    onWebPickerEvent = {},
                    onContactPickerEvent = {},
                    onPlacePickerEvent = {},
                    onGeminiEvent = {},
                    onGeminiDismissRequest = {},
                )
            }
        }
    }
}
