package io.github.taetae98coding.diary.feature.routine.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import io.github.taetae98coding.diary.compose.testing.refreshableList
import io.github.taetae98coding.diary.compose.testing.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.core.model.routine.RoutineSummary
import io.github.taetae98coding.diary.core.model.routine.RoutineViewScope
import io.github.taetae98coding.diary.core.testing.tag.tag
import io.github.taetae98coding.diary.feature.routine.ui.clickRoutineHomeMoreMenuItem
import io.github.taetae98coding.diary.feature.routine.ui.routineHomeMoreMenuItemNameList
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// 검색 이동은 제품 RoutineHomeScreen에서 실행하고, SearchHome은 이 모듈의 의존이 아니므로 대역 화면으로 받는다.
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ko-w411dp-h891dp")
class RoutineHomeSearchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val environment = RoutineHomeQuickRecordTestEnvironment()

    @Before
    fun setUp() {
        resetAndroidUiDispatcher()
        setRoutineHomeQuickRecordToday(TODAY)
    }

    @After
    fun tearDown() {
        releaseRoutineHomeQuickRecordToday()
    }

    @Test
    fun `TC-395868b1-a8e0-470a-8ce1-cc4c5698d28a 목록 보기에 루틴이 있으면 검색으로 이동한다`() {
        setRoutineHome(countSummary(title = ROUTINE_TITLE))

        assertSearchNavigated()
    }

    @Test
    fun `TC-395868b1-a8e0-470a-8ce1-cc4c5698d28a 아직 루틴이 없는 빈 상태에서도 검색으로 이동한다`() {
        composeRule.setContent { environment.Content() }
        composeRule.waitUntilRoutineHomeQuickRecordNode(hasText(EMPTY_TITLE))

        assertSearchNavigated()
    }

    @Test
    fun `TC-395868b1-a8e0-470a-8ce1-cc4c5698d28a 오늘 할 루틴이 없는 빈 상태에서도 검색으로 이동한다`() {
        environment.setPageTitleList(viewScope = RoutineViewScope.TODAY, today = TODAY, titleList = emptyList())
        environment.setSummaryList(listOf(routineHomeQuickRecordSummary(title = ROUTINE_TITLE, startDate = NOT_STARTED_START_DATE, unit = "회")))
        composeRule.setContent { environment.Content() }
        composeRule.waitUntilRoutineHomeQuickRecordNode(hasText(TODAY_EMPTY_TITLE))

        assertSearchNavigated()
    }

    @Test
    fun `TC-395868b1-a8e0-470a-8ce1-cc4c5698d28a 조건에 맞는 루틴이 없는 빈 상태에서도 검색으로 이동한다`() {
        environment.filterTagList = listOf(Arb.tag().next())
        composeRule.setContent { environment.Content() }
        composeRule.waitUntilRoutineHomeQuickRecordNode(hasText(FILTERED_EMPTY_TITLE))

        assertSearchNavigated()
    }

    @Test
    fun `TC-395868b1-a8e0-470a-8ce1-cc4c5698d28a 달력 보기에서도 검색으로 이동한다`() {
        setRoutineHome(countSummary(title = ROUTINE_TITLE))
        composeRule.clickRoutineHomeMoreMenuItem(ROUTINE_HOME_QUICK_RECORD_CALENDAR_VIEW_DESCRIPTION)
        composeRule.onNodeWithText(JULY_TITLE).assertExists()

        assertSearchNavigated()
    }

    @Test
    fun `TC-c3656077-ed45-49f3-943c-8f280bfac5d4 목록 보기에서 검색에 다녀오면 필터 선택과 보던 목록 위치가 그대로다`() {
        val summaryList = List(ROUTINE_COUNT) { index -> countSummary(title = "$SCROLL_TITLE_PREFIX${index.toString().padStart(length = 2, padChar = '0')}") }
        val firstTitle =
            summaryList
                .first()
                .routine.detail.title
        val scrolledTitle = summaryList[SCROLLED_INDEX].routine.detail.title
        environment.filterTagList = listOf(Arb.tag().next())
        environment.setSummaryList(summaryList)
        composeRule.setContent { environment.Content() }
        composeRule.waitUntilRoutineHomeQuickRecordNode(routineHomeQuickRecordCard(firstTitle))
        composeRule.refreshableList().performScrollToIndex(SCROLLED_INDEX)
        composeRule.onNode(routineHomeQuickRecordCard(scrolledTitle)).assertIsDisplayed()

        openSearchAndBack()

        composeRule.waitUntilRoutineHomeQuickRecordNode(routineHomeQuickRecordCard(scrolledTitle))
        composeRule.onNode(routineHomeQuickRecordCard(scrolledTitle)).assertIsDisplayed()
        composeRule.onNode(routineHomeQuickRecordCard(firstTitle)).assertDoesNotExist()
        composeRule.onNode(appliedFilterButton()).assertExists()
        composeRule.routineHomeMoreMenuItemNameList() shouldContain ROUTINE_HOME_QUICK_RECORD_CALENDAR_VIEW_DESCRIPTION
    }

    @Test
    fun `TC-c3656077-ed45-49f3-943c-8f280bfac5d4 달력 보기에서 검색에 다녀오면 필터 선택과 보던 달이 그대로다`() {
        environment.filterTagList = listOf(Arb.tag().next())
        setRoutineHome(countSummary(title = ROUTINE_TITLE))
        composeRule.clickRoutineHomeMoreMenuItem(ROUTINE_HOME_QUICK_RECORD_CALENDAR_VIEW_DESCRIPTION)
        repeat(2) {
            composeRule.onRoot().performTouchInput { swipeLeft() }
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText(SEPTEMBER_TITLE).assertExists()

        openSearchAndBack()

        composeRule.waitUntilRoutineHomeQuickRecordNode(hasText(SEPTEMBER_TITLE))
        composeRule.onNodeWithText(JULY_TITLE).assertDoesNotExist()
        composeRule.onNode(appliedFilterButton()).assertExists()
        composeRule.routineHomeMoreMenuItemNameList() shouldContain ROUTINE_HOME_QUICK_RECORD_LIST_VIEW_DESCRIPTION
    }

    private fun assertSearchNavigated() {
        composeRule.clickRoutineHomeMoreMenuItem(ROUTINE_HOME_QUICK_RECORD_SEARCH_NAME)

        environment.searchNavigationCount shouldBe 1
        composeRule.onNodeWithText(ROUTINE_HOME_QUICK_RECORD_SEARCH_CONTENT).assertExists()
    }

    private fun openSearchAndBack() {
        composeRule.clickRoutineHomeMoreMenuItem(ROUTINE_HOME_QUICK_RECORD_SEARCH_NAME)
        composeRule.onNodeWithText(ROUTINE_HOME_QUICK_RECORD_SEARCH_CONTENT).assertExists()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun setRoutineHome(vararg summary: RoutineSummary) {
        environment.setSummaryList(summary.toList())
        composeRule.setContent { environment.Content() }
        composeRule.waitForIdle()
        summary.forEach { value -> composeRule.waitUntilRoutineHomeQuickRecordNode(routineHomeQuickRecordCard(value.routine.detail.title)) }
    }

    private fun countSummary(title: String): RoutineSummary = routineHomeQuickRecordSummary(title = title, startDate = START_DATE, unit = "회", amountPerRecord = 1)

    private fun appliedFilterButton() = hasContentDescription(FILTER_DESCRIPTION) and hasFilterCaseStateDescription(FILTER_APPLIED_STATE_DESCRIPTION)

    private companion object {
        val TODAY: LocalDate = LocalDate(year = 2026, month = 7, day = 15)
        val START_DATE: LocalDate = LocalDate(year = 2026, month = 7, day = 1)
        val NOT_STARTED_START_DATE: LocalDate = LocalDate(year = 2026, month = 8, day = 1)
        const val ROUTINE_TITLE = "루틴"
        const val JULY_TITLE = "2026년 7월"
        const val SEPTEMBER_TITLE = "2026년 9월"
        const val EMPTY_TITLE = "아직 루틴이 없습니다"
        const val TODAY_EMPTY_TITLE = "오늘 할 루틴이 없습니다"
        const val FILTERED_EMPTY_TITLE = "조건에 맞는 루틴이 없습니다"
        const val FILTER_DESCRIPTION = "필터"
        const val FILTER_APPLIED_STATE_DESCRIPTION = "태그 필터 적용됨"
        const val SCROLL_TITLE_PREFIX = "스크롤 루틴"
        const val ROUTINE_COUNT = 40
        const val SCROLLED_INDEX = 30
    }
}
