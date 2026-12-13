@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.tag.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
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
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.ui.NavDisplay
import androidx.paging.PagingData
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.isPaneVisible
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.tag.Tag
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.domain.tag.usecase.AddTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.GetSelectedTagUseCase
import io.github.taetae98coding.diary.domain.tag.usecase.PageTagUseCase
import io.github.taetae98coding.diary.feature.tag.api.TagAddNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagDetailNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagFinishedListNavKey
import io.github.taetae98coding.diary.feature.tag.api.TagHomeNavKey
import io.github.taetae98coding.diary.feature.tag.ui.add.TagAddLinkViewModel
import io.github.taetae98coding.diary.feature.tag.ui.add.TagAddViewModel
import io.github.taetae98coding.diary.feature.tag.ui.add.emojiInput
import io.github.taetae98coding.diary.feature.tag.ui.add.inputEmoji
import io.github.taetae98coding.diary.feature.tag.ui.detail.DEFAULT_DETAIL_TAB_DESCRIPTION
import io.github.taetae98coding.diary.feature.tag.ui.detail.TAG_TITLE
import io.github.taetae98coding.diary.feature.tag.ui.detail.TagDetailScreen
import io.github.taetae98coding.diary.feature.tag.ui.detail.prepareTagDetailTabViewModels
import io.github.taetae98coding.diary.feature.tag.ui.detail.scope.TagDetailScopeViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.screenTestViewModel
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetail
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetailTabViewModelFactory
import io.github.taetae98coding.diary.feature.tag.ui.detail.tagDetailUiState
import io.github.taetae98coding.diary.feature.tag.ui.link.testTag
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.github.taetae98coding.diary.library.fixture.kotlinUuid
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

