@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.taetae98coding.diary.domain.holiday.usecase

import app.cash.turbine.test
import io.github.taetae98coding.diary.core.model.holiday.Holiday
import io.github.taetae98coding.diary.core.model.holiday.HolidayCountry
import io.github.taetae98coding.diary.core.model.holiday.HolidayCountryOption
import io.github.taetae98coding.diary.domain.core.invoke
import io.github.taetae98coding.diary.domain.holiday.repository.HolidayRepository
import io.github.taetae98coding.diary.domain.holiday.repository.HolidaySettingRepository
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.result.shouldBeFailure
import io.kotest.matchers.result.shouldBeSuccess
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.property.Arb
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.next
import io.kotest.property.arbitrary.string
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange

private const val HOLIDAY_YEAR = 2026

private val BOTH_OPTION_SET: Set<HolidayCountryOption> = setOf(HolidayCountryOption.KOREA, HolidayCountryOption.UNITED_STATES)

private val countryOptionMap: Map<HolidayCountry, HolidayCountryOption> =
    mapOf(
        HolidayCountry.KOREA to HolidayCountryOption.KOREA,
        HolidayCountry.UNITED_STATES to HolidayCountryOption.UNITED_STATES,
    )

class HolidayCountryApplyUseCaseTest :
    BehaviorSpec({
        Given("TC-45e9e289-bbf3-4520-bd05-99d9d0bd2030 적용 국가가 한국과 미국이고 두 국가의 원격 조회가 성공한다") {
            val year = Arb.int().next()
            val koreaHolidayList = listOf(holiday(name = "korea"))
            val unitedStatesHolidayList = listOf(holiday(name = "united-states"))
            val repository = mockk<HolidayRepository>()
            coEvery { repository.fetch(country = HolidayCountry.KOREA, year = year) } returns koreaHolidayList
            coEvery { repository.fetch(country = HolidayCountry.UNITED_STATES, year = year) } returns unitedStatesHolidayList
            val useCase = FetchHolidayUseCase(getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = BOTH_OPTION_SET), holidayRepository = repository)

            When("해당 연도의 공휴일 동기화를 요청한다") {
                val result = useCase(parameter = year)

                Then("동기화가 성공하고 결과에 두 국가의 공휴일이 모두 담긴다") {
                    result.shouldBeSuccess() shouldContainExactlyInAnyOrder koreaHolidayList + unitedStatesHolidayList
                }
            }
        }

        Given("TC-9e6ad71e-78b3-4790-ae5f-65c5202e004d 적용 국가가 없다") {
            val year = Arb.int().next()
            val repository = mockk<HolidayRepository>()
            val useCase = FetchHolidayUseCase(getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = emptySet()), holidayRepository = repository)

            When("특정 연도의 공휴일 동기화를 요청한다") {
                val result = useCase(parameter = year)

                Then("원격 조회가 수행되지 않고 빈 공휴일 목록으로 성공한다") {
                    result.shouldBeSuccess() shouldBe emptyList()
                    coVerify(exactly = 0) { repository.fetch(country = any(), year = any()) }
                }
            }
        }

        Given("TC-7182d3ff-07ce-496b-aa7d-3030eb9ad9e6 한국 원격 조회는 실패하고 미국 원격 조회는 성공한다") {
            val year = Arb.int().next()
            val failure = IllegalStateException(Arb.string().next())
            val repository = mockk<HolidayRepository>()
            coEvery { repository.fetch(country = HolidayCountry.KOREA, year = year) } throws failure
            coEvery { repository.fetch(country = HolidayCountry.UNITED_STATES, year = year) } returns listOf(holiday(name = "united-states"))
            val useCase = FetchHolidayUseCase(getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = BOTH_OPTION_SET), holidayRepository = repository)

            When("해당 연도의 공휴일 동기화를 요청한다") {
                val result = useCase(parameter = year)

                Then("동기화는 실패하고 미국의 해당 연도 동기화는 수행된다") {
                    result.shouldBeFailure() shouldBeSameInstanceAs failure
                    coVerify(exactly = 1) { repository.fetch(country = HolidayCountry.UNITED_STATES, year = year) }
                }
            }
        }

        Given("TC-603276d1-1984-45c6-9cd1-9cd75d7934e5 한국 원격 조회는 끝나지 않는다") {
            val year = Arb.int().next()
            val koreaCompletion = CompletableDeferred<List<Holiday>>()
            val repository = mockk<HolidayRepository>()
            coEvery { repository.fetch(country = HolidayCountry.KOREA, year = year) } coAnswers { koreaCompletion.await() }
            coEvery { repository.fetch(country = HolidayCountry.UNITED_STATES, year = year) } returns listOf(holiday(name = "united-states"))
            val useCase = FetchHolidayUseCase(getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = BOTH_OPTION_SET), holidayRepository = repository)

            When("해당 연도의 공휴일 동기화를 요청한다") {
                Then("한국 원격 조회가 끝나기 전에 미국의 해당 연도 원격 조회가 시작된다") {
                    runTest {
                        backgroundScope.launch { useCase(parameter = year) }
                        runCurrent()

                        coVerify(exactly = 1) { repository.fetch(country = HolidayCountry.UNITED_STATES, year = year) }
                        koreaCompletion.isCompleted shouldBe false
                    }
                }
            }
        }

        Given("TC-7a642f47-9d21-43dd-831a-b17904807b0c 적용 국가가 한국과 미국이고 공휴일을 제공하지 않는 국가가 있다") {
            listOf(
                false to true,
                true to false,
                false to false,
            ).forEach { (isKoreaProvided, isUnitedStatesProvided) ->
                val year = Arb.int().next()
                val koreaHolidayList = if (isKoreaProvided) listOf(holiday(name = "korea")) else emptyList()
                val unitedStatesHolidayList = if (isUnitedStatesProvided) listOf(holiday(name = "united-states")) else emptyList()
                val repository = mockk<HolidayRepository>()
                coEvery { repository.fetch(country = HolidayCountry.KOREA, year = year) } returns koreaHolidayList
                coEvery { repository.fetch(country = HolidayCountry.UNITED_STATES, year = year) } returns unitedStatesHolidayList
                val useCase = FetchHolidayUseCase(getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = BOTH_OPTION_SET), holidayRepository = repository)

                When("한국 제공 $isKoreaProvided, 미국 제공 $isUnitedStatesProvided 인 연도의 공휴일 동기화를 요청한다") {
                    val result = useCase(parameter = year)

                    Then("동기화가 성공하고 결과에는 공휴일을 제공한 국가의 공휴일만 담긴다") {
                        result.shouldBeSuccess() shouldContainExactlyInAnyOrder koreaHolidayList + unitedStatesHolidayList
                    }
                }
            }
        }

        Given("TC-edbe175e-0d29-4bcd-a7be-20a72a8a4d7f 저장된 국가 설정을 읽을 수 없다") {
            val year = Arb.int().next()
            val repository = mockk<HolidayRepository>()
            val useCase =
                FetchHolidayUseCase(
                    getHolidayCountrySettingUseCase = countrySettingUseCase(optionSetFlow = flow { throw IllegalStateException(Arb.string().next()) }),
                    holidayRepository = repository,
                )

            When("특정 연도의 공휴일 동기화를 요청한다") {
                val result = useCase(parameter = year)

                Then("원격 조회가 수행되지 않고 동기화가 실패한다") {
                    result.shouldBeFailure()
                    coVerify(exactly = 0) { repository.fetch(country = any(), year = any()) }
                }
            }
        }

        Given("TC-35eb35d3-08e2-407d-8f09-82b10ee83d59 같은 연도의 한국과 미국 공휴일이 저장되어 있다") {
            val year = HOLIDAY_YEAR
            val holidayMap = countryHolidayMap()
            val caseList =
                listOf(
                    setOf(HolidayCountry.KOREA),
                    setOf(HolidayCountry.KOREA, HolidayCountry.UNITED_STATES),
                    emptySet(),
                )

            When("적용 국가별로 그 연도의 캘린더용 공휴일을 조회한다") {
                Then("적용 국가의 공휴일만 제공된다") {
                    caseList.forEach { countrySet ->
                        calendarHolidayUseCase(
                            optionSet = countrySet.mapTo(mutableSetOf()) { country -> countryOptionMap.getValue(country) },
                            holidayRepository = holidayRepository(holidayMap = holidayMap),
                        )(parameter = year)
                            .first()
                            .shouldBeSuccess() shouldContainExactlyInAnyOrder countrySet.flatMap { country -> holidayMap.getValue(country) }
                    }
                }
            }
        }

        Given("TC-e999545a-66af-49b4-aa5d-953fe8db009f 적용 국가가 한국인 상태로 캘린더용 공휴일을 조회하고 있다") {
            val year = HOLIDAY_YEAR
            val holidayMap = countryHolidayMap()
            val optionSetFlow = MutableStateFlow(setOf(HolidayCountryOption.KOREA))
            val useCase =
                GetCalendarHolidayUseCase(
                    getHolidayCountrySettingUseCase = countrySettingUseCase(optionSetFlow = optionSetFlow),
                    holidayRepository = holidayRepository(holidayMap = holidayMap),
                    holidaySettingRepository = hiddenKeySettingRepository(hiddenKeySet = emptySet()),
                )

            When("국가 설정에 미국을 더한다") {
                Then("한국과 미국 공휴일이 이어서 제공된다") {
                    useCase(parameter = year).test {
                        awaitItem().shouldBeSuccess() shouldBe holidayMap.getValue(HolidayCountry.KOREA)

                        optionSetFlow.value = BOTH_OPTION_SET

                        awaitItem().shouldBeSuccess() shouldContainExactlyInAnyOrder holidayMap.values.flatten()
                    }
                }
            }
        }

        Given("TC-b2f6342e-d967-410c-b70a-5478c150a1dc 공휴일이 저장되어 있고 저장된 국가 설정을 읽을 수 없다") {
            val year = HOLIDAY_YEAR
            val useCase =
                GetCalendarHolidayUseCase(
                    getHolidayCountrySettingUseCase = countrySettingUseCase(optionSetFlow = flow { throw IllegalStateException(Arb.string().next()) }),
                    holidayRepository = holidayRepository(holidayMap = countryHolidayMap()),
                    holidaySettingRepository = hiddenKeySettingRepository(hiddenKeySet = emptySet()),
                )

            When("그 연도의 캘린더용 공휴일을 조회한다") {
                Then("조회 결과가 실패로 제공된다") {
                    useCase(parameter = year).first().shouldBeFailure()
                }
            }
        }

        Given("TC-d26a6e51-fcef-49ea-ae2f-2dc707f70139 적용 국가가 한국과 미국이고 두 국가에 같은 이름의 공휴일이 있으며 그 이름을 숨겼다") {
            val sharedName = "shared-${Arb.string().next()}"
            val koreaHoliday = holiday(name = sharedName, date = LocalDate(year = HOLIDAY_YEAR, month = 3, day = 1))
            val unitedStatesHoliday = holiday(name = sharedName, date = LocalDate(year = HOLIDAY_YEAR, month = 7, day = 4))
            val otherHoliday = holiday(name = "other")
            val useCase =
                GetCalendarHolidayUseCase(
                    getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = BOTH_OPTION_SET),
                    holidayRepository =
                        holidayRepository(
                            holidayMap =
                                mapOf(
                                    HolidayCountry.KOREA to listOf(koreaHoliday, otherHoliday),
                                    HolidayCountry.UNITED_STATES to listOf(unitedStatesHoliday),
                                ),
                        ),
                    holidaySettingRepository = hiddenKeySettingRepository(hiddenKeySet = setOf(sharedName)),
                )

            When("그 연도의 캘린더용 공휴일을 조회한다") {
                Then("같은 이름의 두 국가 공휴일이 모두 빠지고 다른 이름의 공휴일만 제공된다") {
                    useCase(parameter = HOLIDAY_YEAR).first().shouldBeSuccess() shouldBe listOf(otherHoliday)
                }
            }
        }

        Given("TC-992f1222-917f-4fe8-b232-e182f67d5d9b 적용 국가가 한국과 미국이고 두 국가에 같은 이름의 공휴일이 있다") {
            val sharedName = "shared-${Arb.string().next()}"
            val useCase =
                GetSettingHolidayUseCase(
                    getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = BOTH_OPTION_SET),
                    holidayRepository =
                        holidayRepository(
                            holidayMap =
                                mapOf(
                                    HolidayCountry.KOREA to listOf(holiday(name = sharedName, date = LocalDate(year = HOLIDAY_YEAR, month = 3, day = 1))),
                                    HolidayCountry.UNITED_STATES to listOf(holiday(name = sharedName, date = LocalDate(year = HOLIDAY_YEAR, month = 7, day = 4))),
                                ),
                        ),
                    holidaySettingRepository = hiddenKeySettingRepository(hiddenKeySet = emptySet()),
                )

            When("SettingHoliday에 표시할 공휴일 항목을 구성한다") {
                Then("그 이름의 항목이 하나만 제공된다") {
                    useCase().first().shouldBeSuccess().map { setting -> setting.name } shouldBe listOf(sharedName)
                }
            }
        }

        Given("TC-74319c9c-860f-48f8-8af8-f5d8c2ab6888 한국과 미국 공휴일이 저장되어 있다") {
            val holidayMap = countryHolidayMap()
            val caseList =
                listOf(
                    setOf(HolidayCountry.KOREA),
                    setOf(HolidayCountry.UNITED_STATES),
                    setOf(HolidayCountry.KOREA, HolidayCountry.UNITED_STATES),
                    emptySet(),
                )

            When("적용 국가별로 공휴일 항목을 구성한다") {
                Then("적용 국가의 공휴일만 항목이 된다") {
                    caseList.forEach { countrySet ->
                        val setting =
                            GetSettingHolidayUseCase(
                                getHolidayCountrySettingUseCase =
                                    countrySettingUseCase(optionSet = countrySet.mapTo(mutableSetOf()) { country -> countryOptionMap.getValue(country) }),
                                holidayRepository = holidayRepository(holidayMap = holidayMap),
                                holidaySettingRepository = hiddenKeySettingRepository(hiddenKeySet = emptySet()),
                            )().first().shouldBeSuccess()

                        setting.map { holidaySetting -> holidaySetting.name } shouldContainExactlyInAnyOrder
                            countrySet.flatMap { country -> holidayMap.getValue(country) }.map { holiday -> holiday.name }
                    }
                }
            }
        }

        Given("TC-e65564f5-558e-4afb-9917-9e6814a34887 적용 국가가 한국이고 미국 공휴일 key가 숨김으로 저장되어 있다") {
            val koreaHoliday = holiday(name = "korea-day", isHoliday = false)
            val unitedStatesHoliday = holiday(name = "united-states-day", isHoliday = false)
            val holidayMap =
                mapOf(
                    HolidayCountry.KOREA to listOf(koreaHoliday),
                    HolidayCountry.UNITED_STATES to listOf(unitedStatesHoliday),
                )

            When("전체 해제를 실행한다") {
                val repository = hiddenKeySettingRepository(hiddenKeySet = setOf(unitedStatesHoliday.name))
                val submitted = slot<Set<String>>()
                coEvery { repository.submitHiddenKeySet(hiddenKeySet = capture(submitted)) } returns Unit

                UnselectAllHolidayUseCase(
                    getHolidayCountrySettingUseCase = koreaCountrySettingUseCase(),
                    holidayRepository = holidayRepository(holidayMap = holidayMap),
                    holidaySettingRepository = repository,
                )().shouldBeSuccess()

                Then("숨김 key 집합이 한국 공휴일 key로 교체된다") {
                    submitted.captured shouldBe setOf(koreaHoliday.name)
                }
            }

            When("쉬는 날만 선택을 실행한다") {
                val repository = hiddenKeySettingRepository(hiddenKeySet = setOf(unitedStatesHoliday.name))
                val submitted = slot<Set<String>>()
                coEvery { repository.submitHiddenKeySet(hiddenKeySet = capture(submitted)) } returns Unit

                SelectDaysOffHolidayUseCase(
                    getHolidayCountrySettingUseCase = koreaCountrySettingUseCase(),
                    holidayRepository = holidayRepository(holidayMap = holidayMap),
                    holidaySettingRepository = repository,
                )().shouldBeSuccess()

                Then("숨김 key 집합이 한국 공휴일 key로 교체된다") {
                    submitted.captured shouldBe setOf(koreaHoliday.name)
                }
            }
        }

        Given("TC-10e7ec9e-cea0-40ea-9a08-4f27fa48712a 2026년 5월 1일은 미국 공휴일로만, 5월 4일은 한국 공휴일로만 저장되어 있고 연차 개수는 0이다") {
            val holidayMap =
                mapOf(
                    HolidayCountry.KOREA to listOf(holiday(name = "korea-day", isHoliday = true, date = may(day = 4))),
                    HolidayCountry.UNITED_STATES to listOf(holiday(name = "united-states-day", isHoliday = true, date = may(day = 1))),
                )
            val caseList =
                listOf(
                    setOf(HolidayCountryOption.KOREA) to LocalDateRange(start = may(day = 2), endInclusive = may(day = 4)),
                    setOf(HolidayCountryOption.UNITED_STATES) to LocalDateRange(start = may(day = 1), endInclusive = may(day = 3)),
                    BOTH_OPTION_SET to LocalDateRange(start = may(day = 1), endInclusive = may(day = 4)),
                )

            When("적용 국가별로 2026년의 황금연휴를 조회한다") {
                Then("적용 국가의 공휴일을 합쳐 판단한 황금연휴가 나온다") {
                    runTest {
                        caseList.forEach { (optionSet, dateRange) ->
                            GetGoldenHolidayUseCase(
                                getHolidayUseCase =
                                    GetHolidayUseCase(
                                        getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = optionSet),
                                        holidayRepository = holidayRepository(holidayMap = holidayMap),
                                    ),
                                dispatcher = StandardTestDispatcher(testScheduler),
                            )(parameter = GetGoldenHolidayUseCase.Parameter(year = 2026, annualLeaveCount = 0))
                                .first()
                                .shouldBeSuccess()
                                .map { group -> group.optionList.single().dateRange } shouldBe listOf(dateRange)
                        }
                    }
                }
            }
        }

        Given("TC-ce882ac0-929e-4ae8-a480-02145fbaa295 5월 1일은 미국 공휴일로만, 5월 4일은 한국 공휴일로만 저장되어 있고 적용 국가가 한국인 채 2026년의 황금연휴를 조회하고 있다") {
            val holidayMap =
                mapOf(
                    HolidayCountry.KOREA to listOf(holiday(name = "korea-day", isHoliday = true, date = may(day = 4))),
                    HolidayCountry.UNITED_STATES to listOf(holiday(name = "united-states-day", isHoliday = true, date = may(day = 1))),
                )
            val optionSetFlow = MutableStateFlow(setOf(HolidayCountryOption.KOREA))

            When("국가 설정이 바뀌어 적용 국가가 한국과 미국이 된다") {
                Then("바뀐 적용 국가의 공휴일로 다시 계산한 황금연휴를 이어서 제공한다") {
                    runTest {
                        val useCase =
                            GetGoldenHolidayUseCase(
                                getHolidayUseCase =
                                    GetHolidayUseCase(
                                        getHolidayCountrySettingUseCase = countrySettingUseCase(optionSetFlow = optionSetFlow),
                                        holidayRepository = holidayRepository(holidayMap = holidayMap),
                                    ),
                                dispatcher = StandardTestDispatcher(testScheduler),
                            )

                        useCase(parameter = GetGoldenHolidayUseCase.Parameter(year = 2026, annualLeaveCount = 0)).test {
                            awaitItem()
                                .shouldBeSuccess()
                                .map { group -> group.optionList.single().dateRange } shouldBe listOf(may(day = 2)..may(day = 4))

                            optionSetFlow.value = BOTH_OPTION_SET

                            // 대상 년도마다 국가 설정을 따로 받아 합치므로 바뀐 결과 앞뒤에 같은 결과가 더 올 수 있다.
                            val expected = listOf(may(day = 1)..may(day = 4))
                            var actual: List<LocalDateRange>
                            do {
                                actual = awaitItem().shouldBeSuccess().map { group -> group.optionList.single().dateRange }
                            } while (actual != expected)
                            actual shouldBe expected
                            cancelAndIgnoreRemainingEvents()
                        }
                    }
                }
            }
        }
    })

