@file:OptIn(ExperimentalMaterial3AdaptiveApi::class)

package io.github.taetae98coding.diary.feature.routine.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import io.github.taetae98coding.diary.compose.core.scene.LocalListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.core.scene.rememberDiaryListDetailSceneStrategy
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderNavEntryDecorator
import io.github.taetae98coding.diary.compose.core.scene.rememberListDetailPlaceholderStateHolder
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.compose.testing.viewmodel.TestViewModelFactory
import io.github.taetae98coding.diary.core.navigation.ScreenNavKey
import io.github.taetae98coding.diary.feature.core.sync.SyncRefreshViewModel
import io.github.taetae98coding.diary.feature.core.tag.EntityAddTagViewModel
import io.github.taetae98coding.diary.feature.routine.api.RoutineAddNavKey
import io.github.taetae98coding.diary.feature.routine.api.RoutineHomeNavKey
import io.github.taetae98coding.diary.feature.routine.ui.add.RoutineAddViewModel
import io.github.taetae98coding.diary.feature.routine.ui.home.RoutineHomeViewModel
import io.github.taetae98coding.diary.feature.routine.ui.home.calendar.RoutineHomeCalendarViewModel
import io.github.taetae98coding.diary.feature.routine.ui.home.calendar.holiday.RoutineHomeHolidayViewModel
import io.github.taetae98coding.diary.feature.search.api.SearchHomeNavKey
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// 제품 routineEntry의 배치 정보를 그대로 쓰도록, 창 너비만 바꿔 가며 제품 entry로 NavDisplay를 구성한다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h800dp")
class RoutineListDetailNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val backStack = NavBackStack<ScreenNavKey>(NavigationTestTopLevelNavKey, RoutineHomeNavKey)

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-8c88c858-2072-400f-a879-00952bb3e90e 목록과 상세를 함께 쓰는 환경에서는 루틴 목록과 루틴 추가를 함께 표시한다`() {
        setRoutineNavDisplay()

        composeRule.onNodeWithText(DEFAULT_HOME_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()
        backStack.toList() shouldBe listOf(NavigationTestTopLevelNavKey, RoutineHomeNavKey)
    }

    @Test
    fun `TC-fd6849ee-e7b4-4b5c-9e43-3e5aa5218b62 목록과 함께 표시되어도 두 보기에서 검색을 제공한다`() {
        setRoutineNavDisplay()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()

        composeRule.routineHomeMoreMenuItemNameList() shouldContain DEFAULT_SEARCH_NAME

        composeRule.clickRoutineHomeMoreMenuItem(DEFAULT_SHOW_CALENDAR_NAME)
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()

        composeRule.routineHomeMoreMenuItemNameList() shouldContain DEFAULT_SEARCH_NAME
    }

    @Test
    fun `TC-2c788af9-54c9-4024-8756-1398ed3529ce 목록 보기에서 검색으로 이동하면 검색 화면을 단독으로 표시한다`() {
        setRoutineNavDisplay()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()

        assertSearchShownAlone()
    }

    @Test
    fun `TC-2c788af9-54c9-4024-8756-1398ed3529ce 달력 보기에서 검색으로 이동하면 검색 화면을 단독으로 표시한다`() {
        setRoutineNavDisplay()
        composeRule.clickRoutineHomeMoreMenuItem(DEFAULT_SHOW_CALENDAR_NAME)
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()

        assertSearchShownAlone()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `TC-8beb00fb-4162-4842-b012-03becf084f00 한 화면만 제공하는 환경에서는 현재 화면만 단독으로 표시한다`() {
        setRoutineNavDisplay()

        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.last() shouldBe RoutineAddNavKey()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `TC-f731c7b3-d20c-4718-ae02-b9287ed7d17a 단독으로 표시된 루틴 추가에서 뒤로가면 RoutineHome으로 돌아간다`() {
        setRoutineNavDisplay()
        composeRule.onNodeWithContentDescription(DEFAULT_ADD_BUTTON_DESCRIPTION).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertDoesNotExist()

        composeRule.onNodeWithContentDescription(DEFAULT_NAVIGATE_UP_DESCRIPTION).performClick()
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(NavigationTestTopLevelNavKey, RoutineHomeNavKey)
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertExists()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertDoesNotExist()
    }

    @Test
    fun `TC-8ac57d1f-2a84-4caa-8944-bbebde25bf75 상세 영역에 루틴 추가가 놓인 상태에서 뒤로가면 배치를 떠나 기본 목적지로 돌아간다`() {
        setRoutineNavDisplay()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertExists()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        backStack.toList() shouldBe listOf(NavigationTestTopLevelNavKey)
        composeRule.onNodeWithText(TOP_LEVEL_CONTENT).assertExists()
        composeRule.onNodeWithText(DEFAULT_EMPTY_TITLE).assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertDoesNotExist()
    }

    private fun assertSearchShownAlone() {
        composeRule.clickRoutineHomeMoreMenuItem(DEFAULT_SEARCH_NAME)

        composeRule.onNodeWithText(SEARCH_CONTENT).assertExists()
        composeRule.onAllNodes(routineHomeMoreButton()).assertCountEquals(0)
        composeRule.onNodeWithText(DEFAULT_ADD_TITLE).assertDoesNotExist()
    }

    private fun setRoutineNavDisplay() {
        val viewModelFactory =
            TestViewModelFactory(
                viewModelProviders =
                    mapOf(
                        RoutineHomeViewModel::class to { routineHomeViewModel() },
                        RoutineHomeCalendarViewModel::class to { routineHomeCalendarViewModel() },
                        RoutineHomeHolidayViewModel::class to { routineHomeHolidayViewModel() },
                        SyncRefreshViewModel::class to { routineSyncRefreshViewModel() },
                        RoutineAddViewModel::class to { routineAddViewModel() },
                    ),
                manualAssistedFactoryProviders =
                    mapOf(
                        EntityAddTagViewModel.Factory::class to { EntityAddTagViewModel.Factory { _, _ -> routineAddTagViewModel() } },
                    ),
            )

        composeRule.setContent {
            val savedStateRegistryOwner = LocalSavedStateRegistryOwner.current
            val viewModelStoreOwner =
                remember(savedStateRegistryOwner) { ViewModelStoreOwner(viewModelStore = ViewModelStore(), savedStateRegistryOwner = savedStateRegistryOwner) }

            CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelStoreOwner, LocalMetroViewModelFactory provides viewModelFactory) {
                RoutineTestTheme {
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
                                    entry<NavigationTestTopLevelNavKey> { Text(text = TOP_LEVEL_CONTENT) }
                                    // SearchHome 화면은 이 모듈의 의존이 아니므로 대역을 사용한다.
                                    entry<SearchHomeNavKey> { Text(text = SEARCH_CONTENT) }
                                    routineEntry(backStack = backStack, homeReselectEvent = emptyFlow())
                                },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private companion object {
        const val TOP_LEVEL_CONTENT = "TopLevelContent"
        const val SEARCH_CONTENT = "SearchContent"
        const val DEFAULT_HOME_TITLE = "Routine"
        const val DEFAULT_ADD_TITLE = "Add Routine"
        const val DEFAULT_EMPTY_TITLE = "No routines yet"
        const val DEFAULT_ADD_BUTTON_DESCRIPTION = "Add routine"
        const val DEFAULT_NAVIGATE_UP_DESCRIPTION = "Navigate up"
        const val DEFAULT_SEARCH_NAME = "Search"
        const val DEFAULT_SHOW_CALENDAR_NAME = "Show calendar"
    }
}

// 기본 목적지인 캘린더 홈처럼 루틴이 아닌 주요 목적지를 대신한다. 다른 기능 모듈은 이 모듈의 의존이 아니므로 대역을 사용한다.
private data object NavigationTestTopLevelNavKey : ScreenNavKey {
    override val screenName: String
        get() = "NavigationTestTopLevel"
}