// 선택한 태그가 없을 때의 태그 추가는 목록과 상세를 함께 표시할 때만 상세 영역에 놓이므로, 두 영역을 함께 표시하는 너비의 NavDisplay 위에서 검증한다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h1600dp")
class TagListDetailPlaceholderTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var currentInput: PlaceholderInput? = null
    private val linkViewModelList = mutableListOf<TagAddLinkViewModel>()
    private var backStack = NavBackStack<ScreenNavKey>(TagHomeNavKey)

    // 값이 바뀌면 저장 상태 없이 배치를 새로 구성해 앱을 다시 실행한 것과 같게 만든다.
    private var launchCount by mutableIntStateOf(0)
    private val addTagUseCase = mockk<AddTagUseCase>()
    private val resultEventBus = spyk(ResultEventBus())

    @Test
    fun `TC-094ff755-22b0-4c79-9bdb-007142999f68 선택이 없을 때 상세 영역의 태그 추가는 진입할 때 입력 초점을 두지 않는다`() {
        setTagNavDisplay(input = placeholderInput())
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assertExists()
        composeRule.onAllNodes(hasSetTextAction() and isFocused()).assertCountEquals(0)
    }

    @Test
    fun `TC-41f7589c-0d82-4bc5-9be2-db34cbf70264 TC-93946645-7dc1-438b-85b4-b5b84a926dbb 선택한 태그가 없으면 목록과 함께 상세 영역에 태그 추가 화면이 표시된다`() {
        setTagNavDisplay(input = placeholderInput())

        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TAG_ADD_TITLE).assertExists()
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(""))
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `TC-d0f396e4-d06e-413b-97a8-fa0478da0b00 한 화면만 제공하는 환경에서는 현재 화면만 단독으로 표시한다`() {
        setTagNavDisplay(input = placeholderInput())

        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TAG_ADD_TITLE).assertDoesNotExist()

        composeRule.runOnIdle { backStack.add(TagAddNavKey()) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertDoesNotExist()

        composeRule.runOnIdle {
            backStack.removeLastOrNull()
            backStack.add(TagDetailNavKey(id = Arb.kotlinUuid().next()))
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertDoesNotExist()
    }

    @Test
    fun `TC-31d2740c-b007-4d37-bc2a-467cbc9e90ff 선택한 태그가 없을 때 태그 추가에서 연결한 태그를 누르면 그 태그를 선택한 것과 같다`() {
        val input = placeholderInput()
        setTagNavDisplay(input = input, isTagDetailScreen = true)
        composeRule.fillPlaceholder(input = input)
        val detailKey = TagDetailNavKey(id = input.linkedTag.id)

        composeRule.onAllNodesWithText(input.linkedTag.detail.title).onFirst().performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldContainExactly listOf(TagHomeNavKey, detailKey)
        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_DETAIL_TAB_DESCRIPTION).assertExists()
        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `TC-02d2b347-3210-4073-a9eb-f6a89f47b605 선택한 태그가 없을 때 상세 영역에서 추가한 태그는 다른 태그 입력에 돌려주지 않는다`() {
        val input = placeholderInput()
        coEvery { addTagUseCase(parameter = any()) } returns Result.success(Arb.kotlinUuid().next())
        setTagNavDisplay(input = input)
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput(input.title)

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        coVerify(exactly = 1) { addTagUseCase(parameter = any()) }
        verify(exactly = 0) { resultEventBus.sendResult<Any?>(resultKey = any(), result = any()) }
    }

    @Test
    fun `TC-16865921-607f-467c-baee-6249fc6fd85a 다른 주요 목적지에 다녀오면 상세 영역의 태그 추가는 입력과 연결이 모두 비어 있는 상태로 시작한다`() {
        val input = placeholderInput()
        setTagNavDisplay(input = input)
        composeRule.fillPlaceholder(input = input)

        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(OtherTopLevelNavKey)
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(TagHomeNavKey)
        }
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(""))
        composeRule.onAllNodes(hasSetTextAction())[1].assert(hasText(""))
        composeRule.onAllNodesWithText(input.emoji).assertCountEquals(0)
        composeRule.onAllNodesWithText(input.linkedTag.detail.title).assertCountEquals(0)
        linkViewModelList shouldHaveSize 2
    }

    // 앱을 다시 실행하면 저장해 둔 화면 상태와 뒤로가기 기록 없이 처음 목적지부터 다시 시작하므로, 새 기록과 새 키로 배치를 다시 구성한다.
    @Test
    fun `TC-d29f392c-d55a-4806-8755-45be76306215 앱을 종료하고 다시 실행하면 상세 영역이 선택 전 상태로 돌아간다`() {
        val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
        setTagNavDisplay(input = placeholderInput())
        composeRule.runOnIdle { backStack.navigateToTagDetail(detailKey.id) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = detailKey.id)).assertExists()

        composeRule.runOnIdle {
            backStack = NavBackStack<ScreenNavKey>(OtherTopLevelNavKey)
            launchCount += 1
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(OTHER_TOP_LEVEL_CONTENT).assertExists()
        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(TagHomeNavKey)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(DEFAULT_TAG_ADD_TITLE).assertExists()
        composeRule.onNodeWithText(detailContent(id = detailKey.id)).assertDoesNotExist()
        backStack.toList() shouldContainExactly listOf(TagHomeNavKey)
    }

    @Test
    fun `TC-98758bf8-de13-45c5-839b-312f29457d71 배치를 떠나기 전에는 상세 영역에서 태그 상세를 보고 돌아와도 태그 추가의 입력과 연결이 남는다`() {
        assertPlaceholderRetained(route = TagDetailNavKey(id = Arb.kotlinUuid().next()))
    }

    @Test
    fun `TC-98758bf8-de13-45c5-839b-312f29457d71 배치를 떠나기 전에는 연결 입력으로 연 태그 추가에 다녀와도 태그 추가의 입력과 연결이 남는다`() {
        assertPlaceholderRetained(route = TagAddNavKey(requestKey = Arb.kotlinUuid().next()))
    }

    @Test
    fun `TC-62fc4ea3-f7fa-45c9-9f11-d138d4563e88 완료된 태그 목록에 다녀와도 선택 전 태그 추가의 입력과 연결이 남는다`() {
        assertPlaceholderRetained(route = TagFinishedListNavKey)
    }

    @Test
    fun `TC-5257b2ad-402c-45d7-9638-8bbbef077a8e 다른 주요 목적지에 다녀오면 상세 영역의 태그 추가에 새 무작위 컬러가 제시된다`() {
        setTagNavDisplay(input = placeholderInput())
        changeColor(hex = BLUE_HEX)
        currentColorHex() shouldBe BLUE_HEX

        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(OtherTopLevelNavKey)
        }
        composeRule.waitForIdle()
        composeRule.runOnIdle {
            backStack.clear()
            backStack.add(TagHomeNavKey)
        }
        composeRule.waitForIdle()

        // 새 무작위 컬러가 고른 컬러와 우연히 같을 확률은 약 1,600만 분의 1이라 새 컬러 제시를 값의 변화로 판정한다.
        currentColorHex() shouldNotBe BLUE_HEX
    }

    @Test
    fun `TC-07227459-8909-4395-9db7-693bbf378a3a 배치를 떠나기 전에는 상세 영역에서 태그 상세를 보고 돌아와도 태그 추가의 컬러가 남는다`() {
        assertPlaceholderColorRetained(route = TagDetailNavKey(id = Arb.kotlinUuid().next()))
    }

    @Test
    fun `TC-07227459-8909-4395-9db7-693bbf378a3a 배치를 떠나기 전에는 연결 입력으로 연 태그 추가에 다녀와도 태그 추가의 컬러가 남는다`() {
        assertPlaceholderColorRetained(route = TagAddNavKey(requestKey = Arb.kotlinUuid().next()))
    }

    @Test
    fun `TC-07227459-8909-4395-9db7-693bbf378a3a 배치를 떠나기 전에는 완료된 태그 목록에 다녀와도 태그 추가의 컬러가 남는다`() {
        assertPlaceholderColorRetained(route = TagFinishedListNavKey)
    }

    @Test
    fun `TC-99964339-7621-458b-b2e1-86b115657409 목록에서 고른 태그의 상세에서 시스템 뒤로가기를 사용하면 태그 상세를 고르기 전 상태로 돌아간다`() {
        val pathCases =
            listOf(
                listOf(TagDetailNavKey(id = Arb.kotlinUuid().next())),
                listOf(TagDetailNavKey(id = Arb.kotlinUuid().next()), TagDetailNavKey(id = Arb.kotlinUuid().next())),
                listOf(TagDetailNavKey(id = Arb.kotlinUuid().next()), TagAddNavKey(requestKey = Arb.kotlinUuid().next()), TagDetailNavKey(id = Arb.kotlinUuid().next())),
                listOf(TagAddNavKey(), TagDetailNavKey(id = Arb.kotlinUuid().next()), TagDetailNavKey(id = Arb.kotlinUuid().next())),
            )
        setTagNavDisplay(input = placeholderInput())

        pathCases.forEach { pathKeyList ->
            val selectedId = Arb.kotlinUuid().next()
            composeRule.runOnIdle {
                backStack.addAll(pathKeyList)
                backStack.navigateToTagDetail(selectedId)
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText(detailContent(id = selectedId)).assertExists()

            pressBack()

            backStack.toList() shouldContainExactly listOf(TagHomeNavKey)
            composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
            composeRule.onNodeWithText(ROUTE_CONTENT).assertDoesNotExist()
            composeRule.onNodeWithText(DEFAULT_TAG_ADD_TITLE).assertExists()
        }
    }

    @Test
    fun `TC-b4d6b49f-09cd-485f-b1a1-e8f7d0414ded 태그 상세 위에 연 태그 추가에서 시스템 뒤로가기를 사용하면 그 태그 상세로 돌아온다`() {
        val detailKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
        setTagNavDisplay(input = placeholderInput())
        composeRule.runOnIdle { backStack.navigateToTagDetail(detailKey.id) }
        composeRule.waitForIdle()
        composeRule.runOnIdle { backStack.navigateToTagAdd() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = detailKey.id)).assertDoesNotExist()

        pressBack()

        backStack.toList() shouldContainExactly listOf(TagHomeNavKey, detailKey)
        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(detailContent(id = detailKey.id)).assertExists()
    }

    @Test
    fun `TC-dc43207a-95ef-4a7f-9050-1154df3631bc 연결한 태그를 눌러 연 태그 상세에서 시스템 뒤로가기를 사용하면 목록을 유지하고 이전 태그의 상세로 돌아간다`() {
        val fromKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
        val toKey = TagDetailNavKey(id = Arb.kotlinUuid().next())
        setTagNavDisplay(input = placeholderInput())
        composeRule.runOnIdle {
            backStack.add(fromKey)
            backStack.add(toKey)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(detailContent(id = toKey.id)).assertExists()

        pressBack()

        backStack.toList() shouldContainExactly listOf(TagHomeNavKey, fromKey)
        composeRule.onNodeWithText(TAG_HOME_CONTENT).assertExists()
        composeRule.onNodeWithText(detailContent(id = fromKey.id)).assertExists()
    }

    private fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun assertPlaceholderRetained(route: ScreenNavKey) {
        val input = placeholderInput()
        setTagNavDisplay(input = input)
        composeRule.fillPlaceholder(input = input)

        composeRule.runOnIdle { backStack.add(route) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        composeRule.runOnIdle { backStack.removeLastOrNull() }
        composeRule.waitForIdle()

        composeRule.emojiInput().assert(hasText(input.emoji))
        composeRule.onAllNodes(hasSetTextAction()).onFirst().assert(hasText(input.title))
        composeRule.onAllNodes(hasSetTextAction())[1].assert(hasText(input.description))
        composeRule.onAllNodesWithText(input.linkedTag.detail.title).onFirst().assertExists()
        linkViewModelList shouldHaveSize 1
    }

    private fun assertPlaceholderColorRetained(route: ScreenNavKey) {
        setTagNavDisplay(input = placeholderInput())
        changeColor(hex = BLUE_HEX)
        currentColorHex() shouldBe BLUE_HEX

        composeRule.runOnIdle { backStack.add(route) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(ROUTE_CONTENT).assertExists()
        composeRule.onAllNodes(hasHexText() and hasClickAction()).assertCountEquals(0)
        composeRule.runOnIdle { backStack.removeLastOrNull() }
        composeRule.waitForIdle()

        currentColorHex() shouldBe BLUE_HEX
    }

    private fun changeColor(hex: String) {
        val currentHex = currentColorHex()
        composeRule.onNodeWithText(currentHex, substring = true).performScrollTo().performClick()
        composeRule.onNode(hasSetTextAction() and hasText(currentHex)).performTextReplacement(hex)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_CONFIRM).performClick()
        composeRule.waitForIdle()
    }

    private fun currentColorHex(): String =
        composeRule
            .onNode(hasHexText() and hasClickAction())
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .firstNotNullOf { text -> hexRegex.find(text.text)?.value }

    private fun setTagNavDisplay(
        input: PlaceholderInput,
        isTagDetailScreen: Boolean = false,
    ) {
        currentInput = input
        prepareTagDetailTabViewModels()
        composeRule.setContent {
            TagPlaceholderTestHost {
                key(launchCount) {
                    TagNavDisplay(isTagDetailScreen = isTagDetailScreen)
                }
            }
        }
        composeRule.waitForIdle()
    }

    @Composable
    private fun TagNavDisplay(isTagDetailScreen: Boolean) {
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
                        entry<TagHomeNavKey>(
                            clazzContentKey = { TAG_HOME_CONTENT_KEY },
                            metadata = tagHomeListPaneMetadata(backStack = backStack),
                        ) { Text(text = TAG_HOME_CONTENT) }
                        entry<TagDetailNavKey>(
                            metadata = ListDetailSceneStrategy.detailPane(sceneKey = TagHomeNavKey),
                        ) { key ->
                            if (isTagDetailScreen) {
                                RealTagDetailScreen(key = key)
                            } else {
                                Column {
                                    Text(text = ROUTE_CONTENT)
                                    Text(text = detailContent(id = key.id))
                                }
                            }
                        }
                        entry<TagAddNavKey>(
                            metadata = ListDetailSceneStrategy.detailPane(sceneKey = TagHomeNavKey),
                        ) { Text(text = ROUTE_CONTENT) }
                        entry<TagFinishedListNavKey>(metadata = tagFinishedListPaneMetadata()) { Text(text = ROUTE_CONTENT) }
                        entry<OtherTopLevelNavKey> { Text(text = OTHER_TOP_LEVEL_CONTENT) }
                    },
            )
        }
    }

    // 제품의 TagDetail 화면과 그 화면이 쓰는 뒤로가기 표시 판정을 그대로 두어 상단 바에 보이는 결과를 확인한다.
    @Composable
    private fun RealTagDetailScreen(key: TagDetailNavKey) {
        val isListPaneVisible = isPaneVisible(role = ListDetailPaneScaffoldRole.List)

        TagDetailScreen(
            navigateToTagAdd = {},
            tagAddRequestKey = TEST_TAG_ADD_REQUEST_KEY,
            navigateUp = { backStack.removeLastOrNull() },
            navigateToDetail = {},
            navigateToMemoAdd = {},
            navigateToMemoDetail = {},
            navigateToMemoFinishedList = {},
            id = key.id,
            componentVisibleProvider = { backStack.tagDetailScaffoldComponentVisible(key = key, isListPaneVisible = isListPaneVisible) },
            detailViewModel = remember(key) { screenTestViewModel(MutableStateFlow(tagDetailUiState(id = key.id, detail = tagDetail(TAG_TITLE)))) },
            scopeViewModel = remember(key) { TagDetailScopeViewModel(savedStateHandle = SavedStateHandle()) },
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

    @Composable
    private fun TagPlaceholderTestHost(content: @Composable () -> Unit) {
        val viewModelStoreOwner =
            remember {
                object : ViewModelStoreOwner {
                    override val viewModelStore: ViewModelStore = ViewModelStore()
                }
            }
        CompositionLocalProvider(
            LocalViewModelStoreOwner provides viewModelStoreOwner,
            LocalResultEventBus provides resultEventBus,
            LocalMetroViewModelFactory provides placeholderViewModelFactory(),
        ) {
            DiaryTheme(content = content)
        }
    }

    private fun placeholderViewModelFactory() =
        tagDetailTabViewModelFactory(
            viewModelProviders =
                mapOf(
                    TagAddViewModel::class to { TagAddViewModel(addTagUseCase = addTagUseCase) },
                    TagAddLinkViewModel::class to { linkViewModel().also { linkViewModelList += it } },
                ),
        )

    private fun linkViewModel(): TagAddLinkViewModel {
        val tagList = listOf(requireNotNull(currentInput).linkedTag)
        val pageTagUseCase = mockk<PageTagUseCase>()
        every { pageTagUseCase(parameter = any()) } returns MutableStateFlow(Result.success(PagingData.from(tagList)))

        // 연결한 식별자로 저장소를 조회하는 동작을 준비된 목록에서 골라내는 방식으로 대신한다.
        val getSelectedTagUseCase = mockk<GetSelectedTagUseCase>()
        every { getSelectedTagUseCase(parameter = any()) } answers {
            val idSet = firstArg<Set<*>>()
            MutableStateFlow(Result.success(tagList.filter { tag -> tag.id in idSet }))
        }

        return TagAddLinkViewModel(savedStateHandle = SavedStateHandle(), pageTagUseCase = pageTagUseCase, getSelectedTagUseCase = getSelectedTagUseCase)
    }

    private fun ComposeContentTestRule.fillPlaceholder(input: PlaceholderInput) {
        inputEmoji(input.emoji)
        onAllNodes(hasSetTextAction()).onFirst().performTextInput(input.title)
        onAllNodes(hasSetTextAction())[1].performTextInput(input.description)
        runOnIdle { linkViewModelList.last().link(input.linkedTag.id) }
        waitForIdle()
        onAllNodesWithText(input.linkedTag.detail.title).onFirst().assertExists()
        emojiInput().assert(hasText(input.emoji))
    }

    private data class PlaceholderInput(
        val emoji: String,
        val title: String,
        val description: String,
        val linkedTag: Tag,
    )

    private companion object {
        const val TAG_HOME_CONTENT = "TagHomeContent"
        const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        const val ROUTE_CONTENT = "RouteContent"
        const val OTHER_TOP_LEVEL_CONTENT = "OtherTopLevelContent"
        const val DEFAULT_TAG_ADD_TITLE = "Add Tag"
        const val DEFAULT_ADD_BUTTON_DESCRIPTION = "Add tag"
        const val EMOJI = "🏃"
        const val DEFAULT_CONFIRM = "Confirm"
        const val BLUE_HEX = "#0000FF"

        val hexRegex = Regex(pattern = "#[0-9A-F]{6}")

        fun hasHexText(): SemanticsMatcher =
            SemanticsMatcher(description = "Hex color text") { node ->
                node.config
                    .getOrNull(SemanticsProperties.Text)
                    ?.any { text -> hexRegex.containsMatchIn(text.text) } == true
            }

        fun detailContent(id: Uuid): String = "TagDetail-$id"

        fun placeholderInput(): PlaceholderInput =
            PlaceholderInput(
                emoji = EMOJI,
                title = Arb.alphanumericString(prefix = "title").next(),
                description = Arb.alphanumericString(prefix = "description").next(),
                linkedTag = testTag(title = Arb.alphanumericString(prefix = "tag").next()),
            )
    }
}

// 캘린더 홈처럼 태그가 아닌 주요 목적지를 대신한다. 다른 기능 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object OtherTopLevelNavKey : ScreenNavKey {
    override val screenName: String
        get() = "OtherTopLevel"
}
