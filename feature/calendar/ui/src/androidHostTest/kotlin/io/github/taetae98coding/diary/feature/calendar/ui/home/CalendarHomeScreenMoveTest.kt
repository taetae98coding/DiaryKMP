package io.github.taetae98coding.diary.feature.calendar.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.taetae98coding.diary.compose.calendar.birthday.toDateRange
import io.github.taetae98coding.diary.compose.calendar.memo.toDateRange
import io.github.taetae98coding.diary.compose.calendar.rememberCalendarState
import io.github.taetae98coding.diary.compose.permission.rememberPermissionManager
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.contact.CalendarContactBirthday
import io.github.taetae98coding.diary.core.model.dday.CalendarDDay
import io.github.taetae98coding.diary.core.model.dday.CalendarDDayLabel
import io.github.taetae98coding.diary.core.model.holiday.Holiday
import io.github.taetae98coding.diary.core.model.memo.CalendarMemo
import io.github.taetae98coding.diary.core.model.memo.MemoDateTime
import io.github.taetae98coding.diary.core.model.weather.CalendarWeather
import io.github.taetae98coding.diary.core.model.weather.CalendarWeatherReport
import io.github.taetae98coding.diary.core.model.weather.CalendarWeatherTemperature
import io.github.taetae98coding.diary.core.testing.contact.calendarContactBirthday
import io.github.taetae98coding.diary.core.testing.dday.calendarDDay
import io.github.taetae98coding.diary.core.testing.memo.calendarMemo
import io.github.taetae98coding.diary.core.testing.weather.calendarWeather
import io.github.taetae98coding.diary.domain.memo.usecase.GetCalendarMemoUseCase
import io.github.taetae98coding.diary.domain.memo.usecase.MoveMemoUseCase
import io.github.taetae98coding.diary.feature.calendar.ui.home.memo.CALENDAR_HOME_MOVE_GHOST_TEST_TAG
import io.github.taetae98coding.diary.feature.calendar.ui.home.memo.CalendarHomeMemoUiState
import io.github.taetae98coding.diary.feature.calendar.ui.home.memo.CalendarHomeMemoViewModel
import io.github.taetae98coding.diary.feature.calendar.ui.resetAndroidUiDispatcher
import io.github.taetae98coding.diary.feature.timetable.api.CalendarTimetableNavKey
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.maps.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.uuid.Uuid

