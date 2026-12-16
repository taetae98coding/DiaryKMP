@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.memo.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.ui.NavDisplay
import androidx.paging.PagingData
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.contact.ContactListItem
import io.github.taetae98coding.diary.core.model.memo.Memo
import io.github.taetae98coding.diary.core.model.memo.MemoExistenceFilter
import io.github.taetae98coding.diary.core.model.place.Place
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.model.web.Web
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.core.testing.memo.memo
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.memo.usecase.AddMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoExistenceFilterUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoFilterTagIdUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.GetMemoFilterUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.PageMemoUseCase
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.memo.api.MemoAddNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoDetailNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoFinishedListNavKey
import io.github.taetae98coding.diary.feature.memo.api.MemoHomeNavKey
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddContactViewModel
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddPlaceViewModel
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddTagViewModel
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddViewModel
import io.github.taetae98coding.diary.feature.memo.ui.add.MemoAddWebViewModel
import io.github.taetae98coding.diary.feature.memo.ui.add.colorHexText
import io.github.taetae98coding.diary.feature.memo.ui.add.screenTestRealViewModel
import io.github.taetae98coding.diary.feature.memo.ui.contact.testContact
import io.github.taetae98coding.diary.feature.memo.ui.detail.screenTestContentSharerFactory
import io.github.taetae98coding.diary.feature.memo.ui.gemini.MemoGeminiUiState
import io.github.taetae98coding.diary.feature.memo.ui.gemini.MemoGeminiViewModel
import io.github.taetae98coding.diary.feature.memo.ui.home.MemoHomeScaffoldComponentVisible
import io.github.taetae98coding.diary.feature.memo.ui.home.MemoHomeScreen
import io.github.taetae98coding.diary.feature.memo.ui.home.MemoHomeViewModel
import io.github.taetae98coding.diary.feature.memo.ui.home.screenTestSyncViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceMapUiState
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlaceMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlacePickerMapUiState
import io.github.taetae98coding.diary.feature.memo.ui.place.MemoPlacePickerMapViewModel
import io.github.taetae98coding.diary.feature.memo.ui.place.testPlace
import io.github.taetae98coding.diary.feature.memo.ui.web.testWeb
import io.github.taetae98coding.diary.feature.search.api.SearchHomeNavKey
import io.github.taetae98coding.diary.feature.search.api.SearchHomeType
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.github.taetae98coding.diary.library.fixture.nonBlankString
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

