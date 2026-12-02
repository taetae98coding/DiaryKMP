package io.github.taetae98coding.diary.feature.calendar.ui.home

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import io.github.taetae98coding.diary.compose.calendar.rememberCalendarState
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.contact.CalendarContactBirthday
import io.github.taetae98coding.diary.core.model.dday.CalendarDDay
import io.github.taetae98coding.diary.core.model.dday.CalendarDDayLabel
import io.github.taetae98coding.diary.core.model.holiday.Holiday
import io.github.taetae98coding.diary.core.model.memo.CalendarMemo
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.testing.contact.calendarContactBirthday
import io.github.taetae98coding.diary.core.testing.dday.calendarDDay
import io.github.taetae98coding.diary.core.testing.memo.calendarMemo
import io.github.taetae98coding.diary.domain.contact.usecase.GetCalendarContactBirthdayUseCase
import io.github.taetae98coding.diary.domain.lunar.usecase.FetchLunarUseCase
import io.github.taetae98coding.diary.feature.calendar.ui.home.birthday.CalendarHomeBirthdayViewModel
import io.github.taetae98coding.diary.feature.calendar.ui.home.memo.CalendarHomeMemoUiState
import io.github.taetae98coding.diary.feature.calendar.ui.home.memo.CalendarHomeMemoViewModel
import io.github.taetae98coding.diary.library.fixture.alphanumericString
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalendarHomeScreenBirthdayTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `TC-837612cf-c28a-4553-8f63-c4426ec5eecc 연락처의 생일이 캘린더에 이름으로 표시된다`() {
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = MutableStateFlow(listOf(birthday(name = NAME, date = july(day = 8)))),
        )

        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertIsDisplayed()
        assertBirthdayUnderDate(dateDescription = "July 8")
    }

    @Test
    fun `TC-051e467d-3f36-4f42-bcce-280c999392b7 캘린더에 보이는 주와 겹치지 않는 생일은 표시되지 않는다`() {
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow =
                MutableStateFlow(
                    listOf(birthday(name = SUMMER_NAME, date = LocalDate(year = 2026, month = Month.AUGUST, day = 20))),
                ),
        )

        composeRule.onNodeWithText(SUMMER_BIRTHDAY_TEXT).assertDoesNotExist()
    }

    @Test
    fun `TC-9d7ff27f-4978-4495-85fe-b6d9ee94c9b8 연락처가 저장되면 조작 없이 생일 표시가 반영된다`() {
        val birthdayListFlow = MutableStateFlow(emptyList<CalendarContactBirthday>())
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = birthdayListFlow,
        )
        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertDoesNotExist()

        birthdayListFlow.value = listOf(birthday(name = NAME, date = july(day = 10)))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertIsDisplayed()
    }

    @Test
    fun `TC-8f6b38ac-1e7f-48db-b39d-8eda87ae1d5c 다른 연도의 달로 이동해도 같은 연락처의 생일이 표시된다`() {
        val birthdayListFlow = MutableStateFlow(listOf(birthday(name = NAME, date = july(day = 8))))
        val moveTarget = mutableStateOf<YearMonth?>(null)
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = birthdayListFlow,
            moveTarget = moveTarget,
        )
        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertIsDisplayed()

        composeRule.runOnIdle {
            birthdayListFlow.value = listOf(birthday(name = NAME, date = LocalDate(year = 2027, month = Month.JULY, day = 8)))
            moveTarget.value = JULY_2027
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertIsDisplayed()
        composeRule.onNodeWithText(CalendarHomeTestFixture.englishTitle(JULY_2027)).assertIsDisplayed()
        assertBirthdayUnderDate(dateDescription = "July 8")
    }

    @Test
    fun `TC-1260cb02-8583-42d1-9dc0-0c90ffa80bed 생일을 누르면 그 연락처의 ContactDetail 화면으로 이동한다`() {
        val birthday = birthday(name = NAME, date = july(day = 8))
        val navigatedIdList = mutableListOf<Uuid>()

        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = MutableStateFlow(listOf(birthday)),
            navigateToContactDetail = { contactId -> navigatedIdList.add(contactId) },
        )

        composeRule.onNodeWithText(BIRTHDAY_TEXT).performClick()

        navigatedIdList shouldBe listOf(birthday.contactId)
    }

    @Test
    fun `TC-cb6f457b-3630-438b-903e-a6e92d58e816 생일 조회가 실패해도 생일 없이 표시하고 공휴일 표시를 막지 않는다`() {
        val getCalendarContactBirthdayUseCase = mockk<GetCalendarContactBirthdayUseCase>()
        val errorMessage = Arb.alphanumericString(prefix = "BirthdayFetchError").next()
        every { getCalendarContactBirthdayUseCase(parameter = any()) } returns
            flowOf(Result.failure(IllegalStateException(errorMessage)))
        val fetchLunarUseCase = mockk<FetchLunarUseCase>()
        coEvery { fetchLunarUseCase(parameter = any()) } returns Result.success(emptyList())
        val birthdayViewModel =
            CalendarHomeBirthdayViewModel(fetchLunarUseCase = fetchLunarUseCase, getCalendarContactBirthdayUseCase = getCalendarContactBirthdayUseCase)
        val holiday =
            Holiday(
                name = CONSTITUTION_DAY_NAME,
                isHoliday = true,
                dateRange = july(day = 17)..july(day = 17),
            )

        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            holidayList = listOf(holiday),
            birthdayViewModel = birthdayViewModel,
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText(CONSTITUTION_DAY_NAME).assertIsDisplayed()
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
        composeRule.onAllNodes(isPopup()).assertCountEquals(0)
        composeRule.onNodeWithText(errorMessage, substring = true).assertDoesNotExist()
    }

    @Test
    fun `TC-ce299deb-8db7-4394-8913-ebf42203542c 음력 자료 동기화가 실패해도 별도 안내 없이 생일을 표시한다`() {
        val getCalendarContactBirthdayUseCase = mockk<GetCalendarContactBirthdayUseCase>()
        every { getCalendarContactBirthdayUseCase(parameter = any()) } returns
            flowOf(Result.success(listOf(birthday(name = NAME, date = july(day = 8)))))
        val errorMessage = Arb.alphanumericString(prefix = "BirthdayFetchError").next()
        val fetchLunarUseCase = mockk<FetchLunarUseCase>()
        coEvery { fetchLunarUseCase(parameter = any()) } returns
            Result.failure(IllegalStateException(errorMessage))
        val birthdayViewModel =
            CalendarHomeBirthdayViewModel(fetchLunarUseCase = fetchLunarUseCase, getCalendarContactBirthdayUseCase = getCalendarContactBirthdayUseCase)

        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            holidayList = emptyList(),
            birthdayViewModel = birthdayViewModel,
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertIsDisplayed()
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
        composeRule.onAllNodes(isPopup()).assertCountEquals(0)
        composeRule.onNodeWithText(errorMessage, substring = true).assertDoesNotExist()
    }

    @Test
    fun `캘린더에 표시된 생일은 이름과 생일임을 함께 알리는 버튼으로 알려진다`() {
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = MutableStateFlow(listOf(birthday(name = NAME, date = july(day = 8)))),
        )

        val buttonRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

        composeRule.onNodeWithContentDescription(BIRTHDAY_DESCRIPTION).assert(buttonRole)
    }

    @Test
    @Config(qualifiers = "ko")
    fun `TC-a8614352-4035-4d99-a224-82b9f3d23340 동명이인 생일은 알게 된 경로와 함께 표시한다`() {
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = MutableStateFlow(listOf(birthday(name = NAME, date = july(day = 8), nameQualifier = HOW_WE_MET))),
        )

        composeRule.onNodeWithText("🎂 $NAME($HOW_WE_MET)").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("$NAME($HOW_WE_MET) 생일").assertExists()
    }

    // 기본 화면 높이에서는 한 주에 아이템 한 줄만 보여 나머지 줄이 구성되지 않으므로, 세 줄이 모두 보이는 높이로 연다.
    @Test
    @Config(qualifiers = TALL_SCREEN_QUALIFIERS)
    fun `TC-1ecb3c5f-befa-47d8-950f-ede2abee5f36 같은 기간의 메모 제목·디데이·생일·공휴일 이름은 메모, 디데이, 생일, 공휴일 이름 순으로 놓인다`() {
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            holidayList = listOf(Holiday(name = CONSTITUTION_DAY_NAME, isHoliday = true, dateRange = july(day = 17)..july(day = 17))),
            birthdayViewModel = birthdayViewModel(birthdayListFlow = MutableStateFlow(listOf(birthday(name = NAME, date = july(day = 17))))),
            memoList = listOf(memo(title = TRIP_TITLE, date = july(day = 17))),
            ddayList = listOf(dday(title = FIRST_DDAY_TITLE, date = july(day = 17)), dday(title = SECOND_DDAY_TITLE, date = july(day = 17))),
        )
        composeRule.waitForIdle()

        (bottom(text = TRIP_TITLE) <= top(text = FIRST_DDAY_TEXT)) shouldBe true
        (bottom(text = FIRST_DDAY_TEXT) <= top(text = SECOND_DDAY_TEXT)) shouldBe true
        (bottom(text = SECOND_DDAY_TEXT) <= top(text = BIRTHDAY_TEXT)) shouldBe true
        (bottom(text = BIRTHDAY_TEXT) <= top(text = CONSTITUTION_DAY_NAME)) shouldBe true
    }

    @Test
    fun `생일과 메모 제목은 같은 주에 함께 표시된다`() {
        setCalendarHomeScreen(
            initialYearMonth = JULY_2026,
            birthdayListFlow = MutableStateFlow(listOf(birthday(name = NAME, date = july(day = 8)))),
            memoList = listOf(memo(title = TRIP_TITLE, date = july(day = 10))),
        )

        composeRule.onNodeWithText(BIRTHDAY_TEXT).assertIsDisplayed()
        composeRule.onNodeWithText(TRIP_TITLE).assertIsDisplayed()
    }

    private fun setCalendarHomeScreen(
        initialYearMonth: YearMonth,
        birthdayListFlow: StateFlow<List<CalendarContactBirthday>>,
        memoList: List<CalendarMemo> = emptyList(),
        navigateToContactDetail: (Uuid) -> Unit = {},
        moveTarget: MutableState<YearMonth?> = mutableStateOf(null),
    ) {
        setCalendarHomeScreen(
            initialYearMonth = initialYearMonth,
            holidayList = emptyList(),
            birthdayViewModel = birthdayViewModel(birthdayListFlow = birthdayListFlow),
            memoList = memoList,
            navigateToContactDetail = navigateToContactDetail,
            moveTarget = moveTarget,
        )
    }

    private fun setCalendarHomeScreen(
        initialYearMonth: YearMonth,
        holidayList: List<Holiday>,
        birthdayViewModel: CalendarHomeBirthdayViewModel,
        memoList: List<CalendarMemo> = emptyList(),
        ddayList: List<CalendarDDay> = emptyList(),
        navigateToContactDetail: (Uuid) -> Unit = {},
        moveTarget: MutableState<YearMonth?> = mutableStateOf(null),
    ) {
        val memoViewModel =
            mockk<CalendarHomeMemoViewModel>().also { viewModel ->
                every { viewModel.select(any()) } returns Unit
                every { viewModel.uiState } returns MutableStateFlow(CalendarHomeMemoUiState(memoList = memoList))
            }

        composeRule.setContent {
            val state =
                rememberCalendarHomeScaffoldState(
                    calendarState = rememberCalendarState(initialYearMonth = initialYearMonth),
                )

            LaunchedEffect(moveTarget.value) {
                moveTarget.value?.let { yearMonth -> state.calendarState.animateScrollTo(yearMonth) }
            }

            DiaryTheme {
                CalendarHomeScreen(
                    navigateToMemoDetail = {},
                    navigateToMemoAdd = {},
                    navigateToContactDetail = navigateToContactDetail,
                    navigateToFilter = {},
                    navigateToTimetable = {},
                    state = state,
                    holidayViewModel = holidayViewModel(holidayListFlow = MutableStateFlow(holidayList)),
                    memoViewModel = memoViewModel,
                    filterViewModel = filterViewModel(),
                    birthdayViewModel = birthdayViewModel,
                    weatherViewModel = weatherViewModel(),
                    syncViewModel = syncViewModel(),
                    permissionManager = rememberPermissionManager(),
                    navigateToDDayDetail = {},
                    ddayViewModel = ddayViewModel(ddayListFlow = MutableStateFlow(ddayList)),
                )
            }
        }
    }

    private fun assertBirthdayUnderDate(dateDescription: String) {
        val dateBounds = composeRule.onNodeWithContentDescription(dateDescription).fetchSemanticsNode().boundsInRoot
        val birthdayCenterX =
            composeRule
                .onNodeWithText(BIRTHDAY_TEXT)
                .fetchSemanticsNode()
                .boundsInRoot.center.x

        (birthdayCenterX in dateBounds.left..dateBounds.right) shouldBe true
    }

    private fun top(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun bottom(text: String): Dp = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot().bottom

    private fun dday(
        title: String,
        date: LocalDate,
    ): CalendarDDay = Arb.calendarDDay().next().copy(title = title, date = date, label = CalendarDDayLabel.BaseDay)

    private fun birthday(
        name: String,
        date: LocalDate,
        nameQualifier: String = "",
    ): CalendarContactBirthday = Arb.calendarContactBirthday().next().copy(name = name, nameQualifier = nameQualifier, date = date)

    private fun memo(
        title: String,
        date: LocalDate,
    ): CalendarMemo = Arb.calendarMemo(dateTime = MemoDateTime.AllDay(dateRange = date..date), title = title).next()

    private fun july(day: Int): LocalDate = LocalDate(year = 2026, month = Month.JULY, day = day)

    companion object {
        private const val TALL_SCREEN_QUALIFIERS = "w411dp-h2000dp"
        private const val NAME = "홍길동"
        private const val SUMMER_NAME = "여름"
        private const val BIRTHDAY_TEXT = "🎂 홍길동"
        private const val HOW_WE_MET = "친구 소개"
        private const val SUMMER_BIRTHDAY_TEXT = "🎂 여름"
        private const val TRIP_TITLE = "여행"
        private const val FIRST_DDAY_TITLE = "가"
        private const val SECOND_DDAY_TITLE = "나"
        private const val FIRST_DDAY_TEXT = "가 D-Day"
        private const val SECOND_DDAY_TEXT = "나 D-Day"
        private const val CONSTITUTION_DAY_NAME = "제헌절"
        private const val BIRTHDAY_DESCRIPTION = "홍길동's birthday"
        private val JULY_2026 = YearMonth(year = 2026, month = Month.JULY)
        private val JULY_2027 = YearMonth(year = 2027, month = Month.JULY)
    }
}
