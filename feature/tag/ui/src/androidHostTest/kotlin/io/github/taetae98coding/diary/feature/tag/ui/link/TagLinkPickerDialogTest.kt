package io.github.taetae98coding.diary.feature.tag.ui.link

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.paging.compose.LazyPagingItems
import io.github.taetae98coding.diary.compose.core.dialog.DIARY_PICKER_EMPTY_BOX_TEST_TAG
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.testing.tag.tagPagingDataOf
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class TagLinkPickerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-c54026fa-ab99-4bc9-8b09-0a079b74af3d 목록에 나타나는 태그와 연결 여부를 표시한다`() {
        val linkedTag = testTag(title = WORK_TAG_TITLE)
        val unlinkedTag = testTag(title = EXERCISE_TAG_TITLE)

        composeRule.setTagLinkPickerDialog(
            tagList = listOf(linkedTag, unlinkedTag),
            uiState = TagLinkInputUiState(linkedTagList = listOf(linkedTag)),
        )
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        composeRule.pickerRows()[0].assertIsOn()
        composeRule.pickerRows()[1].assertIsOff()
    }

    @Test
    fun `TC-3a45b457-cc1f-45f5-947a-16eab80a20dd 확인 중에 연 목록이 대상 없음으로 확정되면 목록 영역이 비어 있는 채로 유지된다`() {
        val tagPagingDataFlow = MutableStateFlow(refreshingTagPagingData())
        var tagPagingItems: LazyPagingItems<Tag>? = null
        composeRule.setTagLinkPickerDialog(
            tagPagingDataFlow = tagPagingDataFlow,
            onTagPagingItems = { items -> tagPagingItems = items },
        )
        composeRule.waitForIdle()

        tagPagingDataFlow.value = tagPagingDataOf(emptyList())
        composeRule.awaitTagLinkPickerRefreshSettled { tagPagingItems }

        composeRule.onNodeWithText(DEFAULT_PICKER_TITLE).assertExists()
        composeRule
            .tagLinkPickerList()
            .fetchSemanticsNode()
            .children
            .shouldBeEmpty()
        composeRule.onNode(hasTestTag(DIARY_PICKER_EMPTY_BOX_TEST_TAG)).assertDoesNotExist()
    }

    @Test
    fun `TC-e870d064-1342-4dbd-a71b-d36ac8922836 나타낼 태그가 있으면 목록과 함께 태그 추가 항목이 표시된다`() {
        composeRule.setTagLinkPickerDialog(tagList = listOf(testTag(title = WORK_TAG_TITLE)))
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).assertExists()
    }

    @Test
    fun `TC-e870d064-1342-4dbd-a71b-d36ac8922836 나타낼 태그가 없어도 태그 추가 항목이 표시된다`() {
        composeRule.setTagLinkPickerDialog(tagList = emptyList())
        composeRule.waitForIdle()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).assertExists()
    }

    @Test
    fun `TC-d7346bdd-fd91-440c-99d0-0ffa429db209 목록의 태그 추가 항목을 누르면 태그 추가를 요청한다`() {
        val workTag = testTag(title = WORK_TAG_TITLE)
        val linkedIdList = mutableListOf<Uuid>()
        val unlinkedIdList = mutableListOf<Uuid>()
        var clickAddCount = 0
        composeRule.setTagLinkPickerDialog(
            tagList = listOf(workTag),
            onClickAdd = { clickAddCount += 1 },
            onLink = linkedIdList::add,
            onUnlink = unlinkedIdList::add,
        )
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        clickAddCount shouldBe 1
        linkedIdList.shouldBeEmpty()
        unlinkedIdList.shouldBeEmpty()
    }

    @Test
    fun `TC-d7346bdd-fd91-440c-99d0-0ffa429db209 나타낼 태그가 없을 때 목록의 태그 추가 항목을 누르면 목록이 닫히고 태그 추가를 요청한다`() {
        val dialogState = DialogState(isVisible = true)
        val linkedIdList = mutableListOf<Uuid>()
        val unlinkedIdList = mutableListOf<Uuid>()
        var clickAddCount = 0
        composeRule.setTagLinkPickerDialogHost(
            dialogState = dialogState,
            tagList = emptyList(),
            onClickAdd = { clickAddCount += 1 },
            onLink = linkedIdList::add,
            onUnlink = unlinkedIdList::add,
        )
        composeRule.waitForIdle()

        composeRule.dialogNodeWithText(DEFAULT_PICKER_TAG_ADD).performClick()
        composeRule.waitForIdle()

        clickAddCount shouldBe 1
        composeRule.runOnIdle { dialogState.isVisible shouldBe false }
        linkedIdList.shouldBeEmpty()
        unlinkedIdList.shouldBeEmpty()
    }

    @Test
    fun `TC-04ae832a-16cf-443d-95d6-5f9542e39b50 목록에서 태그를 누르면 연결을 요청한다`() {
        val workTag = testTag(title = WORK_TAG_TITLE)
        val exerciseTag = testTag(title = EXERCISE_TAG_TITLE)
        val linkedIdList = mutableListOf<Uuid>()
        composeRule.setTagLinkPickerDialog(
            tagList = listOf(workTag, exerciseTag),
            onLink = linkedIdList::add,
        )
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        linkedIdList shouldBe listOf(workTag.id, exerciseTag.id)
    }

    @Test
    fun `TC-4f965bdf-1318-4c82-a739-56230839477e 목록에서 연결된 태그를 누르면 해제를 요청한다`() {
        val workTag = testTag(title = WORK_TAG_TITLE)
        val exerciseTag = testTag(title = EXERCISE_TAG_TITLE)
        val unlinkedIdList = mutableListOf<Uuid>()
        val linkedIdList = mutableListOf<Uuid>()
        composeRule.setTagLinkPickerDialog(
            tagList = listOf(workTag, exerciseTag),
            uiState = TagLinkInputUiState(linkedTagList = listOf(workTag, exerciseTag)),
            onLink = linkedIdList::add,
            onUnlink = unlinkedIdList::add,
        )
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        unlinkedIdList shouldBe listOf(workTag.id)
        linkedIdList.shouldBeEmpty()
    }

    @Test
    fun `TC-d9d7293b-76f0-4ee4-b7b0-4134b4778021 다음 태그를 불러오는 동안에도 이미 나타난 태그를 조작할 수 있다`() {
        val tag = testTag(title = WORK_TAG_TITLE)
        val linkedIdList = mutableListOf<Uuid>()
        composeRule.setTagLinkPickerDialog(
            tagPagingData = appendingTagPagingDataOf(listOf(tag)),
            onLink = linkedIdList::add,
        )
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).performClick()
        composeRule.waitForIdle()

        linkedIdList shouldBe listOf(tag.id)
    }

    @Test
    fun `TC-aad93075-a6a0-4edf-822e-6b6278247c52 다음 태그를 불러오지 못해도 이미 나타난 태그를 유지한다`() {
        val workTag = testTag(title = WORK_TAG_TITLE)
        val exerciseTag = testTag(title = EXERCISE_TAG_TITLE)
        composeRule.setTagLinkPickerDialog(tagPagingData = appendFailedTagPagingDataOf(listOf(workTag, exerciseTag)))
        composeRule.awaitTagLinkPickerRows()

        composeRule.dialogNodeWithText(WORK_TAG_TITLE).assertExists()
        composeRule.dialogNodeWithText(EXERCISE_TAG_TITLE).assertExists()
        // 오류 안내나 재시도 항목이 없으므로 목록 항목 수는 준비된 태그 수와 같다.
        composeRule.pickerRows().assertCountEquals(2)
    }

    @Test
    fun `TC-aad93075-a6a0-4edf-822e-6b6278247c52 첫 조회에 실패하면 목록 영역이 비어 있고 오류 안내가 표시되지 않는다`() {
        var tagPagingItems: LazyPagingItems<Tag>? = null
        composeRule.setTagLinkPickerDialog(
            tagPagingData = refreshFailedTagPagingData(),
            onTagPagingItems = { items -> tagPagingItems = items },
        )
        composeRule.awaitTagLinkPickerRefreshSettled { tagPagingItems }

        composeRule
            .tagLinkPickerList()
            .fetchSemanticsNode()
            .children
            .shouldBeEmpty()
        composeRule.pickerRows().assertCountEquals(0)
        composeRule.onNode(hasTestTag(DIARY_PICKER_EMPTY_BOX_TEST_TAG)).assertDoesNotExist()
    }

    @Test
    fun `준비되지 않은 자리는 준비된 항목과 같은 높이의 빈 항목으로 표시한다`() {
        val tag = testTag(title = WORK_TAG_TITLE)
        val linkedIdList = mutableListOf<Uuid>()
        val unlinkedIdList = mutableListOf<Uuid>()

        composeRule.setContent {
            DiaryTheme {
                Column {
                    TagLinkPickerRow(
                        onEvent = { event -> recordLinkPickerEvent(event, linkedIdList, unlinkedIdList) },
                        tag = tag,
                        isLinked = true,
                        modifier = Modifier.testTag(PREPARED_ROW_TEST_TAG),
                    )
                    TagLinkPickerRow(
                        onEvent = { event -> recordLinkPickerEvent(event, linkedIdList, unlinkedIdList) },
                        tag = null,
                        isLinked = false,
                        modifier = Modifier.testTag(PLACEHOLDER_ROW_TEST_TAG),
                    )
                }
            }
        }

        val placeholder = composeRule.onNodeWithTag(PLACEHOLDER_ROW_TEST_TAG)
        placeholder.performClick()
        composeRule.waitForIdle()

        placeholder.getUnclippedBoundsInRoot().height shouldBe
            composeRule
                .onNodeWithTag(PREPARED_ROW_TEST_TAG)
                .getUnclippedBoundsInRoot()
                .height
        linkedIdList.shouldBeEmpty()
        unlinkedIdList.shouldBeEmpty()
    }

    private fun recordLinkPickerEvent(
        event: TagLinkPickerEvent,
        linkedIdList: MutableList<Uuid>,
        unlinkedIdList: MutableList<Uuid>,
    ) {
        when (event) {
            is TagLinkPickerEvent.ClickAdd -> Unit
            is TagLinkPickerEvent.Link -> linkedIdList += event.id
            is TagLinkPickerEvent.Unlink -> unlinkedIdList += event.id
            is TagLinkPickerEvent.ChangeQuery -> Unit
        }
    }

    public companion object {
        private const val PREPARED_ROW_TEST_TAG: String = "PreparedTagLinkPickerRow"
        private const val PLACEHOLDER_ROW_TEST_TAG: String = "PlaceholderTagLinkPickerRow"
    }
}

private fun ComposeContentTestRule.pickerRows(): SemanticsNodeInteractionCollection = onAllNodes(isToggleable() and hasAnyAncestor(isDialog()))
