package io.github.taetae98coding.diary.feature.tag.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.testing.TestLifecycleOwner
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.empty.DIARY_EMPTY_BOX_TEST_TAG
import io.github.taetae98coding.diary.compose.memo.MEMO_DATE_HEADER_TEST_TAG
import io.github.taetae98coding.diary.compose.memo.list.MemoListEffect
import io.github.taetae98coding.diary.compose.memo.list.MemoListItem
import io.github.taetae98coding.diary.compose.memo.list.MemoListState
import io.github.taetae98coding.diary.compose.memo.list.UpdateMemoListTodayEffect
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.tag.TagScope
import io.github.taetae98coding.diary.feature.core.memo.EntityDetailMemoTab
import io.github.taetae98coding.diary.feature.tag.ui.allDayMemoDateTime
import io.github.taetae98coding.diary.feature.tag.ui.detail.memo.TagDetailMemoViewModel
import io.github.taetae98coding.diary.feature.tag.ui.refreshableList
import io.github.taetae98coding.diary.feature.tag.ui.tagMemo
import io.github.taetae98coding.diary.feature.tag.ui.tagMemoPagingData
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.kotlinxLocalDate
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.todayIn
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.time.Clock
import kotlin.uuid.Uuid
import java.util.TimeZone as JavaTimeZone

