package io.github.taetae98coding.diary.feature.memo.ui.place

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import io.github.taetae98coding.diary.compose.core.dialog.DialogState
import io.github.taetae98coding.diary.compose.core.dialog.rememberDialogState
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.domain.place.usecase.GetSelectedPlaceUseCase
import io.github.taetae98coding.diary.domain.place.usecase.PagePlaceUseCase
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddPlaceViewModel
import io.github.taetae98coding.diary.feature.memo.ui.resetAndroidUiDispatcher
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoPlacePickerDialogBoundaryTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val requestedQueryList = mutableListOf<MutableList<String>>()

    private lateinit var dialogState: DialogState

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-338aec84-a9b2-42ce-9cb2-eadfa29397c0 메모리 정리 뒤 복원하면 목록이 다시 열리고 검색어가 다시 나타나 입력 정지 대기 시간 뒤 그 검색어로 좁힌 목록을 보여 준다`() {
        val placeList = listOf(testPlace(title = HOME_PLACE_TITLE), testPlace(title = OFFICE_PLACE_TITLE))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            // 메모리 정리 뒤에는 검색어를 반영하던 상태 객체도 새로 만들어지므로, 복원할 때마다 새 인스턴스를 쓴다.
            val viewModel = remember { viewModel(placeList = placeList, queryList = mutableListOf<String>().also(requestedQueryList::add)) }
            PlacePickerDialogHost(viewModel = viewModel)
        }
        openDialogAndSearch()

        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        requestedQueryList.size shouldBe 2
        dialogState.isVisible shouldBe true
        composeRule.placeDialogNodeWithText(HOME_PLACE_QUERY).assertExists()
        awaitDialogTextCount(text = HOME_PLACE_TITLE, count = 1)
        awaitDialogTextCount(text = OFFICE_PLACE_TITLE, count = 0)
        requestedQueryList.last().last() shouldBe HOME_PLACE_QUERY
    }

    @Test
    fun `TC-417cd744-a218-4682-9c05-0a123e2b5e8c 목록 보기가 열린 채 다른 앱에 다녀와도 목록과 검색어가 유지된다`() {
        val placeList = listOf(testPlace(title = HOME_PLACE_TITLE), testPlace(title = OFFICE_PLACE_TITLE))
        val viewModel = viewModel(placeList = placeList, queryList = mutableListOf<String>().also(requestedQueryList::add))
        composeRule.setContent { PlacePickerDialogHost(viewModel = viewModel) }
        openDialogAndSearch()

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        dialogState.isVisible shouldBe true
        composeRule.placeDialogNodeWithText(HOME_PLACE_QUERY).assertExists()
        awaitDialogTextCount(text = HOME_PLACE_TITLE, count = 1)
        awaitDialogTextCount(text = OFFICE_PLACE_TITLE, count = 0)
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태도, 화면 상태를 들고 있던 객체도 없으므로 새 키와 새 인스턴스로 화면을 다시 구성한다.
    @Test
    fun `TC-b1fc630f-e1ad-46c0-9e80-bf86e0c92ecf 목록이 열린 채 앱을 종료하고 새로 진입하면 목록이 닫힌 상태로 시작한다`() {
        val placeList = listOf(testPlace(title = HOME_PLACE_TITLE), testPlace(title = OFFICE_PLACE_TITLE))
        var launchCount by mutableIntStateOf(0)
        composeRule.setContent {
            key(launchCount) {
                val viewModel = remember { viewModel(placeList = placeList, queryList = mutableListOf<String>().also(requestedQueryList::add)) }
                PlacePickerDialogHost(viewModel = viewModel)
            }
        }
        openDialogAndSearch()

        composeRule.runOnIdle { launchCount += 1 }
        composeRule.waitForIdle()

        dialogState.isVisible shouldBe false
        composeRule.onNode(isDialog()).assertDoesNotExist()

        composeRule.runOnIdle { dialogState.show() }
        awaitDialogTextCount(text = OFFICE_PLACE_TITLE, count = 1)
        composeRule.placeDialogSearchField().assert(hasText(""))
    }

    @Composable
    private fun PlacePickerDialogHost(viewModel: MemoAddPlaceViewModel) {
        dialogState = rememberDialogState()
        DiaryTheme {
            MemoPlacePickerDialogHost(
                dialogState = dialogState,
                onEvent = { event -> if (event is MemoPlacePickerEvent.ChangeQuery) viewModel.updateQuery(query = event.query) },
                placePagingItems = viewModel.placePagingData.collectAsLazyPagingItems(),
            )
        }
    }

    private fun openDialogAndSearch() {
        composeRule.runOnIdle { dialogState.show() }
        awaitDialogTextCount(text = OFFICE_PLACE_TITLE, count = 1)
        composeRule.placeDialogSearchField().performTextInput(HOME_PLACE_QUERY)
        awaitDialogTextCount(text = OFFICE_PLACE_TITLE, count = 0)
    }

    private fun awaitDialogTextCount(
        text: String,
        count: Int,
    ) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            composeRule.onAllNodes(hasText(text) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().size == count
        }
    }

    // 검색어에 맞는 장소를 고르는 조회 자체는 저장소 테스트가 검증하므로, 검색어를 받으면 그 조건의 결과를 돌려준다.
    private fun viewModel(
        placeList: List<Place>,
        queryList: MutableList<String>,
    ): MemoAddPlaceViewModel {
        val pagePlaceUseCase = mockk<PagePlaceUseCase>()
        every { pagePlaceUseCase(parameter = any()) } answers {
            val query = firstArg<PagePlaceUseCase.Parameter>().query
            queryList.add(query)
            flowOf(Result.success(PagingData.from(placeList.filter { place -> place.detail.title.contains(query, ignoreCase = true) })))
        }
        val getSelectedPlaceUseCase = mockk<GetSelectedPlaceUseCase>()
        every { getSelectedPlaceUseCase(parameter = any()) } returns flowOf(Result.success(emptyList()))

        return MemoAddPlaceViewModel(
            savedStateHandle = SavedStateHandle(),
            initialPlaceId = null,
            pagePlaceUseCase = pagePlaceUseCase,
            getSelectedPlaceUseCase = getSelectedPlaceUseCase,
        )
    }

    private companion object {
        private const val TIMEOUT_MILLIS = 5_000L
    }
}