// 선택한 메모가 없을 때의 메모 추가는 목록과 상세를 함께 표시할 때만 상세 영역에 놓이므로, 두 영역을 함께 표시하는 너비의 NavDisplay 위에서 검증한다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h1600dp")
class MemoListDetailPlaceholderTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var currentInput: PlaceholderInput? = null
    private val tagViewModelList = mutableListOf<MemoAddTagViewModel>()
    private val webViewModelList = mutableListOf<MemoAddWebViewModel>()
    private val contactViewModelList = mutableListOf<MemoAddContactViewModel>()
    private val placeViewModelList = mutableListOf<MemoAddPlaceViewModel>()
    private val backStack = NavBackStack<ScreenNavKey>(MemoHomeNavKey)
    private val addMemoUseCase = mockk<AddMemoUseCase>()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-56993684-4876-4f8b-b41c-eca45eb2fa33 다른 주요 목적지에 다녀오면 상세 영역의 메모 추가는 입력과 선택이 모두 비어 있는 상태로 시작한다`() {
        val input = placeholderInput()
        setMemoNavDisplay(input = input)
        composeRule.fillPlaceholder(input = input)
        val colorBeforeLeaving = composeRule.colorHexText()

        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(OtherTopLevelNavKey)
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(MemoHomeNavKey)
        }
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(""))
        composeRule.onAllNodes(hasSetTextAction())[1].assert(hasText(""))
        composeRule.onNode(hasRole(Role.Switch)).performScrollTo().assertIsOff()
        input.selectedTitleList.forEach { title -> composeRule.onAllNodesWithText(title).assertCountEquals(0) }
        tagViewModelList shouldHaveSize 2
        tagViewModelList
            .last()
            .uiState.value.primaryTagId
            .shouldBeNull()
        composeRule.colorHexText() shouldNotBe colorBeforeLeaving
    }

    // 추가한 메모가 목록에 나타나는지 보려고, 저장소 경계만 대역으로 두어 추가한 메모를 목록 조회 결과로 돌려준다.
    @Test
    fun `TC-f57d3778-50dc-4e50-8325-dae75ae3fb04 상세 영역의 메모 추가에서 추가에 성공하면 상세 영역은 메모 추가로 남고 추가한 메모가 목록에 나타난다`() {
        val input = placeholderInput()
        val storedMemoList = MutableStateFlow(emptyList<Memo>())
        coEvery { addMemoUseCase(any<AddMemoUseCase.Parameter>()) } answers {
            val parameter = firstArg<AddMemoUseCase.Parameter>()
            storedMemoList.update { memoList -> memoList + Arb.memo(title = parameter.detail.title).next() }
            Result.success(Arb.kotlinUuid().next())
        }
        val memoHomeViewModel = memoHomeViewModel(storedMemoList = storedMemoList)
        setMemoNavDisplay(input = input) {
            MemoHomeScreen(
                navigateToAdd = {},
                navigateToDetail = {},
                navigateToFilter = {},
                navigateToFinishedList = {},
                navigateToSearch = {},
                componentVisibleProvider = { MemoHomeScaffoldComponentVisible(isAddButtonVisible = false) },
                listState = rememberLazyListState(),
                memoViewModel = memoHomeViewModel,
                syncViewModel = remember { screenTestSyncViewModel() },
            )
        }
        composeRule.onNodeWithText(ADDED_MEMO_TITLE).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(ADDED_MEMO_TITLE)

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitUntil(timeoutMillis = LIST_ITEM_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(ADDED_MEMO_TITLE).fetchSemanticsNodes().isNotEmpty()
        }

        backStack.toList() shouldBe listOf(MemoHomeNavKey)
        composeRule.onNodeWithText(ADDED_MEMO_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(""))
    }

    @Test
    fun `TC-046042d2-660e-48bf-85ee-b849286daaa4 배치를 떠나기 전에는 상세 영역에서 메모 상세를 보고 돌아와도 메모 추가의 입력과 선택이 남는다`() {
        assertPlaceholderRetained(route = MemoDetailNavKey(id = Arb.kotlinUuid().next()))
    }

    @Test
    fun `TC-046042d2-660e-48bf-85ee-b849286daaa4 배치를 떠나기 전에는 메모 추가에서 연 연결 항목 화면에 다녀와도 메모 추가의 입력과 선택이 남는다`() {
        assertPlaceholderRetained(route = TagAddNavKey(requestKey = Arb.kotlinUuid().next()))
    }

    @Test
    fun `TC-4b6fb492-81b6-4c57-8992-1c7a884b53c6 완료된 메모 목록에 다녀와도 선택 전 메모 추가의 입력과 선택이 남는다`() {
        assertPlaceholderRetained(route = MemoFinishedListNavKey)
    }

    @Test
    fun `TC-4e6f850c-a948-4ea4-88d7-24d1166ad321 검색에 다녀와도 선택 전 메모 추가의 입력과 선택이 남는다`() {
        assertPlaceholderRetained(route = SearchHomeNavKey(initialType = SearchHomeType.MEMO))
    }

    @Test
    fun `TC-0d71de8a-1173-47d2-9774-b5c92e60375d 메모 상세 위에 목록에서 연 메모 추가에서 뒤로가면 목록을 유지하고 보던 메모 상세로 되돌아간다`() {
        val input = placeholderInput()
        val detail = MemoDetailNavKey(id = Arb.kotlinUuid().next())
        setMemoNavDisplay(input = input)
        composeRule.runOnIdle {
            backStack.add(detail)
            backStack.add(MemoAddNavKey())
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(MEMO_ADD_CONTENT).assertExists()

        pressBack()

        backStack.toList() shouldBe listOf(MemoHomeNavKey, detail)
        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(MEMO_ADD_CONTENT).assertDoesNotExist()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
    }

    @Test
    fun `TC-0d71de8a-1173-47d2-9774-b5c92e60375d 선택한 메모 없이 목록에서 연 메모 상세에서 뒤로가면 목록을 유지하고 선택 전 메모 추가로 되돌아간다`() {
        val input = placeholderInput()
        setMemoNavDisplay(input = input)
        composeRule.fillPlaceholder(input = input)
        composeRule.runOnIdle { backStack.add(MemoDetailNavKey(id = Arb.kotlinUuid().next())) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()

        pressBack()

        backStack.toList() shouldBe listOf(MemoHomeNavKey)
        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(input.title))
    }

    // 앱은 주요 목적지 전환 이력을 기본 목적지와 현재 목적지로 남기므로, 메모 앞에 다른 주요 목적지를 둔 전환 이력에서 뒤로간다.
    @Test
    fun `TC-6f40c6c7-64ea-4627-9c5d-6575ca6eeb57 상세 영역에 메모 추가만 놓여 있으면 뒤로가기는 메모 목록에서 뒤로간 것처럼 이전 주요 목적지로 돌아간다`() {
        backStack.add(0, OtherTopLevelNavKey)
        setMemoNavDisplay(input = placeholderInput())
        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsDisplayed()

        pressBack()

        backStack.toList() shouldBe listOf(OtherTopLevelNavKey)
        composeRule.onNodeWithText(OTHER_TOP_LEVEL_CONTENT).assertIsDisplayed()
        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertDoesNotExist()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test
    fun `TC-7a5c0161-e132-4805-abe4-4afbcac2a5e8 함께 표시하는 환경에서는 목록과 상세 영역이 모두 표시된다`() {
        setMemoNavDisplay(input = placeholderInput())

        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsDisplayed()
    }

    @Test
    fun `TC-3ffa2149-52c5-481a-80d3-63e622a167c7 선택한 메모가 없으면 상세 영역에 메모 추가 화면이 표시된다`() {
        val input = placeholderInput()
        setMemoNavDisplay(input = input)

        backStack.toList() shouldBe listOf(MemoHomeNavKey)
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(""))
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(input.title)
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(input.title))
        composeRule.onNodeWithText(ROUTE_CONTENT).assertDoesNotExist()
    }

    @Test
    fun `TC-6156db00-1c47-4908-af8c-c81dab335a25 선택한 메모가 없을 때 놓이는 메모 추가는 진입할 때 입력 초점을 두지 않는다`() {
        setMemoNavDisplay(input = placeholderInput())

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction() and isFocused()).assertCountEquals(0)
    }

    @Test
    fun `TC-d807d01d-3248-406f-b65e-46b04283b444 메모 상세가 놓인 동안 목록의 추가로 연 메모 추가는 진입할 때 제목 입력에 초점을 둔다`() {
        currentInput = placeholderInput()
        composeRule.setContent {
            MemoPlaceholderTestHost {
                val holder = rememberListDetailPlaceholderStateHolder()

                CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
                    NavDisplay(
                        backStack = backStack,
                        sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                        entryDecorators =
                            listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberViewModelStoreNavEntryDecorator(),
                                rememberListDetailPlaceholderNavEntryDecorator(holder),
                            ),
                        entryProvider =
                            entryProvider {
                                memoEntry(backStack = backStack, homeReselectEvent = emptyFlow(), contentSharerFactory = screenTestContentSharerFactory())
                            },
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // 메모 상세 화면은 이 판정과 관계없으므로 그리지 않고, 메모 상세가 놓인 뒤 목록의 추가를 실행한 백스택으로 한 번에 바꾼다.
        composeRule.runOnIdle {
            backStack.add(MemoDetailNavKey(id = Arb.kotlinUuid().next()))
            backStack.navigateToMemoAddFromHome()
        }
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertIsFocused()
        composeRule.onAllNodes(hasSetTextAction() and isFocused()).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `TC-a82d797b-2b4d-43f6-abda-2d15067f70b9 한 영역만 표시하는 환경에서는 현재 영역만 표시된다`() {
        setMemoNavDisplay(input = placeholderInput())

        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertIsDisplayed()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)

        composeRule.runOnIdle { backStack.add(MemoDetailNavKey(id = Arb.kotlinUuid().next())) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(ROUTE_CONTENT).assertIsDisplayed()
        composeRule.onNodeWithText(MEMO_HOME_CONTENT).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `TC-29bacaef-39bb-4f55-b5c1-1e77f7c44a07 한 영역만 표시되면 목록에서 메모 추가를 실행할 수 있다`() {
        currentInput = placeholderInput()
        composeRule.setContent {
            MemoPlaceholderTestHost {
                NavDisplay(
                    backStack = backStack,
                    sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
                    entryProvider =
                        entryProvider {
                            memoEntry(backStack = backStack, homeReselectEvent = emptyFlow(), contentSharerFactory = screenTestContentSharerFactory())
                        },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).assert(hasClickAction()).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(MemoHomeNavKey, MemoAddNavKey())
    }

    private fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun assertPlaceholderRetained(route: ScreenNavKey) {
        val input = placeholderInput()
        setMemoNavDisplay(input = input)
        composeRule.fillPlaceholder(input = input)

        composeRule.runOnIdle { backStack.add(route) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        composeRule.runOnIdle { backStack.removeLastOrNull() }
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(input.title))
        composeRule.onAllNodes(hasSetTextAction())[1].assert(hasText(input.description))
        composeRule.onNode(hasRole(Role.Switch)).performScrollTo().assertIsOn()
        input.selectedTitleList.forEach { title -> composeRule.onAllNodesWithText(title).onFirst().assertExists() }
        tagViewModelList shouldHaveSize 1
        tagViewModelList
            .last()
            .uiState.value.primaryTagId shouldBe input.tag.id
    }

    private fun setMemoNavDisplay(
        input: PlaceholderInput,
        listContent: @Composable () -> Unit = { Text(text = MEMO_HOME_CONTENT) },
    ) {
        currentInput = input
        composeRule.setContent {
            MemoPlaceholderTestHost {
                val holder = rememberListDetailPlaceholderStateHolder()

                CompositionLocalProvider(LocalListDetailPlaceholderStateHolder provides holder) {
                    NavDisplay(
                        backStack = backStack,
                        sceneStrategies = listOf(rememberDiaryListDetailSceneStrategy()),
                        entryDecorators =
                            listOf(
                                rememberSaveableStateHolderNavEntryDecorator(),
                                rememberListDetailPlaceholderNavEntryDecorator(holder),
                            ),
                        entryProvider =
                            entryProvider {
                                entry<MemoHomeNavKey>(
                                    clazzContentKey = { MEMO_HOME_CONTENT_KEY },
                                    metadata = memoHomeListPaneMetadata(backStack = backStack),
                                ) { listContent() }
                                entry<MemoDetailNavKey>(
                                    metadata = ListDetailSceneStrategy.detailPane(sceneKey = MemoHomeNavKey),
                                ) { Text(text = ROUTE_CONTENT) }
                                entry<MemoAddNavKey>(
                                    metadata = ListDetailSceneStrategy.detailPane(sceneKey = MemoHomeNavKey),
                                ) { Text(text = MEMO_ADD_CONTENT) }
                                entry<TagAddNavKey> { Text(text = ROUTE_CONTENT) }
                                entry<SearchHomeNavKey> { Text(text = ROUTE_CONTENT) }
                                entry<MemoFinishedListNavKey>(metadata = memoFinishedListPaneMetadata()) { Text(text = ROUTE_CONTENT) }
                                entry<OtherTopLevelNavKey> { Text(text = OTHER_TOP_LEVEL_CONTENT) }
                            },
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun MemoPlaceholderTestHost(content: @Composable () -> Unit) {
        val viewModelStoreOwner =
            remember {
                object : ViewModelStoreOwner {
                    override val viewModelStore: ViewModelStore = ViewModelStore()
                }
            }
        val resultEventBus = remember { ResultEventBus() }

        CompositionLocalProvider(
            LocalViewModelStoreOwner provides viewModelStoreOwner,
            LocalResultEventBus provides resultEventBus,
            LocalMetroViewModelFactory provides remember { placeholderViewModelFactory() },
        ) {
            DiaryTheme(content = content)
        }
    }

    private fun placeholderViewModelFactory(): MetroViewModelFactory =
        TestViewModelFactory(
            viewModelProviders =
                mapOf(
                    MemoAddViewModel::class to { screenTestRealViewModel(addMemoUseCase = addMemoUseCase).viewModel },
                    MemoPlaceMapViewModel::class to { relaxedPlaceMapViewModel() },
                    MemoPlacePickerMapViewModel::class to { relaxedPlacePickerMapViewModel() },
                    MemoHomeViewModel::class to { memoHomeViewModel(storedMemoList = MutableStateFlow(emptyList())) },
                    SyncRefreshViewModel::class to { screenTestSyncViewModel() },
                ),
            assistedFactoryProviders =
                mapOf(
                    MemoGeminiViewModel::class to {
                        MemoGeminiViewModel.Factory { relaxedGeminiViewModel() }
                    },
                ),
            manualAssistedFactoryProviders =
                mapOf(
                    MemoAddTagViewModel.Factory::class to { MemoAddTagViewModel.Factory { _, _ -> realViewModels().tagViewModel.also { tagViewModelList += it } } },
                    MemoAddWebViewModel.Factory::class to { MemoAddWebViewModel.Factory { _, _ -> realViewModels().webViewModel.also { webViewModelList += it } } },
                    MemoAddContactViewModel.Factory::class to { MemoAddContactViewModel.Factory { _, _ -> realViewModels().contactViewModel.also { contactViewModelList += it } } },
                    MemoAddPlaceViewModel.Factory::class to { MemoAddPlaceViewModel.Factory { _, _ -> realViewModels().placeViewModel.also { placeViewModelList += it } } },
                ),
        )

    private fun memoHomeViewModel(storedMemoList: MutableStateFlow<List<Memo>>): MemoHomeViewModel {
        val getMemoFilterUseCase = mockk<GetMemoFilterUseCase>()
        every { getMemoFilterUseCase() } returns flowOf(Result.success(emptyList()))
        val getMemoFilterTagIdUseCase = mockk<GetMemoFilterTagIdUseCase>()
        every { getMemoFilterTagIdUseCase() } returns flowOf(Result.success(emptySet()))
        val getMemoExistenceFilterUseCase = mockk<GetMemoExistenceFilterUseCase>()
        every { getMemoExistenceFilterUseCase() } returns flowOf(Result.success(MemoExistenceFilter()))
        val pageMemoUseCase = mockk<PageMemoUseCase>()
        every { pageMemoUseCase(parameter = any()) } returns storedMemoList.map { memoList -> Result.success(PagingData.from(memoList)) }

        return MemoHomeViewModel(
            savedStateHandle = SavedStateHandle(),
            getMemoFilterUseCase = getMemoFilterUseCase,
            getMemoFilterTagIdUseCase = getMemoFilterTagIdUseCase,
            getMemoExistenceFilterUseCase = getMemoExistenceFilterUseCase,
            pageMemoUseCase = pageMemoUseCase,
            finishMemoUseCase = mockk(),
            restartMemoUseCase = mockk(),
            deleteMemoUseCase = mockk(),
            restoreMemoUseCase = mockk(),
        )
    }

    private fun realViewModels() =
        requireNotNull(currentInput).let { input ->
            screenTestRealViewModel(
                tagList = listOf(input.tag),
                webList = listOf(input.web),
                contactList = listOf(input.contact),
                placeList = listOf(input.place),
            )
        }

    private fun ComposeContentTestRule.fillPlaceholder(input: PlaceholderInput) {
        onAllNodes(hasSetTextAction()).onFirst().performTextInput(input.title)
        onAllNodes(hasSetTextAction())[1].performTextInput(input.description)
        onNode(hasRole(Role.Switch)).performScrollTo().performClick()
        runOnIdle {
            tagViewModelList.last().selectPrimaryTag(input.tag.id)
            webViewModelList.last().selectWeb(input.web.id)
            contactViewModelList.last().selectContact(input.contact.contact.id)
            placeViewModelList.last().selectPlace(input.place.id)
        }
        waitForIdle()
        input.selectedTitleList.forEach { title -> onAllNodesWithText(title).onFirst().assertExists() }
    }

    private data class PlaceholderInput(
        val title: String,
        val description: String,
        val tag: Tag,
        val web: Web,
        val contact: ContactListItem,
        val place: Place,
    ) {
        val selectedTitleList: List<String>
            get() = listOf(tag.detail.title, web.detail.title, contact.contact.detail.name, place.detail.title)
    }

    private companion object {
        const val MEMO_HOME_CONTENT = "MemoHomeContent"
        const val ROUTE_CONTENT = "RouteContent"
        const val MEMO_ADD_CONTENT = "MemoAddContent"
        const val OTHER_TOP_LEVEL_CONTENT = "OtherTopLevelContent"
        const val DEFAULT_ADD_BUTTON_DESCRIPTION = "Add memo"
        const val ADDED_MEMO_TITLE = "AddedMemoTitle"
        const val LIST_ITEM_TIMEOUT_MILLIS = 5_000L

        // 배치를 떠나면 ViewModel이 정리되므로 정리 호출에 답하는 mock을 쓴다.
        fun relaxedPlaceMapViewModel(): MemoPlaceMapViewModel = mockk<MemoPlaceMapViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(MemoPlaceMapUiState.Loading) }

        fun relaxedPlacePickerMapViewModel(): MemoPlacePickerMapViewModel = mockk<MemoPlacePickerMapViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(MemoPlacePickerMapUiState()) }

        fun relaxedGeminiViewModel(): MemoGeminiViewModel =
            mockk<MemoGeminiViewModel>(relaxed = true) {
                every { uiState } returns MutableStateFlow(MemoGeminiUiState())
                every { effect } returns emptyFlow()
            }

        fun placeholderInput(): PlaceholderInput =
            PlaceholderInput(
                title = "title-${Arb.nonBlankString().next()}",
                description = "description-${Arb.nonBlankString().next()}",
                tag = Arb.tag(title = "tag-${Arb.nonBlankString().next()}", isFinished = false).next(),
                web = testWeb(title = "web-${Arb.nonBlankString().next()}"),
                contact = testContact(name = "contact-${Arb.nonBlankString().next()}"),
                place = testPlace(title = "place-${Arb.nonBlankString().next()}"),
            )

        fun hasRole(role: Role): SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)
    }
}

// 캘린더 홈처럼 메모가 아닌 주요 목적지를 대신한다. 다른 기능 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object OtherTopLevelNavKey : ScreenNavKey {
    override val screenName: String
        get() = "OtherTopLevel"
}