@RunWith(RobolectricTestRunner::class)
class TagDetailScreenMemoTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-0cb2cd54-a327-4512-b6cb-d5b6be9e4df5 메모 추가 버튼을 선택하면 MemoAdd 이동을 요청한다`() {
        var navigateToMemoAddCount = 0
        setTagDetailScreenOnMemoTab(navigateToMemoAdd = { navigateToMemoAddCount += 1 })

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()

        navigateToMemoAddCount shouldBe 1
    }

    @Test
    fun `TC-5acadd24-9424-4b51-ac4a-457d5593ba85 완료된 메모 확인 버튼을 선택하면 완료된 메모 목록으로 이동한다`() {
        var navigateToMemoFinishedListCount = 0
        setTagDetailScreenOnMemoTab(navigateToMemoFinishedList = { navigateToMemoFinishedListCount += 1 })

        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).performClick()

        navigateToMemoFinishedListCount shouldBe 1
    }

    @Test
    fun `메모 탭에서 Cmd A 단축키를 입력하면 메모 추가 화면 전환 행동을 한 번 전달한다`() {
        var navigateToMemoAddCount = 0
        setTagDetailScreenOnMemoTab(navigateToMemoAdd = { navigateToMemoAddCount += 1 })

        composeRule.onRoot().performAddShortcut()

        navigateToMemoAddCount shouldBe 1
    }

    @Test
    fun `TC-bd31a778-0827-4f3f-8e13-bc432cb2afc1 메모 탭이 아닌 탭에서는 메모 추가를 실행할 수 없고 메모 탭으로 전환하면 실행할 수 있다`() {
        var navigateToMemoAddCount = 0
        setTagDetailScreen(navigateToMemoAdd = { navigateToMemoAddCount += 1 })

        listOf(
            DEFAULT_DETAIL_TAB_DESCRIPTION,
            DEFAULT_WEB_TAB_DESCRIPTION,
            DEFAULT_PLACE_TAB_DESCRIPTION,
        ).forEach { tabDescription ->
            composeRule.selectTagDetailTab(tabDescription)

            composeRule.onRoot().performAddShortcut()
            composeRule.waitForIdle()

            navigateToMemoAddCount shouldBe 0
            composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).assertDoesNotExist()
        }

        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()

        navigateToMemoAddCount shouldBe 1
    }

    @Test
    fun `TC-2414ec74-dc40-4b49-971e-2871a832a93b 대상 태그의 상태와 무관하게 메모 추가를 시작할 수 있다`() {
        // 계정과 연결되지 않은 태그와 삭제된 태그는 조회되지 않으므로 화면에서는 조회 전과 같은 상태로 관찰된다.
        val uiStateList =
            listOf(
                tagDetailUiState(detail = tagDetail(TAG_TITLE)),
                tagDetailUiState(detail = tagDetail(TAG_TITLE), isFinished = true),
                TagDetailUiState.Loading,
            )
        val uiStateFlow = MutableStateFlow<TagDetailUiState>(uiStateList.first())
        var navigateToMemoAddCount = 0

        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(uiStateFlow),
            navigateToMemoAdd = { navigateToMemoAddCount += 1 },
        )
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        uiStateList.forEachIndexed { index, uiState ->
            composeRule.runOnIdle { uiStateFlow.value = uiState }
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()

            navigateToMemoAddCount shouldBe index + 1
        }
    }

    @Test
    fun `TC-ec3f8822-a2af-458d-93a7-b646b75359d7 완료된 메모 확인은 메모 탭에서만 제공된다`() {
        var navigateToMemoFinishedListCount = 0
        setTagDetailScreen(navigateToMemoFinishedList = { navigateToMemoFinishedListCount += 1 })

        listOf(
            DEFAULT_DETAIL_TAB_DESCRIPTION,
            DEFAULT_WEB_TAB_DESCRIPTION,
            DEFAULT_PLACE_TAB_DESCRIPTION,
        ).forEach { tabDescription ->
            composeRule.selectTagDetailTab(tabDescription)

            composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).assertDoesNotExist()
        }

        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithText(DEFAULT_FINISHED_LIST_LABEL).performClick()

        navigateToMemoFinishedListCount shouldBe 1
    }

    @Test
    fun `TC-77fd4748-f506-4646-ab89-9af39d0f983f 메모를 선택하면 그 메모의 상세로 이동한다`() {
        val memo = tagMemo(title = SCREEN_MEMO_TITLE)
        val navigatedIdList = mutableListOf<Uuid>()
        setTagDetailScreenOnMemoTab(
            memoPagingData = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = memo))),
            navigateToMemoDetail = navigatedIdList::add,
        )
        waitUntilMemoIsDisplayed(title = memo.detail.title)

        composeRule.onNodeWithText(memo.detail.title).performClick()

        navigatedIdList shouldBe listOf(memo.id)
    }

    @Test
    fun `TC-1e909e6b-3dee-483e-bef7-4c80722b5a38 완료하면 카드가 사라지고 기본 안내와 실행 취소를 표시한다`() {
        val memo = swipeMemo()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        verify(exactly = 1) { memoViewModel().finish(id = memo.id) }
        emitMemoEffect(MemoListEffect.Finished(id = memo.id))

        assertMemoIsNotDisplayed(title = memo.detail.title)
        composeRule.onNodeWithText(DEFAULT_FINISHED_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-1e909e6b-3dee-483e-bef7-4c80722b5a38 완료하면 한국어 안내와 실행 취소를 표시한다`() {
        val memo = swipeMemo(memoTabDescription = KOREAN_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Finished(id = memo.id))

        composeRule.onNodeWithText(KOREAN_FINISHED_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText(KOREAN_UNDO_ACTION).assertIsDisplayed()
    }

    @Test
    fun `TC-1e909e6b-3dee-483e-bef7-4c80722b5a38 삭제하면 카드가 사라지고 기본 안내와 실행 취소를 표시한다`() {
        val memo = swipeMemo()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        verify(exactly = 1) { memoViewModel().delete(id = memo.id) }
        emitMemoEffect(MemoListEffect.Deleted(id = memo.id))

        assertMemoIsNotDisplayed(title = memo.detail.title)
        composeRule.onNodeWithText(DEFAULT_DELETED_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-1e909e6b-3dee-483e-bef7-4c80722b5a38 삭제하면 한국어 안내와 실행 취소를 표시한다`() {
        val memo = swipeMemo(memoTabDescription = KOREAN_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Deleted(id = memo.id))

        composeRule.onNodeWithText(KOREAN_DELETED_MESSAGE).assertIsDisplayed()
        composeRule.onNodeWithText(KOREAN_UNDO_ACTION).assertIsDisplayed()
    }

    @Test
    fun `TC-74efe09e-2852-412c-abaa-cd2b552bf626 완료 실행 취소는 메모 다시 시작을 요청한다`() {
        val memo = swipeMemo()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Finished(id = memo.id))
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { memoViewModel().restart(id = memo.id) }
    }

    @Test
    fun `TC-74efe09e-2852-412c-abaa-cd2b552bf626 삭제 실행 취소는 메모 복구를 요청한다`() {
        val memo = swipeMemo()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Deleted(id = memo.id))
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).performClick()
        composeRule.waitForIdle()

        verify(exactly = 1) { memoViewModel().restore(id = memo.id) }
    }

    @Test
    fun `TC-221754fa-d814-4c80-9c41-c0bdce86574f 메모 탭에서 목록을 당기면 새로고침을 요청한다`() {
        setTagDetailScreenOnMemoTab(
            memoPagingData = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = tagMemo(title = SCREEN_MEMO_TITLE)))),
        )
        waitUntilMemoIsDisplayed(title = SCREEN_MEMO_TITLE)

        composeRule.refreshableList().performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        verify(exactly = 1) { requireNotNull(memoSyncViewModelRef).refresh() }
    }

    @Test
    fun `TC-f217e038-6ab6-44bf-89ec-53c3927453cc 메모 탭이 빈 상태여도 목록을 당기면 계정 데이터 동기화를 한 번 요청한다`() {
        setTagDetailScreenOnMemoTab()

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        verify(exactly = 1) { requireNotNull(memoSyncViewModelRef).refresh() }
    }

    @Test
    fun `TC-dbd63df2-65d7-4066-863e-88b53663324b 메모 탭의 완료와 실행 취소는 대상 태그와 수정 중인 입력을 바꾸지 않는다`() {
        val memo = editTitleAndOpenMemoTab()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Finished(id = memo.id))
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).performClick()
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        verify(exactly = 1) { memoViewModel().finish(id = memo.id) }
        verify(exactly = 1) { memoViewModel().restart(id = memo.id) }
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
    }

    @Test
    fun `TC-dbd63df2-65d7-4066-863e-88b53663324b 메모 탭의 삭제와 실행 취소는 대상 태그와 수정 중인 입력을 바꾸지 않는다`() {
        val memo = editTitleAndOpenMemoTab()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Deleted(id = memo.id))
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).performClick()
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_DETAIL_TAB_DESCRIPTION)

        verify(exactly = 1) { memoViewModel().delete(id = memo.id) }
        verify(exactly = 1) { memoViewModel().restore(id = memo.id) }
        composeRule.titleInput().assert(hasText(TAG_TITLE + EDIT_SUFFIX))
    }

    @Test
    fun `TC-6b421e29-b8bf-450c-94a0-c32fb130e7cc 화면이 활성화되면 오늘 날짜 헤더를 표시한다`() {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val memo = tagMemo(title = TODAY_MEMO_TITLE, dateTime = allDayMemoDateTime(today))
        setTagDetailScreenOnMemoTab(
            memoPagingData =
                tagMemoPagingData(
                    itemList =
                        listOf(
                            MemoListItem.DateHeader(date = today),
                            MemoListItem.Content(memo = memo),
                        ),
                ),
        )

        composeRule.waitUntil(timeoutMillis = PAGING_ITEMS_TIMEOUT_MILLIS) {
            composeRule.onAllNodes(todayHeader(DEFAULT_TODAY_HEADER)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(todayHeader(DEFAULT_TODAY_HEADER)).assertIsDisplayed()
    }

    @Test
    fun `TC-6b421e29-b8bf-450c-94a0-c32fb130e7cc 화면이 다시 활성화되면 현재 시간대의 오늘을 다시 계산한다`() {
        val originalTimeZone = JavaTimeZone.getDefault()
        val lifecycleOwner = mockk<LifecycleOwner>()
        val lifecycleRegistry = LifecycleRegistry(lifecycleOwner)
        val memoListState = MemoListState()
        every { lifecycleOwner.lifecycle } returns lifecycleRegistry
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        try {
            composeRule.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                    UpdateMemoListTodayEffect(state = memoListState)
                }
            }

            val firstToday =
                composeRule.runOnIdle {
                    JavaTimeZone.setDefault(JavaTimeZone.getTimeZone(FIRST_TIME_ZONE))
                    lifecycleRegistry.currentState = Lifecycle.State.STARTED
                    memoListState.today shouldBe Clock.System.todayIn(TimeZone.currentSystemDefault())
                    memoListState.today
                }

            val secondToday =
                composeRule.runOnIdle {
                    lifecycleRegistry.currentState = Lifecycle.State.CREATED
                    JavaTimeZone.setDefault(JavaTimeZone.getTimeZone(SECOND_TIME_ZONE))
                    lifecycleRegistry.currentState = Lifecycle.State.STARTED
                    memoListState.today shouldBe Clock.System.todayIn(TimeZone.currentSystemDefault())
                    memoListState.today
                }

            firstToday shouldNotBe secondToday
        } finally {
            JavaTimeZone.setDefault(originalTimeZone)
        }
    }

    // 기기 날짜를 바꿀 수 없으므로, 화면이 시작될 때마다 오늘을 다시 정하는 Effect와 메모 탭을 날짜를 정할 수 있는 시계로 구성한다.
    @Test
    fun `TC-6b421e29-b8bf-450c-94a0-c32fb130e7cc 복귀하면 새 오늘의 날짜 그룹만 오늘로 표시한다`() {
        val clock = mockk<Clock>()
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        val previousToday = Arb.kotlinxLocalDate().next()
        val newToday = previousToday.plus(1, DateTimeUnit.DAY)
        val memoListState = MemoListState(initialToday = previousToday, clock = clock)
        val pagingDataFlow =
            MutableStateFlow(
                tagMemoPagingData(
                    itemList =
                        listOf(
                            MemoListItem.DateHeader(date = newToday),
                            MemoListItem.Content(memo = tagMemo(title = NEW_TODAY_MEMO_TITLE, dateTime = allDayMemoDateTime(newToday))),
                            MemoListItem.DateHeader(date = previousToday),
                            MemoListItem.Content(memo = tagMemo(title = TODAY_MEMO_TITLE, dateTime = allDayMemoDateTime(previousToday))),
                        ),
                ),
            )
        every { clock.now() } returns LocalDateTime(date = previousToday, time = NOON).toInstant(TimeZone.currentSystemDefault())
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                DiaryTheme {
                    UpdateMemoListTodayEffect(state = memoListState)
                    EntityDetailMemoTab(
                        onEvent = {},
                        onMemoListEvent = {},
                        emptyTitle = "",
                        emptyDescription = "",
                        modifier = Modifier.fillMaxSize(),
                        state = memoListState,
                        memoPagingItems = pagingDataFlow.collectAsLazyPagingItems(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(todayHeader(DEFAULT_TODAY_HEADER)).assertCountEquals(1)
        (todayHeaderTop() > memoTop(title = NEW_TODAY_MEMO_TITLE)) shouldBe true

        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        every { clock.now() } returns LocalDateTime(date = newToday, time = NOON).toInstant(TimeZone.currentSystemDefault())
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        composeRule.onAllNodes(todayHeader(DEFAULT_TODAY_HEADER)).assertCountEquals(1)
        composeRule.onAllNodesWithTag(MEMO_DATE_HEADER_TEST_TAG).assertCountEquals(2)
        (todayHeaderTop() < memoTop(title = NEW_TODAY_MEMO_TITLE)) shouldBe true
    }

    @Test
    fun `TC-305cba23-f0c4-4023-861c-a334c7f79893 다른 탭에 다녀와 메모 탭을 다시 고르면 그때의 오늘 날짜 그룹을 오늘로 표시한다`() {
        val originalTimeZone = JavaTimeZone.getDefault()

        try {
            JavaTimeZone.setDefault(JavaTimeZone.getTimeZone(FIRST_TIME_ZONE))
            val firstToday = Clock.System.todayIn(TimeZone.of(FIRST_TIME_ZONE))
            val secondToday = Clock.System.todayIn(TimeZone.of(SECOND_TIME_ZONE))
            setTagDetailScreenOnMemoTab(
                memoPagingData =
                    tagMemoPagingData(
                        itemList =
                            listOf(
                                MemoListItem.DateHeader(date = firstToday),
                                MemoListItem.Content(memo = tagMemo(title = TODAY_MEMO_TITLE, dateTime = allDayMemoDateTime(firstToday))),
                                MemoListItem.DateHeader(date = secondToday),
                                MemoListItem.Content(memo = tagMemo(title = NEW_TODAY_MEMO_TITLE, dateTime = allDayMemoDateTime(secondToday))),
                            ),
                    ),
            )
            waitUntilMemoIsDisplayed(title = TODAY_MEMO_TITLE)
            (todayHeaderTop() < memoTop(title = TODAY_MEMO_TITLE)) shouldBe true

            listOf(DEFAULT_DETAIL_TAB_DESCRIPTION to SECOND_TIME_ZONE, DEFAULT_ROUTINE_TAB_DESCRIPTION to FIRST_TIME_ZONE).forEach { (otherTab, timeZone) ->
                JavaTimeZone.setDefault(JavaTimeZone.getTimeZone(timeZone))
                composeRule.selectTagDetailTab(otherTab)
                composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
                waitUntilMemoIsDisplayed(title = TODAY_MEMO_TITLE)

                composeRule.onAllNodes(todayHeader(DEFAULT_TODAY_HEADER)).assertCountEquals(1)
                val isFirstToday = timeZone == FIRST_TIME_ZONE
                (todayHeaderTop() < memoTop(title = TODAY_MEMO_TITLE)) shouldBe isFirstToday
                (todayHeaderTop() < memoTop(title = NEW_TODAY_MEMO_TITLE)) shouldBe true
            }
        } finally {
            JavaTimeZone.setDefault(originalTimeZone)
        }
    }

    private fun todayHeaderTop(): Float =
        composeRule
            .onNode(todayHeader(DEFAULT_TODAY_HEADER))
            .fetchSemanticsNode()
            .boundsInRoot
            .top

    private fun memoTop(title: String): Float =
        composeRule
            .onNodeWithText(title)
            .fetchSemanticsNode()
            .boundsInRoot
            .top

    @Test
    fun `TC-5c5b0403-8a85-454d-b486-04ff8a8c2c23 메모 카드 위에서 왼쪽으로 밀면 탭은 바뀌지 않고 그 메모가 삭제된다`() {
        val memo = swipeMemo()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        verify(exactly = 1) { memoViewModel().delete(id = memo.id) }
        composeRule.onNodeWithContentDescription(DEFAULT_MEMO_TAB_DESCRIPTION).assertIsSelected()
        composeRule.onNodeWithContentDescription(DEFAULT_WEB_TAB_DESCRIPTION).assertIsNotSelected()
    }

    @Test
    fun `TC-3da9ab23-ad3e-44c5-bdd1-502e5fbb02a7 안내가 보이는 동안 다른 탭으로 바꾸면 안내가 닫히고 되돌릴 수 없다`() {
        val memo = swipeMemo()

        composeRule.onNodeWithText(memo.detail.title).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        emitMemoEffect(MemoListEffect.Deleted(id = memo.id))
        composeRule.onNodeWithText(DEFAULT_DELETED_MESSAGE).assertIsDisplayed()

        composeRule.selectTagDetailTab(DEFAULT_WEB_TAB_DESCRIPTION)
        composeRule.mainClock.advanceTimeBy(TAB_CHANGE_SETTLE_MILLIS)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(DEFAULT_DELETED_MESSAGE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_UNDO_ACTION).assertDoesNotExist()
        verify(exactly = 0) { memoViewModel().restore(id = any()) }
    }

    private fun swipeMemo(memoTabDescription: String = DEFAULT_MEMO_TAB_DESCRIPTION): Memo {
        val memo = tagMemo(title = SCREEN_MEMO_TITLE)
        setTagDetailScreenOnMemoTab(
            memoPagingData = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = memo))),
            memoTabDescription = memoTabDescription,
        )
        waitUntilMemoIsDisplayed(title = memo.detail.title)

        return memo
    }

    // 대상 태그의 수정이나 상태 변경을 요청하면 엄격한 mock이 실패하므로, 요청하지 않았음을 함께 확인한다.
    private fun editTitleAndOpenMemoTab(): Memo {
        val memo = tagMemo(title = SCREEN_MEMO_TITLE)
        setTagDetailScreen(memoPagingData = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = memo))))
        composeRule.titleInput().performTextInput(EDIT_SUFFIX)
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        waitUntilMemoIsDisplayed(title = memo.detail.title)

        return memo
    }

    // 목록은 스와이프 결과를 저장소 갱신으로 확인하므로, 사라진 목록과 결과 Effect를 함께 넣는다.
    private fun emitMemoEffect(effect: MemoListEffect) {
        memoPagingDataFlow.value = tagMemoPagingData(itemList = emptyList())
        memoEffectFlow.tryEmit(effect)
        composeRule.waitForIdle()
    }

    private fun memoViewModel(): TagDetailMemoViewModel = requireNotNull(memoViewModelRef)

    @Test
    fun `TC-a0ef0c89-ac9b-4add-af7d-23012bb8e403 대상 태그를 조회하지 못해도 메모 목록은 노출 기준대로 표시된다`() {
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(TagDetailUiState.Loading)),
            memoPagingData = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = tagMemo(title = INDEPENDENT_MEMO_TITLE)))),
        )
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithText(INDEPENDENT_MEMO_TITLE).assertIsDisplayed()
    }

    @Test
    fun `TC-562529ec-dbb5-4d50-ab75-b62556022499 대상 태그를 조회하지 못해도 범위를 넓히면 하위 태그의 메모가 메모 탭에 표시된다`() {
        val childMemo = tagMemo(title = Arb.alphanumericString(prefix = "ChildTagMemo").next())
        val viewModel = screenTestViewModel(MutableStateFlow(TagDetailUiState.Loading))
        composeRule.setTagDetailScreen(viewModel = viewModel)

        // 메모 탭이 목록을 받은 뒤에 바뀐 페이지는 화면 스레드의 공용 디스패처를 거쳐야 도착하는데, Robolectric이 테스트 사이에
        // 그 디스패처에 걸린 예약만 지워 앞선 테스트가 남긴 예약이 있으면 영영 도착하지 않는다. 그래서 범위는 태그 디테일 탭에서
        // 넓히고, 넓힌 범위의 조회 결과를 준비한 뒤 메모 탭을 열어 목록이 처음 그릴 때부터 하위 태그의 메모를 받게 한다.
        composeRule.onNodeWithContentDescription(DEFAULT_SCOPE_BUTTON_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_CHILD_SCOPE_LABEL).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            memoPagingDataFlow.value = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = childMemo)))
        }
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        memoViewModel().scopeUiState.value.scope shouldBe TagScope.CHILD
        composeRule.onNodeWithText(childMemo.detail.title).assertIsDisplayed()
    }

    @Test
    fun `TC-8cb16d42-a8ad-499e-a09e-aa5ec9b5f62e 표시 범위를 바꿔도 태그와 연결을 저장하거나 서버에 요청하지 않는다`() {
        val viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE))))
        composeRule.setTagDetailScreen(viewModel = viewModel)
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        composeRule.onNodeWithContentDescription(DEFAULT_SCOPE_BUTTON_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_DESCENDANT_SCOPE_LABEL).performClick()
        composeRule.waitForIdle()

        memoViewModel().scopeUiState.value.scope shouldBe TagScope.DESCENDANT
        verify(exactly = 0) { viewModel.update(detail = any()) }
        verify(exactly = 0) { viewModel.finish() }
        verify(exactly = 0) { viewModel.restart() }
        verify(exactly = 0) { viewModel.delete() }
        memoSyncViewModelRef?.let { memoSyncViewModel -> verify(exactly = 0) { memoSyncViewModel.refresh() } }
        linkViewModelRef?.let { linkViewModel ->
            verify(exactly = 0) { linkViewModel.link(tagId = any()) }
            verify(exactly = 0) { linkViewModel.unlink(tagId = any()) }
        }
        syncViewModelRef?.let { syncViewModel -> verify(exactly = 0) { syncViewModel.refresh() } }
    }

    @Test
    fun `TC-5dfc5c6f-f799-4922-84a3-f6a5c0be82a8 메모 탭을 보는 중에 상세 대상이 다른 태그로 바뀌면 그 태그의 메모 탭으로 바뀐다`() {
        val firstMemo = tagMemo(title = Arb.alphanumericString(prefix = "FirstTagMemo").next())
        val secondMemo = tagMemo(title = Arb.alphanumericString(prefix = "SecondTagMemo").next())
        val secondTagId = Arb.kotlinUuid().next()
        val detailIdState = mutableStateOf(FIRST_TAG_ID)
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            detailIdState = detailIdState,
            viewModelFor = { id -> screenTestViewModel(MutableStateFlow(tagDetailUiState(id = id, detail = tagDetail(TAG_TITLE)))) },
            memoPagingData = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = firstMemo))),
        )
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithText(firstMemo.detail.title).assertIsDisplayed()

        composeRule.runOnIdle {
            memoPagingDataFlow.value = tagMemoPagingData(itemList = listOf(MemoListItem.Content(memo = secondMemo)))
            detailIdState.value = secondTagId
        }
        composeRule.waitForIdle()
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)

        memoViewModelTagIdList.last() shouldBe secondTagId
        composeRule.onNodeWithText(secondMemo.detail.title).assertIsDisplayed()
        composeRule.onNodeWithText(firstMemo.detail.title).assertDoesNotExist()
    }

    @Test
    fun `TC-fcb2afc5-6566-45ef-98d7-b18802e09d7e 범위를 넓힌 뒤 다른 태그를 선택하거나 그 뒤 처음 태그로 돌아오면 표시 범위가 이 태그만이다`() {
        val detailIdState = mutableStateOf(FIRST_TAG_ID)
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            detailIdState = detailIdState,
            viewModelFor = { id -> screenTestViewModel(MutableStateFlow(tagDetailUiState(id = id, detail = tagDetail(TAG_TITLE)))) },
        )
        composeRule.selectTagDetailTab(DEFAULT_MEMO_TAB_DESCRIPTION)
        composeRule.onNodeWithContentDescription(DEFAULT_SCOPE_BUTTON_DESCRIPTION).performClick()
        composeRule.onNodeWithText(DEFAULT_DESCENDANT_SCOPE_LABEL).performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle { detailIdState.value = Arb.kotlinUuid().next() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_SCOPE_BUTTON_DESCRIPTION).performClick()

        composeRule.onNodeWithText(DEFAULT_SELF_SCOPE_LABEL).assertIsSelected()
        composeRule.onNodeWithText(DEFAULT_DESCENDANT_SCOPE_LABEL).assertIsNotSelected()

        composeRule.onNodeWithText(DEFAULT_SELF_SCOPE_LABEL).performClick()
        composeRule.runOnIdle { detailIdState.value = FIRST_TAG_ID }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(DEFAULT_SCOPE_BUTTON_DESCRIPTION).performClick()

        composeRule.onNodeWithText(DEFAULT_SELF_SCOPE_LABEL).assertIsSelected()
        composeRule.onNodeWithText(DEFAULT_DESCENDANT_SCOPE_LABEL).assertIsNotSelected()
    }

    private fun setTagDetailScreenOnMemoTab(
        memoPagingData: PagingData<MemoListItem> = tagMemoPagingData(itemList = emptyList()),
        memoTabDescription: String = DEFAULT_MEMO_TAB_DESCRIPTION,
        navigateToMemoAdd: () -> Unit = {},
        navigateToMemoDetail: (Uuid) -> Unit = {},
        navigateToMemoFinishedList: () -> Unit = {},
    ) {
        setTagDetailScreen(
            memoPagingData = memoPagingData,
            navigateToMemoAdd = navigateToMemoAdd,
            navigateToMemoDetail = navigateToMemoDetail,
            navigateToMemoFinishedList = navigateToMemoFinishedList,
        )

        composeRule.selectTagDetailTab(memoTabDescription)
    }

    private fun setTagDetailScreen(
        memoPagingData: PagingData<MemoListItem> = tagMemoPagingData(itemList = emptyList()),
        navigateToMemoAdd: () -> Unit = {},
        navigateToMemoDetail: (Uuid) -> Unit = {},
        navigateToMemoFinishedList: () -> Unit = {},
    ) {
        composeRule.setTagDetailScreen(
            viewModel = screenTestViewModel(MutableStateFlow(tagDetailUiState(detail = tagDetail(TAG_TITLE)))),
            memoPagingData = memoPagingData,
            navigateToMemoAdd = navigateToMemoAdd,
            navigateToMemoDetail = navigateToMemoDetail,
            navigateToMemoFinishedList = navigateToMemoFinishedList,
        )
    }

    private fun assertMemoIsNotDisplayed(title: String) {
        composeRule
            .onNodeWithText(
                text = title,
                useUnmergedTree = true,
            ).assertIsNotDisplayed()
    }

    private fun waitUntilMemoIsDisplayed(title: String) {
        composeRule.waitUntil(timeoutMillis = PAGING_ITEMS_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun todayHeader(text: String): SemanticsMatcher = hasTestTag(MEMO_DATE_HEADER_TEST_TAG) and hasText(text)

    private companion object {
        const val PAGING_ITEMS_TIMEOUT_MILLIS = 5_000L
        const val TAB_CHANGE_SETTLE_MILLIS = 1_000L
        const val DEFAULT_FINISHED_MESSAGE = "Memo finished."
        const val KOREAN_FINISHED_MESSAGE = "메모가 완료되었습니다."
        const val DEFAULT_DELETED_MESSAGE = "Memo deleted."
        const val KOREAN_DELETED_MESSAGE = "메모가 삭제되었습니다."
        const val DEFAULT_UNDO_ACTION = "Undo"
        const val KOREAN_UNDO_ACTION = "실행 취소"
        const val DEFAULT_ADD_DESCRIPTION = "Add memo"
        const val DEFAULT_SCOPE_BUTTON_DESCRIPTION = "Display scope"
        const val DEFAULT_CHILD_SCOPE_LABEL = "Direct children"
        const val DEFAULT_SELF_SCOPE_LABEL = "This tag only"
        const val DEFAULT_DESCENDANT_SCOPE_LABEL = "All descendants"
        const val INDEPENDENT_MEMO_TITLE = "TagDetailIndependentMemo"
        const val DEFAULT_FINISHED_LIST_LABEL = "Finished memos"
        const val DEFAULT_TODAY_HEADER = "Today"
        const val SCREEN_MEMO_TITLE = "TagDetailScreenMemo"
        const val TODAY_MEMO_TITLE = "TodayMemo"
        const val NEW_TODAY_MEMO_TITLE = "NewTodayMemo"
        val NOON = LocalTime(hour = 12, minute = 0)
        const val FIRST_TIME_ZONE = "Pacific/Kiritimati"
        const val SECOND_TIME_ZONE = "Etc/GMT+12"
    }
}

private fun SemanticsNodeInteraction.performAddShortcut() {
    performKeyInput {
        keyDown(Key.MetaLeft)
        keyDown(Key.A)
        keyUp(Key.A)
        keyUp(Key.MetaLeft)
    }
}
