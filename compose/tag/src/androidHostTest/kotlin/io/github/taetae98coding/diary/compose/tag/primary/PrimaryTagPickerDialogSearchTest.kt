package io.github.taetae98coding.diary.compose.tag.primary

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.core.testing.tag.tagPagingDataOf
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class PrimaryTagPickerDialogSearchTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-1d834633-54fb-48e2-b8fe-e5ea427f5f0f 목록을 열면 검색어가 비어 있고 대상 태그가 모두 나타난다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        val queryList = mutableListOf<String>()
        composeRule.setPrimaryTagPickerDialogHost(tagList = tagList, onQueryChange = queryList::add)
        composeRule.awaitTagPickerRows()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_PLACEHOLDER).assertExists()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        queryList shouldBe listOf("")
    }

    @Test
    fun `TC-516dc680-4bd1-4b64-9cf7-fdb06b458734 목록을 열어도 검색어 입력에 초점이 놓이지 않고 검색어 입력을 누르면 초점을 받는다`() {
        val dialogState = DialogState(isVisible = false)
        composeRule.setPrimaryTagPickerDialogHost(
            dialogState = dialogState,
            tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()),
        )

        composeRule.runOnIdle { dialogState.show() }
        composeRule.awaitTagPickerRows()

        composeRule.dialogSearchField().assertIsNotFocused()
        composeRule.dialogSearchField().performClick()
        composeRule.dialogSearchField().assertIsFocused()
    }

    @Test
    fun `TC-2e8dc3b9-4c26-4092-9526-fd68c0b8528b 검색어를 입력하면 확정 동작 없이 목록이 즉시 좁혀진다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        val queryList = mutableListOf<String>()
        setSearchableTagPickerDialogHost(tagList = tagList, queryList = queryList)
        composeRule.awaitTagPickerRows()

        composeRule.dialogSearchField().performTextInput(WORK_TAG_QUERY)
        composeRule.waitForIdle()

        queryList.last() shouldBe WORK_TAG_QUERY
        composeRule.waitUntil(timeoutMillis = SEARCH_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(EXERCISE_TAG_TITLE) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isEmpty()
        }
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-78ec2de8-0773-4b3d-a07e-00fc3a64abda 검색어를 지우면 대상 전체가 다시 나타난다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        val queryList = mutableListOf<String>()
        setSearchableTagPickerDialogHost(tagList = tagList, queryList = queryList)
        composeRule.awaitTagPickerRows()
        composeRule.dialogSearchField().performTextInput(WORK_TAG_QUERY)
        composeRule.waitUntil(timeoutMillis = SEARCH_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(EXERCISE_TAG_TITLE) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isEmpty()
        }

        composeRule.dialogSearchField().performTextClearance()
        composeRule.waitForIdle()

        queryList.last() shouldBe ""
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_PLACEHOLDER).assertExists()
        composeRule.waitUntil(timeoutMillis = SEARCH_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(EXERCISE_TAG_TITLE) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
    }

    // 검색어에 맞는 태그를 고르는 조회 자체는 저장소 테스트가 검증하므로, 여기서는 검색어가 전달되면 그 조건의 결과가 이어서 도착하게 한다.
    private fun setSearchableTagPickerDialogHost(
        tagList: List<Tag>,
        queryList: MutableList<String>,
        onTagAdd: () -> Unit = {},
    ) {
        val tagPagingDataFlow = MutableStateFlow(tagPagingDataOf(tagList))
        composeRule.setPrimaryTagPickerDialogHost(
            tagPagingDataFlow = tagPagingDataFlow,
            onQueryChange = { query ->
                queryList.add(query)
                tagPagingDataFlow.value = tagPagingDataOf(tagList.filter { tag -> tag.detail.title.contains(query, ignoreCase = true) })
            },
            onTagAdd = onTagAdd,
        )
    }

    private fun awaitSearchEmptyNotice() {
        composeRule.waitUntil(timeoutMillis = SEARCH_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `TC-1c05a6a8-a058-4892-8625-16983715e4d0 검색어로 좁힌 목록에서도 선택과 대표 태그 지정을 전달한다`() {
        val workTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val selectedIdList = mutableListOf<Uuid>()
        val primarySelectedIdList = mutableListOf<Uuid>()
        composeRule.setPrimaryTagPickerDialog(
            tagList = listOf(workTag),
            query = WORK_TAG_QUERY,
            onTagSelect = selectedIdList::add,
            onPrimaryTagSelect = primarySelectedIdList::add,
        )

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodesWithContentDescription(DEFAULT_PRIMARY_SET_DESCRIPTION)[0].performClick()
        composeRule.waitForIdle()

        selectedIdList shouldBe listOf(workTag.id)
        primarySelectedIdList shouldBe listOf(workTag.id)
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-1c05a6a8-a058-4892-8625-16983715e4d0 검색어로 좁힌 목록에서도 선택 해제를 전달한다`() {
        val workTag = Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()
        val unselectedIdList = mutableListOf<Uuid>()
        composeRule.setPrimaryTagPickerDialog(
            tagList = listOf(workTag),
            query = WORK_TAG_QUERY,
            uiState = PrimaryTagInputUiState(selectedTagList = listOf(workTag)),
            onTagUnselect = unselectedIdList::add,
        )

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        unselectedIdList shouldBe listOf(workTag.id)
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
    }

    @Test
    fun `TC-7530070e-27db-4fd9-af72-19a6ad9028d1 검색어에 맞는 태그가 없으면 결과 없음을 알린다`() {
        setSearchableTagPickerDialogHost(tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()), queryList = mutableListOf())
        composeRule.awaitTagPickerRows()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()

        composeRule.dialogSearchField().performTextInput(UNMATCHED_TAG_QUERY)
        awaitSearchEmptyNotice()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertExists()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_DESCRIPTION).assertExists()
        composeRule.onAllNodes(isToggleable() and hasAnyAncestor(isDialog())).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 환경에서 태그 선택 목록의 검색 문구를 표시한다`() {
        composeRule.setPrimaryTagPickerDialog(
            tagList = emptyList(),
            query = WORK_TAG_QUERY,
        )

        composeRule.dialogNodeWithText(KOREAN_PICKER_SEARCH_EMPTY_TITLE).assertExists()
        composeRule.dialogNodeWithText(KOREAN_PICKER_SEARCH_EMPTY_DESCRIPTION).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 환경에서 검색 입력의 자리 표시 문구를 표시한다`() {
        composeRule.setPrimaryTagPickerDialog(tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next()))

        composeRule.dialogNodeWithText(KOREAN_PICKER_SEARCH_PLACEHOLDER).assertExists()
    }

    @Test
    fun `TC-9ff9ab22-ab73-4d46-8b47-802496786cfe 공백만 있는 검색어로는 목록이 좁혀지지 않고 결과 없음도 알리지 않는다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        composeRule.setPrimaryTagPickerDialog(tagList = tagList, query = BLANK_QUERY)
        composeRule.awaitTagPickerRows()

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `공백만 있는 검색어이고 나타낼 태그가 없어도 결과 없음을 알리지 않는다`() {
        composeRule.setPrimaryTagPickerDialog(tagList = emptyList(), query = BLANK_QUERY)

        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `검색어가 비어 있으면 나타낼 태그가 없어도 결과 없음을 알리지 않는다`() {
        composeRule.setPrimaryTagPickerDialog(tagList = emptyList())

        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_TITLE).assertDoesNotExist()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_EMPTY_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-5096c0fa-d210-481f-b80e-9411b49d5f25 검색 결과가 없어도 태그 추가 항목으로 이동을 전달한다`() {
        var tagAddCount = 0
        setSearchableTagPickerDialogHost(
            tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next()),
            queryList = mutableListOf(),
            onTagAdd = { tagAddCount += 1 },
        )
        composeRule.awaitTagPickerRows()
        composeRule.dialogSearchField().performTextInput(UNMATCHED_TAG_QUERY)
        awaitSearchEmptyNotice()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).assertExists()
        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        tagAddCount shouldBe 1
        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-96a27874-ead2-4e50-9be7-98ea4f7f0b8d 목록을 닫았다가 다시 열면 검색어가 비어 있다`() {
        val tagList = listOf(Arb.tag(title = WORK_TAG_TITLE, isFinished = false).next(), Arb.tag(title = EXERCISE_TAG_TITLE, isFinished = false).next())
        val dialogState = DialogState(isVisible = true)
        val queryList = mutableListOf<String>()
        composeRule.setPrimaryTagPickerDialogHost(dialogState = dialogState, tagList = tagList, onQueryChange = queryList::add)
        composeRule.dialogSearchField().performTextInput(WORK_TAG_QUERY)
        composeRule.waitForIdle()

        composeRule.runOnIdle { dialogState.hide() }
        composeRule.waitForIdle()
        composeRule.runOnIdle { dialogState.show() }
        composeRule.awaitTagPickerRows()

        queryList.last() shouldBe ""
        composeRule.dialogNodeWithText(DEFAULT_PICKER_SEARCH_PLACEHOLDER).assertExists()
        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
    }

    private companion object {
        private const val SEARCH_TIMEOUT_MILLIS = 5_000L
        private const val BLANK_QUERY = "   "
        private const val UNMATCHED_TAG_QUERY = "Unmatched"
    }
}
