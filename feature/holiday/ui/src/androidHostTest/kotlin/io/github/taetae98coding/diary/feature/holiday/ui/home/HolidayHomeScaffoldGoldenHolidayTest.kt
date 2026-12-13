package io.github.taetae98coding.diary.feature.holiday.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.holiday.GoldenHoliday
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_ANNUAL_LEAVE_ITEM_LABEL
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.YEAR
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.february
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.goldenHoliday
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.goldenHolidayGroup
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.holiday
import io.github.taetae98coding.diary.feature.holiday.ui.home.goldenholiday.GoldenHolidayYear
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HolidayHomeScaffoldGoldenHolidayTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-e700e906-c419-42b1-a43c-090708bef7dd 황금연휴 항목에 공휴일 이름과 기간과 일수가 표시된다`() {
        val holiday = holiday(name = HOLIDAY_NAME, start = february(day = 6))
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList = listOf(holiday),
                        start = february(day = 6),
                        endInclusive = february(day = 8),
                    ),
                ),
        )

        composeRule.textCount(HOLIDAY_NAME) shouldBe SUMMARY_AND_ONE_WEEK_COUNT
        composeRule.onNodeWithText("Feb 6 ~ Feb 8").assertExists()
        composeRule.onNodeWithText("3 days").assertExists()
    }

    @Test
    fun `TC-c5a22d80-829f-414a-a145-335524f0e1ff 연차를 사용하는 연휴에 사용 연차 일수와 연차 이름이 표시된다`() {
        val holiday = holiday(name = HOLIDAY_NAME, start = february(day = 5))
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList = listOf(holiday),
                        start = february(day = 5),
                        endInclusive = february(day = 8),
                        annualLeaveDateRangeList = listOf(february(day = 6)..february(day = 6)),
                    ),
                ),
        )

        composeRule.onNodeWithText("1 day leave").assertExists()
        // 연차 이름이 2월 6일 열 안에 놓였는지를 이웃한 5일, 7일 열과의 경계로 확인한다.
        val leaveX = composeRule.centerX(DEFAULT_ANNUAL_LEAVE_ITEM_LABEL)
        val day5X = composeRule.centerX("5")
        val day6X = composeRule.centerX("6")
        val day7X = composeRule.centerX("7")
        leaveX shouldBeGreaterThan (day5X + day6X) / 2
        leaveX shouldBeLessThan (day6X + day7X) / 2
    }

    @Test
    fun `사용 연차가 2일 이상이면 영어 문구를 복수형으로 표시한다`() {
        val holiday = holiday(name = HOLIDAY_NAME, start = february(day = 5))
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList = listOf(holiday),
                        start = february(day = 4),
                        endInclusive = february(day = 8),
                        annualLeaveDateRangeList = listOf(february(day = 4)..february(day = 4), february(day = 6)..february(day = 6)),
                    ),
                ),
        )

        composeRule.onNodeWithText("2 days leave").assertExists()
    }

    @Test
    fun `TC-82d93f4a-144e-462e-866f-a82e2c17bfa4 연차를 사용하지 않는 연휴에는 연차 이름이 표시되지 않는다`() {
        val holiday = holiday(name = HOLIDAY_NAME, start = february(day = 6))
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList = listOf(holiday),
                        start = february(day = 6),
                        endInclusive = february(day = 8),
                    ),
                ),
        )

        composeRule.onNodeWithText("1 day leave").assertDoesNotExist()
        composeRule.onNodeWithText(DEFAULT_ANNUAL_LEAVE_ITEM_LABEL).assertDoesNotExist()
    }

    @Test
    fun `TC-07ee7503-676c-470b-8863-7787c0e14ae9 연휴가 걸친 주가 모두 표시된다`() {
        val holiday =
            holiday(
                name = LONG_HOLIDAY_NAME,
                start = february(day = 13),
                endInclusive = february(day = 15),
            )
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList = listOf(holiday),
                        start = february(day = 13),
                        endInclusive = february(day = 15),
                    ),
                ),
        )

        composeRule.textCount(LONG_HOLIDAY_NAME) shouldBe SUMMARY_AND_TWO_WEEK_COUNT
    }

    @Test
    fun `TC-9e064210-5d1b-4c49-8be4-1ca3873f6d18 같은 이름의 공휴일이 여러 개 포함되면 이름은 한 번만 표시된다`() {
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList =
                            listOf(
                                holiday(name = LUNAR_NEW_YEAR_NAME, start = february(day = 16)),
                                holiday(name = LUNAR_NEW_YEAR_NAME, start = february(day = 17)),
                                holiday(name = SUBSTITUTE_HOLIDAY_NAME, start = february(day = 18)),
                            ),
                        start = february(day = 14),
                        endInclusive = february(day = 18),
                    ),
                ),
        )

        composeRule.onNodeWithText("$LUNAR_NEW_YEAR_NAME, $SUBSTITUTE_HOLIDAY_NAME").assertExists()
        composeRule.onNodeWithText("$LUNAR_NEW_YEAR_NAME, $LUNAR_NEW_YEAR_NAME, $SUBSTITUTE_HOLIDAY_NAME").assertDoesNotExist()
    }

    @Test
    fun `TC-0b587150-9316-4af1-a4b1-19134d6da877 연이은 연차 날짜는 하나의 연차로 이어서 표시된다`() {
        setGoldenHoliday(
            optionList =
                listOf(
                    goldenHoliday(
                        holidayList = listOf(holiday(name = LUNAR_NEW_YEAR_NAME, start = february(day = 16), endInclusive = february(day = 18))),
                        start = february(day = 7),
                        endInclusive = february(day = 18),
                        annualLeaveDateRangeList = listOf(february(day = 9)..february(day = 13)),
                    ),
                ),
        )

        composeRule.textCount(DEFAULT_ANNUAL_LEAVE_ITEM_LABEL) shouldBe 1
    }

    private fun setGoldenHoliday(optionList: List<GoldenHoliday>) {
        val uiState =
            HolidayHomeYearUiState.Content(
                goldenHolidayGroupList = listOf(goldenHolidayGroup(optionList = optionList)),
            )

        composeRule.setContent {
            DiaryTheme {
                HolidayHomeScaffold(
                    onEvent = {},
                    state = rememberHolidayHomeScaffoldState(initialYear = YEAR),
                    yearContent = { _, _ ->
                        GoldenHolidayYear(
                            uiStateProvider = { uiState },
                            onEvent = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )
            }
        }
    }

    private companion object {
        private const val HOLIDAY_NAME = "공휴일"
        private const val LONG_HOLIDAY_NAME = "연휴"
        private const val LUNAR_NEW_YEAR_NAME = "설날"
        private const val SUBSTITUTE_HOLIDAY_NAME = "대체공휴일"

        // 이름은 요약 줄에 한 번, 겹치는 주마다 한 번씩 표시된다.
        private const val SUMMARY_AND_ONE_WEEK_COUNT = 2
        private const val SUMMARY_AND_TWO_WEEK_COUNT = 3
    }
}

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.centerX(text: String): Float =
    onNodeWithText(text)
        .fetchSemanticsNode()
        .boundsInRoot.center.x

private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.textCount(text: String): Int = onAllNodesWithText(text).fetchSemanticsNodes().size