@RunWith(RobolectricTestRunner::class)
class CalendarHomeScreenMoveTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val movedList = mutableListOf<Triple<Uuid, MemoDateTime, LocalDateRange>>()

    @Before
    fun resetUiDispatcher() {
        resetAndroidUiDispatcher()
    }

    @Test
    fun `TC-1f1b2cd2-aed7-4fdd-bcbf-8b158982e3cb 메모 제목을 길게 누르면 메모 이동이 시작되고 날짜 기간 선택은 시작되지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))

        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        capturedState?.calendarSelectState?.dateRange.shouldBeNull()
        performUp()
    }

    @Test
    fun `TC-5fc067c9-d50f-40c0-9f27-bcb4895fbb0f 아이템이 없는 날짜 칸에서 길게 누르면 기존과 같이 날짜 기간 선택이 시작된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        performLongPress(dayCenter(day = 8))

        capturedState?.calendarSelectState?.dateRange shouldBe july(day = 8)..july(day = 8)
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
        performUp()
    }

    @Test
    fun `TC-9a27b012-7a38-4958-b1a1-f3ba32ce4611 여러 주에 나뉜 조각 어느 것에서 시작해도 같은 메모의 이동이 시작된다`() {
        val memo = memo(title = TRIP_TITLE, start = july(day = 15), endInclusive = july(day = 22))
        setCalendarHomeScreen(memoListFlow = MutableStateFlow(listOf(memo)))
        composeRule.onAllNodesWithText(TRIP_TITLE).assertCountEquals(2)

        performLongPress(memoPressPosition(title = TRIP_TITLE, day = 20, pieceIndex = 1))
        performMoveTo(dayCenter(day = 21))
        performUp()

        movedList shouldBe listOf(Triple(memo.id, memo.dateTime, july(day = 16)..july(day = 23)))
    }

    @Test
    fun `TC-a1f4d97b-5997-4dea-982a-e8083ce4689b 드래그로 가리키는 날짜를 바꾸면 옮겨질 기간이 즉시 갱신된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))

        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.toDateRange shouldBe july(day = 21)..july(day = 23)
        performUp()
    }

    @Test
    fun `TC-b3114dcd-00d6-4204-ad3f-746a02407d8e 이동을 완료하면 날짜 차이만큼 옮겨진 기간이 반영된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val movedDateRange = july(day = 21)..july(day = 23)
        val storedMemoFlow = MutableStateFlow(Result.success(listOf(memo)))
        val moveMemoUseCase = mockk<MoveMemoUseCase>()
        coEvery { moveMemoUseCase(parameter = any()) } answers {
            val parameter = firstArg<MoveMemoUseCase.Parameter>()
            storedMemoFlow.value = Result.success(listOf(memo.copy(dateTime = MemoDateTime.AllDay(dateRange = parameter.toDateRange))))
            Result.success(Unit)
        }
        val getCalendarMemoUseCase = mockk<GetCalendarMemoUseCase>()
        every { getCalendarMemoUseCase(parameter = any()) } returns storedMemoFlow
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(emptyList()),
            memoViewModel =
                CalendarHomeMemoViewModel(
                    getCalendarMemoUseCase = getCalendarMemoUseCase,
                    moveMemoUseCase = moveMemoUseCase,
                ),
        )
        composeRule.onAllNodesWithText(MEETING_TITLE).assertCountEquals(1)

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        performUp()

        coVerify(exactly = 1) {
            moveMemoUseCase(
                parameter = MoveMemoUseCase.Parameter(id = memo.id, fromDateTime = memo.dateTime, toDateRange = movedDateRange),
            )
        }
        composeRule.onAllNodesWithText(MEETING_TITLE).assertCountEquals(1)
        val bounds =
            composeRule
                .onNodeWithText(MEETING_TITLE)
                .fetchSemanticsNode()
                .boundsInRoot
        // 바뀐 기간의 가운데인 7월 22일 칸에 걸쳐 있고, 원래 기간이 있던 7월 14일의 주 줄보다 아래에 놓인다.
        val movedCenter = dayCenter(day = 22)
        (bounds.left < movedCenter.x && movedCenter.x < bounds.right) shouldBe true
        (dayCenter(day = 14).y < movedCenter.y && movedCenter.y < bounds.center.y) shouldBe true
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    @Test
    fun `TC-72b76d95-8983-4f64-95a2-6ca01d9dc6b5 이동을 시작한 날짜와 같은 날짜에서 완료하면 메모가 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        setCalendarHomeScreen(memoListFlow = MutableStateFlow(listOf(memo)))
        val boundsBeforeMove = composeRule.onNodeWithText(MEETING_TITLE).fetchSemanticsNode().boundsInRoot

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performUp()

        movedList shouldBe emptyList()
        composeRule.onAllNodesWithText(MEETING_TITLE).assertCountEquals(1)
        composeRule.onNodeWithText(MEETING_TITLE).fetchSemanticsNode().boundsInRoot shouldBe boundsBeforeMove
    }

    @Test
    fun `TC-2878d451-5ea4-4917-a22d-1cdbdb446c94 시스템이 조작을 끊으면 이동이 취소되고 기간이 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        performCancel()

        movedList shouldBe emptyList()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
    }

    @Test
    fun `TC-2878d451-5ea4-4917-a22d-1cdbdb446c94 이동 중 캘린더 상태가 새로 만들어지면 이동이 취소되고 기간이 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var calendarStateGeneration by mutableStateOf(0)
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            calendarStateGeneration = { calendarStateGeneration },
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        val movingState = capturedState?.calendarState?.moveState
        composeRule.runOnIdle { calendarStateGeneration++ }
        composeRule.waitForIdle()

        movedList shouldBe emptyList()
        movingState?.moving.shouldBeNull()
        performUp()
        movedList shouldBe emptyList()
    }

    @Test
    fun `TC-8b61394a-25d0-4763-b243-98bc3f3c3beb 화면이 재생성되면 이동 중 표시가 남지 않고 기간이 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val restorationTester = StateRestorationTester(composeRule)
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            restorationTester = restorationTester,
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        movedList shouldBe emptyList()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
    }

    @Test
    fun `TC-2878d451-5ea4-4917-a22d-1cdbdb446c94 앱이 백그라운드로 이동해 조작이 끊기면 이동이 취소되고 기간이 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val registry = SaveableStateRegistry(restoredValues = null) { true }
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            saveableStateRegistry = registry,
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        composeRule.runOnIdle { registry.performSave() }
        performCancel()

        movedList shouldBe emptyList()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
    }

    @Test
    fun `TC-2878d451-5ea4-4917-a22d-1cdbdb446c94 다른 화면이 위에 나타나 조작이 끊기면 이동이 취소되고 기간이 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var isOverlayShown by mutableStateOf(false)
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            isOverlayShown = { isOverlayShown },
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        // 다른 화면이 위에 나타나면 캘린더는 구성에 남은 채 진행 중이던 제스처만 끊긴다.
        composeRule.runOnIdle { isOverlayShown = true }
        composeRule.waitForIdle()
        performCancel()

        movedList shouldBe emptyList()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
    }

    @Test
    fun `TC-2878d451-5ea4-4917-a22d-1cdbdb446c94 화면을 벗어나면 이동이 취소되고 기간이 바뀌지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var isShown by mutableStateOf(true)
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            isShown = { isShown },
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        composeRule.runOnIdle { isShown = false }
        composeRule.waitForIdle()

        movedList shouldBe emptyList()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
    }

    @Test
    fun `TC-0ea3f688-901f-4716-ace5-d65c30b61744 이동 중 달 이동으로 옮겨질 기간이 달라지면 추가 촉각 피드백을 받는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val hapticFeedback = mockk<HapticFeedback>(relaxed = true)
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            hapticFeedback = hapticFeedback,
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        composeRule.mainClock.autoAdvance = false
        performMove(Offset(x = rootWidth() - 1F, y = pressPosition.y))
        // 가장자리로 옮기는 드래그 자체의 기간 변경 피드백은 빼고 달 이동으로 인한 피드백만 센다.
        clearMocks(hapticFeedback, answers = false)
        // 2026년 8월 화면에서 포인터 위치(셋째 주 토요일)의 날짜는 8월 15일이므로 7월 15일에서 31일을 옮긴 기간이 된다.
        advanceTimeUntil {
            capturedState
                ?.calendarState
                ?.moveState
                ?.moving
                ?.toDateRange == august(day = 14)..august(day = 16)
        }

        capturedState?.calendarState?.currentYearMonth shouldBe AUGUST_2026
        verify(exactly = 1) { hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
        performUpAndSettle()
    }

    @Test
    fun `TC-ac40ed6d-753d-4f36-8523-7c488476d434 메모 이동을 시작하면 촉각 피드백을 받는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val hapticFeedback = mockk<HapticFeedback>(relaxed = true)
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            hapticFeedback = hapticFeedback,
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))

        verify(exactly = 1) { hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress) }
        performUp()
    }

    @Test
    fun `TC-898b3418-48fb-48cd-b47e-88e8ad3aafa4 드래그로 옮겨질 기간이 달라지면 추가 촉각 피드백을 받는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val hapticFeedback = mockk<HapticFeedback>(relaxed = true)
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            hapticFeedback = hapticFeedback,
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        clearMocks(hapticFeedback, answers = false)

        performMoveTo(dayCenter(day = 16))

        verify(exactly = 1) { hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
        performUp()
    }

    @Test
    fun `TC-5721518a-4dbd-4434-9d70-b38fd92db1be 드래그해도 옮겨질 기간이 그대로이면 추가 촉각 피드백을 받지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val hapticFeedback = mockk<HapticFeedback>(relaxed = true)
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            hapticFeedback = hapticFeedback,
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        clearMocks(hapticFeedback, answers = false)

        performMoveTo(pressPosition + Offset(x = 2F, y = 0F))

        verify(exactly = 0) { hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
        performUp()
    }

    @Test
    fun `TC-ca9b5b21-578a-4898-9271-adce542ac2e8 이동 중 오른쪽 가장자리 영역에 머무르면 다음 달로 이동하고 메모 이동이 유지된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        composeRule.mainClock.autoAdvance = false
        performMove(Offset(x = rootWidth() - 1F, y = pressPosition.y))
        // 2026년 8월 화면에서 포인터 위치(셋째 주 토요일)의 날짜는 8월 15일이므로 7월 15일에서 31일을 옮긴 기간이 된다.
        val expectedDateRange = august(day = 14)..august(day = 16)
        advanceTimeUntil {
            capturedState
                ?.calendarState
                ?.moveState
                ?.moving
                ?.toDateRange == expectedDateRange
        }

        capturedState?.calendarState?.currentYearMonth shouldBe AUGUST_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id

        performUpAndSettle()
        movedList shouldBe listOf(Triple(memo.id, memo.dateTime, expectedDateRange))
    }

    @Test
    fun `TC-c545accb-63f2-4662-a6b1-714fcb2b5a0c 이동 중 가장자리 영역에 머무는 동안 달 이동이 반복된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        composeRule.mainClock.autoAdvance = false
        performMove(Offset(x = rootWidth() - 1F, y = pressPosition.y))
        advanceTimeUntil { capturedState?.calendarState?.currentYearMonth == AUGUST_2026 }
        // 2026년 9월 화면에서 포인터 위치(셋째 주 토요일)의 날짜는 9월 19일이므로 7월 15일에서 66일을 옮긴 기간이 된다.
        val expectedDateRange = september(day = 18)..september(day = 20)
        advanceTimeUntil {
            capturedState
                ?.calendarState
                ?.moveState
                ?.moving
                ?.toDateRange == expectedDateRange
        }

        capturedState?.calendarState?.currentYearMonth shouldBe SEPTEMBER_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performUpAndSettle()
    }

    @Test
    fun `TC-b82d1ffa-84b8-40d4-a17e-001422f8ca19 가장자리 영역 밖에서는 이동을 위한 드래그로 달이 이동하지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 17))
        composeRule.mainClock.advanceTimeBy(IDLE_WAIT_MILLIS)

        capturedState?.calendarState?.currentYearMonth shouldBe JULY_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performUp()
    }

    @Test
    fun `TC-f708b40a-66eb-4c3a-a10d-02e536092758 이동 중 왼쪽 가장자리 영역에 머무르면 이전 달로 이동하고 메모 이동이 유지된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        composeRule.mainClock.autoAdvance = false
        performMove(Offset(x = 1F, y = pressPosition.y))
        // 2026년 6월 화면에서 포인터 위치(셋째 주 일요일)의 날짜는 6월 14일이므로 7월 15일에서 31일을 앞당긴 기간이 된다.
        val expectedDateRange = june(day = 13)..june(day = 15)
        advanceTimeUntil {
            capturedState
                ?.calendarState
                ?.moveState
                ?.moving
                ?.toDateRange == expectedDateRange
        }

        capturedState?.calendarState?.currentYearMonth shouldBe JUNE_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performUpAndSettle()
    }

    @Test
    fun `TC-484aef02-5606-47dc-a542-3c24a3b95f02 드래그하는 동안 다른 경로로 기간이 바뀌어도 이동 시작 시점의 기간을 기준으로 완료를 전달한다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val memoListFlow = MutableStateFlow(listOf(memo))
        setCalendarHomeScreen(memoListFlow = memoListFlow)

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))

        memoListFlow.value = listOf(memo.copy(dateTime = MemoDateTime.AllDay(dateRange = july(day = 1)..july(day = 2))))
        composeRule.waitForIdle()

        performMoveTo(dayCenter(day = 22))
        performUp()

        movedList shouldBe listOf(Triple(memo.id, memo.dateTime, july(day = 21)..july(day = 23)))
    }

    @Test
    fun `TC-fea6de20-9f70-4ad9-baa0-412e6fc7e41f 이동 범위를 벗어나는 방향으로는 달이 이동하지 않고 메모 이동이 유지된다`() {
        val memo =
            memo(
                title = MEETING_TITLE,
                start = firstYearJanuary(day = 14),
                endInclusive = firstYearJanuary(day = 16),
            )
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            initialYearMonth = FIRST_YEAR_MONTH,
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        composeRule.mainClock.autoAdvance = false
        performMove(Offset(x = 1F, y = pressPosition.y))
        composeRule.mainClock.advanceTimeBy(IDLE_WAIT_MILLIS)

        capturedState?.calendarState?.currentYearMonth shouldBe FIRST_YEAR_MONTH
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performUpAndSettle()
    }

    @Test
    fun `TC-d0132fd7-3f13-49ca-93bc-612aae47d2a6 이웃 달에 속한 날짜 칸으로 완료하면 실제 날짜 그대로 반영된다`() {
        val memo = memo(title = MEETING_TITLE, start = june(day = 23), endInclusive = june(day = 24))
        setCalendarHomeScreen(
            initialYearMonth = JUNE_2026,
            memoListFlow = MutableStateFlow(listOf(memo)),
        )
        composeRule.onAllNodes(CalendarHomeTestFixture.dateCell(day = 2)).assertCountEquals(2)

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 23))
        performMoveTo(dayCenter(day = 2, index = 1))
        performUp()

        movedList shouldBe listOf(Triple(memo.id, memo.dateTime, july(day = 2)..july(day = 3)))
    }

    @Test
    fun `TC-559372ab-af93-4be5-9843-e3d8c81baba3 캘린더 밖으로 드래그해 완료하면 가장 가까운 날짜 칸을 기준으로 반영된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        setCalendarHomeScreen(memoListFlow = MutableStateFlow(listOf(memo)))
        val start = memoPressPosition(title = MEETING_TITLE, day = 15)

        performLongPress(start)
        performMoveTo(Offset(x = start.x, y = rootHeight() + BELOW_CALENDAR_DISTANCE))
        performUp()

        movedList shouldBe listOf(Triple(memo.id, memo.dateTime, august(day = 4)..august(day = 6)))
    }

    @Test
    fun `TC-576336d9-dffa-44e3-baea-39fbb5731d8b 이동 중 다른 손가락으로 왼쪽으로 스와이프하면 다음 달로 이동하고 메모 이동이 유지된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(monthSwipeDelta(direction = -1))

        capturedState?.calendarState?.currentYearMonth shouldBe AUGUST_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.toDateRange shouldBe august(day = 11)..august(day = 13)
        performSecondaryUp()
        performUp()
    }

    @Test
    fun `TC-b6890b14-a012-41d4-a29f-840dba2f2e0d 스와이프한 손가락을 떼도 메모 이동이 이어지고 메모를 누른 손가락을 떼면 반영된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(monthSwipeDelta(direction = -1))
        performSecondaryUp()

        capturedState?.calendarState?.currentYearMonth shouldBe AUGUST_2026

        performMoveTo(dayCenter(day = 5))
        performUp()

        movedList shouldBe listOf(Triple(memo.id, memo.dateTime, august(day = 4)..august(day = 6)))
    }

    @Test
    fun `TC-159de65c-6255-4be1-9cb5-dca2982c36f1 이동 중 다른 손가락으로 오른쪽으로 스와이프하면 이전 달로 이동한다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(monthSwipeDelta(direction = 1))

        capturedState?.calendarState?.currentYearMonth shouldBe JUNE_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performSecondaryUp()
        performUp()
    }

    @Test
    fun `TC-06ba0904-ea09-4d4c-8977-42dd082f42e2 한 번 누른 손가락의 스와이프로는 한 달만 이동한다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(monthSwipeDelta(direction = -1))
        performSecondaryMoveBy(monthSwipeDelta(direction = -1))

        capturedState?.calendarState?.currentYearMonth shouldBe AUGUST_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performSecondaryUp()
        performUp()
    }

    @Test
    fun `TC-b716d1c6-e282-4c25-a95e-6bc00b9e51cd 이동 중 다른 손가락으로 세로로 움직여도 달이 이동하지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(monthSwipeDelta(direction = -1).let { delta -> Offset(x = 0F, y = delta.x) })

        capturedState?.calendarState?.currentYearMonth shouldBe JULY_2026
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performSecondaryUp()
        performUp()
    }

    @Test
    @Config(qualifiers = TALL_SCREEN_QUALIFIERS)
    fun `TC-917ab40e-77fa-4e45-997a-6d6a966d3f8d 이동 중 다른 손가락으로 아이템 영역을 움직여도 아이템 영역이 스크롤되지 않는다`() {
        val memoList = filledWeekMemoList()
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(memoList),
            onState = { capturedState = it },
        )
        val movingTitle = topFilledMemoTitle()

        val pressPosition = memoPressPosition(title = movingTitle, day = 6)
        performLongPress(pressPosition)
        val initialFilledMemoTopMap = filledMemoTopMap(exceptTitle = movingTitle)
        performSecondaryDown(Offset(x = dayCenter(day = 10).x, y = pressPosition.y))
        repeat(ITEM_DRAG_STEP_COUNT) { performSecondaryMoveBy(itemDragStep()) }

        initialFilledMemoTopMap.shouldNotBeEmpty()
        filledMemoTopMap(exceptTitle = movingTitle) shouldBe initialFilledMemoTopMap
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memoList.first { memo -> memo.title == movingTitle }.id
        performSecondaryUp()
        performUp()
    }

    @Test
    @Config(qualifiers = TALL_SCREEN_QUALIFIERS)
    fun `TC-ce96d89f-83e2-41be-a791-cfef84c780d7 이동하는 손가락을 위아래로 움직여도 아이템 영역이 스크롤되지 않는다`() {
        val memoList = filledWeekMemoList()
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(memoList),
            onState = { capturedState = it },
        )
        val movingTitle = topFilledMemoTitle()

        val pressPosition = memoPressPosition(title = movingTitle, day = 6)
        performLongPress(pressPosition)
        val initialFilledMemoTopMap = filledMemoTopMap(exceptTitle = movingTitle)
        // 이동하는 손가락이 같은 주 안에 머물도록 첫 아이템 줄에서 그 위의 날짜 숫자 쪽으로만 끌어 올린다.
        repeat(ITEM_DRAG_STEP_COUNT) { step ->
            performMoveTo(pressPosition + Offset(x = 0F, y = -memoRowHeight(title = movingTitle) * (step + 1) / ITEM_DRAG_STEP_COUNT))
        }

        initialFilledMemoTopMap.shouldNotBeEmpty()
        filledMemoTopMap(exceptTitle = movingTitle) shouldBe initialFilledMemoTopMap
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memoList.first { memo -> memo.title == movingTitle }.id
        performUp()
    }

    // 위 두 케이스가 스크롤되지 않음을 확인하는 이동이 메모 이동 중이 아닐 때는 실제로 아이템 영역을 스크롤하는지 확인한다.
    @Test
    @Config(qualifiers = TALL_SCREEN_QUALIFIERS)
    fun `메모 이동 중이 아니면 같은 세로 이동으로 아이템 영역이 스크롤된다`() {
        setCalendarHomeScreen(memoListFlow = MutableStateFlow(filledWeekMemoList()))
        val pressTitle = topFilledMemoTitle()

        val initialFilledMemoTopMap = filledMemoTopMap(exceptTitle = null)
        composeRule.onRoot().performTouchInput { down(memoPressPosition(title = pressTitle, day = 10)) }
        repeat(ITEM_DRAG_STEP_COUNT) { composeRule.onRoot().performTouchInput { moveBy(itemDragStep()) } }
        performUp()

        filledMemoTopMap(exceptTitle = null) shouldNotBe initialFilledMemoTopMap
    }

    @Test
    fun `TC-2b1d4867-3f02-4491-8a2b-c8f1f8400bf9 가장자리 영역 안에서 이동을 시작하면 곧바로 달 이동이 시작된다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 18), endInclusive = july(day = 18))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )
        val memoBounds = composeRule.onNodeWithText(MEETING_TITLE).fetchSemanticsNode().boundsInRoot
        val start = Offset(x = memoBounds.right - 1F, y = memoBounds.center.y)

        // 가장자리에서 길게 누르면 달 이동이 곧바로 반복되어 idle 상태가 되지 않으므로, 클록을 직접 진행해 길게 누르기를 인식시킨다.
        composeRule.mainClock.autoAdvance = false
        var longPressTimeoutMillis = 0L
        composeRule.onRoot().performTouchInput {
            down(start)
            longPressTimeoutMillis = viewConfiguration.longPressTimeoutMillis
        }
        composeRule.mainClock.advanceTimeBy(longPressTimeoutMillis + LONG_PRESS_MARGIN_MILLIS)

        // 2026년 8월 화면에서 포인터 위치(셋째 주 토요일)의 날짜는 8월 15일이다.
        advanceTimeUntil {
            val calendarState = capturedState?.calendarState

            calendarState?.currentYearMonth == AUGUST_2026 &&
                calendarState.moveState.moving?.toDateRange == august(day = 15)..august(day = 15)
        }
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performUpAndSettle()
    }

    @Test
    fun `TC-4bcd39c8-f726-463f-85ac-fd8e11343187 날짜 기간 선택 중에는 다른 손가락의 스와이프로 달이 이동하지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = dayCenter(day = 8)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(Offset(x = -rootWidth() * PAGE_CROSSING_RATIO, y = 0F))

        capturedState?.calendarState?.currentYearMonth shouldBe JULY_2026
        capturedState?.calendarSelectState?.dateRange shouldBe july(day = 8)..july(day = 8)
        performSecondaryUp()
        performUp()
    }

    @Test
    fun `TC-fea6de20-9f70-4ad9-baa0-412e6fc7e41f 이동 범위를 벗어나는 방향으로 스와이프해도 달이 이동하지 않고 메모 이동이 유지된다`() {
        val memo =
            memo(
                title = MEETING_TITLE,
                start = firstYearJanuary(day = 14),
                endInclusive = firstYearJanuary(day = 16),
            )
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            initialYearMonth = FIRST_YEAR_MONTH,
            memoListFlow = MutableStateFlow(listOf(memo)),
            onState = { capturedState = it },
        )

        val pressPosition = memoPressPosition(title = MEETING_TITLE, day = 15)
        performLongPress(pressPosition)
        performSecondaryDown(secondaryPosition(pressPosition))
        performSecondaryMoveBy(monthSwipeDelta(direction = 1))

        capturedState?.calendarState?.currentYearMonth shouldBe FIRST_YEAR_MONTH
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            ?.key shouldBe memo.id
        performSecondaryUp()
        performUp()
    }

    @Test
    fun `이동이 진행되는 동안 모든 조각의 고스트 아이템이 함께 표시되고 완료하면 사라진다`() {
        val memo = memo(title = TRIP_TITLE, start = july(day = 15), endInclusive = july(day = 22))
        setCalendarHomeScreen(memoListFlow = MutableStateFlow(listOf(memo)))
        composeRule.onAllNodesWithText(TRIP_TITLE).assertCountEquals(PIECE_COUNT)

        performLongPress(memoPressPosition(title = TRIP_TITLE, day = 16))
        composeRule.onAllNodesWithTag(CALENDAR_HOME_MOVE_GHOST_TEST_TAG).assertCountEquals(GHOST_COUNT)

        performUp()
        composeRule.onAllNodesWithTag(CALENDAR_HOME_MOVE_GHOST_TEST_TAG).assertCountEquals(0)
        composeRule.onAllNodesWithText(TRIP_TITLE).assertCountEquals(PIECE_COUNT)
    }

    @Test
    fun `이동하는 동안 고스트 아이템은 화면 낭독 도구에 메모 제목을 더 알리지 않는다`() {
        val memo = memo(title = TRIP_TITLE, start = july(day = 15), endInclusive = july(day = 22))
        setCalendarHomeScreen(memoListFlow = MutableStateFlow(listOf(memo)))

        performLongPress(memoPressPosition(title = TRIP_TITLE, day = 16))

        composeRule.onAllNodesWithTag(CALENDAR_HOME_MOVE_GHOST_TEST_TAG).assertCountEquals(GHOST_COUNT)
        composeRule.onAllNodesWithText(TRIP_TITLE).assertCountEquals(PIECE_COUNT)
        composeRule.onAllNodesWithText(TRIP_TITLE, useUnmergedTree = true).assertCountEquals(PIECE_COUNT)
        performUp()
    }

    @Test
    fun `이동 중에 메모 표시가 갱신되어도 고스트 아이템은 이동을 시작한 시점의 구성을 유지한다`() {
        val memo = memo(title = TRIP_TITLE, start = july(day = 15), endInclusive = july(day = 22))
        val memoListFlow = MutableStateFlow(listOf(memo))
        setCalendarHomeScreen(memoListFlow = memoListFlow)

        performLongPress(memoPressPosition(title = TRIP_TITLE, day = 16))
        composeRule.runOnIdle { memoListFlow.value = emptyList() }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag(CALENDAR_HOME_MOVE_GHOST_TEST_TAG).assertCountEquals(GHOST_COUNT)
        performUp()
        composeRule.onAllNodesWithTag(CALENDAR_HOME_MOVE_GHOST_TEST_TAG).assertCountEquals(0)
    }

    @Test
    fun `TC-f7258c37-0aa6-4e8a-93e5-57141acb0444 공휴일 이름 위에서 길게 누르면 날짜 기간 선택이 시작되고 검색 결과는 열리지 않는다`() {
        val uriHandler = mockk<UriHandler>(relaxed = true)
        val memoAddList = mutableListOf<LocalDateRange>()
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16)))),
            holidayList = listOf(Holiday(name = CONSTITUTION_DAY_NAME, isHoliday = true, dateRange = july(day = 17)..july(day = 17))),
            uriHandler = uriHandler,
            navigateToMemoAdd = memoAddList::add,
            onState = { capturedState = it },
        )

        performLongPress(itemPressPosition(text = CONSTITUTION_DAY_NAME, day = 17))

        capturedState?.calendarSelectState?.dateRange shouldBe july(day = 17)..july(day = 17)
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
        performUp()
        memoAddList shouldBe listOf(july(day = 17)..july(day = 17))
        verify(exactly = 0) { uriHandler.openUri(any()) }
        movedList.shouldBeEmpty()
    }

    @Test
    fun `TC-f7258c37-0aa6-4e8a-93e5-57141acb0444 생일 위에서 길게 누르면 날짜 기간 선택이 시작되고 ContactDetail 화면으로 이동하지 않는다`() {
        val contactDetailList = mutableListOf<Uuid>()
        val memoAddList = mutableListOf<LocalDateRange>()
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16)))),
            birthdayList = listOf(Arb.calendarContactBirthday().next().copy(name = BIRTHDAY_NAME, nameQualifier = "", date = july(day = 8))),
            navigateToContactDetail = contactDetailList::add,
            navigateToMemoAdd = memoAddList::add,
            onState = { capturedState = it },
        )

        performLongPress(itemPressPosition(text = BIRTHDAY_TEXT, day = 8))

        capturedState?.calendarSelectState?.dateRange shouldBe july(day = 8)..july(day = 8)
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
        performUp()
        memoAddList shouldBe listOf(july(day = 8)..july(day = 8))
        contactDetailList.shouldBeEmpty()
        movedList.shouldBeEmpty()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `TC-f7258c37-0aa6-4e8a-93e5-57141acb0444 날씨 위에서 길게 누르면 날짜 기간 선택이 시작되고 검색 결과는 열리지 않는다`() {
        val uriHandler = mockk<UriHandler>(relaxed = true)
        val memoAddList = mutableListOf<LocalDateRange>()
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(listOf(memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16)))),
            weatherList =
                listOf(
                    Arb
                        .calendarWeather(
                            date = july(day = 21),
                            temperature = CalendarWeatherTemperature.MinMax(min = 17.8, max = 28.2),
                            descriptionList = listOf(SUNNY_DESCRIPTION),
                        ).next(),
                ),
            uriHandler = uriHandler,
            navigateToMemoAdd = memoAddList::add,
            onState = { capturedState = it },
        )

        performLongPress(itemPressPosition(text = WEATHER_TEMPERATURE_TEXT, day = 21))

        capturedState?.calendarSelectState?.dateRange shouldBe july(day = 21)..july(day = 21)
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
        performUp()
        memoAddList shouldBe listOf(july(day = 21)..july(day = 21))
        verify(exactly = 0) { uriHandler.openUri(any()) }
        movedList.shouldBeEmpty()
    }

    @Test
    fun `TC-747432fc-ca4a-43b1-b545-c57947db869c 디데이 위에서 길게 누르면 아무 동작도 시작되지 않는다`() {
        val dday = Arb.calendarDDay().next().copy(title = EXAM_TITLE, date = july(day = 15), label = CalendarDDayLabel.BaseDay)
        val memoAddList = mutableListOf<LocalDateRange>()
        val ddayDetailList = mutableListOf<Uuid>()
        val timetableList = mutableListOf<CalendarTimetableNavKey>()
        var capturedState: CalendarHomeScaffoldState? = null
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(emptyList()),
            ddayList = listOf(dday),
            navigateToMemoAdd = memoAddList::add,
            navigateToDDayDetail = ddayDetailList::add,
            navigateToTimetable = timetableList::add,
            onState = { capturedState = it },
        )
        val pressPosition = itemPressPosition(text = EXAM_DDAY_TEXT, day = 15)

        performLongPress(pressPosition)
        capturedState?.calendarSelectState?.dateRange.shouldBeNull()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
        performMoveTo(Offset(x = dayCenter(day = 17).x, y = pressPosition.y))
        capturedState?.calendarSelectState?.dateRange.shouldBeNull()
        capturedState
            ?.calendarState
            ?.moveState
            ?.moving
            .shouldBeNull()
        performUp()

        memoAddList.shouldBeEmpty()
        ddayDetailList.shouldBeEmpty()
        timetableList.shouldBeEmpty()
        movedList.shouldBeEmpty()
        capturedState?.calendarSelectState?.dateRange.shouldBeNull()
        composeRule.onAllNodesWithText(EXAM_DDAY_TEXT).assertCountEquals(1)
        isItemUnderDay(text = EXAM_DDAY_TEXT, day = 15) shouldBe true
    }

    @Test
    fun `TC-6e98ce37-5a22-4e13-8965-bda526b869a6 저장에 실패하면 원래 기간으로 표시되고 오류 안내가 표시되지 않는다`() {
        val memo = memo(title = MEETING_TITLE, start = july(day = 14), endInclusive = july(day = 16))
        val moveMemoUseCase = mockk<MoveMemoUseCase>()
        coEvery { moveMemoUseCase(parameter = any()) } returns Result.failure(IllegalStateException(Arb.string().next()))
        val getCalendarMemoUseCase = mockk<GetCalendarMemoUseCase>()
        every { getCalendarMemoUseCase(parameter = any()) } returns flowOf(Result.success(listOf(memo)))
        setCalendarHomeScreen(
            memoListFlow = MutableStateFlow(emptyList()),
            memoViewModel =
                CalendarHomeMemoViewModel(
                    getCalendarMemoUseCase = getCalendarMemoUseCase,
                    moveMemoUseCase = moveMemoUseCase,
                ),
        )
        composeRule.onAllNodesWithText(MEETING_TITLE).assertCountEquals(1)

        performLongPress(memoPressPosition(title = MEETING_TITLE, day = 15))
        performMoveTo(dayCenter(day = 22))
        performUp()

        coVerify(exactly = 1) { moveMemoUseCase(parameter = any()) }
        composeRule.onAllNodesWithText(MEETING_TITLE).assertCountEquals(1)
        val bounds =
            composeRule
                .onNodeWithText(MEETING_TITLE)
                .fetchSemanticsNode()
                .boundsInRoot
        // 원래 기간의 첫날인 7월 14일 칸에 걸쳐 있고, 옮기려던 7월 21일이 있는 다음 주 줄보다 위에 남아 있다.
        val originalStart = dayCenter(day = 14)
        (bounds.left < originalStart.x && originalStart.x < bounds.right) shouldBe true
        (originalStart.y < bounds.center.y && bounds.center.y < dayCenter(day = 21).y) shouldBe true
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    private fun setCalendarHomeScreen(
        memoListFlow: StateFlow<List<CalendarMemo>>,
        initialYearMonth: YearMonth = JULY_2026,
        hapticFeedback: HapticFeedback? = null,
        restorationTester: StateRestorationTester? = null,
        holidayList: List<Holiday> = emptyList(),
        birthdayList: List<CalendarContactBirthday> = emptyList(),
        weatherList: List<CalendarWeather> = emptyList(),
        uriHandler: UriHandler? = null,
        navigateToMemoAdd: (LocalDateRange) -> Unit = {},
        navigateToContactDetail: (Uuid) -> Unit = {},
        ddayList: List<CalendarDDay> = emptyList(),
        navigateToDDayDetail: (Uuid) -> Unit = {},
        navigateToTimetable: (CalendarTimetableNavKey) -> Unit = {},
        memoViewModel: CalendarHomeMemoViewModel? = null,
        saveableStateRegistry: SaveableStateRegistry? = null,
        isShown: () -> Boolean = { true },
        isOverlayShown: () -> Boolean = { false },
        calendarStateGeneration: () -> Int = { 0 },
        onState: (CalendarHomeScaffoldState) -> Unit = {},
    ) {
        val holidayViewModel = holidayViewModel(holidayListFlow = MutableStateFlow(holidayList))
        val birthdayViewModel = birthdayViewModel(birthdayListFlow = MutableStateFlow(birthdayList))
        val weatherViewModel =
            weatherViewModel(weatherReportFlow = MutableStateFlow(CalendarWeatherReport(weatherList = weatherList)))
        val mockMemoViewModel =
            memoViewModel ?: mockk<CalendarHomeMemoViewModel>().also { viewModel ->
                every { viewModel.select(any()) } returns Unit
                every { viewModel.uiState } returns memoListFlow.mapState { memoList -> CalendarHomeMemoUiState(memoList = memoList) }
                every { viewModel.move(id = any(), fromDateTime = any(), toDateRange = any()) } answers {
                    movedList += Triple(firstArg(), secondArg(), thirdArg())
                }
            }

        val setContent: (@Composable () -> Unit) -> Unit =
            restorationTester?.let { tester -> { content -> tester.setContent(content) } } ?: composeRule::setContent

        setContent {
            CompositionLocalProvider(LocalSaveableStateRegistry provides (saveableStateRegistry ?: LocalSaveableStateRegistry.current)) {
                CalendarHomeScreenContent(
                    initialYearMonth = initialYearMonth,
                    hapticFeedback = hapticFeedback,
                    uriHandler = uriHandler,
                    isShown = isShown,
                    isOverlayShown = isOverlayShown,
                    calendarStateGeneration = calendarStateGeneration,
                    onState = onState,
                ) { state ->
                    CalendarHomeScreen(
                        navigateToMemoDetail = {},
                        navigateToMemoAdd = navigateToMemoAdd,
                        navigateToContactDetail = navigateToContactDetail,
                        birthdayViewModel = birthdayViewModel,
                        navigateToFilter = {},
                        navigateToTimetable = navigateToTimetable,
                        state = state,
                        holidayViewModel = holidayViewModel,
                        memoViewModel = mockMemoViewModel,
                        filterViewModel = filterViewModel(),
                        weatherViewModel = weatherViewModel,
                        syncViewModel = syncViewModel(),
                        permissionManager = rememberPermissionManager(),
                        navigateToDDayDetail = navigateToDDayDetail,
                        ddayViewModel = ddayViewModel(ddayListFlow = MutableStateFlow(ddayList)),
                    )
                }
            }
        }
    }

    @Composable
    private fun CalendarHomeScreenContent(
        initialYearMonth: YearMonth,
        hapticFeedback: HapticFeedback?,
        uriHandler: UriHandler?,
        isShown: () -> Boolean,
        isOverlayShown: () -> Boolean,
        calendarStateGeneration: () -> Int,
        onState: (CalendarHomeScaffoldState) -> Unit,
        content: @Composable (CalendarHomeScaffoldState) -> Unit,
    ) {
        val calendarState = key(calendarStateGeneration()) { rememberCalendarState(initialYearMonth = initialYearMonth) }
        val state = rememberCalendarHomeScaffoldState(calendarState = calendarState)
        onState(state)

        DiaryTheme {
            CompositionLocalProvider(
                LocalHapticFeedback provides (hapticFeedback ?: LocalHapticFeedback.current),
                LocalUriHandler provides (uriHandler ?: LocalUriHandler.current),
            ) {
                Box {
                    if (isShown()) {
                        content(state)
                    }
                    if (isOverlayShown()) {
                        Surface(modifier = Modifier.fillMaxSize()) {}
                    }
                }
            }
        }
    }

    private fun dayCenter(
        day: Int,
        index: Int = 0,
    ): Offset =
        composeRule
            .onAllNodes(CalendarHomeTestFixture.dateCell(day = day))[index]
            .fetchSemanticsNode()
            .boundsInRoot
            .center

    // 조각 가운데는 날짜 경계에 걸릴 수 있어 x는 지정한 날짜 칸의 중심, y는 조각의 세로 중심을 사용한다.
    private fun memoPressPosition(
        title: String,
        day: Int,
        pieceIndex: Int = 0,
        dayIndex: Int = 0,
    ): Offset {
        val bounds =
            composeRule
                .onAllNodesWithText(title)[pieceIndex]
                .fetchSemanticsNode()
                .boundsInRoot

        return Offset(x = dayCenter(day = day, index = dayIndex).x, y = bounds.center.y)
    }

    // 아이템 가운데는 날짜 경계에 걸릴 수 있어 x는 지정한 날짜 칸의 중심, y는 아이템의 세로 중심을 사용한다.
    private fun itemPressPosition(
        text: String,
        day: Int,
    ): Offset {
        val bounds =
            composeRule
                .onNodeWithText(text, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot

        return Offset(x = dayCenter(day = day).x, y = bounds.center.y)
    }

    private fun isItemUnderDay(
        text: String,
        day: Int,
    ): Boolean {
        val itemBounds =
            composeRule
                .onNodeWithText(text, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
        val dayX = dayCenter(day = day).x

        return dayX in itemBounds.left..itemBounds.right
    }

    private fun rootWidth(): Float =
        composeRule
            .onRoot()
            .fetchSemanticsNode()
            .size.width
            .toFloat()

    private fun rootHeight(): Float =
        composeRule
            .onRoot()
            .fetchSemanticsNode()
            .size.height
            .toFloat()

    private fun performLongPress(position: Offset) {
        composeRule.onRoot().performTouchInput {
            down(position)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + LONG_PRESS_MARGIN_MILLIS)
            moveBy(Offset.Zero)
        }
        composeRule.waitForIdle()
    }

    private fun performMoveTo(position: Offset) {
        composeRule.onRoot().performTouchInput { moveTo(position) }
        composeRule.waitForIdle()
    }

    // 가장자리 머무름처럼 달 이동이 반복되는 동안에는 idle 상태가 되지 않으므로 클록 자동 진행을 끈 뒤 이동만 주입한다.
    private fun performMove(position: Offset) {
        composeRule.onRoot().performTouchInput { moveTo(position) }
    }

    private fun performCancel() {
        composeRule.onRoot().performTouchInput { cancel() }
        composeRule.waitForIdle()
    }

    private fun performUp() {
        composeRule.onRoot().performTouchInput { up() }
        composeRule.waitForIdle()
    }

    // 손을 뗀 뒤 클록 자동 진행을 복구해 진행 중인 달 전환이 끝나기를 기다린다.
    private fun performUpAndSettle() {
        composeRule.onRoot().performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun performSecondaryDown(position: Offset) {
        composeRule.onRoot().performTouchInput { down(pointerId = SECONDARY_POINTER_ID, position = position) }
        composeRule.waitForIdle()
    }

    private fun performSecondaryMoveBy(delta: Offset) {
        composeRule.onRoot().performTouchInput { moveBy(pointerId = SECONDARY_POINTER_ID, delta = delta) }
        composeRule.waitForIdle()
    }

    private fun performSecondaryUp() {
        composeRule.onRoot().performTouchInput { up(pointerId = SECONDARY_POINTER_ID) }
        composeRule.waitForIdle()
    }

    // 메모를 누른 손가락과 겹치지 않고 가장자리 영역에도 닿지 않는 캘린더 안의 지점을 사용한다.
    private fun secondaryPosition(pressPosition: Offset): Offset = Offset(x = rootWidth() / 2F, y = pressPosition.y)

    // 스와이프 달 이동은 가로 48dp를 넘겨야 인식되므로 그보다 넉넉한 거리를 사용한다.
    private fun monthSwipeDelta(direction: Int): Offset =
        Offset(
            x = direction * with(composeRule.density) { MONTH_SWIPE_DISTANCE.toPx() },
            y = 0F,
        )

    private fun advanceTimeUntil(
        timeoutMillis: Long = WAIT_TIMEOUT_MILLIS,
        condition: () -> Boolean,
    ) {
        var elapsedMillis = 0L

        while (!condition()) {
            check(elapsedMillis < timeoutMillis) { "${timeoutMillis}ms 안에 조건이 충족되지 않았다." }

            composeRule.mainClock.advanceTimeByFrame()
            elapsedMillis += FRAME_MILLIS
        }
    }

    private fun memo(
        title: String,
        start: LocalDate,
        endInclusive: LocalDate,
    ): CalendarMemo = Arb.calendarMemo(dateTime = MemoDateTime.AllDay(dateRange = start..endInclusive), title = title).next()

    // 7월 5일부터 11일까지의 주를 한 번에 모두 보이지 않을 만큼 같은 기간의 메모로 채운다.
    private fun filledWeekMemoList(): List<CalendarMemo> =
        List(FILLED_MEMO_COUNT) { index ->
            memo(title = filledMemoTitle(index = index), start = july(day = 5), endInclusive = july(day = 11))
        }

    private fun filledMemoTitle(index: Int): String = "$FILLED_MEMO_TITLE_PREFIX$index"

    // 같은 기간의 메모 사이의 줄 순서는 목록 순서로 정해지지 않으므로, 가장 위 줄에 보이는 메모를 고른다.
    private fun topFilledMemoTitle(): String =
        filledMemoTopMap(exceptTitle = null)
            .minBy { (_, top) -> top }
            .key

    // 화면에 구성된 채움 메모의 위쪽 위치. 스크롤되면 위치가 바뀌거나 구성에서 빠지고 새 메모가 들어온다.
    private fun filledMemoTopMap(exceptTitle: String?): Map<String, Float> =
        List(FILLED_MEMO_COUNT) { index -> filledMemoTitle(index = index) }
            .filter { title -> title != exceptTitle }
            .mapNotNull { title ->
                composeRule
                    .onAllNodesWithText(title)
                    .fetchSemanticsNodes()
                    .firstOrNull()
                    ?.let { node -> title to node.boundsInRoot.top }
            }.toMap()

    private fun memoRowHeight(title: String): Float =
        composeRule
            .onAllNodesWithText(title)[0]
            .fetchSemanticsNode()
            .boundsInRoot.height

    private fun itemDragStep(): Offset = Offset(x = 0F, y = -with(composeRule.density) { ITEM_DRAG_STEP_DISTANCE.toPx() })

    private fun june(day: Int): LocalDate = LocalDate(year = 2026, month = Month.JUNE, day = day)

    private fun july(day: Int): LocalDate = LocalDate(year = 2026, month = Month.JULY, day = day)

    private fun august(day: Int): LocalDate = LocalDate(year = 2026, month = Month.AUGUST, day = day)

    private fun september(day: Int): LocalDate = LocalDate(year = 2026, month = Month.SEPTEMBER, day = day)

    private fun firstYearJanuary(day: Int): LocalDate = LocalDate(year = 1, month = Month.JANUARY, day = day)

    companion object {
        private const val MEETING_TITLE = "회의"
        private const val TRIP_TITLE = "여행"
        private const val CONSTITUTION_DAY_NAME = "제헌절"
        private const val BIRTHDAY_NAME = "홍길동"
        private const val BIRTHDAY_TEXT = "🎂 홍길동"
        private const val SUNNY_DESCRIPTION = "맑음"
        private const val WEATHER_TEMPERATURE_TEXT = "17.8°/28.2°"
        private const val EXAM_TITLE = "수능"
        private const val EXAM_DDAY_TEXT = "수능 D-Day"

        // 두 주에 걸친 메모는 원본 조각 2개와 같은 수의 고스트 아이템이 표시된다.
        private const val PIECE_COUNT = 2
        private const val GHOST_COUNT = 2
        private const val LONG_PRESS_MARGIN_MILLIS = 100L
        private const val WAIT_TIMEOUT_MILLIS = 10_000L
        private const val IDLE_WAIT_MILLIS = 5_000L
        private const val FRAME_MILLIS = 16L
        private const val SECONDARY_POINTER_ID = 1
        private const val BELOW_CALENDAR_DISTANCE = 200F
        private val MONTH_SWIPE_DISTANCE = 64.dp
        private const val FILLED_MEMO_COUNT = 20

        // 기본 화면에서는 한 주에 아이템이 한 줄만 보여 스크롤 여부를 다른 아이템의 위치로 확인할 수 없으므로 화면을 세로로 늘린다.
        private const val TALL_SCREEN_QUALIFIERS = "h1200dp"
        private const val FILLED_MEMO_TITLE_PREFIX = "채움"
        private const val ITEM_DRAG_STEP_COUNT = 10
        private val ITEM_DRAG_STEP_DISTANCE = 10.dp

        // 페이저 스와이프로 처리되면 달이 넘어가는 거리여야 달 이동이 일어나지 않음을 확인할 수 있다.
        private const val PAGE_CROSSING_RATIO = 0.7F
        private val JUNE_2026 = YearMonth(year = 2026, month = Month.JUNE)
        private val JULY_2026 = YearMonth(year = 2026, month = Month.JULY)
        private val AUGUST_2026 = YearMonth(year = 2026, month = Month.AUGUST)
        private val SEPTEMBER_2026 = YearMonth(year = 2026, month = Month.SEPTEMBER)
        private val FIRST_YEAR_MONTH = YearMonth(year = 1, month = Month.JANUARY)
    }
}
