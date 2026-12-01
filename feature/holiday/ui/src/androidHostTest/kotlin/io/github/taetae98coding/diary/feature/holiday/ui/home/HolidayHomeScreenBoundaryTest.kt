package io.github.taetae98coding.diary.feature.holiday.ui.home

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.testing.TestLifecycleOwner
import io.github.taetae98coding.diary.compose.theme.DiaryTheme
import io.github.taetae98coding.diary.core.model.holiday.GoldenHolidayGroup
import io.github.taetae98coding.diary.core.model.holiday.Holiday
import io.github.taetae98coding.diary.domain.holiday.usecase.FetchHolidayUseCase
import io.github.taetae98coding.diary.domain.holiday.usecase.GetGoldenHolidayUseCase
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_ANNUAL_LEAVE_LABEL
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_ERROR_DESCRIPTION
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_INCREASE_DESCRIPTION
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_LOADING_DESCRIPTION
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_NEXT_OPTION_DESCRIPTION
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.DEFAULT_NOT_PROVIDED_DESCRIPTION
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.YEAR
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.goldenHoliday
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.goldenHolidayGroup
import io.github.taetae98coding.diary.feature.holiday.ui.home.HolidayHomeTestFixture.holiday
import io.github.taetae98coding.diary.feature.holiday.ui.home.goldenholiday.GoldenHolidayYear
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HolidayHomeScreenBoundaryTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val targetYear = mutableStateOf<Int?>(null)

    @Test
    fun `TC-32437aff-ed30-4cf0-8031-2929ddeb7672 연차 개수를 바꾸면 각 항목은 첫 번째 대안으로 돌아간다`() {
        val getGoldenHolidayUseCase = mockk<GetGoldenHolidayUseCase>()
        every { getGoldenHolidayUseCase(parameter = any()) } answers {
            val parameter = firstArg<GetGoldenHolidayUseCase.Parameter>()
            val groupList =
                when {
                    parameter.year != YEAR -> emptyList()
                    parameter.annualLeaveCount == 0 -> listOf(twoOptionGroup(year = YEAR, firstStartDay = 7))
                    else -> listOf(twoOptionGroup(year = YEAR, firstStartDay = 6))
                }

            flowOf(Result.success(groupList))
        }
        composeRule.setHolidayHomeScreen(targetYear = targetYear, getGoldenHolidayUseCase = getGoldenHolidayUseCase)

        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()

        composeRule.onNodeWithContentDescription(DEFAULT_INCREASE_DESCRIPTION).performClick()

        composeRule.onNodeWithText(FIRST_OPTION_POSITION).assertExists()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertDoesNotExist()
    }

    @Test
    fun `TC-56b58908-9ebe-4040-a49f-076e989e4ecd 저장된 공휴일이 바뀌어 항목 내용이 달라지면 그 항목은 첫 번째 대안으로 돌아간다`() {
        val groupListFlow = MutableSharedFlow<Result<List<GoldenHolidayGroup>>>(replay = 1)
        groupListFlow.tryEmit(Result.success(listOf(twoOptionGroup(year = YEAR, firstStartDay = 7))))
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            getGoldenHolidayUseCase = thisYearFlowGetGoldenHolidayUseCase(groupListFlow = groupListFlow),
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()

        composeRule.runOnIdle {
            groupListFlow.tryEmit(Result.success(listOf(twoOptionGroup(year = YEAR, firstStartDay = 7, holidayName = RENAMED_HOLIDAY_NAME))))
        }

        composeRule.onNodeWithText(FIRST_OPTION_POSITION).assertExists()
    }

    @Test
    fun `TC-3a55e5b1-41d2-4ba7-ac54-a140db66585b 다시 받아온 결과로 항목 내용이 그대로이면 고른 대안이 유지된다`() {
        val groupListFlow = MutableSharedFlow<Result<List<GoldenHolidayGroup>>>(replay = 1)
        groupListFlow.tryEmit(Result.success(listOf(twoOptionGroup(year = YEAR, firstStartDay = 7))))
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            getGoldenHolidayUseCase = thisYearFlowGetGoldenHolidayUseCase(groupListFlow = groupListFlow),
        )

        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()

        composeRule.runOnIdle {
            groupListFlow.tryEmit(Result.success(listOf(twoOptionGroup(year = YEAR, firstStartDay = 7))))
        }

        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()
    }

    @Test
    fun `TC-6f945b38-d9ac-4590-ab5a-d2c93fb216c2 오류 안내가 표시된 년도는 다른 화면이나 다른 앱에서 돌아오면 다시 동기화한다`() {
        val fetchHolidayUseCase = mockk<FetchHolidayUseCase>()
        coEvery { fetchHolidayUseCase(parameter = any()) } returns Result.success(providedHolidayList())
        coEvery { fetchHolidayUseCase(parameter = YEAR - 1) } returnsMany
            listOf(
                Result.failure(IllegalStateException(Arb.string().next())),
                Result.success(providedHolidayList()),
            )

        assertListShownAfterReturn(fetchHolidayUseCase = fetchHolidayUseCase, description = DEFAULT_ERROR_DESCRIPTION)
    }

    @Test
    fun `TC-6f945b38-d9ac-4590-ab5a-d2c93fb216c2 제공 없음 안내가 표시된 년도는 다른 화면이나 다른 앱에서 돌아오면 다시 동기화한다`() {
        val fetchHolidayUseCase = mockk<FetchHolidayUseCase>()
        coEvery { fetchHolidayUseCase(parameter = any()) } returns Result.success(providedHolidayList())
        coEvery { fetchHolidayUseCase(parameter = YEAR) } returnsMany
            listOf(
                Result.success(emptyList()),
                Result.success(providedHolidayList()),
            )

        assertListShownAfterReturn(fetchHolidayUseCase = fetchHolidayUseCase, description = DEFAULT_NOT_PROVIDED_DESCRIPTION)
    }

    @Test
    fun `TC-314e0c34-9acf-4396-8760-df3c07f4a57b 화면이 재생성되어도 보던 년도와 연차 개수가 유지된다`() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            val state = rememberHolidayHomeScaffoldState(initialYear = YEAR)
            val year = targetYear.value

            LaunchedEffect(year) {
                year?.let { state.animateScrollTo(year = it) }
            }
            DiaryTheme {
                HolidayHomeScaffold(
                    onEvent = {},
                    state = state,
                    yearContent = { _, _ ->
                        GoldenHolidayYear(
                            uiStateProvider = { HolidayHomeYearUiState.Content() },
                            onEvent = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )
            }
        }

        repeat(2) { composeRule.onNodeWithContentDescription(DEFAULT_INCREASE_DESCRIPTION).performClick() }
        scrollTo(year = YEAR + 1)
        composeRule.onNodeWithText("2027").assertExists()
        // 복원 뒤 다시 이동하지 않도록 이동 요청을 비운다.
        composeRule.runOnIdle { targetYear.value = null }

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("2027").assertExists()
        composeRule.onNode(annualLeaveCount(count = 2)).assertExists()
    }

    @Test
    fun `TC-17883a3a-32fd-407b-b8e3-cc84e84f0060 화면이 재생성되어도 고른 대안이 유지된다`() {
        val uiState = HolidayHomeYearUiState.Content(goldenHolidayGroupList = listOf(twoOptionGroup(year = YEAR, firstStartDay = 7)))
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            DiaryTheme {
                GoldenHolidayYear(
                    uiStateProvider = { uiState },
                    onEvent = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()
    }

    @Test
    fun `TC-3c234b55-f3bb-4c38-aaa4-a7fe7e1ba26d 화면이 재생성되어도 년도별 준비 상태가 유지된다`() {
        var lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        val fetchHolidayUseCase = successfulFetchHolidayUseCase()
        val restorationTester = StateRestorationTester(composeRule)
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            fetchHolidayUseCase = fetchHolidayUseCase,
            getGoldenHolidayUseCase = thisYearGetGoldenHolidayUseCase(),
            lifecycleOwner = { lifecycleOwner },
            restorationTester = restorationTester,
        )
        composeRule.assertThisYearGoldenHolidayShown()
        composeRule.onAllNodesWithContentDescription(DEFAULT_LOADING_DESCRIPTION).fetchSemanticsNodes().isEmpty() shouldBe true
        val completion = CompletableDeferred<Result<List<Holiday>>>()
        coEvery { fetchHolidayUseCase(parameter = any()) } coAnswers { completion.await() }

        // 화면이 재생성되면 이전 화면은 수명을 끝낸 뒤 구성에서 내려가고, 새 화면이 새 수명으로 다시 구성된다.
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.DESTROYED }
        lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.assertThisYearGoldenHolidayShown()
        composeRule.onAllNodesWithContentDescription(DEFAULT_LOADING_DESCRIPTION).fetchSemanticsNodes().isEmpty() shouldBe true
    }

    @Test
    fun `TC-a851b79a-18ab-4811-aaaa-6c8716083d3f 시스템이 앱을 정리했다가 다시 만들어도 보던 년도와 연차 개수와 고른 대안이 복원된다`() {
        var lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        var processRestoreCount = 0
        val restorationTester = StateRestorationTester(composeRule)
        val getGoldenHolidayUseCase = mockk<GetGoldenHolidayUseCase>()
        every { getGoldenHolidayUseCase(parameter = any()) } answers {
            val parameter = firstArg<GetGoldenHolidayUseCase.Parameter>()
            val groupList = if (parameter.year == YEAR + 1) listOf(twoOptionGroup(year = YEAR + 1, firstStartDay = 6)) else emptyList()

            flowOf(Result.success(groupList))
        }
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            getGoldenHolidayUseCase = getGoldenHolidayUseCase,
            lifecycleOwner = { lifecycleOwner },
            restorationTester = restorationTester,
            processRestoreCount = { processRestoreCount },
        )
        composeRule.onNodeWithContentDescription(DEFAULT_INCREASE_DESCRIPTION).performClick()
        scrollTo(year = YEAR + 1)
        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()
        // 복원 뒤 다시 이동하지 않도록 이동 요청을 비운다.
        composeRule.runOnIdle { targetYear.value = null }

        // 시스템이 앱을 정리하면 이전 화면은 수명을 끝내고, 다시 만든 화면은 저장된 화면 상태만 넘겨받아 새 수명과 새 소유자로 구성된다.
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.DESTROYED }
        lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        processRestoreCount++
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("2027").assertExists()
        composeRule.onNode(annualLeaveCount(count = 1)).assertExists()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()
    }

    @Test
    fun `TC-b79b8c08-09c7-48ca-a45e-65f4dab0742e 시스템이 앱을 정리했다가 다시 만들면 년도별 준비 상태는 로딩 상태부터 다시 시작한다`() {
        var lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        var processRestoreCount = 0
        val fetchHolidayUseCase = successfulFetchHolidayUseCase()
        val restorationTester = StateRestorationTester(composeRule)
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            fetchHolidayUseCase = fetchHolidayUseCase,
            getGoldenHolidayUseCase = thisYearGetGoldenHolidayUseCase(),
            lifecycleOwner = { lifecycleOwner },
            restorationTester = restorationTester,
            processRestoreCount = { processRestoreCount },
        )
        composeRule.assertThisYearGoldenHolidayShown()
        val completion = CompletableDeferred<Result<List<Holiday>>>()
        coEvery { fetchHolidayUseCase(parameter = any()) } coAnswers { completion.await() }

        // 시스템이 앱을 정리하면 이전 화면은 수명을 끝내고, 다시 만든 화면은 저장된 화면 상태만 넘겨받아 새 수명과 새 소유자로 구성된다.
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.DESTROYED }
        lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        processRestoreCount++
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(DEFAULT_LOADING_DESCRIPTION).assertExists()
    }

    @Test
    fun `TC-8aff2a2d-13fb-4bd2-be94-cf4a0045b146 화면에 다시 진입하거나 앱을 다시 실행하면 처음 상태부터 다시 보인다`() {
        val launchCount = mutableStateOf(0)
        val fetchHolidayUseCase = mockk<FetchHolidayUseCase>()
        coEvery { fetchHolidayUseCase(parameter = any()) } returns Result.success(providedHolidayList())
        val getGoldenHolidayUseCase = mockk<GetGoldenHolidayUseCase>()
        every { getGoldenHolidayUseCase(parameter = any()) } answers {
            val parameter = firstArg<GetGoldenHolidayUseCase.Parameter>()
            val groupList = if (parameter.year == YEAR) listOf(twoOptionGroup(year = YEAR, firstStartDay = 7)) else emptyList()

            flowOf(Result.success(groupList))
        }
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            fetchHolidayUseCase = fetchHolidayUseCase,
            getGoldenHolidayUseCase = getGoldenHolidayUseCase,
            launchCount = launchCount,
        )
        repeat(2) { composeRule.onNodeWithContentDescription(DEFAULT_INCREASE_DESCRIPTION).performClick() }
        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()
        scrollTo(year = YEAR + 1)
        composeRule.onNodeWithText("2027").assertExists()
        // 다시 구성한 화면이 보던 년도로 다시 이동하지 않도록 이동 요청을 비우고, 이후의 동기화는 끝나지 않게 한다.
        val completion = CompletableDeferred<Result<List<Holiday>>>()
        coEvery { fetchHolidayUseCase(parameter = any()) } coAnswers { completion.await() }
        composeRule.runOnIdle { targetYear.value = null }

        composeRule.runOnIdle { launchCount.value += 1 }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(YEAR.toString()).assertExists()
        composeRule.onNode(annualLeaveCount(count = 0)).assertExists()
        composeRule.onAllNodesWithContentDescription(DEFAULT_LOADING_DESCRIPTION).fetchSemanticsNodes().isNotEmpty() shouldBe true

        completion.complete(Result.success(providedHolidayList()))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(FIRST_OPTION_POSITION).assertExists()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertDoesNotExist()
    }

    @Test
    fun `TC-c251bade-9ef8-4f31-a758-88dcbca51458 다른 앱에 다녀와도 보던 년도와 연차 개수와 고른 대안이 유지된다`() {
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        val getGoldenHolidayUseCase = mockk<GetGoldenHolidayUseCase>()
        every { getGoldenHolidayUseCase(parameter = any()) } answers {
            val parameter = firstArg<GetGoldenHolidayUseCase.Parameter>()
            val groupList = if (parameter.year == YEAR + 1) listOf(twoOptionGroup(year = YEAR + 1, firstStartDay = 6)) else emptyList()

            flowOf(Result.success(groupList))
        }
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            getGoldenHolidayUseCase = getGoldenHolidayUseCase,
            lifecycleOwner = { lifecycleOwner },
        )

        composeRule.onNodeWithContentDescription(DEFAULT_INCREASE_DESCRIPTION).performClick()
        scrollTo(year = YEAR + 1)
        composeRule.onNodeWithContentDescription(DEFAULT_NEXT_OPTION_DESCRIPTION).performClick()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()

        leaveAndReturn(lifecycleOwner = lifecycleOwner)

        composeRule.onNodeWithText("2027").assertExists()
        composeRule.onNode(annualLeaveCount(count = 1)).assertExists()
        composeRule.onNodeWithText(SECOND_OPTION_POSITION).assertExists()
    }

    @Test
    fun `TC-2c8ba94e-f84b-429c-b2b6-4e1ac3cc721b 년도가 드러난 채 다른 화면이나 다른 앱에서 돌아오면 동기화를 다시 요청한다`() {
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        val fetchHolidayUseCase = successfulFetchHolidayUseCase()
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            fetchHolidayUseCase = fetchHolidayUseCase,
            lifecycleOwner = { lifecycleOwner },
        )

        leaveAndReturn(lifecycleOwner = lifecycleOwner)

        coVerify(exactly = 2) { fetchHolidayUseCase(parameter = YEAR - 1) }
        coVerify(exactly = 2) { fetchHolidayUseCase(parameter = YEAR) }
        coVerify(exactly = 2) { fetchHolidayUseCase(parameter = YEAR + 1) }
    }

    private fun assertListShownAfterReturn(
        fetchHolidayUseCase: FetchHolidayUseCase,
        description: String,
    ) {
        val lifecycleOwner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        composeRule.setHolidayHomeScreen(
            targetYear = targetYear,
            fetchHolidayUseCase = fetchHolidayUseCase,
            getGoldenHolidayUseCase = thisYearGetGoldenHolidayUseCase(),
            lifecycleOwner = { lifecycleOwner },
        )

        composeRule.onNodeWithText(description).assertExists()

        leaveAndReturn(lifecycleOwner = lifecycleOwner)

        composeRule.onNodeWithText(description).assertDoesNotExist()
        composeRule.assertThisYearGoldenHolidayShown()
    }

    // 다른 화면이나 다른 앱으로 가면 화면이 멈췄다가, 돌아오면 다시 시작된다.
    private fun leaveAndReturn(lifecycleOwner: TestLifecycleOwner) {
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.CREATED }
        composeRule.waitForIdle()
        composeRule.runOnIdle { lifecycleOwner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()
    }

    // 연차 개수는 연차 라벨과 같은 줄에 있는 숫자다. 주별 날짜 숫자와 구분한다.
    private fun annualLeaveCount(count: Int): SemanticsMatcher = hasText(count.toString()) and hasAnySibling(hasText(DEFAULT_ANNUAL_LEAVE_LABEL))

    private fun scrollTo(year: Int) {
        composeRule.runOnIdle { targetYear.value = year }
        composeRule.waitForIdle()
    }

    private companion object {
        private const val HOLIDAY_NAME = "설날"
        private const val RENAMED_HOLIDAY_NAME = "구정"
        private const val FIRST_OPTION_POSITION = "1 / 2"
        private const val SECOND_OPTION_POSITION = "2 / 2"

        private fun thisYearFlowGetGoldenHolidayUseCase(groupListFlow: MutableSharedFlow<Result<List<GoldenHolidayGroup>>>): GetGoldenHolidayUseCase =
            mockk<GetGoldenHolidayUseCase>().also { useCase ->
                every { useCase(parameter = any()) } answers {
                    if (firstArg<GetGoldenHolidayUseCase.Parameter>().year == YEAR) groupListFlow else flowOf(Result.success(emptyList()))
                }
            }

        // 2월 16일부터 18일까지의 공휴일에 연차를 앞에 붙인 안과 뒤에 붙인 안을 담는다.
        private fun twoOptionGroup(
            year: Int,
            firstStartDay: Int,
            holidayName: String = HOLIDAY_NAME,
        ): GoldenHolidayGroup {
            val holidayList = listOf(yearHoliday(year = year, name = holidayName))

            return goldenHolidayGroup(
                optionList =
                    listOf(
                        goldenHoliday(
                            holidayList = holidayList,
                            start = february(year = year, day = firstStartDay),
                            endInclusive = february(year = year, day = 18),
                        ),
                        goldenHoliday(
                            holidayList = holidayList,
                            start = february(year = year, day = 16),
                            endInclusive = february(year = year, day = 16 + 18 - firstStartDay),
                        ),
                    ),
            )
        }

        private fun yearHoliday(
            year: Int,
            name: String,
        ): Holiday =
            holiday(
                name = name,
                start = february(year = year, day = 16),
                endInclusive = february(year = year, day = 18),
            )

        private fun february(
            year: Int,
            day: Int,
        ): LocalDate = LocalDate(year = year, month = Month.FEBRUARY, day = day)
    }
}
