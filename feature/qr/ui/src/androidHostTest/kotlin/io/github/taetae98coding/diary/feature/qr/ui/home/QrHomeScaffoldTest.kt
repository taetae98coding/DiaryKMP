package io.github.taetae98coding.diary.feature.qr.ui.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.empty.DIARY_EMPTY_BOX_TEST_TAG
import io.github.taetae98coding.diary.compose.core.pulltorefresh.PULL_TO_REFRESH_TEST_TAG
import io.github.taetae98coding.diary.compose.qr.QR_CARD_TEST_TAG
import io.github.taetae98coding.diary.compose.qr.QrListEvent
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.qr.Qr
import io.github.taetae98coding.diary.core.testing.qr.qr
import io.github.taetae98coding.diary.core.testing.qr.qrDetail
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshUiState
import io.github.taetae98coding.diary.feature.qr.ui.add.actionNameList
import io.github.taetae98coding.diary.feature.qr.ui.add.visibleTextList
import io.github.taetae98coding.diary.feature.qr.ui.refreshableList
import io.github.taetae98coding.diary.feature.qr.ui.resetAndroidUiDispatcher
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class QrHomeScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-c828fbff-661d-4b4e-9ea5-39aa2dd783e8 한국어 환경에서 상단 바에 제목을 표시한다`() {
        setQrHomeScaffold()

        composeRule.onNodeWithText(KOREAN_TITLE).assertExists()
    }

    @Test
    fun `TC-c828fbff-661d-4b4e-9ea5-39aa2dd783e8 기본 환경에서 상단 바에 제목을 표시한다`() {
        setQrHomeScaffold()

        composeRule.onNodeWithText(DEFAULT_TITLE).assertExists()
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-e401f656-42ca-4328-9abc-f234dff754f9 한국어 환경에서 QR 추가는 접근성 이름으로 제공된다`() {
        setQrHomeScaffold()

        composeRule.onNode(hasClickAction() and hasContentDescription(KOREAN_ADD_DESCRIPTION)).assertExists()
    }

    @Test
    fun `TC-e401f656-42ca-4328-9abc-f234dff754f9 기본 환경에서 QR 추가는 접근성 이름으로 제공된다`() {
        setQrHomeScaffold()

        composeRule.onNode(hasClickAction() and hasContentDescription(DEFAULT_ADD_DESCRIPTION)).assertExists()
    }

    @Test
    fun `TC-a23d9fc3-5fbd-410d-bbb8-ca350cd6d564 계정에 저장된 QR을 목록으로 표시하고 각 항목에 제목과 QR 값을 담은 그림을 보여 준다`() {
        val qrList = listOf(testQr(), testQr())
        setQrHomeScaffold(pagingData = qrPagingDataOf(qrList))

        qrList.forEach { qr -> composeRule.onNode(hasTestTag(QR_CARD_TEST_TAG) and hasText(qr.detail.title)).assertExists() }
        composeRule.qrCodeValueList() shouldContainExactlyInAnyOrder qrList.map { qr -> qr.detail.value }
    }

    @Test
    fun `TC-b8ba2551-ec28-4ed4-805a-f8324bd0b88e QR 하나에 담을 수 없는 값이 기록된 QR의 카드는 그림 자리를 비운다`() {
        val tooLong = Arb.qr(isDeleted = false, detail = Arb.qrDetail(value = "1".repeat(TOO_LONG_NUMERIC_LENGTH)).next()).next()
        val fitting = testQr()
        setQrHomeScaffold(pagingData = qrPagingDataOf(listOf(tooLong, fitting)))

        listOf(tooLong, fitting).forEach { qr -> composeRule.onNode(hasTestTag(QR_CARD_TEST_TAG) and hasText(qr.detail.title)).assertExists() }
        composeRule.qrCodeValueList() shouldContainExactlyInAnyOrder listOf("", fitting.detail.value)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-9b818627-858a-47a6-984d-afb1285013f5 제목, 뒤로가기, QR 목록과 QR 추가 외의 정보와 동작을 두지 않는다`() {
        val qr = testQr()
        setQrHomeScaffold(pagingData = qrPagingDataOf(listOf(qr)))

        composeRule.visibleTextList() shouldContainExactlyInAnyOrder listOf(KOREAN_TITLE, qr.detail.title)
        composeRule.qrCodeValueList() shouldBe listOf(qr.detail.value)
        composeRule.actionNameList() shouldContainExactlyInAnyOrder listOf(KOREAN_NAVIGATE_UP_DESCRIPTION, KOREAN_ADD_DESCRIPTION, qr.detail.title)
    }

    @Test
    fun `TC-64ee7ec8-6cfa-441f-87b7-641b9230840d QR의 설명과 QR 값의 글자는 목록에 표시하지 않는다`() {
        val qr =
            Arb
                .qr(
                    isDeleted = false,
                    detail = Arb.qrDetail(description = "description-${Arb.string().next()}").next(),
                ).next()
        setQrHomeScaffold(pagingData = qrPagingDataOf(listOf(qr)))

        composeRule.onNode(hasTestTag(QR_CARD_TEST_TAG) and hasText(qr.detail.title)).assertExists()
        composeRule.onNodeWithText(qr.detail.description, substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText(qr.detail.value, substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `TC-faf59225-fd29-4e65-a963-5f79e88347ee 목록의 QR을 선택하면 그 QR의 상세로 이동하는 이벤트를 한 번 내보낸다`() {
        val eventList = mutableListOf<QrListEvent>()
        val qrList = listOf(testQr(), testQr())
        setQrHomeScaffold(pagingData = qrPagingDataOf(qrList), onQrListEvent = eventList::add)

        composeRule.onNode(hasTestTag(QR_CARD_TEST_TAG) and hasText(qrList.last().detail.title)).performClick()
        composeRule.waitForIdle()

        eventList shouldBe listOf(QrListEvent.ClickQr(id = qrList.last().id))
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-8aa2afc1-edb5-43e9-b7b9-0c3fad26da80 표시할 QR이 없으면 빈 상태 안내를 표시한다`() {
        setQrHomeScaffold(pagingData = qrPagingDataOf(emptyList()))

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertExists()
        composeRule.onNodeWithText(KOREAN_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithText(KOREAN_EMPTY_DESCRIPTION).assertExists()
    }

    @Test
    fun `TC-8aa2afc1-edb5-43e9-b7b9-0c3fad26da80 기본 환경에서 빈 상태 안내를 표시한다`() {
        setQrHomeScaffold(pagingData = qrPagingDataOf(emptyList()))

        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_DESCRIPTION).assertExists()
    }

    @Test
    fun `TC-59668a76-d3d8-4eb9-ad5b-f7d21ddef078 목록을 준비하는 동안에는 빈 상태 안내를 표시하지 않는다`() {
        setQrHomeScaffold(pagingData = loadingQrPagingData())

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-fa6d75ba-d545-459c-952b-b7bf25240e8f 표시할 QR이 있으면 빈 상태 안내를 표시하지 않는다`() {
        val qr = testQr()
        setQrHomeScaffold(pagingData = qrPagingDataOf(listOf(qr)))

        composeRule.onNode(hasTestTag(QR_CARD_TEST_TAG) and hasText(qr.detail.title)).assertExists()
        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertDoesNotExist()
    }

    @Test
    fun `TC-b5682b6b-e9c6-40ff-a76f-f5a27ceb86c5 목록을 조회하지 못하면 빈 상태 안내를 표시하고 오류를 알리지 않는다`() {
        val snackbarHostState = SnackbarHostState()
        setQrHomeScaffold(pagingData = failedQrPagingData(), snackbarHostState = snackbarHostState)

        composeRule.onNodeWithTag(DIARY_EMPTY_BOX_TEST_TAG).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithTag(QR_CARD_TEST_TAG).assertDoesNotExist()
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
        composeRule.runOnIdle { snackbarHostState.currentSnackbarData shouldBe null }
    }

    @Test
    fun `TC-baec8bc1-1a9a-49bf-b47d-e1f4212413f4 QR이 표시된 목록을 당기면 새로고침을 요청한다`() {
        assertRefreshRequested(pagingData = qrPagingDataOf(listOf(testQr())))
    }

    @Test
    fun `TC-baec8bc1-1a9a-49bf-b47d-e1f4212413f4 빈 상태 안내가 표시된 목록을 당기면 새로고침을 요청한다`() {
        assertRefreshRequested(pagingData = qrPagingDataOf(emptyList()))
    }

    @Test
    fun `TC-83b267ce-2bdf-4f78-a9dd-787149b0a5da 새로고침이 실행되는 동안 진행이 표시되고 끝나면 사라진다`() {
        val isRefreshing = mutableStateOf(true)
        setQrHomeScaffold(
            pagingData = qrPagingDataOf(listOf(testQr())),
            uiStateProvider = { SyncRefreshUiState(isRefreshing = isRefreshing.value) },
        )
        composeRule.onNodeWithContentDescription(DEFAULT_REFRESHING_DESCRIPTION).assertExists()

        composeRule.runOnIdle { isRefreshing.value = false }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_REFRESHING_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `빈 상태에서도 QR 추가를 실행할 수 있다`() {
        val eventList = mutableListOf<QrHomeScaffoldEvent>()
        setQrHomeScaffold(pagingData = qrPagingDataOf(emptyList()), onEvent = eventList::add)

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        eventList shouldBe listOf(QrHomeScaffoldEvent.ClickAdd)
    }

    @Test
    fun `뒤로가기를 누르면 뒤로가기 이벤트를 한 번 내보낸다`() {
        val eventList = mutableListOf<QrHomeScaffoldEvent>()
        setQrHomeScaffold(onEvent = eventList::add)

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        eventList shouldBe listOf(QrHomeScaffoldEvent.ClickNavigateUp)
    }

    @Test
    fun `끝까지 스크롤하면 마지막 QR 카드가 추가 버튼 위에 놓인다`() {
        val qrList = List(SCROLL_QR_COUNT) { testQr() }
        setQrHomeScaffold(pagingData = qrPagingDataOf(qrList))

        composeRule.refreshableList().performScrollToIndex(qrList.lastIndex)
        composeRule.waitForIdle()

        val lastCardBottom =
            composeRule
                .onAllNodesWithTag(QR_CARD_TEST_TAG)
                .fetchSemanticsNodes()
                .maxOf { node -> node.boundsInRoot.bottom }
        val addButtonTop =
            composeRule
                .onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION)
                .fetchSemanticsNode()
                .boundsInRoot
                .top
        (lastCardBottom <= addButtonTop) shouldBe true
    }

    private fun assertRefreshRequested(pagingData: PagingData<Qr>) {
        val eventList = mutableListOf<QrHomeScaffoldEvent>()
        setQrHomeScaffold(pagingData = pagingData, onEvent = eventList::add)

        composeRule.onNodeWithTag(PULL_TO_REFRESH_TEST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        eventList shouldBe listOf(QrHomeScaffoldEvent.Refresh)
    }

    @Test
    fun `TC-5916f0a2-4ca2-4b13-92ba-2a65a3dde5b6 Cmd A 단축키를 입력하면 QR 추가 이벤트를 한 번 내보낸다`() {
        val eventList = mutableListOf<QrHomeScaffoldEvent>()
        setQrHomeScaffold(onEvent = eventList::add)

        performAddShortcut()

        eventList shouldBe listOf(QrHomeScaffoldEvent.ClickAdd)
    }

    @Test
    fun `TC-9605be3c-0841-42d9-abbd-9f694c10d02a 상세 영역에 QR 추가가 놓이면 추가 버튼을 표시하지 않고 Cmd A 단축키로도 추가하지 않는다`() {
        val eventList = mutableListOf<QrHomeScaffoldEvent>()
        setQrHomeScaffold(
            onEvent = eventList::add,
            componentVisible = QrHomeScaffoldComponentVisible(isAddButtonVisible = false),
        )

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).assertDoesNotExist()
        performAddShortcut()

        eventList shouldBe emptyList()
    }

    @Test
    fun `TC-7af608de-8aa2-4b0e-815c-d734a5d9ff3c 상세 영역에 QR 추가가 놓여 있지 않으면 추가 버튼을 표시한다`() {
        setQrHomeScaffold(componentVisible = QrHomeScaffoldComponentVisible(isAddButtonVisible = true))

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_DESCRIPTION).assertExists()
    }

    @Test
    fun `TC-75ce6921-30f2-4bf4-8343-b6e86cb0a42a 상세 영역에 QR 추가가 놓여도 뒤로가기 버튼은 표시된다`() {
        val eventList = mutableListOf<QrHomeScaffoldEvent>()
        setQrHomeScaffold(
            onEvent = eventList::add,
            componentVisible = QrHomeScaffoldComponentVisible(isAddButtonVisible = false),
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        eventList shouldBe listOf(QrHomeScaffoldEvent.ClickNavigateUp)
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

    private fun setQrHomeScaffold(
        pagingData: PagingData<Qr> = qrPagingDataOf(emptyList()),
        onEvent: (QrHomeScaffoldEvent) -> Unit = {},
        onQrListEvent: (QrListEvent) -> Unit = {},
        snackbarHostState: SnackbarHostState = SnackbarHostState(),
        uiStateProvider: () -> SyncRefreshUiState = { SyncRefreshUiState() },
        componentVisible: QrHomeScaffoldComponentVisible = QrHomeScaffoldComponentVisible(),
    ) {
        val qrPagingDataFlow = MutableStateFlow(pagingData)

        composeRule.setContent {
            DiaryTheme {
                QrHomeScaffold(
                    onEvent = onEvent,
                    onQrListEvent = onQrListEvent,
                    snackbarHostState = snackbarHostState,
                    qrPagingItems = qrPagingDataFlow.collectAsLazyPagingItems(),
                    uiStateProvider = uiStateProvider,
                    componentVisibleProvider = { componentVisible },
                )
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val KOREAN_TITLE = "QR"
        const val TOO_LONG_NUMERIC_LENGTH = 7090
        const val DEFAULT_TITLE = "QR"
        const val KOREAN_ADD_DESCRIPTION = "QR 추가"
        const val KOREAN_NAVIGATE_UP_DESCRIPTION = "뒤로가기"
        const val DEFAULT_ADD_DESCRIPTION = "Add QR code"
        const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        const val KOREAN_EMPTY_TITLE = "아직 QR이 없습니다"
        const val KOREAN_EMPTY_DESCRIPTION = "추가 버튼으로 새 QR을 만들 수 있습니다"
        const val DEFAULT_EMPTY_TITLE = "No QR codes yet"
        const val DEFAULT_EMPTY_DESCRIPTION = "Use the add button to create a QR code."
        const val DEFAULT_REFRESHING_DESCRIPTION = "Refreshing"
        const val SCROLL_QR_COUNT = 20
    }
}