private fun calendarHolidayUseCase(
    optionSet: Set<HolidayCountryOption>,
    holidayRepository: HolidayRepository,
): GetCalendarHolidayUseCase =
    GetCalendarHolidayUseCase(
        getHolidayCountrySettingUseCase = countrySettingUseCase(optionSet = optionSet),
        holidayRepository = holidayRepository,
        holidaySettingRepository = hiddenKeySettingRepository(hiddenKeySet = emptySet()),
    )

private fun hiddenKeySettingRepository(hiddenKeySet: Set<String>): HolidaySettingRepository =
    mockk<HolidaySettingRepository>().also { repository ->
        every { repository.getHiddenKeySet() } returns flowOf(hiddenKeySet)
    }

private fun holidayRepository(holidayMap: Map<HolidayCountry, List<Holiday>>): HolidayRepository =
    mockk<HolidayRepository>().also { repository ->
        every { repository.get(countrySet = any()) } answers {
            flowOf(firstArg<Set<HolidayCountry>>().flatMap { country -> holidayMap[country].orEmpty() })
        }
        every { repository.get(countrySet = any(), year = any()) } answers {
            val year = secondArg<Int>()
            flowOf(
                firstArg<Set<HolidayCountry>>()
                    .flatMap { country -> holidayMap[country].orEmpty() }
                    .filter { holiday -> holiday.dateRange.start.year == year },
            )
        }
    }

private fun countryHolidayMap(): Map<HolidayCountry, List<Holiday>> =
    mapOf(
        HolidayCountry.KOREA to listOf(holiday(name = "korea")),
        HolidayCountry.UNITED_STATES to listOf(holiday(name = "united-states")),
    )

private fun holiday(
    name: String,
    isHoliday: Boolean = Arb.boolean().next(),
    date: LocalDate? = null,
): Holiday {
    val start = date ?: LocalDate(year = HOLIDAY_YEAR, month = 1, day = 1)

    return Holiday(
        name = if (date == null) "$name-${Arb.string().next()}" else name,
        isHoliday = isHoliday,
        dateRange = start..start,
    )
}

private fun may(day: Int): LocalDate = LocalDate(year = 2026, month = 5, day = day)
