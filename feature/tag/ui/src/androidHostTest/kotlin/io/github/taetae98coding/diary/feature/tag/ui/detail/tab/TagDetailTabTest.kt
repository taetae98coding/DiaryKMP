package io.github.taetae98coding.diary.feature.tag.ui.detail.tab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.paging.compose.collectAsLazyPagingItems
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.testing.refreshableList
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.tag.TagDetail
import io.github.taetae98coding.diary.core.testing.checklist.checklistSummary
import io.github.taetae98coding.diary.feature.tag.ui.TEST_TAG_ADD_REQUEST_KEY
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_CHECKLIST_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_CONTACT_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_DDAY_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_DELETE_BUTTON_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_DETAIL_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_FINISH_BUTTON_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_MUSIC_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_PLACE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_QR_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_ROUTINE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_UPDATE_BUTTON_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_WEB_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.EDIT_SUFFIX
import io.github.taetae98coding.diary.feature.tag.ui.detail.FIRST_TAG_ID
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_CHECKLIST_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_CONTACT_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_DETAIL_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_MEMO_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_MUSIC_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_PLACE_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_QR_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.KOREAN_WEB_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.TAG_DETAIL_PAGER_TEST_TAG
import io.github.taetae98coding.diary.feature.tag.ui.detail.TAG_TITLE
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScaffold
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScreenTestHost
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailTestTabContent
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.changeColor
import io.github.taetae98coding.diary.feature.tag.ui.detail.colorHexText
import io.github.taetae98coding.diary.feature.tag.ui.detail.descriptionInput
import io.github.taetae98coding.diary.feature.tag.ui.detail.emojiInput
import io.github.taetae98coding.diary.feature.tag.ui.detail.inputEmoji
import io.github.taetae98coding.diary.feature.tag.ui.detail.prepareTagDetailTabViewModels
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.screenTestViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.selectTagDetailTab
import io.github.taetae98coding.diary.feature.tag.ui.detail.setTagDetailScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetail
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetailUiState
import io.github.taetae98coding.diary.feature.tag.ui.detail.titleInput
import io.github.taetae98coding.diary.feature.tag.ui.detail.toHexColorText
import io.github.taetae98coding.diary.feature.tag.ui.form.rememberTagDetailFormState
import io.github.taetae98coding.diary.feature.tag.ui.link.DEFAULT_TAG_LINK_LABEL
import io.github.taetae98coding.diary.feature.tag.ui.tagContact
import io.github.taetae98coding.diary.feature.tag.ui.tagDDay
import io.github.taetae98coding.diary.feature.tag.ui.tagEntityPagingData
import io.github.taetae98coding.diary.feature.tag.ui.tagMusic
import io.github.taetae98coding.diary.feature.tag.ui.tagPlace
import io.github.taetae98coding.diary.feature.tag.ui.tagQr
import io.github.taetae98coding.diary.feature.tag.ui.tagRoutine
import io.github.taetae98coding.diary.feature.tag.ui.tagWeb
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class TagDetailTabTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-29341416-bb37-4ba2-a21a-5a267cdedb15 화면에 처음 진입하면 태그 디테일 탭이 선택된다`() {
        val storedDetail =
            tagDetail(
                title = TAG_TITLE,
                emoji = STORED_EMOJI,
                description = STORED_DESCRIPTION,
                color = STORED_COLOR,
            )
        setTagDetailScaffold(uiStateProvider = { tagDetailUiState(detail = storedDetail) })

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.emojiInput().assert(hasText(STORED_EMOJI))
        composeRule.titleInput().assert(hasText(TAG_TITLE))
        composeRule.descriptionInput().assert(hasText(STORED_DESCRIPTION))
        composeRule.colorHexText() shouldBe STORED_COLOR.toHexColorText()
        composeRule.onNodeWithText(DEFAULT_TAG_LINK_LABEL).assertExists()
        composeRule.refreshableList().assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `한국어 환경 탭 접근성 이름을 표시한다`() {
        setTagDetailScaffold()

        composeRule.onNodeWithContentDescription(KOREAN_DETAIL_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_MEMO_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_WEB_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_PLACE_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_CONTACT_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_CHECKLIST_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_MUSIC_TAB_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(KOREAN_QR_TAB_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-79088e46-429f-4d1f-b42c-47c46d916a42 열 탭이 정해진 순서로 놓인다`() {
        setTagDetailScaffold(uiStateProvider = { tagDetailUiState(detail = tagDetail(TAG_TITLE)) })

        val leftList =
            ALL_TAB_DESCRIPTION_LIST.map { tabDescription ->
                composeRule
                    .onNodeWithContentDescription(tabDescription)
                    .fetchSemanticsNode()
                    .positionInRoot.x
            }

        leftList.size shouldBe 10
        leftList.zipWithNext().forEach { (left, right) -> (left < right) shouldBe true }
    }

    @Test
    fun `탭 행은 창 밖의 탭을 고르면 그 탭이 보이도록 스크롤한다`() {
        setTagDetailScaffold()
        val rootWidth =
            composeRule
                .onRoot()
                .fetchSemanticsNode()
                .size.width

        repeat(ALL_TAB_DESCRIPTION_LIST.size - 1) { swipePager { swipeLeft() } }

        composeRule.onNodeWithContentDescription(DEFAULT_ROUTINE_TAB_DESCRIPTION).assertIsSelected()
        val lastTab = composeRule.onNodeWithContentDescription(DEFAULT_ROUTINE_TAB_DESCRIPTION).fetchSemanticsNode()
        (lastTab.positionInRoot.x >= 0F) shouldBe true
        (lastTab.positionInRoot.x + lastTab.size.width <= rootWidth) shouldBe true
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 메모 탭을 선택하면 메모 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(WEB_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(PLACE_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 웹 탭을 선택하면 웹 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_WEB_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_WEB_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(PLACE_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 장소 탭을 선택하면 장소 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_PLACE_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_PLACE_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(WEB_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 메모 탭에서 장소 탭으로 전환하면 장소 목록을 표시한다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        selectTab(DEFAULT_PLACE_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_PLACE_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(WEB_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭을 다시 선택하면 태그 입력을 표시한다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        selectTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertDoesNotExist()
        composeRule.titleInput().assertExists()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 장소 탭에서 태그 디테일 탭으로 전환하면 태그 입력을 표시한다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_PLACE_TAB_DESCRIPTION)

        selectTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertDoesNotExist()
        composeRule.titleInput().assertExists()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭에서 연락처 탭을 선택하면 연락처 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_CONTACT_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_CONTACT_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(CONTACT_NAME).assertExists()
        composeRule.titleInput().assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭에서 체크리스트 탭을 선택하면 체크리스트 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_CHECKLIST_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_CHECKLIST_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(CHECKLIST_TITLE).assertExists()
        composeRule.titleInput().assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭에서 곡 탭을 선택하면 곡 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_MUSIC_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_MUSIC_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(MUSIC_TITLE).assertExists()
        composeRule.titleInput().assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭에서 QR 탭을 선택하면 QR 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_QR_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_QR_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(QR_TITLE).assertExists()
        composeRule.titleInput().assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 QR 탭에서 메모 탭으로 전환하면 메모 목록을 표시한다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_QR_TAB_DESCRIPTION)

        selectTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(QR_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭에서 디데이 탭을 선택하면 디데이 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_DDAY_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_DDAY_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(DDAY_TITLE).assertExists()
        composeRule.titleInput().assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 디데이 탭에서 태그 디테일 탭으로 전환하면 태그 입력을 표시한다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_DDAY_TAB_DESCRIPTION)

        selectTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertDoesNotExist()
        composeRule.onNodeWithText(DDAY_TITLE).assertDoesNotExist()
        composeRule.titleInput().assertExists()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 태그 디테일 탭에서 루틴 탭을 선택하면 루틴 목록을 표시한다`() {
        setTagDetailScaffold()

        selectTab(DEFAULT_ROUTINE_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_ROUTINE_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
        composeRule.onNodeWithText(ROUTINE_TITLE).assertExists()
        composeRule.titleInput().assertDoesNotExist()
    }

    @Test
    fun `TC-665ec35d-62dd-455d-8674-030a0be70191 루틴 탭에서 태그 디테일 탭으로 전환하면 태그 입력을 표시한다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_ROUTINE_TAB_DESCRIPTION)

        selectTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertDoesNotExist()
        composeRule.onNodeWithText(ROUTINE_TITLE).assertDoesNotExist()
        composeRule.titleInput().assertExists()
    }

    @Test
    fun `TC-cdd19aa0-7518-4f99-a7aa-c7566fcbbcd1 본문을 왼쪽으로 밀면 다음 탭으로 한 칸씩 전환된다`() {
        setTagDetailScaffold()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_WEB_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_PLACE_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_CONTACT_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_CHECKLIST_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_MUSIC_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_QR_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_DDAY_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeLeft() }
        composeRule.onNodeWithContentDescription(DEFAULT_ROUTINE_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-cdd19aa0-7518-4f99-a7aa-c7566fcbbcd1 본문을 오른쪽으로 밀면 이전 탭으로 한 칸씩 전환된다`() {
        setTagDetailScaffold()
        selectTab(DEFAULT_ROUTINE_TAB_DESCRIPTION)

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_DDAY_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_QR_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_MUSIC_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_CHECKLIST_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_CONTACT_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_PLACE_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_WEB_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        swipePager { swipeRight() }
        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
    }

    @Test
    fun `TC-dba0d062-0cb1-44a6-a598-3a0a3960d510 조회 중에도 탭을 전환할 수 있다`() {
        setTagDetailScaffold(uiStateProvider = { TagDetailUiState.Loading })

        selectTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
    }

    @Test
    fun `TC-fc703af2-be5d-4d72-b6e0-6075a5fc5baa 조회 중에도 웹 탭을 전환할 수 있다`() {
        setTagDetailScaffold(uiStateProvider = { TagDetailUiState.Loading })

        selectTab(DEFAULT_WEB_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_WEB_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
    }

    @Test
    fun `TC-fc703af2-be5d-4d72-b6e0-6075a5fc5baa 조회 중에도 장소 탭을 전환할 수 있다`() {
        setTagDetailScaffold(uiStateProvider = { TagDetailUiState.Loading })

        selectTab(DEFAULT_PLACE_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_PLACE_TAB_DESCRIPTION).assertIsSelected()
        composeRule.refreshableList().assertExists()
    }

    @Test
    fun `TC-fc703af2-be5d-4d72-b6e0-6075a5fc5baa 조회 중에도 연락처 체크리스트 곡 QR 디데이 루틴 탭을 전환할 수 있다`() {
        setTagDetailScaffold(uiStateProvider = { TagDetailUiState.Loading })

        listOf(
            DEFAULT_CONTACT_TAB_DESCRIPTION,
            DEFAULT_CHECKLIST_TAB_DESCRIPTION,
            DEFAULT_MUSIC_TAB_DESCRIPTION,
            DEFAULT_QR_TAB_DESCRIPTION,
            DEFAULT_DDAY_TAB_DESCRIPTION,
            DEFAULT_ROUTINE_TAB_DESCRIPTION,
        ).forEach { tabDescription ->
            selectTab(tabDescription)

            composeRule.onNodeWithContentDescription(tabDescription).assertIsSelected()
            composeRule.refreshableList().assertExists()
        }
    }

    @Test
    fun `TC-fa505082-18a6-4588-ad57-e2f8909d83cd 탭을 전환해도 수정 중이던 내용이 유지된다`() {
        val storedDetail =
            tagDetail(
                title = TAG_TITLE,
                emoji = STORED_EMOJI,
                description = STORED_DESCRIPTION,
                color = STORED_COLOR,
            )
        setTagDetailScaffold(uiStateProvider = { tagDetailUiState(detail = storedDetail) })
        composeRule.inputEmoji(emoji = EDITED_EMOJI)
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.descriptionInput().performTextInput(EDIT_SUFFIX)
        composeRule.changeColor(hex = EDITED_COLOR_HEX)

        listOf(
            DEFAULT_MEMO_TAB_DESCRIPTION,
            DEFAULT_WEB_TAB_DESCRIPTION,
            DEFAULT_PLACE_TAB_DESCRIPTION,
            DEFAULT_CONTACT_TAB_DESCRIPTION,
            DEFAULT_CHECKLIST_TAB_DESCRIPTION,
            DEFAULT_MUSIC_TAB_DESCRIPTION,
            DEFAULT_QR_TAB_DESCRIPTION,
            DEFAULT_DDAY_TAB_DESCRIPTION,
            DEFAULT_ROUTINE_TAB_DESCRIPTION,
        ).forEach { tabDescription ->
            selectTab(tabDescription)
            selectTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

            composeRule.emojiInput().assert(hasText(EDITED_EMOJI))
            composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
            composeRule.descriptionInput().assert(hasText(STORED_DESCRIPTION + EDIT_SUFFIX))
            composeRule.colorHexText() shouldBe EDITED_COLOR_HEX
        }
    }

    @Test
    fun `TC-7dfb1b8d-90d2-4d82-bbdd-172597009e41 완료와 삭제는 선택한 탭과 관계없이 제공된다`() {
        setTagDetailScaffold(uiStateProvider = { tagDetailUiState(detail = tagDetail(TAG_TITLE)) })

        listOf(
            DEFAULT_DETAIL_TAB_DESCRIPTION,
            DEFAULT_MEMO_TAB_DESCRIPTION,
            DEFAULT_WEB_TAB_DESCRIPTION,
            DEFAULT_PLACE_TAB_DESCRIPTION,
            DEFAULT_CONTACT_TAB_DESCRIPTION,
            DEFAULT_CHECKLIST_TAB_DESCRIPTION,
            DEFAULT_MUSIC_TAB_DESCRIPTION,
            DEFAULT_QR_TAB_DESCRIPTION,
            DEFAULT_DDAY_TAB_DESCRIPTION,
            DEFAULT_ROUTINE_TAB_DESCRIPTION,
        ).forEach { tabDescription ->
            selectTab(tabDescription)

            composeRule.onNodeWithContentDescription(DEFAULT_FINISH_BUTTON_DESCRIPTION).assert(hasClickAction())
            composeRule.onNodeWithContentDescription(DEFAULT_DELETE_BUTTON_DESCRIPTION).assert(hasClickAction())
        }
    }

    @Test
    fun `TC-da819417-0703-492e-aa50-7454b09eb9b2 완료된 태그의 TagDetail 화면에서도 열 탭을 모두 사용할 수 있다`() {
        setTagDetailScaffold(uiStateProvider = { tagDetailUiState(detail = tagDetail(TAG_TITLE), isFinished = true) })

        listOf(
            DEFAULT_MEMO_TAB_DESCRIPTION,
            DEFAULT_WEB_TAB_DESCRIPTION,
            DEFAULT_PLACE_TAB_DESCRIPTION,
            DEFAULT_CONTACT_TAB_DESCRIPTION,
            DEFAULT_CHECKLIST_TAB_DESCRIPTION,
            DEFAULT_MUSIC_TAB_DESCRIPTION,
            DEFAULT_QR_TAB_DESCRIPTION,
            DEFAULT_DDAY_TAB_DESCRIPTION,
            DEFAULT_ROUTINE_TAB_DESCRIPTION,
        ).forEach { tabDescription ->
            selectTab(tabDescription)

            composeRule.onNodeWithContentDescription(tabDescription).assertIsSelected()
            composeRule.refreshableList().assertExists()
        }

        selectTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.titleInput().assertExists()
    }

    private fun selectTab(contentDescription: String) {
        composeRule.onNodeWithContentDescription(contentDescription).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun swipePager(block: androidx.compose.ui.test.TouchInjectionScope.() -> Unit) {
        composeRule.onNodeWithTag(TAG_DETAIL_PAGER_TEST_TAG).performTouchInput(block)
        composeRule.waitForIdle()
    }

    private fun setTagDetailScaffold(uiStateProvider: () -> TagDetailUiState = { tagDetailUiState() }) {
        val state = mutableStateOf(uiStateProvider())

        composeRule.setContent {
            val formState = rememberTagDetailFormState(initialDetail = (state.value as? TagDetailUiState.Content)?.detail ?: TagDetail.EMPTY)
            val webPagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagWeb(title = WEB_TITLE)))) }
                    .collectAsLazyPagingItems()
            val placePagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagPlace(title = PLACE_TITLE)))) }
                    .collectAsLazyPagingItems()
            val contactPagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagContact(name = CONTACT_NAME)))) }
                    .collectAsLazyPagingItems()
            val checklistPagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(Arb.checklistSummary(title = CHECKLIST_TITLE).next()))) }
                    .collectAsLazyPagingItems()
            val musicPagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagMusic(title = MUSIC_TITLE)))) }
                    .collectAsLazyPagingItems()
            val qrPagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagQr(title = QR_TITLE)))) }
                    .collectAsLazyPagingItems()
            val ddayPagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagDDay(title = DDAY_TITLE)))) }
                    .collectAsLazyPagingItems()
            val routinePagingItems =
                remember { MutableStateFlow(tagEntityPagingData(itemList = listOf(tagRoutine(title = ROUTINE_TITLE)))) }
                    .collectAsLazyPagingItems()

            DiaryTheme {
                TagDetailScaffold(
                    onEvent = {},
                    uiStateProvider = { state.value },
                    state = formState,
                    tabFloatingActionButton = {},
                ) { tab ->
                    TagDetailTestTabContent(
                        tab = tab,
                        uiStateProvider = { state.value },
                        state = formState,
                        webPagingItems = webPagingItems,
                        placePagingItems = placePagingItems,
                        contactPagingItems = contactPagingItems,
                        checklistPagingItems = checklistPagingItems,
                        musicPagingItems = musicPagingItems,
                        qrPagingItems = qrPagingItems,
                        ddayPagingItems = ddayPagingItems,
                        routinePagingItems = routinePagingItems,
                    )
                }
            }
        }
    }

    private companion object {
        const val WEB_TITLE = "TagDetailTabWeb"
        const val PLACE_TITLE = "TagDetailTabPlace"
        const val CONTACT_NAME = "TagDetailTabContact"
        const val CHECKLIST_TITLE = "TagDetailTabChecklist"
        const val MUSIC_TITLE = "TagDetailTabMusic"
        const val QR_TITLE = "TagDetailTabQr"
        const val DDAY_TITLE = "TagDetailTabDDay"
        const val ROUTINE_TITLE = "TagDetailTabRoutine"
        val ALL_TAB_DESCRIPTION_LIST =
            listOf(
                DEFAULT_DETAIL_TAB_DESCRIPTION,
                DEFAULT_MEMO_TAB_DESCRIPTION,
                DEFAULT_WEB_TAB_DESCRIPTION,
                DEFAULT_PLACE_TAB_DESCRIPTION,
                DEFAULT_CONTACT_TAB_DESCRIPTION,
                DEFAULT_CHECKLIST_TAB_DESCRIPTION,
                DEFAULT_MUSIC_TAB_DESCRIPTION,
                DEFAULT_QR_TAB_DESCRIPTION,
                DEFAULT_DDAY_TAB_DESCRIPTION,
                DEFAULT_ROUTINE_TAB_DESCRIPTION,
            )
    }
}

// 떠 있는 버튼과 탭 유지는 화면이 배선하므로, 실제 배선을 거치는 화면 단위로 검증한다.
@RunWith(RobolectricTestRunner::class)
class TagDetailTabScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-fb0d8369-55b2-4620-b240-286aa1e43a61 수정 반영 동작은 메모 탭에서 제공되지 않는다`() {
        setTagDetailScreen()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertExists()

        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-fb0d8369-55b2-4620-b240-286aa1e43a61 수정 반영 동작은 웹 탭과 장소 탭에서 제공되지 않는다`() {
        setTagDetailScreen()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        composeRule.selectTagDetailTab(DEFAULT_WEB_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_WEB_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())

        composeRule.selectTagDetailTab(DEFAULT_PLACE_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(DEFAULT_PLACE_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())

        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-fb0d8369-55b2-4620-b240-286aa1e43a61 수정 반영 동작은 연락처 체크리스트 곡 QR 디데이 루틴 탭에서 제공되지 않는다`() {
        setTagDetailScreen()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)

        listOf(
            DEFAULT_CONTACT_TAB_DESCRIPTION to DEFAULT_CONTACT_ADD_BUTTON_DESCRIPTION,
            DEFAULT_CHECKLIST_TAB_DESCRIPTION to DEFAULT_CHECKLIST_ADD_BUTTON_DESCRIPTION,
            DEFAULT_MUSIC_TAB_DESCRIPTION to DEFAULT_MUSIC_ADD_BUTTON_DESCRIPTION,
            DEFAULT_QR_TAB_DESCRIPTION to DEFAULT_QR_ADD_BUTTON_DESCRIPTION,
            DEFAULT_DDAY_TAB_DESCRIPTION to DEFAULT_DDAY_ADD_BUTTON_DESCRIPTION,
            DEFAULT_ROUTINE_TAB_DESCRIPTION to DEFAULT_ROUTINE_ADD_BUTTON_DESCRIPTION,
        ).forEach { (tabDescription, addButtonDescription) ->
            composeRule.selectTagDetailTab(tabDescription)

            composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assertDoesNotExist()
            composeRule.onNodeWithContentDescription(addButtonDescription).assert(hasClickAction())
        }

        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    @Test
    fun `TC-fb0d8369-55b2-4620-b240-286aa1e43a61 태그 디테일 탭으로 돌아오면 수정 반영 동작이 다시 제공된다`() {
        setTagDetailScreen()
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_UPDATE_BUTTON_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 메모 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_MEMO_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 웹 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_WEB_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 장소 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_PLACE_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 메모 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_MEMO_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 웹 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_WEB_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 장소 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_PLACE_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 연락처 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_CONTACT_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 체크리스트 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_CHECKLIST_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 곡 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_MUSIC_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 QR 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_QR_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 디데이 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_DDAY_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 디데이 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_DDAY_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-fbc6b273-08a4-4944-add7-c7a82406cc94 화면 재생성 후에도 선택한 루틴 탭이 유지된다`() {
        assertSelectedTabIsRestored(tabDescription = DEFAULT_ROUTINE_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 루틴 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_ROUTINE_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 연락처 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_CONTACT_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 체크리스트 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_CHECKLIST_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 곡 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_MUSIC_TAB_DESCRIPTION)
    }

    @Test
    fun `TC-da841ed7-d262-4adf-a81f-cd5a6515c0c2 QR 탭에서 뒤로가도 진입하기 전 화면으로 돌아간다`() {
        assertNavigateUpKeepsTab(tabDescription = DEFAULT_QR_TAB_DESCRIPTION)
    }

    private fun assertSelectedTabIsRestored(tabDescription: String) {
        val restorationTester = StateRestorationTester(composeRule)
        prepareTagDetailTabViewModels()
        restorationTester.setContent { TabTestScreen() }
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(tabDescription)
        composeRule.onNodeWithContentDescription(tabDescription).assertIsSelected()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(tabDescription).assertIsSelected()
    }

    @Composable
    private fun TabTestScreen() {
        TagDetailScreenTestHost {
            TagDetailScreen(
                navigateToTagAdd = {},
                tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
                navigateUp = {},
                navigateToDetail = {},
                navigateToMemoAdd = {},
                navigateToMemoDetail = {},
                navigateToMemoFinishedList = {},
                id = FIRST_TAG_ID,
                componentVisibleProvider = { TagDetailScaffoldComponentVisible() },
                detailViewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
                scopeViewModel = remember { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
                placeMapViewModel = metroViewModel(),
                navigateToWebAdd = {},
                navigateToWebDetail = {},
                navigateToPlaceAdd = {},
                navigateToPlaceDetail = {},
                navigateToContactAdd = {},
                navigateToContactDetail = {},
                navigateToChecklistAdd = {},
                navigateToChecklistDetail = {},
                navigateToMusicAdd = {},
                navigateToMusicDetail = {},
                navigateToQrAdd = {},
                navigateToQrDetail = {},
                navigateToDDayAdd = {},
                navigateToDDayDetail = {},
                navigateToRoutineAdd = {},
                navigateToRoutineDetail = {},
                navigateToRoutineFinishedList = {},
            )
        }
    }

    @Test
    fun `TC-6f7c25f7-b493-4cfa-83de-114dc895126e 백그라운드에 다녀와도 선택한 탭이 유지된다`() {
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        prepareTagDetailTabViewModels()
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) { TabTestScreen() }
        }
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())
    }

    // 화면을 떠나면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 사라지므로 화면을 구성에서 뺐다가 다시 넣는다.
    @Test
    fun `TC-aea8e81e-5b85-49c7-a186-0d574a9ffc25 화면을 떠났다 다시 들어오면 태그 디테일 탭에서 다시 시작한다`() {
        val isEntered = mutableStateOf(true)
        prepareTagDetailTabViewModels()
        composeRule.setContent {
            if (isEntered.value) {
                TabTestScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        composeRule.runOnIdle { isEntered.value = false }
        composeRule.waitForIdle()
        composeRule.runOnIdle { isEntered.value = true }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 없으므로 새 키로 화면을 다시 구성한다.
    @Test
    fun `TC-38044e0d-673c-44fd-b42c-c7d5af12888c 앱을 다시 실행하면 태그 디테일 탭에서 다시 시작한다`() {
        val launchCount = mutableIntStateOf(0)
        prepareTagDetailTabViewModels()
        composeRule.setContent {
            key(launchCount.intValue) { TabTestScreen() }
        }
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        composeRule.runOnIdle { launchCount.intValue += 1 }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-3fbca82a-bb4b-442d-8e64-0ffb1e645f25 목록에서 다른 태그를 선택하면 태그 디테일 탭에서 다시 시작한다`() {
        val detailIdState = mutableStateOf(FIRST_TAG_ID)
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            detailIdState = detailIdState,
            viewModelFor = { id -> screenTestViewModel(MutableStateFlow(tagDetailUiState(id = id, detail = tagDetail(TAG_TITLE)))) },
        )
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()

        composeRule.runOnIdle { detailIdState.value = Arb.kotlinUuid().next() }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `목록 탭 사이를 옮기면 추가 버튼은 그대로 남고 접근성 이름만 바뀐다`() {
        setTagDetailScreen()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())

        composeRule.selectTagDetailTab(DEFAULT_WEB_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_WEB_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()

        composeRule.selectTagDetailTab(DEFAULT_QR_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_QR_ADD_BUTTON_DESCRIPTION).assert(hasClickAction())
        composeRule.onNodeWithContentDescription(DEFAULT_WEB_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()

        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_QR_ADD_BUTTON_DESCRIPTION).assertDoesNotExist()
    }

    private fun assertNavigateUpKeepsTab(tabDescription: String) {
        var navigateUpCount = 0
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            navigateUp = { navigateUpCount += 1 },
        )
        composeRule.selectTagDetailTab(tabDescription)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()

        navigateUpCount shouldBe 1
        composeRule.onNodeWithContentDescription(tabDescription).assertIsSelected()
    }

    private fun setTagDetailScreen() {
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
        )
    }

    private companion object {
        const val DEFAULT_MEMO_ADD_BUTTON_DESCRIPTION = "Add memo"
        const val DEFAULT_WEB_ADD_BUTTON_DESCRIPTION = "Add web"
        const val DEFAULT_PLACE_ADD_BUTTON_DESCRIPTION = "Add place"
        const val DEFAULT_CONTACT_ADD_BUTTON_DESCRIPTION = "Add contact"
        const val DEFAULT_CHECKLIST_ADD_BUTTON_DESCRIPTION = "Add checklist"
        const val DEFAULT_MUSIC_ADD_BUTTON_DESCRIPTION = "Add music"
        const val DEFAULT_QR_ADD_BUTTON_DESCRIPTION = "Add QR code"
        const val DEFAULT_DDAY_ADD_BUTTON_DESCRIPTION = "Add D-Day"
        const val DEFAULT_ROUTINE_ADD_BUTTON_DESCRIPTION = "Add routine"
        const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
    }
}

private const val STORED_EMOJI = "\uD83C\uDFC3"
private const val EDITED_EMOJI = "\uD83C\uDFCA"
private const val STORED_DESCRIPTION = "TagDetailTabDescription"
private val STORED_COLOR: Long = 0xFFFF0000.toInt().toLong()
private const val EDITED_COLOR_HEX = "#0000FF"
